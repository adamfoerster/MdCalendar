package com.adamfoerster.mdcalendar.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Icons of the design (24 viewBox, 1.5 stroke, round caps and joins, no fill). Tint with `Icon`. */
object MdIcons {
    private fun icon(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            for (d in paths) {
                addPath(
                    pathData = addPathNodes(d),
                    fill = null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 1.5f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()

    private fun circle(cx: Float, cy: Float, r: Float) =
        "M${cx - r} $cy a$r $r 0 1 0 ${2 * r} 0 a$r $r 0 1 0 ${-2 * r} 0"

    val ChevronLeft: ImageVector by lazy { icon("ChevronLeft", "M15 5l-7 7 7 7") }
    val ChevronDown: ImageVector by lazy { icon("ChevronDown", "M6 9l6 6 6-6") }
    val ChevronRight: ImageVector by lazy { icon("ChevronRight", "M9 5l7 7-7 7") }
    val Plus: ImageVector by lazy { icon("Plus", "M12 5v14M5 12h14") }
    val Search: ImageVector by lazy { icon("Search", circle(11f, 11f, 6f), "M20 20l-4.2-4.2") }
    val Calendar: ImageVector by lazy {
        icon("Calendar", "M5 5h14a1 1 0 011 1v13a1 1 0 01-1 1H5a1 1 0 01-1-1V6a1 1 0 011-1z", "M4 10h16M9 3v4M15 3v4")
    }
    val List: ImageVector by lazy { icon("List", "M8 7h12M8 12h12M8 17h12M4 7h.01M4 12h.01M4 17h.01") }
    val Clock: ImageVector by lazy { icon("Clock", circle(12f, 12f, 8f), "M12 7.5V12l3 2") }
    val Cog: ImageVector by lazy {
        icon("Cog", "M4 7h9M17 7h3M4 17h3M11 17h9", circle(15f, 7f, 2f), circle(9f, 17f, 2f))
    }
    val Upload: ImageVector by lazy { icon("Upload", "M12 16V5M7.5 9.5L12 5l4.5 4.5M5 19h14") }
    val Folder: ImageVector by lazy {
        icon("Folder", "M3 7a1 1 0 011-1h5l2 2h8a1 1 0 011 1v9a1 1 0 01-1 1H4a1 1 0 01-1-1z")
    }
    val Check: ImageVector by lazy { icon("Check", "M5 12.5l4.5 4.5L19 7") }
    val Info: ImageVector by lazy { icon("Info", circle(12f, 12f, 8.5f), "M12 11v5M12 8h.01") }
    val Close: ImageVector by lazy { icon("Close", "M6 6l12 12M18 6L6 18") }
    val Pin: ImageVector by lazy { icon("Pin", "M12 21s6-5.2 6-10a6 6 0 10-12 0c0 4.8 6 10 6 10z", circle(12f, 11f, 2f)) }
    val File: ImageVector by lazy { icon("File", "M7 3h7l4 4v14H7zM14 3v4h4") }
    val Trash: ImageVector by lazy { icon("Trash", "M5 7h14M10 7V5h4v2M7 7l1 12h8l1-12") }
    val Repeat: ImageVector by lazy {
        icon("Repeat", "M17 3l3 3-3 3M4 11V9a3 3 0 013-3h13", "M7 21l-3-3 3-3M20 13v2a3 3 0 01-3 3H4")
    }
    val Edit: ImageVector by lazy { icon("Edit", "M4 20h4L19 9l-4-4L4 16z") }
}
