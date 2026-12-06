package com.nuvio.tv.ui.components

import androidx.compose.ui.graphics.Color

/** Grey glass look for the home sidebar. Stronger than the drawers so it shows on AMOLED black. */
internal object GlassPanel {
    val gradient = listOf(
        Color(0xFF9AA0AA).copy(alpha = 0.55f),
        Color(0xFF3A3E45).copy(alpha = 0.45f),
        Color(0xFF6A6F78).copy(alpha = 0.50f)
    )
    val container = Color(0xFF2A2D33).copy(alpha = 0.55f)
    val border = listOf(
        Color.White.copy(alpha = 0.45f),
        Color.White.copy(alpha = 0.30f),
        Color.White.copy(alpha = 0.25f)
    )
}
