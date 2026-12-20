package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons

@Composable
internal fun ProjectSearchField(
    query: String,
    change: (String) -> Unit,
    label: Int,
    focusRequest: Int,
    close: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(focusRequest) {
        if (focusRequest > 0) {
            focus.requestFocus()
            keyboard?.show()
        }
    }
    OutlinedTextField(
        value = query,
        onValueChange = { if (it.length <= 100) change(it) },
        modifier = modifier.focusRequester(focus),
        singleLine = true,
        label = { Text(stringResource(label)) },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
        trailingIcon = {
            IconButton(onClick = { if (query.isNotEmpty()) change("") else close() }) {
                Icon(UniFlowIcons.Close, stringResource(if (query.isEmpty()) R.string.common_close else R.string.project_clear_search),
                    Modifier.size(18.dp))
            }
        }
    )
}
