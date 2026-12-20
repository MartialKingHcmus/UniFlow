package vn.hcmus.uniflow.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.graphics.vector.addPathNodes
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
    val File = icon("File") {
        moveTo(14f, 3f); lineTo(6f, 3f); quadTo(4f, 3f, 4f, 5f); lineTo(4f, 19f)
        quadTo(4f, 21f, 6f, 21f); lineTo(18f, 21f); quadTo(20f, 21f, 20f, 19f)
        lineTo(20f, 9f); lineTo(14f, 3f); lineTo(14f, 9f); lineTo(20f, 9f)
        moveTo(8f, 13f); lineTo(16f, 13f); moveTo(8f, 17f); lineTo(14f, 17f)
    }
    val Download = icon("Download") {
        moveTo(12f, 3f); lineTo(12f, 15f); moveTo(7f, 10f); lineTo(12f, 15f); lineTo(17f, 10f)
        moveTo(4f, 16f); lineTo(4f, 21f); lineTo(20f, 21f); lineTo(20f, 16f)
    }
    val More = icon("More") {
        moveTo(12f, 5f); lineTo(12f, 5.1f); moveTo(12f, 12f); lineTo(12f, 12.1f); moveTo(12f, 19f); lineTo(12f, 19.1f)
    }
    val ChevronDown = icon("ChevronDown") { moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f) }
    val Close = icon("Close") { moveTo(6f, 6f); lineTo(18f, 18f); moveTo(18f, 6f); lineTo(6f, 18f) }
    val Eye = icon("Eye") {
        moveTo(2f, 12f)
        curveTo(7f, 4f, 17f, 4f, 22f, 12f)
        curveTo(17f, 20f, 7f, 20f, 2f, 12f)
        moveTo(14.5f, 12f)
        arcToRelative(2.5f, 2.5f, 0f, true, true, -5f, 0f)
        arcToRelative(2.5f, 2.5f, 0f, true, true, 5f, 0f)
    }
    val EyeOff = icon("EyeOff") {
        moveTo(10f, 6.6f)
        quadTo(17f, 5.4f, 22f, 12f)
        quadTo(20.7f, 14f, 18.7f, 15.4f)
        moveTo(15.2f, 17.2f)
        quadTo(7.4f, 19.2f, 2f, 12f)
        quadTo(3.3f, 10f, 5.3f, 8.6f)
        moveTo(3f, 3f)
        lineTo(21f, 21f)
    }
    // Feather settings, MIT; see android/THIRD_PARTY_NOTICES.md.
    val Settings = ImageVector.Builder("Settings", 24.dp, 24.dp, 24f, 24f).apply {
        addPath(pathData = addPathNodes("M15 12a3 3 0 1 1-6 0a3 3 0 0 1 6 0 "+
            "M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1 0 2.83 2 2 0 0 1-2.83 0l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-2 2 2 2 0 0 1-2-2v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1-2.83 0 2 2 0 0 1 0-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1-2-2 2 2 0 0 1 2-2h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 0-2.83 2 2 0 0 1 2.83 0l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 2-2 2 2 0 0 1 2 2v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 0 2 2 0 0 1 0 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 2 2 2 2 0 0 1-2 2h-.09a1.65 1.65 0 0 0-1.51 1z"), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
    }.build()
    val Search = icon("Search") {
        moveTo(17f, 10f); arcToRelative(7f, 7f, 0f, true, true, -14f, 0f); arcToRelative(7f, 7f, 0f, true, true, 14f, 0f)
        moveTo(15f, 15f); lineTo(21f, 21f)
    }
    val Arrow = icon("ArrowRight") { moveTo(5f, 12f); lineTo(19f, 12f); moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f) }
    val Back = icon("ArrowBack") { moveTo(19f, 12f); lineTo(5f, 12f); moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f) }
    val Pencil = ImageVector.Builder("Pencil", 24.dp, 24.dp, 24f, 24f).apply {
        addPath(
            pathData = addPathNodes(
                "M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25z " +
                    "M20.71 7.04a1 1 0 0 0 0-1.42l-2.34-2.34a1 1 0 0 0-1.42 0l-1.83 1.83 3.75 3.75z"
            ),
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }.build()
    val Logout = icon("Logout") {
        moveTo(9f, 4f); lineTo(4f, 4f); lineTo(4f, 20f); lineTo(9f, 20f)
        moveTo(9f, 12f); lineTo(21f, 12f); moveTo(16f, 7f); lineTo(21f, 12f); lineTo(16f, 17f)
    }
}
