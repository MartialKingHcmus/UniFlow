package vn.hcmus.uniflow.feature.academic.ui.screen

import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import vn.hcmus.uniflow.R
import androidx.compose.runtime.Composable

@Composable
fun AcademicPlaceholderScreen() {
    Text(stringResource(R.string.feature_coming_soon, stringResource(R.string.nav_academic)))
}
