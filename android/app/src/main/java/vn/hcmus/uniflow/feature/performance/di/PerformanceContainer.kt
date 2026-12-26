package vn.hcmus.uniflow.feature.performance.di

import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.feature.performance.data.repository.FakePerformanceRepository
import vn.hcmus.uniflow.feature.performance.data.repository.FirestorePerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.repository.PerformanceRepository

/**
 * TV4 dependency provider isolated by active authenticated UID.
 * Uses [FirestorePerformanceRepository] when signed in, falling back to
 * [FakePerformanceRepository] only for unauthenticated previews or isolated unit tests.
 */
object PerformanceContainer {
    private val lock = Any()
    private var cachedUid: String? = null
    private var cachedRepo: PerformanceRepository? = null

    fun repositoryFor(uid: String?): PerformanceRepository {
        if (uid.isNullOrBlank()) {
            synchronized(lock) {
                cachedUid = null
                cachedRepo = null
            }
            return FakePerformanceRepository.instance
        }
        synchronized(lock) {
            val current = cachedRepo
            if (cachedUid == uid && current != null) {
                return current
            }
            val created = FirestorePerformanceRepository(
                db = FirebaseServices.firestore,
                auth = FirebaseServices.authRepository,
                ownerUid = uid
            )
            cachedUid = uid
            cachedRepo = created
            return created
        }
    }

    fun currentRepository(): PerformanceRepository {
        val uid = runCatching { FirebaseServices.authRepository.currentUid() }.getOrNull()
        return repositoryFor(uid)
    }
}
