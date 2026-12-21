package vn.hcmus.uniflow.feature.project.widget

import android.content.Context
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
import vn.hcmus.uniflow.feature.project.data.readMemberSlots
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
            val colorsByProject = projects.documents.sortedBy { it.id }.mapIndexed { index, project ->
                project.id to projectWidgetColors[index % projectWidgetColors.size]
            }.toMap()
            for (project in projectsByTitle) {
                if (FirebaseServices.auth.currentUser?.uid != uid) return Result.success()
                val root = db.collection("projects").document(project.id)
                val tasks = try {
                    root.collection("tasks")
                        .whereGreaterThanOrEqualTo("dueAt", Timestamp(now.time))
                        .whereLessThanOrEqualTo("dueAt", Timestamp(end.time))
                        .orderBy("dueAt").get(Source.SERVER).awaitRead()
                } catch (error: FirebaseFirestoreException) {
                    if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) continue
                    throw error
                }
                val todo = tasks.documents.filter { it.getString("status") == "TODO" }
                if (todo.isEmpty()) continue
                val ownSlots = if (settings.projectWidgetOnlyMine && todo.any { it.getString("assigneeSlotId") != null }) {
                    try {
                        readMemberSlots(root.get(Source.SERVER).awaitRead().get("slots"))
                            .filter { it.memberUid == uid }.mapTo(mutableSetOf()) { it.id }
                    } catch (error: FirebaseFirestoreException) {
                        if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) continue
                        throw error
                    }
                } else emptySet()
                val open = todo.filter { task ->
                    visibleWidgetTask(task.getString("status"), settings.projectWidgetOnlyMine, uid,
                        task.getString("assigneeUid"), task.getString("assigneeSlotId"), ownSlots)
                }
                if (open.isEmpty()) continue
                val color = colorsByProject.getValue(project.id)
                rows += WidgetRow(project.getString("title").orEmpty(), "", color, heading = true)
                for (task in open) {
                    val dueAt = task.getTimestamp("dueAt")?.toDate() ?: continue
                    rows += WidgetRow(task.getString("title").orEmpty(), date.format(dueAt), color, target = WidgetTaskTarget(uid, project.id, task.id))
                }
            }
            if (WidgetCache.write(context, uid, settings, rows)) {
                ProjectTasksWidget.render(context, R.string.widget_no_tasks)
            }
            Result.success()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            val latest = (context as UniFlowApplication).settings.currentSettings.value
            if (FirebaseServices.auth.currentUser?.uid == uid && latest?.projectWidgetDays == settings.projectWidgetDays &&
                latest.projectWidgetOnlyMine == settings.projectWidgetOnlyMine) {
                WidgetCache.clear(context)
                ProjectTasksWidget.render(context, R.string.widget_failed)
            }
            Result.retry()
        }
    }
}

internal fun visibleWidgetTask(status: String?, onlyMine: Boolean, uid: String, assignee: String?, slot: String?,
    ownSlots: Set<String>) = status == "TODO" && (!onlyMine || (slot?.let { it in ownSlots } ?: (assignee == uid)))

private suspend fun <T> Task<T>.awaitRead(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { if (continuation.isActive) continuation.resume(it) }
    addOnFailureListener { if (continuation.isActive) continuation.resumeWithException(it) }
    addOnCanceledListener { continuation.cancel() }
}
