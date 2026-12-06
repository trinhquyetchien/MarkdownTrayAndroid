package com.trinhquyetchien.markdowntray.ui.theme

import androidx.compose.ui.unit.dp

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

// Stored event colors are user data; these are only the choices for new events.
val EventColorOptions = listOf(
    "#0F766E", "#51847A", "#4776A8", "#6D854E",
    "#B67B35", "#B85963", "#8272A6", "#667784"
)
