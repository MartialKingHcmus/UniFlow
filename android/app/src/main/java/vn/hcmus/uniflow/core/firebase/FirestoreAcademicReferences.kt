package vn.hcmus.uniflow.core.firebase

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import vn.hcmus.uniflow.core.model.CourseRef
import vn.hcmus.uniflow.core.model.CourseRepository
import vn.hcmus.uniflow.core.model.SemesterRef
import vn.hcmus.uniflow.core.model.SemesterRepository

/** Read-only adapters to TV4's canonical paths; TV4 retains ownership of mutations and schema. */
class FirestoreCourseRepository(private val db: FirebaseFirestore) : CourseRepository {
    override fun observeCourses(ownerUid: String): Flow<List<CourseRef>> = callbackFlow {
        require(ownerUid.isNotBlank())
        val registration = db.collection("users").document(ownerUid).collection("courses")
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                if (snapshot == null) return@addSnapshotListener
                try {
                    trySend(snapshot.documents.map { doc ->
                        CourseRef(
                            courseId = doc.id,
                            semesterId = requireNotNull(doc.getString("semesterId")) { "Missing course semesterId" },
                            name = requireNotNull(doc.getString("courseName")) { "Missing courseName" }
                        )
                    })
                } catch (failure: Exception) { close(failure) }
            }
        awaitClose { registration.remove() }
    }
}

class FirestoreSemesterRepository(private val db: FirebaseFirestore) : SemesterRepository {
    override fun observeSemesters(ownerUid: String): Flow<List<SemesterRef>> = callbackFlow {
        require(ownerUid.isNotBlank())
        val registration = db.collection("users").document(ownerUid).collection("semesters")
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                if (snapshot == null) return@addSnapshotListener
                try {
                    trySend(snapshot.documents.map { doc ->
                        SemesterRef(doc.id, requireNotNull(doc.getString("label")) { "Missing semester label" })
                    })
                } catch (failure: Exception) { close(failure) }
            }
        awaitClose { registration.remove() }
    }
}
