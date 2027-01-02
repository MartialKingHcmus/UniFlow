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
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import vn.hcmus.uniflow.MainActivity
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.UniFlowApplication
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import java.util.Date
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class OwnerProjectNotifications(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val uid = inputData.getString("uid") ?: return Result.success()
        if (FirebaseServices.auth.currentUser?.uid != uid) return Result.success()
        val context = applicationContext
        val preferences = (context as UniFlowApplication).settings.settings.first()
        val joins = preferences.notifyProjectJoinRequests
        val changes = preferences.notifyOwnedTaskChanges
        if ((!joins && !changes) || !NotificationManagerCompat.from(context).areNotificationsEnabled()) return Result.success()
        val storage = context.getSharedPreferences(CHANNEL, Context.MODE_PRIVATE)
        val known = storage.getStringSet("$uid:join", emptySet()).orEmpty()
        val now = System.currentTimeMillis()
        val since = storage.getLong("$uid:tasks", now)
        val pending = mutableSetOf<String>()
        return try {
            val db = FirebaseServices.firestore
            val projects = db.collection("users").document(uid).collection("projectRefs")
                .whereEqualTo("role", "OWNER").get(Source.SERVER).awaitOwnerQuery()
            for (project in projects.documents) {
                if (FirebaseServices.auth.currentUser?.uid != uid) return Result.success()
                val target = db.collection("projects").document(project.id)
                val title = project.getString("title").orEmpty()
                try {
                    if (joins) target.collection("joinRequests").whereEqualTo("status", "PENDING").get(Source.SERVER)
                        .awaitOwnerQuery().documents.forEach { request ->
                            val key = "${project.id}/${request.id}/${request.getTimestamp("createdAt")?.toDate()?.time}"
                            pending += key
                            if (key !in known) notify(uid, "join:$key", R.string.project_notification_join,
                                context.getString(R.string.project_notification_event, title, request.getString("email").orEmpty()))
                        }
                    if (changes && since < now) target.collection("activityLogs")
                        .whereGreaterThan("createdAt", Timestamp(Date(since)))
                        .whereLessThanOrEqualTo("createdAt", Timestamp(Date(now))).get(Source.SERVER).awaitOwnerQuery()
                        .documents.filter { log ->
                            log.getString("actorUid") != uid && log.getString("action") in setOf("saveTask", "submitTask")
                        }.forEach { log ->
                            val taskTitle = (log.getString("taskTitle") ?: log.getString("previous.title") ?: log.getString("next.title")).orEmpty()
                            notify(uid, "task:${project.id}/${log.id}", R.string.project_notification_task_changed,
                                context.getString(R.string.project_notification_event, title, taskTitle))
                        }
                } catch (error: FirebaseFirestoreException) {
                    if (error.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw error
                }
            }
            if (FirebaseServices.auth.currentUser?.uid == uid) storage.edit().apply {
                if (joins) putStringSet("$uid:join", pending)
                if (changes) putLong("$uid:tasks", now)
            }.apply()
            Result.success()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            Result.retry()
        }
    }

    @SuppressLint("MissingPermission")
    private fun notify(uid: String, key: String, title: Int, detail: String) {
        if (FirebaseServices.auth.currentUser?.uid != uid) return
        val context = applicationContext
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED) return
        if (Build.VERSION.SDK_INT >= 26) context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.project_notification_channel), NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        NotificationManagerCompat.from(context).notify("$CHANNEL:$uid:$key", 0,
            NotificationCompat.Builder(context, CHANNEL).setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(context.getString(title)).setContentText(detail)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE).setOnlyAlertOnce(true).setAutoCancel(true).setContentIntent(open).build())
    }

    companion object {
        private const val CHANNEL = "project-owner-activity"
        private const val NOW = "project-owner-activity-refresh"

        fun configure(context: Context, uid: String?, joins: Boolean, changes: Boolean) {
            val work = WorkManager.getInstance(context)
            val notifications = context.getSystemService(NotificationManager::class.java)
            notifications.activeNotifications.filter {
                val tag = it.tag.orEmpty()
                tag.startsWith("$CHANNEL:") && (uid == null || !tag.startsWith("$CHANNEL:$uid:") ||
                    (!joins && tag.startsWith("$CHANNEL:$uid:join:")) || (!changes && tag.startsWith("$CHANNEL:$uid:task:")))
            }.forEach { notifications.cancel(it.tag, it.id) }
            if (uid != null && !changes) context.getSharedPreferences(CHANNEL, Context.MODE_PRIVATE).edit().remove("$uid:tasks").apply()
            if (uid == null || (!joins && !changes)) {
                work.cancelUniqueWork(CHANNEL)
                work.cancelUniqueWork(NOW)
                return
            }
            val request = PeriodicWorkRequestBuilder<OwnerProjectNotifications>(15, TimeUnit.MINUTES)
                .setConstraints(network()).setInputData(workDataOf("uid" to uid)).build()
            work.enqueueUniquePeriodicWork(CHANNEL, ExistingPeriodicWorkPolicy.UPDATE, request)
            refresh(context, uid)
        }

        fun refresh(context: Context, uid: String) {
            WorkManager.getInstance(context).enqueueUniqueWork(NOW, ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<OwnerProjectNotifications>().setConstraints(network())
                    .setInputData(workDataOf("uid" to uid)).build())
        }

        private fun network() = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
    }
}

private suspend fun <T> Task<T>.awaitOwnerQuery(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { if (continuation.isActive) continuation.resume(it) }
    addOnFailureListener { if (continuation.isActive) continuation.resumeWithException(it) }
    addOnCanceledListener { continuation.cancel() }
}
