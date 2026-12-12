package vn.hcmus.uniflow.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Small shared outline set; all icons have the same 24dp grid and stroke. */
object UniFlowIcons {
    private fun icon(name: String, draw: PathBuilder.() -> Unit) = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round, pathBuilder = draw)
    }.build()
    val Calendar = icon("Calendar") {
        moveTo(5f, 5f); lineTo(19f, 5f); quadTo(21f, 5f, 21f, 7f); lineTo(21f, 19f); quadTo(21f, 21f, 19f, 21f)
        lineTo(5f, 21f); quadTo(3f, 21f, 3f, 19f); lineTo(3f, 7f); quadTo(3f, 5f, 5f, 5f); close()
        moveTo(7f, 3f); lineTo(7f, 7f); moveTo(17f, 3f); lineTo(17f, 7f); moveTo(3f, 10f); lineTo(21f, 10f)
        moveTo(7f, 14f); lineTo(9f, 14f); moveTo(15f, 14f); lineTo(17f, 14f); moveTo(7f, 17f); lineTo(9f, 17f)
    }
    val Book = icon("Book") {
        moveTo(12f, 6f); quadTo(7f, 3f, 3f, 5f); lineTo(3f, 19f); quadTo(7f, 17f, 12f, 20f)
        quadTo(17f, 17f, 21f, 19f); lineTo(21f, 5f); quadTo(17f, 3f, 12f, 6f); lineTo(12f, 20f)
    }
    val Project = icon("Project") {
        moveTo(3f, 5f); lineTo(9f, 5f); lineTo(11f, 8f); lineTo(21f, 8f); lineTo(21f, 19f)
        quadTo(21f, 21f, 19f, 21f); lineTo(5f, 21f); quadTo(3f, 21f, 3f, 19f); close()
        moveTo(8f, 13f); lineTo(16f, 13f); moveTo(8f, 17f); lineTo(13f, 17f)
    }
    val Chart = icon("Chart") {
        moveTo(4f, 3f); lineTo(4f, 21f); lineTo(21f, 21f); moveTo(8f, 16f); lineTo(8f, 12f)
        moveTo(13f, 16f); lineTo(13f, 8f); moveTo(18f, 16f); lineTo(18f, 5f)
    }
    val Compass = icon("Compass") {
        moveTo(21f, 12f); arcToRelative(9f, 9f, 0f, true, true, -18f, 0f); arcToRelative(9f, 9f, 0f, true, true, 18f, 0f)
        moveTo(16f, 8f); lineTo(14f, 14f); lineTo(8f, 16f); lineTo(10f, 10f); close()
    }
    val Plus = icon("Plus") { moveTo(12f, 5f); lineTo(12f, 19f); moveTo(5f, 12f); lineTo(19f, 12f) }
    val Search = icon("Search") {
        moveTo(17f, 10f); arcToRelative(7f, 7f, 0f, true, true, -14f, 0f); arcToRelative(7f, 7f, 0f, true, true, 14f, 0f)
        moveTo(15f, 15f); lineTo(21f, 21f)
    }
    val Arrow = icon("ArrowRight") { moveTo(5f, 12f); lineTo(19f, 12f); moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f) }
    val Back = icon("ArrowBack") { moveTo(19f, 12f); lineTo(5f, 12f); moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f) }
    val Logout = icon("Logout") {
        moveTo(9f, 4f); lineTo(4f, 4f); lineTo(4f, 20f); lineTo(9f, 20f)
        moveTo(9f, 12f); lineTo(21f, 12f); moveTo(16f, 7f); lineTo(21f, 12f); lineTo(16f, 17f)
    }
}
