package vn.hcmus.uniflow.feature.project.data

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import vn.hcmus.uniflow.feature.project.domain.*
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

interface ProjectRepository {
    fun observeProjects(uid: String): Flow<List<Project>>
    fun observeWorkspace(id: String): Flow<Workspace>
    suspend fun command(action: String, projectId: String, payload: Map<String, Any?>, requestId: String): Map<String, Any?>
}

class FirebaseProjectRepository(private val db: FirebaseFirestore, private val functions: FirebaseFunctions) : ProjectRepository {
    override fun observeProjects(uid: String) = db.collection("users").document(uid).collection("projectRefs")
        .observe { it.toProject() }.map { it.sortedBy { p -> p.title.lowercase() } }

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
                d.getString("milestoneId"), d.time("dueAt"), d.getDouble("estimatedHours") ?: 0.0, items, d.time("completedAt"), d.version())
        }
        val members = ref.collection("members").observe { Member(it.id, it.getString("email").orEmpty(), it.getString("role").orEmpty()) }
        val requests = ref.collection("joinRequests").whereEqualTo("status", "PENDING").observe { JoinRequest(it.id, it.getString("email").orEmpty()) }
        val milestones = ref.collection("milestones").observe { Milestone(it.id, it.getString("title").orEmpty(), it.time("dueAt"), it.version()) }
        val history = ref.collection("activityLogs").orderBy("createdAt", Query.Direction.DESCENDING).limit(100).observe {
            Activity(it.id, it.getString("taskId").orEmpty(), it.getString("actorUid").orEmpty(), it.getString("action").orEmpty(),
                it.time("createdAt") ?: 0, it.getString("previous.status"), it.getString("next.status"))
        }
        val base = combine(project, tasks, members, requests, milestones) { p, t, m, r, ms -> Workspace(p, t, m, r, ms) }
        return combine(base, history) { workspace, logs -> workspace.copy(history = logs) }
    }

    @Suppress("UNCHECKED_CAST")
    override suspend fun command(action: String, projectId: String, payload: Map<String, Any?>, requestId: String): Map<String, Any?> {
        val result = functions.getHttpsCallable("projectCommand").apply { setTimeout(30, TimeUnit.SECONDS) }
            .call(mapOf("action" to action, "projectId" to projectId, "payload" to payload, "requestId" to requestId)).await()
        return result.data as? Map<String, Any?> ?: error("Invalid project response")
    }
}
private fun DocumentSnapshot.time(key: String) = getTimestamp(key)?.toDate()?.time
private fun DocumentSnapshot.version() = (getLong("version") ?: 1).toInt()
private fun DocumentSnapshot.toProject() = Project(id, getString("title").orEmpty(), getString("description").orEmpty(), getString("ownerUid").orEmpty(), getString("courseId"), time("deadlineAt"), version())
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
