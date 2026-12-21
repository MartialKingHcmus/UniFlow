package vn.hcmus.uniflow.feature.project.data

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import vn.hcmus.uniflow.core.firebase.projectCallable
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import com.google.firebase.Timestamp
import kotlinx.coroutines.suspendCancellableCoroutine
import vn.hcmus.uniflow.feature.project.domain.*
import java.util.concurrent.TimeUnit
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

interface ProjectRepository {
    fun observeProjects(uid: String): Flow<List<Project>>
    fun observeWorkspace(id: String): Flow<Workspace>
    suspend fun command(action: String, projectId: String, payload: Map<String, Any?>, requestId: String): Map<String, Any?>
    suspend fun githubCommand(action: String, projectId: String, payload: Map<String, Any?>): Map<String, Any?> = error("GitHub integration unavailable")
    suspend fun discordCommand(action: String, projectId: String, payload: Map<String, Any?>): Map<String, Any?> = error("Discord integration unavailable")
    suspend fun meetingAccess(projectId: String, meetingId: String): Map<String, Any?> = error("Meeting unavailable")
    fun observeP1(id: String): Flow<P1Workspace> = flowOf(P1Workspace())
    fun observeComments(id: String, taskId: String): Flow<List<P1Record>> = flowOf(emptyList())
    suspend fun draftNewProject(payload: Map<String, Any?>): Map<String, Any?> = error("AI unavailable")
    suspend fun draft(kind: String, projectId: String, source: String, consent: Boolean, meetingId: String?): AiDraft = error("AI unavailable")
}

class FirebaseProjectRepository(private val db: FirebaseFirestore, private val functions: FirebaseFunctions) : ProjectRepository {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeProjects(uid: String) = db.collection("users").document(uid).collection("projectRefs")
        .observe { it.toProject() }.flatMapLatest { projects ->
            val rows = projects.sortedBy { it.title.lowercase() }.map { summary ->
                if (summary.memberCount == null) observeLegacyProjectSummary(summary, uid) else observeCourseLabel(summary, uid)
            }
            if (rows.isEmpty()) flowOf(emptyList()) else combine(rows) { it.toList() }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeLegacyProjectSummary(summary: Project, uid: String): Flow<Project> {
        val ref = db.collection("projects").document(summary.id)
        val details = callbackFlow {
            val listener = ref.addSnapshotListener { snapshot, error ->
                if (error != null) close(error)
                else if (snapshot?.exists() == true) trySend(snapshot.toProject())
            }
            awaitClose { listener.remove() }
        }.onStart { emit(summary) }.catch { emit(summary) }
        val roster = ref.collection("members").observe { it.id }.map { ids -> ids.size.takeIf { it > 0 } }
            .onStart { emit(null) }.catch { emit(null) }
        return combine(details.flatMapLatest { observeCourseLabel(it, uid) }, roster) { project, count -> project.copy(memberCount = count) }
    }

    private fun observeCourseLabel(project: Project, uid: String): Flow<Project> = flow {
        emit(project)
        if (project.ownerUid != uid && project.courseId != null && project.courseName.isBlank() && project.linkedCourseName.isBlank()) {
            val response = command("readProjectCourse", project.id, emptyMap(), UUID.randomUUID().toString())
            val name = response["courseName"] as? String
            if (!name.isNullOrBlank()) emit(project.copy(linkedCourseName = name))
        }
    }.catch {
        // The project and its other card fields stay visible when the legacy course cannot be resolved.
    }

    override fun observeWorkspace(id: String): Flow<Workspace> {
        val ref = db.collection("projects").document(id)
        val project = callbackFlow {
            val listener = ref.addSnapshotListener { snap, error ->
                if (error != null) close(error)
                else if (snap == null || !snap.exists() || snap.getBoolean("deleted") == true) close(IllegalStateException("Dự án không còn khả dụng"))
                else trySend(snap.toProject())
            }
            awaitClose { listener.remove() }
        }
        val tasks = ref.collection("tasks").observe { d ->
            @Suppress("UNCHECKED_CAST")
            val items = (d.get("checklist") as? List<Map<String, Any?>>).orEmpty().map { ChecklistItem(it["title"] as String, it["done"] == true) }
            ProjectTask(d.id, d.getString("title").orEmpty(), d.getString("description").orEmpty(),
                TaskStatus.valueOf(d.getString("status") ?: "TODO"), d.getString("priority") ?: "MEDIUM", d.getString("assigneeUid"),
                d.getString("milestoneId"), d.time("dueAt"), d.getDouble("estimatedHours") ?: 0.0, items, d.time("completedAt"), d.version(), d.getBoolean("reviewRequired") == true, d.getString("latestSubmissionId"), d.getString("assigneeSlotId"))
        }
        val members = ref.collection("members").observe { Member(it.id, it.getString("email").orEmpty(), it.getString("role").orEmpty()) }
        val requests = ref.collection("joinRequests").whereEqualTo("status", "PENDING").observe { JoinRequest(it.id, it.getString("email").orEmpty(), it.getString("slotId")) }
        val milestones = ref.collection("milestones").observe { Milestone(it.id, it.getString("title").orEmpty(), it.time("dueAt"), it.version()) }
        val history = ref.collection("activityLogs").orderBy("createdAt", Query.Direction.DESCENDING).limit(100).observe {
            Activity(it.id, it.getString("taskId").orEmpty(), it.getString("actorUid").orEmpty(), it.getString("action").orEmpty(),
                it.time("createdAt") ?: 0, it.getString("previous.status"), it.getString("next.status"))
        }
        val base = combine(project, tasks, members, requests, milestones) { p, t, m, r, ms -> Workspace(p, t.map { task ->
            if (task.assigneeSlotId == null) task.copy(assigneeUid = task.assigneeUid?.takeIf { uid -> m.any { it.uid == uid } })
            else task.copy(
                assigneeUid = p.slots.firstOrNull { it.id == task.assigneeSlotId }?.memberUid
            )
        }, m, r, ms) }
        return combine(base, history) { workspace, logs -> workspace.copy(history = logs) }
    }

    @Suppress("UNCHECKED_CAST")
    override suspend fun command(action: String, projectId: String, payload: Map<String, Any?>, requestId: String): Map<String, Any?> {
        val callable = if (action in p1Actions) "projectP1Command" else "projectCommand"
        val result = try {
            functions.projectCallable(callable).apply { setTimeout(30, TimeUnit.SECONDS) }
                .call(mapOf("action" to action, "projectId" to projectId, "payload" to payload, "requestId" to requestId)).await()
        } catch (error: FirebaseFunctionsException) {
            // Older team backends can still accept their original invite requests.
            if (action == "previewInvite" && error.code == FirebaseFunctionsException.Code.INVALID_ARGUMENT &&
                error.message == "Unknown project action") return mapOf("requiresSlot" to false)
            throw error
        }
        return result.data as? Map<String, Any?> ?: error("Invalid project response")
    }

    @Suppress("UNCHECKED_CAST")
    override suspend fun githubCommand(action: String, projectId: String, payload: Map<String, Any?>): Map<String, Any?> {
        val result = functions.projectCallable("projectGithubCommand").apply { setTimeout(30, TimeUnit.SECONDS) }
            .call(mapOf("action" to action, "projectId" to projectId, "payload" to payload)).await()
        return result.data as? Map<String, Any?> ?: error("Invalid GitHub response")
    }

    @Suppress("UNCHECKED_CAST")
    override suspend fun discordCommand(action: String, projectId: String, payload: Map<String, Any?>): Map<String, Any?> {
        val result = functions.projectCallable("projectDiscordCommand").apply { setTimeout(30, TimeUnit.SECONDS) }
            .call(mapOf("action" to action, "projectId" to projectId, "payload" to payload)).await()
        return result.data as? Map<String, Any?> ?: error("Invalid Discord response")
    }

    @Suppress("UNCHECKED_CAST")
    override suspend fun meetingAccess(projectId: String, meetingId: String): Map<String, Any?> {
        val result = functions.projectCallable("projectMeetingToken")
            .call(mapOf("projectId" to projectId, "meetingId" to meetingId)).await()
        return result.data as? Map<String, Any?> ?: error("Invalid meeting access response")
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override fun observeP1(id: String): Flow<P1Workspace> {
        val ref = db.collection("projects").document(id)
        fun records(name: String) = ref.collection(name).observe { it.record() }
        val polls = records("meetingPolls").flatMapLatest { polls ->
            if (polls.isEmpty()) flowOf(emptyList()) else combine(polls.map { poll ->
                ref.collection("meetingPolls").document(poll.id).collection("votes").observe { it.record() }.map { votes ->
                    poll.copy(values = poll.values + ("_votes" to votes.map { it.values + ("uid" to it.id) }))
                }
            }) { it.toList() }
        }
        return combine(listOf(records("capacity"), records("availability"), polls, records("meetings"), records("meetingMinutes"),
            records("resources"), records("submissions"), records("deliverables"))) { values ->
            P1Workspace(values[0], values[1], values[2], values[3], values[4], values[5], values[6], values[7])
        }
    }
    override fun observeComments(id: String, taskId: String) = db.collection("projects").document(id).collection("tasks").document(taskId)
        .collection("comments").orderBy("createdAt", Query.Direction.DESCENDING).limit(100).observe { it.record() }

    @Suppress("UNCHECKED_CAST")
    override suspend fun draftNewProject(payload: Map<String, Any?>): Map<String, Any?> {
        val result = functions.projectCallable("draftNewProject").apply { setTimeout(60, TimeUnit.SECONDS) }.call(payload).await()
        return result.data as? Map<String, Any?> ?: error("Invalid project draft")
    }

    @Suppress("UNCHECKED_CAST")
    override suspend fun draft(kind: String, projectId: String, source: String, consent: Boolean, meetingId: String?): AiDraft {
        val result = functions.projectCallable(if (kind == "minutes") "draftMeetingMinutes" else "analyzeAssignment")
            .apply { setTimeout(60, TimeUnit.SECONDS) }.call(mapOf("projectId" to projectId, "sourceText" to source,
                "consent" to consent, "meetingId" to meetingId, "singleMilestone" to (kind == "milestone"))).await()
        val response = result.data as? Map<String, Any?> ?: error("Invalid AI result")
        val fields = (response["draft"] as? Map<String, List<Map<String, Any?>>>).orEmpty()
            .mapValues { (_, list) -> list.map { (it["title"] as? String).orEmpty() to (it["evidence"] as? String).orEmpty() } }
        return AiDraft(kind, fields, response["modelVersion"] as? String ?: "", meetingId ?: projectId)
    }
}
private val p1Actions = setOf("commitPlan", "saveCapacity", "saveAvailability", "savePoll", "votePoll", "confirmMeeting", "createMeeting", "rescheduleMeeting", "updateMeetLink",
    "publishMinutes", "addComment", "saveResource", "deleteResource", "submitTask", "reviewSubmission", "saveDeliverable", "deleteDeliverable")
private fun normalized(value: Any?): Any? = when (value) {
    is Timestamp -> value.toDate().time
    is Map<*, *> -> value.entries.associate { it.key.toString() to normalized(it.value) }
    is List<*> -> value.map(::normalized)
    else -> value
}
@Suppress("UNCHECKED_CAST")
private fun DocumentSnapshot.record() = P1Record(id, normalized(data.orEmpty()) as Map<String, Any?>)
private fun DocumentSnapshot.time(key: String) = getTimestamp(key)?.toDate()?.time
private fun DocumentSnapshot.version() = (getLong("version") ?: 1).toInt()
private fun DocumentSnapshot.toProject() = Project(
    id, getString("title").orEmpty(), getString("description").orEmpty(), getString("ownerUid").orEmpty(),
    getString("courseId"), time("deadlineAt"), version(), getString("icon") ?: "folder", getString("iconColor") ?: "theme",
    readMemberSlots(get("slots")), getString("courseName").orEmpty(), getString("linkedCourseName").orEmpty(),
    getLong("memberCount")?.toInt(), ProjectTemplate.read(getString("templateId"))
)
internal fun readMemberSlots(raw: Any?): List<MemberSlot> =
    (raw as? List<*>).orEmpty().mapIndexedNotNull { index, value ->
        val slot = value as? Map<*, *> ?: return@mapIndexedNotNull null
        MemberSlot(slot["id"] as? String ?: return@mapIndexedNotNull null, (slot["name"] as? String).orEmpty(),
            slot["role"] as? String ?: "MEMBER", slot["memberUid"] as? String, (slot["number"] as? Number)?.toInt() ?: (index + 1))
    }
private fun <T> Query.observe(map: (DocumentSnapshot) -> T): Flow<List<T>> = callbackFlow {
    val listener = addSnapshotListener { snapshot, error ->
        if (error != null) close(error)
        else if (snapshot != null) try { trySend(snapshot.documents.map(map)) } catch (failure: Exception) { close(failure) }
    }
    awaitClose { listener.remove() }
}
private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task -> if (continuation.isActive) {
        if (task.isSuccessful) continuation.resume(task.result)
        else continuation.resumeWithException(task.exception ?: IllegalStateException("Firebase unavailable"))
    } }
}
