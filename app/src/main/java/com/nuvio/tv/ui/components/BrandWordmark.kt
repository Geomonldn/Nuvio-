package com.nuvio.tv.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text

private val NuvioBrandBlue = Color(0xFF35B8F4)
private val NuvioBrandGold = Color(0xFFFFC928)

@Composable
@Suppress("UNUSED_PARAMETER")
fun BrandWordmark(
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
    drawableOverride: Int? = null
) {
    BoxWithConstraints(
        modifier = modifier.graphicsLayer(alpha = alpha),
        contentAlignment = Alignment.CenterStart
    ) {
        val brandFontSize = with(androidx.compose.ui.platform.LocalDensity.current) {
            maxHeight.toSp() * 0.72f
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Nuvio",
                color = NuvioBrandBlue,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = brandFontSize,
                    lineHeight = brandFontSize,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = "++",
                color = NuvioBrandGold,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = brandFontSize,
                    lineHeight = brandFontSize,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}
