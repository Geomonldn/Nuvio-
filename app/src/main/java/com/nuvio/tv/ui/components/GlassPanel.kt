package com.nuvio.tv.ui.components

import androidx.compose.ui.graphics.Color

/** Grey glass look for the home sidebar. Same values as the Apps and menu drawers (PanelGlass). */
internal object GlassPanel {
    val gradient = listOf(
        Color(0xFF8A8F98).copy(alpha = 0.30f),
        Color(0xFF2B2E34).copy(alpha = 0.28f),
        Color(0xFF5A5F68).copy(alpha = 0.28f)
    )
    val container = Color(0xFF23262B).copy(alpha = 0.42f)
    val border = listOf(
        Color.White.copy(alpha = 0.34f),
        Color.White.copy(alpha = 0.22f),
        Color.White.copy(alpha = 0.18f)
    )
}
