package vn.hcmus.uniflow.core.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import vn.hcmus.uniflow.R

@Composable
internal fun AuthIssue?.localized(): String? = this?.let {
    stringResource(when (it) {
        AuthIssue.EMAIL_REQUIRED -> R.string.auth_email_required
        AuthIssue.EMAIL_LONG -> R.string.auth_email_long
        AuthIssue.EMAIL_INVALID -> R.string.auth_email_invalid
        AuthIssue.PASSWORD_REQUIRED -> R.string.auth_password_required
        AuthIssue.PASSWORD_SHORT -> R.string.auth_password_short
        AuthIssue.PASSWORD_WEAK -> R.string.auth_password_weak
        AuthIssue.ACCOUNT_EXISTS -> R.string.auth_account_exists
        AuthIssue.GITHUB_ACCOUNT_EXISTS -> R.string.auth_github_existing_account
        AuthIssue.PROVIDER_DISABLED -> R.string.auth_provider_disabled
        AuthIssue.ACCOUNT_DISABLED -> R.string.auth_account_disabled
        AuthIssue.RATE_LIMITED -> R.string.auth_rate_limited
        AuthIssue.WRONG_CREDENTIALS -> R.string.auth_wrong_credentials
        AuthIssue.GOOGLE_UNAVAILABLE -> R.string.auth_google_unavailable
        AuthIssue.FAILED -> R.string.auth_failed
        AuthIssue.GOOGLE_NO_ACCOUNT -> R.string.auth_google_no_account
        AuthIssue.GOOGLE_SERVICE_MISSING -> R.string.auth_google_service_missing
        AuthIssue.NETWORK -> R.string.auth_network
    })
}
