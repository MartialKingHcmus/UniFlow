package vn.hcmus.uniflow.feature.learning.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import vn.hcmus.uniflow.core.designsystem.frostedAppearance
import vn.hcmus.uniflow.core.designsystem.frostedSurfaceBrush
import vn.hcmus.uniflow.core.designsystem.pressFeedback
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.feature.learning.domain.model.CourseSummary

@Composable
fun CourseCard(
    summary: CourseSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progressLabel = summary.quizProgressPercent?.let { "$it%" } ?: "Chưa có"
    val cardDescription =
        "${summary.course.code} ${summary.course.title}, " +
            "${summary.documentCount} tài liệu, " +
            "${summary.noteCount} ghi chú, " +
            "tiến độ ôn tập quiz $progressLabel"

    val interaction = remember { MutableInteractionSource() }
    val darkFrosted = frostedAppearance && MaterialTheme.colorScheme.background.luminance() < 0.3f
    val cardShape = MaterialTheme.shapes.medium
    Card(
        interactionSource = interaction,
        colors = CardDefaults.cardColors(containerColor = if (darkFrosted) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = if (frostedAppearance) 0.dp else 2.dp),
        border = if (frostedAppearance) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
        onClick = onClick,
        modifier = (if (darkFrosted) modifier.clip(cardShape).background(frostedSurfaceBrush()) else modifier)
            .pressFeedback(interaction)
            .fillMaxWidth()
            .semantics { contentDescription = cardDescription },
        shape = cardShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Text(
                    text = summary.course.code,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }

            Text(
                text = summary.course.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${summary.documentCount} tài liệu",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${summary.noteCount} ghi chú",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Ôn tập quiz",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = progressLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            val quizPercent = summary.quizProgressPercent
            if (quizPercent != null) {
                LinearProgressIndicator(
                    progress = { (quizPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                )
            }
        }
    }
}
