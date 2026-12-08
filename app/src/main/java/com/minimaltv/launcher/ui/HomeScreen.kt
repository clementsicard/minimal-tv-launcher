package com.minimaltv.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsInputHdmi
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimaltv.launcher.model.AmbientTheme
import com.minimaltv.launcher.model.InputConnectionState
import com.minimaltv.launcher.model.SpotlightItem
import com.minimaltv.launcher.ui.components.AppTileCard
import com.minimaltv.launcher.ui.components.DeviceEmblemArtwork
import com.minimaltv.launcher.ui.components.InputDeviceCard
import com.minimaltv.launcher.ui.theme.TvOsColors
import com.minimaltv.launcher.ui.theme.tvSelectable
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LauncherHomeScreen(viewModel: LauncherViewModel) {
    val state by viewModel.uiState.collectAsState()
    val firstDockFocus = remember { FocusRequester() }
    val firstAppFocus = remember { FocusRequester() }
    var hasRequestedInitialFocus by remember { mutableStateOf(false) }

    // Intercept Back key: close active overlay, or stay peacefully on the Home Screen
    BackHandler(enabled = true) {
        if (state.overlay != LauncherOverlay.None) {
            viewModel.closeOverlay()
        }
    }

    // Request initial focus on the first Favorite Input (or first Recent App) once laid out
    LaunchedEffect(state.favoriteInputs.isNotEmpty(), state.recentApps.isNotEmpty(), state.overlay) {
        if (!hasRequestedInitialFocus && state.overlay == LauncherOverlay.None) {
            if (state.favoriteInputs.isNotEmpty()) {
                withFrameNanos { }
                delay(60)
                if (runCatching { firstDockFocus.requestFocus() }.isSuccess) {
                    hasRequestedInitialFocus = true
                }
            } else if (!state.isLoading && state.recentApps.isNotEmpty()) {
                withFrameNanos { }
                delay(60)
                if (runCatching { firstAppFocus.requestFocus() }.isSuccess) {
                    hasRequestedInitialFocus = true
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Isolated draw-phase backdrop: glow transitions never recompose the Dock or Recent Apps
        AmbientBackdrop(
            ambientTheme = state.ambientTheme,
            spotlightFlow = viewModel.spotlight
        )

        // Main tvOS layout: Top Status Bar + Top Shelf Hero + Frosted Top Dock + Recent Apps Row
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 46.dp, end = 46.dp, top = 22.dp, bottom = 18.dp)
        ) {
            // 1. Minimalist Top-Right Status Cluster (Inputs, Settings, Live Clock)
            TopStatusCluster(
                use24HourClock = state.use24HourClock,
                onOpenInputs = { viewModel.openOverlay(LauncherOverlay.InputsManager) },
                onOpenSettings = { viewModel.openOverlay(LauncherOverlay.Settings) }
            )

            // 2. Classic Apple TV Top Shelf Hero (isolated spotlight subscriber)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                TopShelfSpotlightSection(spotlightFlow = viewModel.spotlight)
            }

            // 3. Iconic tvOS Translucent Floating Glass Top Dock (Favorite Inputs)
            FavoriteInputsGlassDock(
                inputs = state.favoriteInputs,
                isLoading = state.isLoading,
                firstItemFocusRequester = firstDockFocus,
                onInputFocused = viewModel::onInputFocused,
                onInputClick = viewModel::launchInput,
                onInputLongClick = { input ->
                    viewModel.openOverlay(LauncherOverlay.InputEditor(input.id))
                },
                onConfigureInputs = {
                    viewModel.openOverlay(LauncherOverlay.InputsManager)
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 4. Recent Applications Row
            RecentAppsRow(
                apps = state.recentApps,
                isLoading = state.isLoading,
                firstAppFocusRequester = firstAppFocus,
                onAppFocused = viewModel::onAppFocused,
                onAppClick = viewModel::launchApp,
                onAppLongClick = { app ->
                    viewModel.openOverlay(LauncherOverlay.AppActions(app.packageName))
                },
                onOpenAllApps = {
                    viewModel.openOverlay(LauncherOverlay.AllApps)
                }
            )
        }

        // Modal Overlays
        when (val overlay = state.overlay) {
            LauncherOverlay.None -> Unit
            LauncherOverlay.AllApps -> AllAppsOverlay(
                apps = state.allApps,
                onLaunchApp = viewModel::launchApp,
                onAppOptions = { app -> viewModel.openOverlay(LauncherOverlay.AppActions(app.packageName)) },
                onDismiss = viewModel::dismissAllOverlays
            )
            LauncherOverlay.InputsManager -> InputsManagerOverlay(
                inputs = state.allInputs,
                hasHardwareInputs = state.hasHardwareInputs,
                onEditInput = { input -> viewModel.openOverlay(LauncherOverlay.InputEditor(input.id)) },
                onToggleFavorite = viewModel::toggleInputFavorite,
                onMoveLeft = { input -> viewModel.moveInputOrder(input.id, -1) },
                onMoveRight = { input -> viewModel.moveInputOrder(input.id, 1) },
                onDismiss = viewModel::dismissAllOverlays
            )
            is LauncherOverlay.InputEditor -> {
                val target = state.allInputs.firstOrNull { it.id == overlay.inputId }
                if (target != null) {
                    InputEditorOverlay(
                        input = target,
                        onSave = { deviceType, customLabel, isFav ->
                            viewModel.saveInputCustomization(target.id, deviceType, customLabel, isFav)
                            viewModel.closeOverlay()
                        },
                        onDismiss = viewModel::closeOverlay
                    )
                }
            }
            is LauncherOverlay.AppActions -> {
                val target = state.allApps.firstOrNull { it.packageName == overlay.packageName }
                if (target != null) {
                    AppActionsOverlay(
                        app = target,
                        onOpen = { viewModel.launchApp(target) },
                        onTogglePin = {
                            viewModel.togglePinApp(target.packageName)
                            viewModel.dismissAllOverlays()
                        },
                        onHide = { viewModel.hideAppFromRecents(target.packageName) },
                        onAppInfo = { viewModel.openAppInfo(target.packageName) },
                        onDismiss = viewModel::dismissAllOverlays
                    )
                }
            }
            LauncherOverlay.Settings -> SettingsOverlay(
                state = state,
                onSelectTheme = viewModel::setAmbientTheme,
                onToggleLiveInputsOnly = viewModel::setLiveInputsOnly,
                onToggle24hClock = viewModel::setUse24HourClock,
                onToggleDemoInputs = viewModel::setUseDemoInputsWhenEmpty,
                onOpenInputsManager = { viewModel.openOverlay(LauncherOverlay.InputsManager) },
                onOpenUsageAccess = viewModel::openUsageAccessSettings,
                onOpenSystemSettings = viewModel::openSystemSettings,
                onDismiss = viewModel::dismissAllOverlays
            )
        }

        // Subtle tvOS Floating Toast Pill
        AnimatedVisibility(
            visible = state.toastMessage != null,
            enter = fadeIn(tween(200)) + slideInVertically { -it / 2 },
            exit = fadeOut(tween(220)) + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 24.dp)
        ) {
            state.toastMessage?.let { msg ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xE6141A28))
                        .border(1.dp, TvOsColors.GlassBorderTop, RoundedCornerShape(50))
                        .padding(horizontal = 22.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = msg,
                        color = TvOsColors.TextPrimary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun TopStatusCluster(
    use24HourClock: Boolean,
    onOpenInputs: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var timeText by remember { mutableStateOf("") }

    LaunchedEffect(use24HourClock) {
        val pattern = if (use24HourClock) "HH:mm" else "h:mm a"
        val formatter = SimpleDateFormat(pattern, Locale.getDefault())
        while (true) {
            timeText = formatter.format(Date())
            delay(15_000)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassPillAction(
            icon = Icons.Rounded.SettingsInputHdmi,
            label = "Inputs",
            onClick = onOpenInputs
        )
        Spacer(modifier = Modifier.width(10.dp))
        GlassPillAction(
            icon = Icons.Rounded.Settings,
            label = null,
            onClick = onOpenSettings
        )
        Spacer(modifier = Modifier.width(20.dp))
        Text(
            text = timeText,
            color = TvOsColors.TextPrimary.copy(alpha = 0.88f),
            fontSize = 20.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
private fun GlassPillAction(
    icon: ImageVector,
    label: String?,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.08f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pillScale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isFocused) Color.White.copy(alpha = 0.92f) else TvOsColors.GlassFill,
        animationSpec = tween(160),
        label = "pillBg"
    )
    val fgColor by animateColorAsState(
        targetValue = if (isFocused) Color(0xFF0A0D14) else TvOsColors.TextSecondary,
        animationSpec = tween(160),
        label = "pillFg"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(
                width = 1.dp,
                color = if (isFocused) Color.White else TvOsColors.GlassBorderTop.copy(alpha = 0.35f),
                shape = RoundedCornerShape(50)
            )
            .tvSelectable(
                onFocusChanged = { isFocused = it },
                onClick = onClick
            )
            .padding(
                horizontal = if (label != null) 14.dp else 10.dp,
                vertical = 8.dp
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label ?: "Settings",
            tint = fgColor,
            modifier = Modifier.size(16.dp)
        )
        if (label != null) {
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = label,
                color = fgColor,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun AmbientBackdrop(
    ambientTheme: AmbientTheme,
    spotlightFlow: StateFlow<SpotlightItem?>
) {
    val spotlight by spotlightFlow.collectAsState()
    val targetGlow = ambientTheme.fixedGlow
        ?: spotlight?.ambientGlow
        ?: Color(0xFF1D4ED8)

    val glowState = animateColorAsState(
        targetValue = targetGlow,
        animationSpec = tween(durationMillis = 360),
        label = "ambientGlowColor"
    )

    val baseBrush = remember(ambientTheme) {
        Brush.verticalGradient(colors = listOf(ambientTheme.baseTop, ambientTheme.baseBottom))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(brush = baseBrush)
                val glow = glowState.value
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glow.copy(alpha = 0.28f),
                            glow.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.68f, size.height * 0.16f),
                        radius = size.width * 0.62f
                    )
                )
            }
    )
}

@Composable
private fun TopShelfSpotlightSection(spotlightFlow: StateFlow<SpotlightItem?>) {
    val spotlight by spotlightFlow.collectAsState()
    TopShelfHero(spotlight = spotlight)
}

@Composable
private fun TopShelfHero(spotlight: SpotlightItem?) {
    if (spotlight == null) {
        Column(modifier = Modifier.padding(start = 8.dp)) {
            Text(
                text = "MINIMAL TV",
                style = MaterialTheme.typography.labelMedium,
                color = TvOsColors.TextMuted
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Ready to watch",
                style = MaterialTheme.typography.displayMedium,
                color = TvOsColors.TextPrimary
            )
        }
        return
    }

    AnimatedContent(
        targetState = spotlight,
        transitionSpec = {
            fadeIn(tween(150)) togetherWith fadeOut(tween(100))
        },
        label = "topShelfSpotlight"
    ) { item ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 36.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item is SpotlightItem.Input) {
                        val dotColor = when (item.item.connectionState) {
                            InputConnectionState.CONNECTED -> TvOsColors.StatusConnected
                            InputConnectionState.STANDBY -> TvOsColors.StatusStandby
                            InputConnectionState.DISCONNECTED -> TvOsColors.StatusDisconnected
                            InputConnectionState.UNKNOWN -> Color.White.copy(alpha = 0.45f)
                        }
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Spacer(modifier = Modifier.width(9.dp))
                    }
                    Text(
                        text = item.eyebrow,
                        style = MaterialTheme.typography.labelMedium,
                        color = TvOsColors.TextSecondary.copy(alpha = 0.78f)
                    )
                }

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.displayMedium,
                    color = TvOsColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TvOsColors.TextSecondary.copy(alpha = 0.68f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Right-side Top Shelf architectural showcase watermark
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(width = 240.dp, height = 128.dp)
            ) {
                when (item) {
                    is SpotlightItem.Input -> {
                        DeviceEmblemArtwork(
                            deviceType = item.item.deviceType,
                            alpha = 0.24f,
                            modifier = Modifier.size(width = 210.dp, height = 116.dp)
                        )
                    }
                    is SpotlightItem.App -> {
                        val artShape = RoundedCornerShape(22.dp)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(width = 200.dp, height = 112.dp)
                                .clip(artShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            item.item.cardGradientStart.copy(alpha = 0.55f),
                                            item.item.cardGradientEnd.copy(alpha = 0.35f)
                                        )
                                    )
                                )
                                .border(1.dp, TvOsColors.GlassBorderTop.copy(alpha = 0.3f), artShape)
                        ) {
                            if (item.item.banner != null) {
                                Image(
                                    bitmap = item.item.banner,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    alpha = 0.78f,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else if (item.item.icon != null) {
                                Image(
                                    bitmap = item.item.icon,
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteInputsGlassDock(
    inputs: List<com.minimaltv.launcher.model.TvInputItem>,
    isLoading: Boolean,
    firstItemFocusRequester: FocusRequester,
    onInputFocused: (String) -> Unit,
    onInputClick: (com.minimaltv.launcher.model.TvInputItem) -> Unit,
    onInputLongClick: (com.minimaltv.launcher.model.TvInputItem) -> Unit,
    onConfigureInputs: () -> Unit
) {
    val dockShape = RoundedCornerShape(28.dp)
    val dockListState = rememberLazyListState()

    LaunchedEffect(inputs.firstOrNull()?.id) {
        if (inputs.isNotEmpty()) {
            dockListState.scrollToItem(0)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(dockShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.11f),
                            Color.White.copy(alpha = 0.055f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(TvOsColors.GlassBorderTop.copy(alpha = 0.5f), TvOsColors.GlassBorderBottom)
                    ),
                    shape = dockShape
                )
                .padding(vertical = 18.dp)
        ) {
            if (inputs.isEmpty() && !isLoading) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "No Active Inputs",
                            style = MaterialTheme.typography.titleMedium,
                            color = TvOsColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Connected devices appear here automatically when powered on",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TvOsColors.TextSecondary.copy(alpha = 0.72f)
                        )
                    }
                    GlassPillAction(
                        icon = Icons.Rounded.Tune,
                        label = "Configure Inputs",
                        onClick = onConfigureInputs
                    )
                }
            } else if (inputs.isNotEmpty()) {
                LazyRow(
                    state = dockListState,
                    contentPadding = PaddingValues(horizontal = 30.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(inputs, key = { _, item -> item.id }) { index, input ->
                        InputDeviceCard(
                            input = input,
                            onFocus = { onInputFocused(input.id) },
                            onClick = { onInputClick(input) },
                            onLongClick = { onInputLongClick(input) },
                            cardWidth = 184.dp,
                            cardHeight = 92.dp,
                            modifier = if (index == 0) {
                                Modifier.focusRequester(firstItemFocusRequester)
                            } else {
                                Modifier
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentAppsRow(
    apps: List<com.minimaltv.launcher.model.AppItem>,
    isLoading: Boolean,
    firstAppFocusRequester: FocusRequester,
    onAppFocused: (String) -> Unit,
    onAppClick: (com.minimaltv.launcher.model.AppItem) -> Unit,
    onAppLongClick: (com.minimaltv.launcher.model.AppItem) -> Unit,
    onOpenAllApps: () -> Unit
) {
    val appsListState = rememberLazyListState()
    var hasResetInitialScroll by remember { mutableStateOf(false) }

    LaunchedEffect(isLoading, apps.size) {
        if (!isLoading && apps.isNotEmpty() && !hasResetInitialScroll) {
            appsListState.scrollToItem(0)
            hasResetInitialScroll = true
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "APPS",
            style = MaterialTheme.typography.labelMedium,
            color = TvOsColors.TextMuted,
            modifier = Modifier.padding(start = 8.dp, bottom = 10.dp)
        )

        if (!isLoading) {
            LazyRow(
                state = appsListState,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(15.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(apps, key = { _, app -> app.packageName }) { index, app ->
                    AppTileCard(
                        app = app,
                        onFocus = { onAppFocused(app.packageName) },
                        onClick = { onAppClick(app) },
                        onLongClick = { onAppLongClick(app) },
                        cardWidth = 142.dp,
                        cardHeight = 80.dp,
                        modifier = if (index == 0) {
                            Modifier.focusRequester(firstAppFocusRequester)
                        } else {
                            Modifier
                        }
                    )
                }

                item(key = "row_all_apps") {
                    AllAppsShortcutTile(onClick = onOpenAllApps)
                }
            }
        }
    }
}

@Composable
private fun AllAppsShortcutTile(onClick: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    val scaleState = animateFloatAsState(
        targetValue = if (isFocused) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "allAppsTileScale"
    )
    val shape = RoundedCornerShape(16.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(64.dp)
            .height(80.dp)
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .clip(shape)
            .background(
                if (isFocused) Color.White.copy(alpha = 0.92f) else TvOsColors.GlassFill
            )
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) Color.White else TvOsColors.GlassBorderTop.copy(alpha = 0.28f),
                shape = shape
            )
            .tvSelectable(
                onFocusChanged = { isFocused = it },
                onClick = onClick
            )
    ) {
        Icon(
            imageVector = Icons.Rounded.Menu,
            contentDescription = "All Apps",
            tint = if (isFocused) Color(0xFF0A0D14) else TvOsColors.TextPrimary.copy(alpha = 0.85f),
            modifier = Modifier.size(26.dp)
        )
    }
}
