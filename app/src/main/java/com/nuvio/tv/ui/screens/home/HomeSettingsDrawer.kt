@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.home

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.apps.InstalledApp
import com.nuvio.tv.core.apps.InstalledAppsViewModel
import com.nuvio.tv.ui.components.InstalledAppActionsDialog
import com.nuvio.tv.ui.components.InstalledAppCard
import com.nuvio.tv.ui.components.appMoveKeys
import com.nuvio.tv.ui.components.clampedStep
import com.nuvio.tv.ui.components.rememberAppMoveState
import com.nuvio.tv.ui.theme.NuvioTheme

private enum class DrawerMode { MENU, APPS }

private class GlassStyle(val gradient: List<Color>, val container: Color, val border: List<Color>)

// One grey glass style shared by the menu panel and the apps panel.
private val PanelGlass = GlassStyle(
    gradient = listOf(
        Color(0xFF8A8F98).copy(alpha = 0.30f),
        Color(0xFF2B2E34).copy(alpha = 0.28f),
        Color(0xFF5A5F68).copy(alpha = 0.28f)
    ),
    container = Color(0xFF23262B).copy(alpha = 0.42f),
    border = listOf(
        Color.White.copy(alpha = 0.34f),
        Color.White.copy(alpha = 0.22f),
        Color.White.copy(alpha = 0.18f)
    )
)

/**
 * The gear at the top right of Home: Apps opens in a wide glass-style grid; Nuvio and Android
 * settings remain in the compact side panel. Home closes the drawer.
 */
@Composable
fun HomeSettingsDrawer(
    onDismiss: () -> Unit,
    onOpenNuvioSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenLibrary: () -> Unit = {},
    /** Open straight on the apps list (a remote button mapped to "Open Apps"). */
    startInApps: Boolean = false,
    appsViewModel: InstalledAppsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val apps by appsViewModel.apps.collectAsStateWithLifecycle()
    var mode by remember(startInApps) { mutableStateOf(if (startInApps) DrawerMode.APPS else DrawerMode.MENU) }
    var actionsFor by remember { mutableStateOf<InstalledApp?>(null) }
    val move = rememberAppMoveState()
    val first = remember { FocusRequester() }
    val appsGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()

    val handleBack = { if (mode == DrawerMode.APPS) mode = DrawerMode.MENU else onDismiss() }

    Dialog(
        onDismissRequest = handleBack,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true, dismissOnClickOutside = true)
    ) {
        LaunchedEffect(mode) {
            repeat(2) { withFrameNanos { } }
            runCatching { first.requestFocus() }
        }
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.38f))
                // Home always means "go to the launcher's home page": close the panel, let the press through.
                .onPreviewKeyEvent { event ->
                    // An app is being carried: the app list takes the keys (Back and OK drop it).
                    if (move.carrying != null) return@onPreviewKeyEvent false
                    val native = event.nativeKeyEvent
                    // Back steps back one level (the app list goes back to the menu, the menu closes).
                    // Handled here, on release, rather than leaving it to the dialog.
                    if (native.keyCode == AndroidKeyEvent.KEYCODE_BACK || native.keyCode == AndroidKeyEvent.KEYCODE_ESCAPE) {
                        if (native.action == AndroidKeyEvent.ACTION_UP && !native.isCanceled) handleBack()
                        return@onPreviewKeyEvent true
                    }
                    if (native.keyCode == AndroidKeyEvent.KEYCODE_HOME && native.action == AndroidKeyEvent.ACTION_UP) onDismiss()
                    false
                }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismiss() }
        ) {
            val appsMode = mode == DrawerMode.APPS
            val panelShape = if (appsMode) RoundedCornerShape(28.dp) else RoundedCornerShape(18.dp)
            val glass = PanelGlass
            Surface(
                modifier = Modifier
                    .then(
                        if (appsMode) Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth(0.94f)
                            .fillMaxHeight(0.88f)
                        else Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(210.dp)
                            .padding(12.dp)
                    )
                    .background(brush = Brush.linearGradient(glass.gradient), shape = panelShape)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
                shape = panelShape,
                colors = SurfaceDefaults.colors(containerColor = glass.container),
                border = Border(
                    BorderStroke(if (appsMode) 1.5.dp else 1.dp, Brush.linearGradient(glass.border))
                )
            ) {
                when (mode) {
                    DrawerMode.MENU -> Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            stringResource(R.string.home_drawer_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = NuvioTheme.colors.TextPrimary,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        DrawerRow(Icons.Default.Apps, stringResource(R.string.apps_title), Modifier.focusRequester(first)) {
                            mode = DrawerMode.APPS
                        }
                        DrawerRow(Icons.Default.Home, stringResource(R.string.home_drawer_nuvio_settings)) {
                            onDismiss(); onOpenNuvioSettings()
                        }
                        DrawerRow(Icons.Default.Settings, stringResource(R.string.home_drawer_android_settings)) {
                            try {
                                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                onDismiss()
                            } catch (_: ActivityNotFoundException) {
                                // No such page on this firmware: leave the panel open.
                            }
                        }
                        // Launcher fork: Android's power menu (Sleep / Restart / Power off) via the accessibility service.
                        DrawerRow(Icons.Default.PowerSettingsNew, "Power menu") {
                            if (com.nuvio.tv.core.launcher.LauncherAccessibilityService.performGlobalPowerDialog()) {
                                onDismiss()
                            } else {
                                android.widget.Toast.makeText(
                                    context,
                                    "Turn on Nuvio in Accessibility settings to open the power menu",
                                    android.widget.Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                    DrawerMode.APPS -> Column(
                        Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            stringResource(R.string.apps_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = NuvioTheme.colors.TextPrimary
                        )
                        if (apps.isEmpty()) {
                            Text(stringResource(R.string.apps_empty), color = NuvioTheme.colors.TextSecondary)
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 160.dp),
                                contentPadding = PaddingValues(vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(18.dp),
                                verticalArrangement = Arrangement.spacedBy(20.dp),
                                state = appsGridState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .appMoveKeys(move, rowSize = {
                                        val visible = appsGridState.layoutInfo.visibleItemsInfo
                                        visible.count { it.offset.y == visible.firstOrNull()?.offset?.y }.coerceAtLeast(1)
                                    }) { delta ->
                                        val carried = apps.firstOrNull { it.packageName == move.carrying } ?: return@appMoveKeys
                                        val step = clampedStep(apps.indexOf(carried), delta, apps.lastIndex)
                                        if (step != 0) appsViewModel.moveAmongAll(carried, step)
                                    }
                            ) {
                                items(apps, key = { it.packageName }) { app ->
                                    InstalledAppCard(
                                        app = app,
                                        loadImage = appsViewModel::image,
                                        onClick = { if (appsViewModel.launch(app)) onDismiss() },
                                        onLongClick = { actionsFor = app },
                                        modifier = if (app == apps.first()) Modifier.focusRequester(first) else Modifier,
                                        moving = move.carrying == app.packageName,
                                        width = 160.dp,
                                        menu = true,
                                        showHiddenBadges = true
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        actionsFor?.let { app ->
            val index = apps.indexOfFirst { it.packageName == app.packageName }
            if (index < 0) actionsFor = null else InstalledAppActionsDialog(
                app = app,
                canMove = apps.size > 1,
                onOpen = { if (appsViewModel.launch(app)) onDismiss() },
                onMove = {
                    move.pickUp(app.packageName)
                    android.widget.Toast.makeText(context, R.string.app_move_hint, android.widget.Toast.LENGTH_SHORT).show()
                },
                onAppInfo = { appsViewModel.openAppInfo(app) },
            onRename = { appsViewModel.rename(app, it) },
                iconChooser = appsViewModel.iconChooser(app),
                onSetHidden = { appsViewModel.setHidden(app, it) },
                onSetHiddenOnPage = { appsViewModel.setHiddenOnPage(app, it) },
                onSetPinned = { appsViewModel.setPinned(app, it) },
                onDismiss = { actionsFor = null },
                onHome = onDismiss
            )
        }
    }
}

@Composable
private fun DrawerRow(icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = CardDefaults.shape(RoundedCornerShape(14.dp)),
        colors = CardDefaults.colors(containerColor = Color.White.copy(alpha = 0.06f), focusedContainerColor = NuvioTheme.colors.FocusBackground),
        border = CardDefaults.border(focusedBorder = Border(BorderStroke(2.dp, NuvioTheme.colors.FocusRing), shape = RoundedCornerShape(14.dp))),
        scale = CardDefaults.scale(focusedScale = 1f)
    ) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
