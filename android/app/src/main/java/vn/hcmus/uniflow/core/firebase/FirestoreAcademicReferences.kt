package vn.hcmus.uniflow.core.firebase

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import vn.hcmus.uniflow.core.auth.AuthRepository
import vn.hcmus.uniflow.core.model.CourseRef
import vn.hcmus.uniflow.core.model.CourseRepository
import vn.hcmus.uniflow.core.model.SemesterRef
import vn.hcmus.uniflow.core.model.SemesterRepository

/** Read-only adapters to TV4's canonical paths; TV4 retains ownership of mutations and schema. */
class FirestoreCourseRepository(
    private val db: FirebaseFirestore,
    private val auth: AuthRepository,
) : CourseRepository {
    override fun observeCourses(ownerUid: String): Flow<List<CourseRef>> = callbackFlow {
        check(ownerUid.isNotBlank() && auth.currentUid() == ownerUid) { "Cần đăng nhập đúng tài khoản" }
        val registration = db.collection("users").document(ownerUid).collection("courses")
            .addSnapshotListener { snapshot, error ->
                if (auth.currentUid() != ownerUid) {
                    close()
                    return@addSnapshotListener
                }
                if (error != null) { close(error); return@addSnapshotListener }
                if (snapshot == null) return@addSnapshotListener
                trySend(snapshot.documents.mapNotNull { doc ->
                    mapCourseRef(doc.id, doc.data)
                })
            }
        awaitClose { registration.remove() }
    }
}

class FirestoreSemesterRepository(
    private val db: FirebaseFirestore,
    private val auth: AuthRepository,
) : SemesterRepository {
    override fun observeSemesters(ownerUid: String): Flow<List<SemesterRef>> = callbackFlow {
        check(ownerUid.isNotBlank() && auth.currentUid() == ownerUid) { "Cần đăng nhập đúng tài khoản" }
        val registration = db.collection("users").document(ownerUid).collection("semesters")
            .addSnapshotListener { snapshot, error ->
                if (auth.currentUid() != ownerUid) {
                    close()
                    return@addSnapshotListener
                }
                if (error != null) { close(error); return@addSnapshotListener }
                if (snapshot == null) return@addSnapshotListener
                trySend(snapshot.documents.mapNotNull { doc ->
                    mapSemesterRef(doc.id, doc.data)
                })
            }
        awaitClose { registration.remove() }
    }
}

internal fun mapCourseRef(courseId: String, data: Map<String, Any?>?): CourseRef? {
    val cleanId = courseId.trim().takeIf { it.isNotEmpty() } ?: return null
    val map = data ?: return null
    val semesterId = (map["semesterId"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val name = (map["courseName"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val code = (map["courseCode"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
    return CourseRef(courseId = cleanId, semesterId = semesterId, name = name, code = code)
}

internal fun mapSemesterRef(semesterId: String, data: Map<String, Any?>?): SemesterRef? {
    val cleanId = semesterId.trim().takeIf { it.isNotEmpty() } ?: return null
    val label = (data?.get("label") as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return SemesterRef(cleanId, label)
}
