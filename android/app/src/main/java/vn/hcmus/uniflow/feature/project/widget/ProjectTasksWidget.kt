package vn.hcmus.uniflow.feature.project.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.util.AtomicFile
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import androidx.work.*
import org.json.JSONArray
import org.json.JSONObject
import vn.hcmus.uniflow.MainActivity
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import java.io.File
import java.util.concurrent.TimeUnit

internal data class WidgetRow(val title: String, val detail: String, val color: Int, val heading: Boolean = false)

class ProjectTasksWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        update(context, FirebaseServices.auth.currentUser?.uid)
    }

    override fun onDisabled(context: Context) {
        val work = WorkManager.getInstance(context)
        work.cancelUniqueWork(REFRESH)
        work.cancelUniqueWork(PERIODIC)
        WidgetCache.clear(context)
    }

    companion object {
        private const val REFRESH = "project-widget-refresh"
        private const val PERIODIC = "project-widget-periodic"
        private const val INLINE_ROWS = 100
        private fun component(context: Context) = ComponentName(context, ProjectTasksWidget::class.java)

        fun add(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < 26) return false
            val manager = AppWidgetManager.getInstance(context)
            return manager.isRequestPinAppWidgetSupported && manager.requestPinAppWidget(component(context), null, null)
        }

        internal fun hasWidgets(context: Context) =
            AppWidgetManager.getInstance(context).getAppWidgetIds(component(context)).isNotEmpty()

        fun update(context: Context, uid: String?) {
            if (!hasWidgets(context)) return
            val work = WorkManager.getInstance(context)
            if (uid == null) {
                WidgetCache.clear(context)
                work.cancelUniqueWork(REFRESH)
                work.cancelUniqueWork(PERIODIC)
                render(context, R.string.widget_sign_in)
                return
            }
            val data = workDataOf("uid" to uid)
            val net = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            render(context)
            work.enqueueUniqueWork(REFRESH, ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<ProjectWidgetWorker>().setInputData(data).setConstraints(net).build())
            work.enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.UPDATE,
                PeriodicWorkRequestBuilder<ProjectWidgetWorker>(15, TimeUnit.MINUTES).setInputData(data).setConstraints(net).build())
        }

        @Suppress("DEPRECATION")
        internal fun render(context: Context, empty: Int = R.string.widget_loading) {
            val manager = AppWidgetManager.getInstance(context)
            val data = WidgetCache.read(context)
            val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val itemClick = PendingIntent.getActivity(context, 1, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0))
            val message = if (FirebaseServices.auth.currentUser == null) R.string.widget_sign_in
                else if (WidgetCache.isCurrent(context)) R.string.widget_no_tasks else empty
            val useInlineCollection = Build.VERSION.SDK_INT >= 31 && data.size <= INLINE_ROWS
            for (id in manager.getAppWidgetIds(component(context))) {
                val view = RemoteViews(context.packageName, R.layout.project_tasks_widget)
                view.setTextViewText(R.id.widget_empty, context.getString(message))
                view.setViewVisibility(R.id.widget_list, if (data.isEmpty()) View.GONE else View.VISIBLE)
                view.setViewVisibility(R.id.widget_empty, if (data.isEmpty()) View.VISIBLE else View.GONE)
                view.setOnClickPendingIntent(R.id.widget_title, open)
                view.setOnClickPendingIntent(R.id.widget_empty, open)
                view.setPendingIntentTemplate(R.id.widget_list, itemClick)
                if (Build.VERSION.SDK_INT >= 31 && useInlineCollection) {
                    val collection = RemoteViews.RemoteCollectionItems.Builder().setViewTypeCount(1)
                    data.forEachIndexed { index, row -> collection.addItem(index.toLong(), row.views(context)) }
                    view.setRemoteAdapter(R.id.widget_list, collection.build())
                } else {
                    val adapter = Intent(context, ProjectWidgetService::class.java)
                        .setData(Uri.parse("uniflow-widget://tasks/$id"))
                    view.setRemoteAdapter(R.id.widget_list, adapter)
                    view.setEmptyView(R.id.widget_list, R.id.widget_empty)
                }
                manager.updateAppWidget(id, view)
                if (!useInlineCollection) manager.notifyAppWidgetViewDataChanged(id, R.id.widget_list)
            }
        }
    }
}

class ProjectWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory = object : RemoteViewsFactory {
        private var rows: List<WidgetRow> = emptyList()
        override fun onCreate() = Unit
        override fun onDataSetChanged() { rows = WidgetCache.read(this@ProjectWidgetService) }
        override fun onDestroy() { rows = emptyList() }
        override fun getCount() = rows.size
        override fun getViewAt(position: Int) = rows.getOrNull(position)?.views(this@ProjectWidgetService)
        override fun getLoadingView(): RemoteViews? = null
        override fun getViewTypeCount() = 1
        override fun getItemId(position: Int) = position.toLong()
        override fun hasStableIds() = false
    }
}

private fun WidgetRow.views(context: Context) = RemoteViews(context.packageName, R.layout.project_widget_row).apply {
    setTextViewText(R.id.widget_row_title, title)
    setTextViewText(R.id.widget_row_detail, detail)
    setTextColor(R.id.widget_row_title, if (heading) Color.BLACK else Color.rgb(33, 48, 42))
    setInt(R.id.widget_row, "setBackgroundColor", color)
    setOnClickFillInIntent(R.id.widget_row, Intent())
}

internal object WidgetCache {
    private fun file(context: Context) = AtomicFile(File(context.noBackupFilesDir, "project-widget.json"))
    private fun load(context: Context) = runCatching { JSONObject(String(file(context).readFully(), Charsets.UTF_8)) }.getOrNull()
        ?.takeIf { it.optString("uid") == FirebaseServices.auth.currentUser?.uid &&
            it.optLong("at") > System.currentTimeMillis() - TimeUnit.HOURS.toMillis(1) }
    fun isCurrent(context: Context) = load(context) != null
    fun read(context: Context): List<WidgetRow> {
        val items = load(context)?.optJSONArray("rows") ?: return emptyList()
        return List(items.length()) { index ->
            val item = items.getJSONObject(index)
            WidgetRow(item.getString("title"), item.getString("detail"), item.getInt("color"), item.getBoolean("heading"))
        }
    }
    @Synchronized fun clear(context: Context) { file(context).delete() }
    @Synchronized fun write(context: Context, uid: String, rows: List<WidgetRow>): Boolean {
        if (FirebaseServices.auth.currentUser?.uid != uid) return false
        val items = JSONArray()
        rows.forEach {
            items.put(JSONObject().put("title", it.title).put("detail", it.detail).put("color", it.color).put("heading", it.heading))
        }
        val output = JSONObject().put("uid", uid).put("at", System.currentTimeMillis()).put("rows", items)
        val file = file(context)
        val stream = file.startWrite()
        try {
            stream.write(output.toString().toByteArray(Charsets.UTF_8))
            file.finishWrite(stream)
        } catch (error: Exception) {
            file.failWrite(stream)
            throw error
        }
        return FirebaseServices.auth.currentUser?.uid == uid
    }
}
