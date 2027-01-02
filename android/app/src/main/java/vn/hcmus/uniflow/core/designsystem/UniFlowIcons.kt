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
    val Person = icon("Person") {
        moveTo(16f, 8f); arcToRelative(4f, 4f, 0f, true, true, -8f, 0f); arcToRelative(4f, 4f, 0f, true, true, 8f, 0f)
        moveTo(4f, 21f); curveTo(4f, 13f, 20f, 13f, 20f, 21f)
    }
    val Bell = icon("Bell") {
        moveTo(18f, 9f); curveTo(18f, 1f, 6f, 1f, 6f, 9f)
        quadTo(6f, 14f, 3f, 17f); lineTo(21f, 17f); quadTo(18f, 14f, 18f, 9f); close()
        moveTo(10f, 20f); quadTo(12f, 23f, 14f, 20f)
    }
    val Sun = icon("Sun") {
        moveTo(17f, 12f); arcToRelative(5f, 5f, 0f, true, true, -10f, 0f); arcToRelative(5f, 5f, 0f, true, true, 10f, 0f)
        moveTo(12f, 2f); lineTo(12f, 4f); moveTo(12f, 20f); lineTo(12f, 22f)
        moveTo(2f, 12f); lineTo(4f, 12f); moveTo(20f, 12f); lineTo(22f, 12f)
        moveTo(5f, 5f); lineTo(6.5f, 6.5f); moveTo(17.5f, 17.5f); lineTo(19f, 19f)
        moveTo(19f, 5f); lineTo(17.5f, 6.5f); moveTo(6.5f, 17.5f); lineTo(5f, 19f)
    }
    val Palette = icon("Palette") {
        moveTo(21f, 11f); curveTo(21f, 5f, 16f, 3f, 12f, 3f)
        curveTo(7f, 3f, 3f, 7f, 3f, 12f); curveTo(3f, 17f, 7f, 21f, 12f, 21f)
        quadTo(15f, 21f, 14f, 18f); quadTo(13f, 16f, 16f, 16f); curveTo(19f, 16f, 21f, 14f, 21f, 11f); close()
        moveTo(7.5f, 11f); lineTo(7.6f, 11f); moveTo(10f, 7.5f); lineTo(10.1f, 7.5f)
        moveTo(14.5f, 7.5f); lineTo(14.6f, 7.5f); moveTo(17.5f, 11f); lineTo(17.6f, 11f)
    }
    val Rows = icon("Rows") {
        moveTo(4f, 5f); lineTo(20f, 5f); moveTo(4f, 10f); lineTo(20f, 10f)
        moveTo(4f, 15f); lineTo(20f, 15f); moveTo(4f, 20f); lineTo(20f, 20f)
    }
    val Motion = icon("Motion") {
        moveTo(11f, 5f); lineTo(18f, 12f); lineTo(11f, 19f)
        moveTo(4f, 8f); lineTo(7f, 8f); moveTo(2f, 12f); lineTo(11f, 12f); moveTo(4f, 16f); lineTo(7f, 16f)
    }
    val Globe = icon("Globe") {
        moveTo(21f, 12f); arcToRelative(9f, 9f, 0f, true, true, -18f, 0f); arcToRelative(9f, 9f, 0f, true, true, 18f, 0f)
        moveTo(3f, 12f); lineTo(21f, 12f); moveTo(12f, 3f)
        curveTo(7f, 7f, 7f, 17f, 12f, 21f); curveTo(17f, 17f, 17f, 7f, 12f, 3f)
    }
    val Clock = icon("Clock") {
        moveTo(21f, 12f); arcToRelative(9f, 9f, 0f, true, true, -18f, 0f); arcToRelative(9f, 9f, 0f, true, true, 18f, 0f)
        moveTo(12f, 7f); lineTo(12f, 12f); lineTo(15.5f, 14f)
    }
    val Shield = icon("Shield") {
        moveTo(12f, 3f); lineTo(20f, 6f); lineTo(20f, 11f); quadTo(20f, 17f, 12f, 21f)
        quadTo(4f, 17f, 4f, 11f); lineTo(4f, 6f); close()
        moveTo(8.5f, 11.5f); lineTo(11f, 14f); lineTo(15.5f, 9.5f)
    }
    val Fingerprint = icon("Fingerprint") {
        moveTo(4f, 10f); curveTo(4f, 1f, 20f, 1f, 20f, 10f)
        moveTo(4f, 15f); quadTo(6f, 13f, 7f, 10f); curveTo(8f, 5f, 16f, 5f, 17f, 10f); quadTo(18f, 13f, 18f, 18f)
        moveTo(6f, 19f); quadTo(9f, 16f, 10f, 11f); curveTo(10.5f, 9f, 13.5f, 9f, 14f, 11f); quadTo(16f, 16f, 14f, 21f)
        moveTo(10f, 21f); quadTo(12f, 18f, 12f, 14f); moveTo(21f, 13f); lineTo(21f, 16f)
    }
    val Help = icon("Help") {
        moveTo(21f, 12f); arcToRelative(9f, 9f, 0f, true, true, -18f, 0f); arcToRelative(9f, 9f, 0f, true, true, 18f, 0f)
        moveTo(9.5f, 9f); curveTo(10f, 6f, 15f, 7f, 15f, 9.5f); quadTo(15f, 11f, 13f, 12f); quadTo(12f, 12.5f, 12f, 14f)
        moveTo(12f, 17f); lineTo(12f, 17.1f)
    }
    val Info = icon("Info") {
        moveTo(21f, 12f); arcToRelative(9f, 9f, 0f, true, true, -18f, 0f); arcToRelative(9f, 9f, 0f, true, true, 18f, 0f)
        moveTo(12f, 8f); lineTo(12f, 8.1f); moveTo(12f, 11f); lineTo(12f, 16f)
    }
    val Code = icon("Code") {
        moveTo(8f, 6f); lineTo(2.5f, 12f); lineTo(8f, 18f)
        moveTo(16f, 6f); lineTo(21.5f, 12f); lineTo(16f, 18f)
        moveTo(13.5f, 4f); lineTo(10.5f, 20f)
    }
    val Target = icon("Target") {
        moveTo(21f, 12f); arcToRelative(9f, 9f, 0f, true, true, -18f, 0f); arcToRelative(9f, 9f, 0f, true, true, 18f, 0f)
        moveTo(17f, 12f); arcToRelative(5f, 5f, 0f, true, true, -10f, 0f); arcToRelative(5f, 5f, 0f, true, true, 10f, 0f)
        moveTo(12f, 12f); lineTo(12.1f, 12f)
    }
    val Lab = icon("Lab") {
        moveTo(8f, 3f); lineTo(16f, 3f); moveTo(10f, 3f); lineTo(10f, 10f); lineTo(4f, 19f)
        quadTo(3f, 21f, 5f, 21f); lineTo(19f, 21f); quadTo(21f, 21f, 20f, 19f)
        lineTo(14f, 10f); lineTo(14f, 3f); moveTo(8f, 15f); lineTo(16f, 15f)
    }
    val Team = icon("Team") {
        moveTo(14f, 8f); arcToRelative(3.5f, 3.5f, 0f, true, true, -7f, 0f); arcToRelative(3.5f, 3.5f, 0f, true, true, 7f, 0f)
        moveTo(3f, 20f); curveTo(3f, 13f, 18f, 13f, 18f, 20f)
        moveTo(17f, 5f); curveTo(21f, 6f, 21f, 10f, 17f, 11f)
        moveTo(19f, 14f); quadTo(22f, 16f, 22f, 20f)
    }
    val Rocket = icon("Rocket") {
        moveTo(8f, 16f); curveTo(8f, 9f, 14f, 4f, 21f, 3f); curveTo(20f, 10f, 15f, 16f, 8f, 16f); close()
        moveTo(8f, 12f); lineTo(4f, 12f); lineTo(2f, 17f); lineTo(8f, 16f)
        moveTo(12f, 16f); lineTo(12f, 20f); lineTo(7f, 22f); lineTo(8f, 16f)
        moveTo(4f, 20f); lineTo(2f, 22f); moveTo(15f, 9f); lineTo(15.1f, 9f)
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
