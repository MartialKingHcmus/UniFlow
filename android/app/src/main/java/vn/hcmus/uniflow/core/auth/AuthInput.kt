package vn.hcmus.uniflow.core.auth

enum class AuthIssue { EMAIL_REQUIRED, EMAIL_LONG, EMAIL_INVALID, PASSWORD_REQUIRED, PASSWORD_SHORT, PASSWORD_WEAK, ACCOUNT_EXISTS, GITHUB_ACCOUNT_EXISTS, PROVIDER_DISABLED, ACCOUNT_DISABLED, RATE_LIMITED, WRONG_CREDENTIALS, GOOGLE_UNAVAILABLE, FAILED, GOOGLE_NO_ACCOUNT, GOOGLE_SERVICE_MISSING, NETWORK }

object AuthInput {
    fun emailError(value: String): AuthIssue? = when {
        value.isBlank() -> AuthIssue.EMAIL_REQUIRED
        value.trim().length > 254 -> AuthIssue.EMAIL_LONG
        !Regex("[^\\s@]+@[^\\s@]+\\.[^\\s@]+").matches(value.trim()) -> AuthIssue.EMAIL_INVALID
        else -> null
    }
    fun passwordError(value: String, creating: Boolean): AuthIssue? = when {
        value.isBlank() -> AuthIssue.PASSWORD_REQUIRED
        creating && value.length < 6 -> AuthIssue.PASSWORD_SHORT
        else -> null
    }
    fun firebaseMessage(code: String): AuthIssue = when (code) {
        "ERROR_INVALID_EMAIL" -> AuthIssue.EMAIL_INVALID
        "ERROR_WEAK_PASSWORD" -> AuthIssue.PASSWORD_WEAK
        "ERROR_EMAIL_ALREADY_IN_USE", "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" -> AuthIssue.ACCOUNT_EXISTS
        "ERROR_OPERATION_NOT_ALLOWED" -> AuthIssue.PROVIDER_DISABLED
        "ERROR_USER_DISABLED" -> AuthIssue.ACCOUNT_DISABLED
        "ERROR_TOO_MANY_REQUESTS" -> AuthIssue.RATE_LIMITED
        "ERROR_INVALID_CREDENTIAL", "ERROR_INVALID_LOGIN_CREDENTIALS", "ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND" -> AuthIssue.WRONG_CREDENTIALS
        "ERROR_WEB_CLIENT_ID_MISMATCH" -> AuthIssue.GOOGLE_UNAVAILABLE
        else -> AuthIssue.FAILED
    }
}
