package vn.hcmus.uniflow.core.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalConfiguration
import java.text.NumberFormat

/** Resource reference stays translatable when a ViewModel survives a locale change. */
data class UiText(@param:StringRes val resource: Int, val arguments: List<Any> = emptyList())

@Composable
fun UiText.resolve(): String = stringResource(resource, *arguments.toTypedArray())

@Composable
fun localizedNumber(value: Number): String = NumberFormat.getNumberInstance(LocalConfiguration.current.locales[0]).apply {
    maximumFractionDigits = 2
}.format(value)
