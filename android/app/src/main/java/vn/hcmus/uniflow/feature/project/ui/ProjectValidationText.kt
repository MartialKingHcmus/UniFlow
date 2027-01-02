package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.feature.project.domain.*

@Composable
internal fun InputIssue?.localized(value: String = ""): String? {
    if (this == null) return null
    val resource = when (this) {
        InputIssue.REQUIRED -> R.string.input_required
        InputIssue.TITLE_LIMIT -> R.string.input_title_limit
        InputIssue.TITLE_UNICODE -> R.string.input_title_unicode
        InputIssue.TITLE_CONTROL -> R.string.input_title_control
        InputIssue.DESCRIPTION_LIMIT -> R.string.input_description_limit
        InputIssue.DESCRIPTION_UNICODE -> R.string.input_description_unicode
        InputIssue.DESCRIPTION_CONTROL -> R.string.input_description_control
        InputIssue.HOURS_LENGTH -> R.string.input_hours_length
        InputIssue.HOURS_FORMAT -> R.string.input_hours_format
        InputIssue.HOURS_INVALID -> R.string.input_hours_invalid
        InputIssue.HOURS_LIMIT -> R.string.input_hours_limit
        InputIssue.HOURS_TINY -> R.string.input_hours_tiny
        InputIssue.INVITE_REQUIRED -> R.string.input_invite_required
        InputIssue.INVITE_CHARSET -> R.string.input_invite_charset
        InputIssue.INVITE_LENGTH -> R.string.input_invite_length
        InputIssue.CHECKLIST_LIMIT -> R.string.input_checklist_limit
        InputIssue.CHECKLIST_DUPLICATE -> R.string.input_checklist_duplicate
        InputIssue.DATE_FORMAT -> R.string.input_date_format
        InputIssue.DATE_INVALID -> R.string.input_date_invalid
        InputIssue.DATE_RANGE -> R.string.input_date_range
    }
    val args: Array<out Any> = when (this) {
        InputIssue.TITLE_LIMIT -> arrayOf(ProjectInput.TITLE_LIMIT)
        InputIssue.DESCRIPTION_LIMIT -> arrayOf(ProjectInput.DESCRIPTION_LIMIT)
        InputIssue.CHECKLIST_LIMIT -> arrayOf(ProjectInput.CHECKLIST_LIMIT)
        InputIssue.INVITE_LENGTH -> arrayOf(ProjectInput.inviteCode(value).length)
        else -> emptyArray()
    }
    return LocalResources.current.getString(resource, *args)
}
