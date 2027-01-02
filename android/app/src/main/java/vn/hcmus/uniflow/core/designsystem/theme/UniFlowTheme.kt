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
import vn.hcmus.uniflow.core.designsystem.AppBackdrop
import vn.hcmus.uniflow.core.settings.AppearanceStyle
import vn.hcmus.uniflow.core.settings.LocalUserSettings

@Composable
fun UniFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Keep the standard blue palette alongside the shared Frosted appearance.
    val frosted = LocalUserSettings.current.appearance == AppearanceStyle.FROSTED
    val classic = if (darkTheme) darkColorScheme(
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
    val ink = if (darkTheme) Color(0xFFF7ECF2) else Color(0xFF192020)
    val colorScheme = if (!frosted) classic else classic.copy(
        primary = if (darkTheme) Color.White else ink,
        onPrimary = if (darkTheme) Color(0xFF21151D) else Color.White,
        primaryContainer = if (darkTheme) Color(0xFF542B40) else Color(0xFFD9E8CF),
        onPrimaryContainer = if (darkTheme) Color(0xFFFFD8E5) else ink,
        secondary = if (darkTheme) Color(0xFFC68AE0) else Color(0xFF3E6450),
        onSecondary = if (darkTheme) Color(0xFF2C1532) else Color.White,
        secondaryContainer = if (darkTheme) Color(0xFF432943) else Color(0xFFE8EEDF),
        onSecondaryContainer = if (darkTheme) Color(0xFFF4D8F4) else ink,
        background = if (darkTheme) Color(0xFF100D13) else Color(0xFFF3F4F0), onBackground = ink,
        surface = if (darkTheme) Color(0xFF1B151D).copy(alpha = 0.97f) else Color.White.copy(alpha = 0.38f), onSurface = ink,
        surfaceContainerLowest = if (darkTheme) Color(0xFF130F16) else Color.White.copy(alpha = 0.8f),
        surfaceContainerLow = if (darkTheme) Color(0xFF1D1720).copy(alpha = 0.97f) else Color.White.copy(alpha = 0.38f),
        surfaceContainer = if (darkTheme) Color(0xFF251C27) else Color(0xFFFDFEF9).copy(alpha = 0.5f),
        surfaceContainerHigh = if (darkTheme) Color(0xFF302331) else Color(0xFFF4F7EC),
        surfaceContainerHighest = if (darkTheme) Color(0xFF3D2B3D) else Color(0xFFE4E9DE),
        surfaceVariant = if (darkTheme) Color(0xFF2B202C) else Color(0xFFE9EEE2),
        onSurfaceVariant = if (darkTheme) Color(0xFFD0BBC9) else Color(0xFF505D55),
        outline = if (darkTheme) Color(0xFFAA879B) else Color(0xFF78877C),
        outlineVariant = if (darkTheme) Color(0xFF694C60) else Color.White.copy(alpha = 0.8f)
    )
    MaterialTheme(
        colorScheme = colorScheme,
        shapes = if (frosted) Shapes(extraSmall = RoundedCornerShape(12.dp), small = RoundedCornerShape(18.dp),
            medium = RoundedCornerShape(28.dp), large = RoundedCornerShape(28.dp), extraLarge = RoundedCornerShape(34.dp))
            else Shapes(small = RoundedCornerShape(8.dp), medium = RoundedCornerShape(12.dp), large = RoundedCornerShape(16.dp)),
        typography = Typography(
            headlineLarge = TextStyle(fontSize = if (frosted) 30.sp else 28.sp, lineHeight = if (frosted) 36.sp else 34.sp, fontWeight = FontWeight.Medium, letterSpacing = if (frosted) (-0.7).sp else 0.sp),
            headlineMedium = TextStyle(fontSize = if (frosted) 24.sp else 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Medium),
            headlineSmall = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
            titleLarge = TextStyle(fontSize = if (frosted) 20.sp else 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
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
        Surface(Modifier.fillMaxSize(), color = colorScheme.background, contentColor = colorScheme.onBackground) {
            AppBackdrop(content = content)
        }
    }
}
