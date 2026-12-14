package vn.hcmus.uniflow.feature.learning.domain.repository

import kotlinx.coroutines.flow.Flow

interface DocumentRepository {
    fun observeReadyDocumentCount(courseId: String): Flow<Result<Int>>
}
