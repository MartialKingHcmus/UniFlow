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
                    val semesterId = doc.getString("semesterId")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val name = doc.getString("courseName")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    CourseRef(courseId = doc.id, semesterId = semesterId, name = name)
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
                    val label = doc.getString("label")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    SemesterRef(doc.id, label)
                })
            }
        awaitClose { registration.remove() }
    }
}
