package com.adamfoerster.mdcalendar.core.designsystem.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

/** A rule along the top edge, inside the bounds. */
fun Modifier.topBorder(width: Dp, color: Color): Modifier = drawBehind {
    val w = width.toPx()
    drawRect(color, topLeft = Offset.Zero, size = androidx.compose.ui.geometry.Size(size.width, w))
}

/** A rule along the bottom edge, inside the bounds. */
fun Modifier.bottomBorder(width: Dp, color: Color): Modifier = drawBehind {
    val w = width.toPx()
    drawRect(color, topLeft = Offset(0f, size.height - w), size = androidx.compose.ui.geometry.Size(size.width, w))
}

/** A rule along the end (right) edge, inside the bounds. */
fun Modifier.endBorder(width: Dp, color: Color): Modifier = drawBehind {
    val w = width.toPx()
    drawRect(color, topLeft = Offset(size.width - w, 0f), size = androidx.compose.ui.geometry.Size(w, size.height))
}

/** A rule along the start (left) edge, inside the bounds. */
fun Modifier.startBorder(width: Dp, color: Color): Modifier = drawBehind {
    val w = width.toPx()
    drawRect(color, topLeft = Offset.Zero, size = androidx.compose.ui.geometry.Size(w, size.height))
}
