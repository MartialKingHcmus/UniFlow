package vn.hcmus.uniflow.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable

@Composable
fun UniFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // TV3 reference: uniflow-assets/tv3-1.png; brand blue: assets/css/tokens.css.
    val colorScheme = if (darkTheme) darkColorScheme(
        primary = Color(0xFF60A5FA), onPrimary = Color(0xFF071B35),
        primaryContainer = Color(0xFF1C3555), onPrimaryContainer = Color(0xFFDCEBFF),
        secondary = Color(0xFFAFC8EC), secondaryContainer = Color(0xFF25364C),
        background = Color(0xFF0F1115), onBackground = Color(0xFFF1F3F8),
        surface = Color(0xFF0F1115), onSurface = Color(0xFFF1F3F8),
        surfaceVariant = Color(0xFF272C37), onSurfaceVariant = Color(0xFFABB4C4),
        surfaceContainerLowest = Color(0xFF0B0D11), surfaceContainerLow = Color(0xFF191D25),
        surfaceContainer = Color(0xFF1D222B), surfaceContainerHigh = Color(0xFF252B35),
        surfaceContainerHighest = Color(0xFF2D3440), outline = Color(0xFF667184), outlineVariant = Color(0xFF343D4B)
    ) else lightColorScheme(
        primary = Color(0xFF2563EB), onPrimary = Color.White,
        primaryContainer = Color(0xFFE1EDFF), onPrimaryContainer = Color(0xFF12366B),
        secondary = Color(0xFF475F7C), secondaryContainer = Color(0xFFE5EDF7),
        background = Color(0xFFFAFAFC), onBackground = Color(0xFF152033),
        surface = Color.White, onSurface = Color(0xFF152033),
        surfaceVariant = Color(0xFFE9EEF6), onSurfaceVariant = Color(0xFF556279),
        surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF0F4FA),
        surfaceContainer = Color(0xFFECF1F8), surfaceContainerHigh = Color(0xFFE5EBF4),
        surfaceContainerHighest = Color(0xFFDCE4EF), outline = Color(0xFF758298), outlineVariant = Color(0xFFD6DFEB)
    )
    MaterialTheme(
        colorScheme = colorScheme,
        shapes = Shapes(small = RoundedCornerShape(8.dp), medium = RoundedCornerShape(12.dp), large = RoundedCornerShape(16.dp)),
        typography = Typography(
            headlineLarge = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold),
            headlineMedium = TextStyle(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold),
            headlineSmall = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
            titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
            titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium),
            titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
            bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
            bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
            bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
            labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
            labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
            labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
        )
    ) {
        // Surface supplies LocalContentColor as well as painting the background.
        Surface(Modifier.fillMaxSize(), color = colorScheme.background, contentColor = colorScheme.onBackground, content = content)
    }
}
