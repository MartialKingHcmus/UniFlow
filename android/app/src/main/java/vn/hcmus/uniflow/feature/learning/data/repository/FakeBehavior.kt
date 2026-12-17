package vn.hcmus.uniflow.feature.learning.data.repository

import kotlinx.coroutines.delay
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSession
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException

data class FakeBehavior(
    val failLoad: Boolean = false,
    val forceEmpty: Boolean = false,
    val delayMs: Long = DEFAULT_DELAY_MS,
    val failUpload: Boolean = false,
    val failMetadataAfterUpload: Boolean = false,
    val failDelete: Boolean = false,
    val uploadStepDelayMs: Long = DEFAULT_UPLOAD_STEP_DELAY_MS,
    val failOpen: Boolean = false,
    val missingFile: Boolean = false,
    val corruptPdf: Boolean = false,
    val passwordPdf: Boolean = false,
    val offline: Boolean = false,
    val failNoteSave: Boolean = false,
    val failNoteDelete: Boolean = false,
    val noteDelayMs: Long = DEFAULT_DELAY_MS,
) {
    companion object {
        const val DEFAULT_DELAY_MS: Long = 350L
        const val DEFAULT_UPLOAD_STEP_DELAY_MS: Long = 250L
    }
}

internal suspend fun simulateAndValidateAccess(
    behavior: FakeBehavior,
    uid: String,
    expectedUid: String = MockSession.DEFAULT_UID,
): Throwable? {
    if (behavior.delayMs > 0L) {
        delay(behavior.delayMs)
    }
    if (uid.isBlank()) {
        return LearningException(
            code = LearningErrorCode.UNAUTHENTICATED,
            message = "Phiên đăng nhập chưa sẵn sàng.",
        )
    }
    if (uid != expectedUid) {
        return LearningException(
            code = LearningErrorCode.PERMISSION_DENIED,
            message = "Bạn không có quyền truy cập dữ liệu học tập này.",
        )
    }
    if (behavior.failLoad) {
        return LearningException(
            code = LearningErrorCode.UNAVAILABLE,
            message = "Không thể tải dữ liệu lúc này. Vui lòng thử lại.",
        )
    }
    return null
}
