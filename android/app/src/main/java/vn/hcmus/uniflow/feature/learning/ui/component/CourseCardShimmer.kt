package vn.hcmus.uniflow.feature.learning.ui.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import vn.hcmus.uniflow.core.designsystem.AppCard
import androidx.compose.material3.MaterialTheme
import vn.hcmus.uniflow.core.settings.LocalUserSettings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun CourseCardShimmer(
    modifier: Modifier = Modifier,
) {
    val translateAnim = if (LocalUserSettings.current.reduceMotion) 0f else {
        val transition = rememberInfiniteTransition(label = "course_card_shimmer")
        val offset by transition.animateFloat(initialValue = 0f, targetValue = 600f,
            animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing), RepeatMode.Restart), label = "shimmer_offset")
        offset
    }

    val shimmerBrush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.surfaceVariant,
        ),
        start = Offset(translateAnim - 200f, 0f),
        end = Offset(translateAnim, 200f),
    )

    AppCard(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Đang tải thông tin môn học" },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(76.dp)
                    .height(24.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(shimmerBrush),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(shimmerBrush),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .width(64.dp)
                        .height(16.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(shimmerBrush),
                )
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(16.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(shimmerBrush),
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .width(64.dp)
                        .height(14.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(shimmerBrush),
                )
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(14.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(shimmerBrush),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(shimmerBrush),
            )
        }
    }
}
