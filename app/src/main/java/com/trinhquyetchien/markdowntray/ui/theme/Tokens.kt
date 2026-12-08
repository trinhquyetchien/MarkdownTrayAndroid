package com.trinhquyetchien.markdowntray.ui.theme

import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color

/** Shared layout scale. Timeline geometry is intentionally independent of spacing. */
object TraySpace {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

object TraySize {
    val touch = 48.dp
    val icon = 24.dp
    val smallIcon = 20.dp
    val detailIcon = 16.dp
    val dialogMaxWidth = 560.dp
    val contentMaxWidth = 840.dp
    val railBreakpoint = 600.dp
    val listBottom = 96.dp
}

object TrayMotion {
    const val short = 180
}

val CalendarSelectionBlue = Color(0xFF2878D4)

// Stored event colors are user data; these are only the choices for new events.
val EventColorOptions = listOf(
    "#B85963", "#D84B57", "#D9743D", "#B67B35",
    "#AA8428", "#D4A940", "#6D854E", "#4D945B",
    "#0F766E", "#51847A", "#168C84", "#229DB3",
    "#4776A8", "#367ACB", "#5367A8", "#6262B0",
    "#8272A6", "#9B63AD", "#B26591", "#D274A5",
    "#667784", "#7F8C92", "#A4B9AA", "#D5BCA9"
)
