package vn.hcmus.uniflow.feature.project.notifications

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.AtomicFile
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.*
import com.google.android.gms.tasks.Task
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import vn.hcmus.uniflow.MainActivity
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.UniFlowApplication
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import java.io.File
import java.util.Date
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal data class MeetingReminder(val key: String, val title: String, val start: Long)
internal fun MeetingReminder.remindAt(minutes: Int) = start - TimeUnit.MINUTES.toMillis(minutes.toLong())
internal fun List<MeetingReminder>.pending(reminded: Set<String>, now: Long) =
    filter { it.start > now && it.key !in reminded }

class MeetingReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val uid = FirebaseServices.auth.currentUser?.uid ?: return Result.success()
        val context = applicationContext
        val store = (context as UniFlowApplication).settings
        val minutes = store.settings.first().meetingReminderMinutes ?: return Result.success()
        val since = System.currentTimeMillis()
        val until = since + TimeUnit.DAYS.toMillis(7)
        val db = FirebaseServices.firestore
        return try {
            val refs = db.collection("users").document(uid).collection("projectRefs").get(Source.SERVER).awaitMeetingRead()
            val meetings = mutableListOf<MeetingReminder>()
            for (ref in refs.documents) {
                if (FirebaseServices.auth.currentUser?.uid != uid) return Result.success()
                val rows = try {
                    db.collection("projects").document(ref.id).collection("meetings")
                        .whereGreaterThan("startAt", Timestamp(Date(since)))
                        .whereLessThanOrEqualTo("startAt", Timestamp(Date(until)))
                        .get(Source.SERVER).awaitMeetingRead()
                } catch (error: FirebaseFirestoreException) {
                    if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) continue
                    throw error
                }
                rows.documents.forEach { meeting ->
                    val start = meeting.getTimestamp("startAt")?.toDate()?.time ?: return@forEach
                    meetings += MeetingReminder("${ref.id}/${meeting.id}/$start", meeting.getString("title").orEmpty(), start)
                }
            }
            if (store.currentSettings.value?.meetingReminderMinutes == minutes) MeetingReminders.replace(context, uid, minutes, meetings)
            Result.success()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

class MeetingReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val minutes = (context.applicationContext as UniFlowApplication).settings.settings.first().meetingReminderMinutes
                val uid = FirebaseServices.auth.currentUser?.uid
                if (intent.action == MeetingReminders.FIRE && uid != null && minutes != null) {
                    MeetingReminders.deliver(context, uid, minutes)
                } else if (intent.action != MeetingReminders.FIRE) MeetingReminders.configure(context, uid, minutes)
            } finally {
                pending.finish()
            }
        }
    }
}

object MeetingReminders {
    internal const val FIRE = "vn.hcmus.uniflow.project.MEETING_REMINDER"
    private const val CHANNEL = "project-meetings"
    private const val SYNC = "project-meeting-sync"

    private data class Schedule(val meetings: List<MeetingReminder>, val sent: Set<String>)

    fun canScheduleExactly(context: Context) = Build.VERSION.SDK_INT < 31 ||
        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    fun exactAlarmSettings(context: Context): Intent? =
        if (Build.VERSION.SDK_INT >= 31) Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
            Uri.fromParts("package", context.packageName, null)) else null

    @Synchronized
    fun configure(context: Context, uid: String?, minutes: Int?) {
        val work = WorkManager.getInstance(context)
        if (uid == null || minutes == null) {
            work.cancelUniqueWork(CHANNEL)
            work.cancelUniqueWork(SYNC)
            context.getSystemService(AlarmManager::class.java).cancel(alarm(context))
            file(context).delete()
            val notifications = context.getSystemService(NotificationManager::class.java)
            notifications.activeNotifications.filter { it.tag?.startsWith("$CHANNEL:") == true }
                .forEach { notifications.cancel(it.tag, it.id) }
            return
        }
        context.getSystemService(NotificationManager::class.java).activeNotifications
            .filter { it.tag?.startsWith("$CHANNEL:") == true && !it.tag.orEmpty().startsWith("$CHANNEL:$uid:") }
            .forEach { context.getSystemService(NotificationManager::class.java).cancel(it.tag, it.id) }
        schedule(context, read(context, uid), minutes)
        work.enqueueUniquePeriodicWork(CHANNEL, ExistingPeriodicWorkPolicy.UPDATE,
            PeriodicWorkRequestBuilder<MeetingReminderWorker>(15, TimeUnit.MINUTES)
                .setConstraints(network()).build())
        refresh(context)
    }

    fun refresh(context: Context) {
        WorkManager.getInstance(context).enqueueUniqueWork(SYNC, ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<MeetingReminderWorker>().setConstraints(network()).build())
    }

    private fun network() = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    @Synchronized
    internal fun replace(context: Context, uid: String, minutes: Int, meetings: List<MeetingReminder>) {
        if (!isCurrent(context, uid, minutes)) return
        val prior = read(context, uid)
        val upcomingKeys = meetings.mapTo(mutableSetOf()) { it.key }
        val replacement = Schedule(meetings, prior.sent.intersect(upcomingKeys))
        write(context, uid, replacement)
        schedule(context, replacement, minutes)
    }

    @SuppressLint("MissingPermission")
    @Synchronized
    internal fun deliver(context: Context, uid: String, minutes: Int) {
        if (!isCurrent(context, uid, minutes)) return
        val now = System.currentTimeMillis()
        val prior = read(context, uid)
        val current = prior.meetings.filter { it.start > now }
        val ready = current.pending(prior.sent, now).filter { it.remindAt(minutes) <= now }
        val notifications = NotificationManagerCompat.from(context)
        val mayNotify = notifications.areNotificationsEnabled() && (Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED)
        if (mayNotify && ready.isNotEmpty()) {
            if (Build.VERSION.SDK_INT >= 26) context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, context.getString(R.string.meeting_reminder_channel), NotificationManager.IMPORTANCE_DEFAULT)
            )
            val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val time = android.text.format.DateFormat.getTimeFormat(context)
            ready.forEach { meeting ->
                notifications.notify("$CHANNEL:$uid:${meeting.key}", 0, NotificationCompat.Builder(context, CHANNEL)
                    .setSmallIcon(android.R.drawable.ic_popup_reminder).setAutoCancel(true)
                    .setContentTitle(context.getString(R.string.meeting_reminder_notification))
                    .setContentText(context.getString(R.string.meeting_reminder_detail, meeting.title, time.format(Date(meeting.start))))
                    .setVisibility(NotificationCompat.VISIBILITY_PRIVATE).setContentIntent(open).build())
            }
        }
        val updated = Schedule(current, prior.sent + ready.map { it.key })
        write(context, uid, updated)
        schedule(context, updated, minutes)
    }

    private fun isCurrent(context: Context, uid: String, minutes: Int) = FirebaseServices.auth.currentUser?.uid == uid &&
        (context.applicationContext as UniFlowApplication).settings.currentSettings.value?.meetingReminderMinutes == minutes

    private fun alarm(context: Context) = PendingIntent.getBroadcast(context, 0,
        Intent(context, MeetingReminderReceiver::class.java).setAction(FIRE),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    @SuppressLint("ScheduleExactAlarm")
    private fun schedule(context: Context, state: Schedule, minutes: Int) {
        val manager = context.getSystemService(AlarmManager::class.java)
        val alarm = alarm(context)
        val now = System.currentTimeMillis()
        val next = state.meetings.pending(state.sent, now).minOfOrNull { it.remindAt(minutes) }
        if (next == null) {
            manager.cancel(alarm)
            return
        }
        val trigger = next.coerceAtLeast(now + 250)
        if (canScheduleExactly(context)) {
            try {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, alarm)
                return
            } catch (_: SecurityException) {
                // Android can revoke exact alarm access between the check and scheduling.
            }
        }
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, alarm)
    }

    private fun file(context: Context) = AtomicFile(File(context.noBackupFilesDir, "project-meeting-reminders.json"))
    private fun read(context: Context, uid: String): Schedule = runCatching {
        val json = JSONObject(String(file(context).readFully(), Charsets.UTF_8))
        if (json.getString("uid") != uid) return Schedule(emptyList(), emptySet())
        val rows = json.getJSONArray("meetings")
        val sent = json.getJSONArray("sent")
        Schedule(List(rows.length()) {
            val row = rows.getJSONObject(it)
            MeetingReminder(row.getString("key"), row.getString("title"), row.getLong("start"))
        }, List(sent.length()) { sent.getString(it) }.toSet())
    }.getOrElse { Schedule(emptyList(), emptySet()) }

    private fun write(context: Context, uid: String, state: Schedule) {
        val rows = JSONArray(state.meetings.map { JSONObject().put("key", it.key).put("title", it.title).put("start", it.start) })
        val data = JSONObject().put("uid", uid).put("meetings", rows).put("sent", JSONArray(state.sent))
        val file = file(context)
        val stream = file.startWrite()
        try {
            stream.write(data.toString().toByteArray(Charsets.UTF_8))
            file.finishWrite(stream)
        } catch (error: Exception) {
            file.failWrite(stream)
            throw error
        }
    }
}

private suspend fun <T> Task<T>.awaitMeetingRead(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { if (continuation.isActive) continuation.resume(it) }
    addOnFailureListener { if (continuation.isActive) continuation.resumeWithException(it) }
    addOnCanceledListener { continuation.cancel() }
}
