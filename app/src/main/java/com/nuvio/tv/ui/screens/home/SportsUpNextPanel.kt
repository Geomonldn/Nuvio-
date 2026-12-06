package com.nuvio.tv.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.nuvio.tv.livetv.sports.GameState
import com.nuvio.tv.livetv.sports.SportsEvent
import com.nuvio.tv.livetv.sports.isMine
import dagger.hilt.android.EntryPointAccessors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun SportsUpNextPanel(
    width: Dp,
    height: Dp,
    onEventClick: (String) -> Unit
) {
    val context = LocalContext.current
    val repository = remember {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            com.nuvio.tv.livetv.sports.SportsEntryPoint::class.java
        ).sportsRepository()
    }
    LaunchedEffect(repository) { repository.start() }
    val allEvents by repository.events.collectAsStateWithLifecycle()
    val follows by repository.follows.collectAsStateWithLifecycle()
    val now = System.currentTimeMillis()
    val events = remember(allEvents, follows, now) {
        allEvents.asSequence()
            // Only your teams, leagues and followed events, not every game in the feed.
            .filter { isMine(it, follows) }
            .filter { it.state == GameState.LIVE || (it.state == GameState.PRE && it.startMs in (now - 5 * 60_000L)..(now + 48 * 60 * 60_000L)) }
            .distinctBy { it.id }
            .sortedWith(compareBy<SportsEvent> { if (it.state == GameState.LIVE) 0 else 1 }.thenBy { it.startMs })
            .take(2).toList()
    }
    if (events.isEmpty()) return

    val clock = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val shape = RoundedCornerShape(18.dp)
    var focused by remember { mutableStateOf(false) }
    Column(
        Modifier.width(width).height(height).clip(shape)
            .background(Color(0xC20B1830))
            .border(if (focused) 2.dp else 1.dp, if (focused) Color(0xFFFFD21F) else Color.White.copy(alpha = .3f), shape)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text("UP NEXT", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        events.forEachIndexed { index, event ->
            if (index > 0) Spacer(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = .25f)))
            val detail = listOfNotNull(
                event.subtitle?.takeIf(String::isNotBlank),
                event.note?.takeIf(String::isNotBlank),
                if (event.hasTime) clock.format(Date(event.startMs)) else null
            ).distinct().joinToString(" · ")
            val logo = event.home?.team?.logo?.takeIf(String::isNotBlank)
                ?: event.away?.team?.logo?.takeIf(String::isNotBlank)
            val mins = ((event.startMs - now) / 60_000L).coerceAtLeast(0L)
            val status = when {
                event.state == GameState.LIVE -> "LIVE"
                !event.hasTime -> "UPCOMING"
                mins < 60 -> "${mins}m"
                else -> "${mins / 60}h ${mins % 60}m"
            }
            Row(
                Modifier.weight(1f).fillMaxWidth().clickable { onEventClick(event.id) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(Modifier.width(26.dp).height(26.dp), contentAlignment = Alignment.Center) {
                    if (logo != null) AsyncImage(model = logo, contentDescription = null, modifier = Modifier.fillMaxSize())
                    else Text(sportEmoji(listOfNotNull(event.title, event.subtitle, event.note).joinToString(" ")), fontSize = 16.sp)
                }
                Column(Modifier.weight(1f)) {
                    Text(event.title, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (detail.isNotBlank()) Text(detail, color = Color.White.copy(alpha = .75f), fontSize = 8.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(status, color = Color(0xFFFFD21F), fontSize = 9.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Clip)
            }
        }
    }
}

private fun sportEmoji(text: String): String {
    val t = " " + text.lowercase().replace(Regex("[^a-z0-9]+"), " ") + " "
    return when {
        "boxing" in t || " ufc " in t || " mma " in t || "bellator" in t || " pfl " in t || "fight night" in t -> "🥊"
        "basketball" in t || " nba " in t || " wnba " in t -> "🏀"
        "tennis" in t || " atp " in t || " wta " in t -> "🎾"
        "formula" in t || "grand prix" in t || " f1 " in t -> "🏎️"
        "cricket" in t -> "🏏"
        "rugby" in t -> "🏉"
        "golf" in t -> "⛳"
        " nfl " in t || "american football" in t -> "🏈"
        "baseball" in t || " mlb " in t -> "⚾"
        "hockey" in t || " nhl " in t -> "🏒"
        else -> "⚽"
    }
}
