package vn.hcmus.uniflow.feature.project.widget

import android.content.Context
import androidx.core.graphics.ColorUtils
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.UniFlowApplication
import vn.hcmus.uniflow.core.settings.WidgetTheme

internal val projectWidgetColors = listOf(
    0xFFCD6157, 0xFFCD7F3F, 0xFFC2922C, 0xFF45A84D, 0xFF309CA9, 0xFF5B94E3,
    0xFF7F72E4, 0xFFBA66C6, 0xFFBF5586, 0xFF679624, 0xFF789FBE, 0xFFB6716C
).map(Long::toInt)

internal data class WidgetAppearance(
    val panel: Int, val card: Int, val text: Int, val secondary: Int, val cardBase: Int, val titleAccent: Int,
    val rowTint: Float
)

internal fun Context.widgetAppearance(): WidgetAppearance =
    ((applicationContext as UniFlowApplication).settings.currentSettings.value?.projectWidgetTheme ?: WidgetTheme.LIGHT).appearance()

internal fun WidgetTheme.appearance(): WidgetAppearance =
    when (this) {
        WidgetTheme.LIGHT -> WidgetAppearance(R.drawable.widget_panel, R.drawable.widget_card_light,
            0xFF252637.toInt(), 0xFF504D64.toInt(), 0xFFFFFDF9.toInt(), 0xFF594E91.toInt(), 0.13f)
        WidgetTheme.DARK -> WidgetAppearance(R.drawable.widget_panel_dark, R.drawable.widget_card_dark,
            0xFFF7F4FC.toInt(), 0xFFD2CBDC.toInt(), 0xFF30313A.toInt(), 0xFFD0B9FF.toInt(), 0.19f)
        WidgetTheme.GLASS -> WidgetAppearance(R.drawable.widget_panel_glass, R.drawable.widget_card_glass,
            0xFFF9F7FF.toInt(), 0xFFDFE3F1.toInt(), 0xFF313D56.toInt(), 0xFFC9D9FF.toInt(), 0.22f)
    }

internal fun WidgetAppearance.tint(color: Int): Int = ColorUtils.blendARGB(cardBase, color, rowTint)
