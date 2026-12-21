package vn.hcmus.uniflow.feature.academic.ui.screen

import androidx.compose.material3.Text
import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.designsystem.*

@Composable
fun AcademicPlaceholderScreen() {
    Column(Modifier.fillMaxSize()) {
        AppTopBar(title = { AppPageTitle(stringResource(R.string.nav_academic)) })
        OutlinedCard(Modifier.fillMaxWidth().padding(20.dp)) {
            Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(UniFlowIcons.Calendar, null, Modifier.size(36.dp))
                Text(stringResource(R.string.academic_pending_title), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.academic_pending_body), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
