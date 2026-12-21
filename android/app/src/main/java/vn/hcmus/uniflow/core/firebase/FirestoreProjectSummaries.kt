package vn.hcmus.uniflow.core.firebase

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import vn.hcmus.uniflow.core.model.ProjectSummary
import vn.hcmus.uniflow.core.model.ProjectSummaryRepository

/** TV1/TV5 consume only the signed-in user's server-maintained member index. */
class FirestoreProjectSummaries(private val db: FirebaseFirestore) : ProjectSummaryRepository {
    override fun observeProjects(uid: String) = callbackFlow {
        require(uid.isNotBlank())
        val registration = db.collection("users").document(uid).collection("projectRefs")
            .addSnapshotListener { snapshot, error ->
                if (error != null) close(error)
                else if (snapshot != null) trySend(snapshot.documents.map {
                    ProjectSummary(it.id, it.getString("title").orEmpty(), it.getTimestamp("deadlineAt")?.toDate()?.time)
                })
            }
        awaitClose { registration.remove() }
    }
}
