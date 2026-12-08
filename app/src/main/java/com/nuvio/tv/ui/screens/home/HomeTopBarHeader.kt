@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.home

import androidx.compose.ui.focus.FocusRequester
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.notification.LauncherNotificationListenerService
import com.nuvio.tv.ui.theme.NuvioTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun HomeTopBarHeader(
    onNotificationsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Nuvio One's Downloads button: shown first in the bar when set; [downloadsFocusRequester] is its focus target. */
    onDownloadsClick: (() -> Unit)? = null,
    downloadsFocusRequester: FocusRequester? = null
) {
    // Launcher fork: the top bar is only the clock, as a pill. Pressing it opens the settings menu.
    // (The TV inputs, notifications and settings icons that used to sit left of the clock are gone.)
    Row(
        modifier = modifier.padding(end = 48.dp, top = 28.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HomeTopBarClock(onClick = onSettingsClick)
    }
}

/** The time as a pill. Follows the TV's 12/24-hour setting and updates on the minute. OK opens the settings menu. */
@Composable
private fun HomeTopBarClock(onClick: () -> Unit) {
    val context = LocalContext.current
    val time by produceState(initialValue = formatClock(context)) {
        while (true) {
            value = formatClock(context)
            val now = System.currentTimeMillis()
            delay(60_000L - now % 60_000L + 50L)
        }
    }
    Surface(
        onClick = onClick,
        modifier = Modifier.height(36.dp),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(percent = 50)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Black.copy(alpha = 0.35f),
            focusedContainerColor = NuvioTheme.colors.FocusBackground,
            pressedContainerColor = NuvioTheme.colors.FocusBackground
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))),
            focusedBorder = Border(BorderStroke(2.dp, NuvioTheme.colors.FocusRing))
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = time,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

/** Inter's variable font at a light weight for the clock (the app's InterFamily stops at Normal). */
private val ClockFamily = androidx.compose.ui.text.font.FontFamily(
    androidx.compose.ui.text.font.Font(R.font.inter_variable, FontWeight.Light)
)

/**
 * The AM/PM marker at half size, and raised so it sits centred on the digits rather than on their baseline. Works
 * wherever the locale puts it (before or after the time) and does nothing on a 24-hour clock.
 */
private fun withSmallAmPm(time: String): androidx.compose.ui.text.AnnotatedString {
    val markers = java.text.DateFormatSymbols.getInstance(Locale.getDefault()).amPmStrings
    val marker = markers.firstOrNull { it.isNotBlank() && time.contains(it) }
        ?: return androidx.compose.ui.text.AnnotatedString(time)
    val start = time.indexOf(marker)
    return androidx.compose.ui.text.buildAnnotatedString {
        append(time)
        addStyle(
            androidx.compose.ui.text.SpanStyle(
                fontSize = 0.5.em,
                letterSpacing = 0.02.em,
                // Android scales this by the clock's full-size ascent (Inter ~0.97 em), not the half-size marker's:
                // 0.19 raises it ~0.18 em, which centres its capitals (0.36 em at half size) on the digits (0.73 em).
                baselineShift = androidx.compose.ui.text.style.BaselineShift(0.19f)
            ),
            start,
            start + marker.length
        )
    }
}

/**
 * The clock and weather's text: Inter at a light weight (already in the app, like beacon's Manrope), with a soft dark
 * shadow so it reads on bright artwork without a box behind it.
 */
@Composable
internal fun topBarTextStyle() = MaterialTheme.typography.titleMedium.copy(
    fontFamily = com.nuvio.tv.ui.theme.InterFamily,
    fontWeight = FontWeight.Normal,
    // Dark and tight enough to read on white artwork.
    shadow = androidx.compose.ui.graphics.Shadow(
        color = Color.Black.copy(alpha = 0.9f),
        offset = androidx.compose.ui.geometry.Offset(0f, 2f),
        blurRadius = 6f
    )
)

private fun formatClock(context: Context): String {
    val pattern = DateFormat.getBestDateTimePattern(
        Locale.getDefault(),
        if (DateFormat.is24HourFormat(context)) "Hm" else "hmm"
    )
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date())
}
