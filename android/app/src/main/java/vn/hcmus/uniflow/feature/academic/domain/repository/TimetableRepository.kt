package vn.hcmus.uniflow.feature.academic.domain.repository

import kotlinx.coroutines.flow.Flow
import vn.hcmus.uniflow.feature.academic.domain.model.ClassSessionDraft
import vn.hcmus.uniflow.feature.academic.domain.model.TimetableSnapshot

interface TimetableRepository {
    fun observe(ownerUid: String): Flow<TimetableSnapshot>
    suspend fun save(
        ownerUid: String,
        draft: ClassSessionDraft,
        editingId: String? = null,
        title: String = "Lịch học",
        expectedVersion: Long? = null,
    )
    suspend fun delete(ownerUid: String, sessionId: String)
}
