package vn.hcmus.uniflow.feature.project.notifications

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.*
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import vn.hcmus.uniflow.MainActivity
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.UniFlowApplication
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.feature.project.data.readMemberSlots
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class TaskReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val uid = inputData.getString("uid") ?: return Result.failure()
        if (FirebaseServices.auth.currentUser?.uid != uid) return Result.success()
        val context = applicationContext
        val settings = (context as UniFlowApplication).settings.settings.first()
        if (!settings.notifyTaskAssignments && !settings.notifyTaskDue) return Result.success()
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return Result.success()

        val store = context.getSharedPreferences("project_task_reminders", Context.MODE_PRIVATE)
        val knownKey = "$uid:assignments"
        val sentKey = "$uid:deadlines"
        val previous = store.getStringSet(knownKey, null)
        val sent = store.getStringSet(sentKey, emptySet()).orEmpty()
        val current = mutableSetOf<String>()
        val deadlines = mutableSetOf<String>()
        val now = System.currentTimeMillis()

        return try {
            val db = FirebaseServices.firestore
            val projects = db.collection("users").document(uid).collection("projectRefs").get(Source.SERVER).awaitRead()
            for (project in projects.documents) {
                if (FirebaseServices.auth.currentUser?.uid != uid) return Result.success()
                val tasks = try {
                    val root = db.collection("projects").document(project.id)
                    val tasks = root.collection("tasks")
                    val direct = tasks.whereEqualTo("assigneeUid", uid).get(Source.SERVER).awaitRead().documents
                    val slot = readMemberSlots(root.get(Source.SERVER).awaitRead().get("slots")).firstOrNull { it.memberUid == uid }
                    direct + (slot?.let {
                        tasks.whereEqualTo("assigneeSlotId", it.id).get(Source.SERVER).awaitRead().documents
                    } ?: emptyList())
                } catch (error: FirebaseFirestoreException) {
                    if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) continue
                    throw error
                }
                for (task in tasks) {
                    if (task.getString("status") == "DONE") continue
                    val key = "${project.id}/${task.id}"
                    current.add(key)
                    val title = task.getString("title").orEmpty()
                    if (settings.notifyTaskAssignments && previous != null && key !in previous) {
                        notify(uid, "assignment:$key", R.string.task_notification_assignment, title)
                    }
                    val due = task.getTimestamp("dueAt")?.toDate()?.time ?: continue
                    val overdue = due <= now
                    if (due - now > TimeUnit.HOURS.toMillis(24)) continue
                    val reminder = "$key:$due:$overdue"
                    if (reminder in sent || settings.notifyTaskDue) deadlines.add(reminder)
                    if (settings.notifyTaskDue && reminder !in sent) notify(uid, reminder,
                        if (overdue) R.string.task_notification_overdue else R.string.task_notification_due, title)
                }
            }
            if (FirebaseServices.auth.currentUser?.uid == uid) {
                store.edit().putStringSet(knownKey, current).putStringSet(sentKey, deadlines).apply()
            }
            Result.success()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            Result.retry()
        }
    }

    @SuppressLint("MissingPermission")
    private fun notify(uid: String, key: String, title: Int, taskName: String) {
        if (FirebaseServices.auth.currentUser?.uid != uid) return
        val context = applicationContext
        val notifications = NotificationManagerCompat.from(context)
        if (!notifications.areNotificationsEnabled()) return
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED) return
        if (Build.VERSION.SDK_INT >= 26) {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, context.getString(R.string.task_notification_channel), NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        notifications.notify("$CHANNEL:$uid:$key", 0, NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(context.getString(title))
            .setContentText(taskName)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build())
    }

    companion object {
        private const val CHANNEL = "project-tasks"
        fun configure(context: Context, uid: String?) {
            val work = WorkManager.getInstance(context)
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.activeNotifications.filter { notice ->
                val tag = notice.tag.orEmpty()
                tag.startsWith("$CHANNEL:") && (uid == null || !tag.startsWith("$CHANNEL:$uid:"))
            }.forEach { manager.cancel(it.tag, it.id) }
            if (uid == null) {
                work.cancelUniqueWork(CHANNEL)
                return
            }
            val request = PeriodicWorkRequestBuilder<TaskReminderWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setInputData(workDataOf("uid" to uid))
                .build()
            work.enqueueUniquePeriodicWork(CHANNEL, ExistingPeriodicWorkPolicy.UPDATE, request)
        }
    }
}

private suspend fun <T> Task<T>.awaitRead(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { if (continuation.isActive) continuation.resume(it) }
    addOnFailureListener { if (continuation.isActive) continuation.resumeWithException(it) }
    addOnCanceledListener { continuation.cancel() }
}
