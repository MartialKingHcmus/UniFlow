package vn.hcmus.uniflow.feature.learning.domain.model

enum class LearningErrorCode {
    UNAUTHENTICATED,
    PERMISSION_DENIED,
    INVALID_ARGUMENT,
    NOT_FOUND,
    RESOURCE_EXHAUSTED,
    UNAVAILABLE,
}

class LearningException(
    val code: LearningErrorCode,
    override val message: String,
) : Exception(message)
