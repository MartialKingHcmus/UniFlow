package vn.hcmus.uniflow.feature.project.widget

import android.content.Context
import android.graphics.Color
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.android.gms.tasks.Task
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.UniFlowApplication
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import java.text.DateFormat
import java.util.Calendar
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class ProjectWidgetWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val uid = inputData.getString("uid") ?: return Result.failure()
        val context = applicationContext
        if (!ProjectTasksWidget.hasWidgets(context) || FirebaseServices.auth.currentUser?.uid != uid) return Result.success()
        val settings = (context as UniFlowApplication).settings.settings.first()
        val now = Calendar.getInstance()
        val end = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, settings.projectWidgetDays) }
        val date = DateFormat.getDateInstance(DateFormat.SHORT, context.resources.configuration.locales[0])
        val db = FirebaseServices.firestore

        return try {
            val projects = db.collection("users").document(uid).collection("projectRefs").get(Source.SERVER).awaitRead()
            val rows = mutableListOf<WidgetRow>()
            val projectsByTitle = projects.documents.sortedWith(compareBy({ it.getString("title").orEmpty() }, { it.id }))
            for ((index, project) in projectsByTitle.withIndex()) {
                if (FirebaseServices.auth.currentUser?.uid != uid) return Result.success()
                val tasks = try {
                    db.collection("projects").document(project.id).collection("tasks")
                        .whereGreaterThanOrEqualTo("dueAt", Timestamp(now.time))
                        .whereLessThanOrEqualTo("dueAt", Timestamp(end.time))
                        .orderBy("dueAt").get(Source.SERVER).awaitRead()
                } catch (error: FirebaseFirestoreException) {
                    if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) continue
                    throw error
                }
                val open = tasks.documents.filter { it.getString("status") != "DONE" }
                if (open.isEmpty()) continue
                val hue = (index * 137.508f) % 360f
                val tint = Color.HSVToColor(floatArrayOf(hue, 0.15f, 0.98f))
                val heading = Color.HSVToColor(floatArrayOf(hue, 0.24f, 0.92f))
                rows += WidgetRow(project.getString("title").orEmpty(), "", heading, heading = true)
                for (task in open) {
                    val dueAt = task.getTimestamp("dueAt")?.toDate() ?: continue
                    rows += WidgetRow(task.getString("title").orEmpty(), date.format(dueAt), tint)
                }
            }
            if (WidgetCache.write(context, uid, rows)) {
                ProjectTasksWidget.render(context, R.string.widget_no_tasks)
            }
            Result.success()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            if (FirebaseServices.auth.currentUser?.uid == uid) {
                WidgetCache.clear(context)
                ProjectTasksWidget.render(context, R.string.widget_failed)
            }
            Result.retry()
        }
    }
}

private suspend fun <T> Task<T>.awaitRead(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { if (continuation.isActive) continuation.resume(it) }
    addOnFailureListener { if (continuation.isActive) continuation.resumeWithException(it) }
    addOnCanceledListener { continuation.cancel() }
}
