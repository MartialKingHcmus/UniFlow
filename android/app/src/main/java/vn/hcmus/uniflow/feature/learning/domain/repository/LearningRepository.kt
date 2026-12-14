package vn.hcmus.uniflow.feature.learning.domain.repository

import kotlinx.coroutines.flow.Flow

interface LearningRepository {
    fun observeNoteCount(courseId: String): Flow<Result<Int>>

    fun observeQuizProgressPercent(courseId: String): Flow<Result<Int?>>
}
