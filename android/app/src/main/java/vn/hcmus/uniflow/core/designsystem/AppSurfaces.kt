package vn.hcmus.uniflow.core.designsystem

import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.URL
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.settings.AppearanceStyle
import vn.hcmus.uniflow.core.settings.LocalUserSettings

val LocalOpenAppSettings = staticCompositionLocalOf<(() -> Unit)?> { null }
val LocalUserEmail = staticCompositionLocalOf<String?> { null }
val LocalUserPhotoUrl = staticCompositionLocalOf<String?> { null }
val LocalPageTabs = staticCompositionLocalOf<(@Composable () -> Unit)?> { null }
val frostedAppearance: Boolean @Composable get() = LocalUserSettings.current.appearance == AppearanceStyle.FROSTED
val pageContainerColor: Color @Composable get() = if (frostedAppearance) Color.Transparent else MaterialTheme.colorScheme.background
@Composable fun motionMillis(duration: Int) = if (LocalUserSettings.current.reduceMotion) 0 else duration

object AppSpacing {
    val xSmall = 4.dp
    val small = 8.dp
    val medium = 12.dp
    val content = 16.dp
    val wide = 20.dp
    val page = 24.dp
    val tabHeight = 48.dp
}

object AppWindowInsets {
    val safeDrawing: WindowInsets @Composable get() = WindowInsets.safeDrawing
    val content: WindowInsets @Composable get() =
        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    val bottom: WindowInsets @Composable get() =
        WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)
    val dock: WindowInsets @Composable get() =
        WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
}

@Composable
fun <T> AppTabContent(
    targetState: T,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit
) {
    val duration = motionMillis(180)
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        transitionSpec = {
            (fadeIn(tween(duration)) + slideInHorizontally(tween(duration)) { it / 32 }) togetherWith
                (fadeOut(tween(duration)) + slideOutHorizontally(tween(duration)) { -it / 32 })
        },
        label = "tab-content"
    ) { state -> content(state) }
}
@Composable
fun frostedSurfaceBrush(): Brush {
    val colors = MaterialTheme.colorScheme
    return Brush.linearGradient(
        listOf(
            colors.primaryContainer.copy(alpha = 0.76f),
            colors.surface.copy(alpha = 0.96f),
            colors.secondaryContainer.copy(alpha = 0.72f)
        )
    )
}
@Composable
fun frostedOutlinedFieldColors(): TextFieldColors {
    val scheme = MaterialTheme.colorScheme
    val darkFrosted = frostedAppearance && scheme.background.luminance() < 0.3f
    val container = if (darkFrosted) scheme.surfaceContainer else Color.Transparent
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = scheme.onSurface,
        unfocusedTextColor = scheme.onSurface,
        focusedContainerColor = container,
        unfocusedContainerColor = container,
        focusedBorderColor = scheme.primary,
        unfocusedBorderColor = if (darkFrosted) scheme.outlineVariant else scheme.outline,
        focusedLabelColor = scheme.primary,
        unfocusedLabelColor = scheme.onSurfaceVariant,
        cursorColor = scheme.primary
    )
}

/** One stationary wash per page. No bitmap blur, background animation or extra render passes. */
@Composable
fun AppBackdrop(modifier: Modifier = Modifier, roundedBottom: Boolean = false, content: @Composable () -> Unit) {
    val frosted = frostedAppearance
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.3f
    val background = MaterialTheme.colorScheme.background
    Box(modifier.fillMaxSize()
        .then(if (roundedBottom && frosted) Modifier.clip(RoundedCornerShape(bottomStart = AppSpacing.page, bottomEnd = AppSpacing.page)) else Modifier)
        .drawWithCache {
            val wash = Brush.linearGradient(
                listOf(Color(0xFFC8E1B2), Color(0xFFC6C7AF), Color(0xFFEFCFB8)),
                start = Offset.Zero, end = Offset(size.width, size.height * 0.65f))
            val light = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.62f), Color.Transparent),
                center = Offset(size.width * 0.85f, 0f), radius = size.height.coerceAtLeast(1f) * 0.85f)
            val roseGlow = Brush.radialGradient(
                listOf(Color(0xFFFF5F8F).copy(alpha = 0.3f), Color(0xFFFF5F8F).copy(alpha = 0f)),
                center = Offset(size.width * 0.08f, size.height * 0.04f),
                radius = size.height.coerceAtLeast(1f) * 0.72f
            )
            val violetGlow = Brush.radialGradient(
                listOf(Color(0xFF625CFF).copy(alpha = 0.28f), Color(0xFF625CFF).copy(alpha = 0f)),
                center = Offset(size.width * 0.92f, size.height * 0.14f),
                radius = size.height.coerceAtLeast(1f) * 0.68f
            )
            onDrawBehind {
                if (frosted) {
                    if (dark) {
                        drawRect(background)
                        drawRect(roseGlow)
                        drawRect(violetGlow)
                    } else {
                        drawRect(wash)
                        drawRect(light)
                    }
                }
                else drawRect(background)
            }
        }) { content() }
}

@Composable
fun AppPageTitle(text: String, modifier: Modifier = Modifier, maxLines: Int = 1) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
        maxLines = maxLines,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
    )
}

/** Root pages own their functional titles; Settings is injected only by the signed-in shell. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(title: @Composable () -> Unit, modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {}, actions: @Composable RowScope.() -> Unit = {}) {
    if (!frostedAppearance) {
        TopAppBar(title = title, modifier = modifier, navigationIcon = navigationIcon, actions = actions)
        return
    }
    Column(modifier) {
    Row(Modifier.fillMaxWidth().padding(horizontal = AppSpacing.content),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        navigationIcon()
        Box(Modifier.weight(1f)) { ProvideTextStyle(MaterialTheme.typography.titleLarge, content = title) }
        actions()
        LocalOpenAppSettings.current?.let { open -> UserAvatarButton(open, modifier = Modifier.size(36.dp)) }
    }
    LocalPageTabs.current?.invoke()
    }
}

@Composable
fun UserAvatarButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val email = LocalUserEmail.current
    val photoUrl = LocalUserPhotoUrl.current
    val initials = email.orEmpty().substringBefore('@')
        .split(Regex("[ ._-]+"))
        .filter(String::isNotBlank)
        .take(2)
        .joinToString("") { it.take(1).uppercase() }
        .ifEmpty { "U" }
    val profileDescription = stringResource(R.string.settings_profile_title)
    Surface(
        onClick = onClick,
        modifier = modifier.size(40.dp).testTag("open-settings")
            .semantics { contentDescription = profileDescription },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        AvatarImage(photoUrl, initials, Modifier.fillMaxSize())
    }
}

@Composable
fun ProfileAvatar(email: String?, photoUrl: String?, modifier: Modifier = Modifier, contentDescription: String) {
    val initials = email.orEmpty().substringBefore('@')
        .split(Regex("[ ._-]+")).filter(String::isNotBlank).take(2)
        .joinToString("") { it.take(1).uppercase() }.ifEmpty { "U" }
    Surface(modifier = modifier, shape = CircleShape, color = MaterialTheme.colorScheme.primary,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        AvatarImage(photoUrl, initials, Modifier.fillMaxSize(), contentDescription)
    }
}

@Composable
private fun AvatarImage(photoUrl: String?, initials: String, modifier: Modifier, contentDescription: String? = null) {
    val image by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, photoUrl) {
        value = photoUrl?.let { url ->
            withContext(Dispatchers.IO) {
                try {
                    val connection = URL(url).openConnection().apply {
                        connectTimeout = 5_000
                        readTimeout = 5_000
                    }
                    val bytes = connection.getInputStream().use { input ->
                        val output = ByteArrayOutputStream()
                        val buffer = ByteArray(8_192)
                        var total = 0
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            if (total > 5 * 1024 * 1024) error("Avatar exceeds the 5 MiB limit")
                            output.write(buffer, 0, count)
                        }
                        output.toByteArray()
                    }
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    val sample = (maxOf(bounds.outWidth, bounds.outHeight) / 256).coerceAtLeast(1)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size,
                        BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
                } catch (error: Exception) {
                    Log.w("UniFlowAvatar", "Unable to load the signed-in user's avatar", error)
                    null
                }
            }
        }
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        if (image != null) {
            Image(image!!, contentDescription, Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
        } else {
            Text(
                initials,
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.titleSmall
            )
        }
    }
}

@Composable
fun AppPillTabs(labels: List<String>, selected: Int, change: (Int) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = AppSpacing.medium)) {
            val tabWidth = (maxWidth / labels.size.coerceAtLeast(1)).coerceAtLeast(84.dp)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).height(IntrinsicSize.Min)) {
                labels.forEachIndexed { index, label ->
                    AppTabItem(label, index == selected, { change(index) },
                        Modifier.width(tabWidth).fillMaxHeight(), wrapLabel = true)
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
fun AppTabItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dropdown: Boolean = false,
    wrapLabel: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { role = Role.Tab; this.selected = selected },
        color = Color.Transparent,
        contentColor = if (selected) colors.primary else colors.onSurfaceVariant
    ) {
        Box(contentAlignment = Alignment.BottomCenter) {
            Row(
                Modifier.align(Alignment.Center).heightIn(min = 36.dp).padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(label, if (dropdown) Modifier.weight(1f, fill = false) else Modifier,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.Bold else null,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = if (wrapLabel) 2 else 1, softWrap = wrapLabel, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                if (dropdown) Icon(UniFlowIcons.ChevronDown, null, Modifier.size(14.dp))
            }
            if (selected) Box(Modifier.align(Alignment.BottomCenter).width(24.dp).height(3.dp)
                .background(colors.primary, RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp)))
        }
    }
}

/** A translucent card must not cast an opaque shadow through its own interior. */
@Composable
fun AppCard(modifier: Modifier = Modifier, colors: CardColors? = null, content: @Composable ColumnScope.() -> Unit) {
    val darkFrosted = frostedAppearance && MaterialTheme.colorScheme.background.luminance() < 0.3f
    if (frostedAppearance) {
        val shape = MaterialTheme.shapes.medium
        val cardModifier = if (darkFrosted && colors == null) modifier.clip(shape).background(frostedSurfaceBrush()) else modifier
        OutlinedCard(modifier = cardModifier,
            colors = colors ?: CardDefaults.outlinedCardColors(
                containerColor = if (darkFrosted) Color.Transparent else MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), shape = shape, content = content)
    }
    else ElevatedCard(modifier = modifier, colors = colors ?: CardDefaults.elevatedCardColors(), content = content)
}

@Composable
fun Modifier.pressFeedback(source: MutableInteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val reduced = LocalUserSettings.current.reduceMotion
    val scale by animateFloatAsState(if (pressed && !reduced) 0.985f else 1f, tween(motionMillis(100)), label = "card-press")
    return graphicsLayer { scaleX = scale; scaleY = scale }
}
