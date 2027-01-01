package vn.hcmus.uniflow.feature.learning.domain.storage

object StorageErrorCodes {
    const val UNAUTHENTICATED = "UNAUTHENTICATED"
    const val PERMISSION_DENIED = "PERMISSION_DENIED"
    const val INVALID_ARGUMENT = "INVALID_ARGUMENT"
    const val NOT_FOUND = "NOT_FOUND"
    const val RESOURCE_EXHAUSTED = "RESOURCE_EXHAUSTED"
    const val UNAVAILABLE = "UNAVAILABLE"
}

class StorageException(
    val code: String,
    override val message: String,
    cause: Throwable? = null,
) : Exception(message, cause)
