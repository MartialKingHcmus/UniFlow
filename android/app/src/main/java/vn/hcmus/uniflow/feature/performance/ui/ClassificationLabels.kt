package vn.hcmus.uniflow.feature.performance.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.feature.performance.domain.model.*

@Composable
internal fun GraduationClassification.localizedLabel() = stringResource(when(this) {
    GraduationClassification.EXCELLENT -> R.string.class_excellent
    GraduationClassification.GOOD -> R.string.class_good
    GraduationClassification.FAIR -> R.string.class_fair
    GraduationClassification.AVERAGE -> R.string.class_average
})

@Composable
internal fun ConductClassification.localizedLabel() = stringResource(when(this) {
    ConductClassification.EXCELLENT -> R.string.class_excellent
    ConductClassification.GOOD -> R.string.class_conduct_good
    ConductClassification.FAIR -> R.string.class_conduct_fair
    ConductClassification.AVERAGE -> R.string.class_average
    ConductClassification.BELOW_AVERAGE -> R.string.class_below_average
})
