package vn.hcmus.uniflow.core.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

@Composable
fun userDateFormatter(): UserDateFormatter = UserDateFormatter(LocalUserSettings.current,
    LocalConfiguration.current.locales[0], android.text.format.DateFormat.is24HourFormat(LocalContext.current))
