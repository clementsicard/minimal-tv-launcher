package com.minimaltv.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Launch
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimaltv.launcher.model.AmbientTheme
import com.minimaltv.launcher.model.AppItem
import com.minimaltv.launcher.model.DeviceType
import com.minimaltv.launcher.model.InputConnectionState
import com.minimaltv.launcher.model.TvInputItem
import com.minimaltv.launcher.ui.components.AppTileCard
import com.minimaltv.launcher.ui.components.DeviceEmblemArtwork
import com.minimaltv.launcher.ui.components.InputDeviceCard
import com.minimaltv.launcher.ui.theme.TvOsColors
import com.minimaltv.launcher.ui.theme.tvSelectable
import kotlinx.coroutines.delay

@Composable
fun AllAppsOverlay(
    apps: List<AppItem>,
    onLaunchApp: (AppItem) -> Unit,
    onAppOptions: (AppItem) -> Unit,
    onDismiss: () -> Unit
) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(60)
        runCatching { firstFocus.requestFocus() }
    }

    FullScreenGlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 48.dp, vertical = 32.dp)
        ) {
            OverlayHeader(
                title = "All Apps",
                subtitle = "${apps.size} installed applications  ·  Hold OK on any app for options",
                onBack = onDismiss
            )

            Spacer(modifier = Modifier.height(24.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(apps.size, key = { idx -> apps[idx].packageName }) { idx ->
                    val app = apps[idx]
                    AppTileCard(
                        app = app,
                        onFocus = {},
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onAppOptions(app) },
                        cardWidth = 192.dp,
                        cardHeight = 108.dp,
                        modifier = if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier
                    )
                }
            }
        }
    }
}

@Composable
fun InputsManagerOverlay(
    inputs: List<TvInputItem>,
    hasHardwareInputs: Boolean,
    onEditInput: (TvInputItem) -> Unit,
    onToggleFavorite: (TvInputItem) -> Unit,
    onMoveLeft: (TvInputItem) -> Unit,
    onMoveRight: (TvInputItem) -> Unit,
    onDismiss: () -> Unit
) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(60)
        runCatching { firstFocus.requestFocus() }
    }

    FullScreenGlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 52.dp, vertical = 34.dp)
        ) {
            OverlayHeader(
                title = "Favorite Inputs",
                subtitle = if (hasHardwareInputs) {
                    "Detected ${inputs.size} hardware TV inputs  ·  Assign each port to its device design"
                } else {
                    "Preview mode (no physical HDMI ports detected on this device)"
                },
                onBack = onDismiss
            )

            Spacer(modifier = Modifier.height(24.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(inputs.size, key = { idx -> inputs[idx].id }) { idx ->
                    val input = inputs[idx]
                    InputManagerRow(
                        input = input,
                        canMoveLeft = idx > 0,
                        canMoveRight = idx < inputs.lastIndex,
                        onEdit = { onEditInput(input) },
                        onToggleFavorite = { onToggleFavorite(input) },
                        onMoveLeft = { onMoveLeft(input) },
                        onMoveRight = { onMoveRight(input) },
                        primaryFocusRequester = if (idx == 0) firstFocus else null
                    )
                }
            }
        }
    }
}

@Composable
private fun InputManagerRow(
    input: TvInputItem,
    canMoveLeft: Boolean,
    canMoveRight: Boolean,
    onEdit: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    primaryFocusRequester: FocusRequester?
) {
    val rowShape = RoundedCornerShape(20.dp)
    val statusColor = when (input.connectionState) {
        InputConnectionState.CONNECTED -> TvOsColors.StatusConnected
        InputConnectionState.STANDBY -> TvOsColors.StatusStandby
        InputConnectionState.DISCONNECTED -> TvOsColors.StatusDisconnected
        InputConnectionState.UNKNOWN -> Color.White.copy(alpha = 0.4f)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, TvOsColors.GlassBorderTop.copy(alpha = 0.28f), rowShape)
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        // Mini device card preview
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 104.dp, height = 58.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.linearGradient(
                        listOf(input.deviceType.cardGradientStart, input.deviceType.cardGradientEnd)
                    )
                )
                .border(1.dp, TvOsColors.GlassBorderTop.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
        ) {
            DeviceEmblemArtwork(
                deviceType = input.deviceType,
                modifier = Modifier.size(width = 64.dp, height = 38.dp)
            )
        }

        Spacer(modifier = Modifier.width(18.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = input.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TvOsColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.1f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = input.portBadge.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TvOsColors.TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = buildString {
                        append(input.deviceType.defaultLabel)
                        append("  ·  ")
                        append(input.connectionState.label)
                        if (!input.cecLabel.isNullOrBlank()) {
                            append("  ·  CEC: ${input.cecLabel}")
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TvOsColors.TextSecondary.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        TvGlassButton(
            label = "Device",
            icon = Icons.Rounded.Edit,
            onClick = onEdit,
            modifier = if (primaryFocusRequester != null) {
                Modifier.focusRequester(primaryFocusRequester)
            } else Modifier
        )

        Spacer(modifier = Modifier.width(8.dp))

        TvGlassButton(
            label = if (input.isFavorite) "Pinned" else "Hidden",
            icon = if (input.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
            highlighted = input.isFavorite,
            onClick = onToggleFavorite
        )

        Spacer(modifier = Modifier.width(8.dp))

        if (canMoveLeft) {
            TvGlassButton(
                label = null,
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                onClick = onMoveLeft
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        if (canMoveRight) {
            TvGlassButton(
                label = null,
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                onClick = onMoveRight
            )
        }
    }
}

@Composable
fun InputEditorOverlay(
    input: TvInputItem,
    onSave: (DeviceType, String?, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedType by remember(input.id) { mutableStateOf(input.deviceType) }
    var customLabel by remember(input.id) { mutableStateOf(input.displayName) }
    var isFavorite by remember(input.id) { mutableStateOf(input.isFavorite) }

    val firstDeviceFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(60)
        runCatching { firstDeviceFocus.requestFocus() }
    }

    val previewItem = input.copy(
        deviceType = selectedType,
        displayName = customLabel.ifBlank { selectedType.defaultLabel },
        isFavorite = isFavorite
    )

    FullScreenGlassBackdrop {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 52.dp, vertical = 34.dp),
            horizontalArrangement = Arrangement.spacedBy(36.dp)
        ) {
            // Left pane: Live tvOS preview + Save + Visibility + optional Custom label
            Column(
                modifier = Modifier
                    .width(300.dp)
                    .fillMaxHeight()
            ) {
                OverlayHeader(
                    title = previewItem.displayName,
                    subtitle = "${input.portBadge}  ·  Pick a device style",
                    onBack = onDismiss
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Live Preview Card inside mini frosted dock
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White.copy(alpha = 0.07f))
                        .border(1.dp, TvOsColors.GlassBorderTop.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                        .padding(vertical = 14.dp)
                ) {
                    InputDeviceCard(
                        input = previewItem,
                        onFocus = {},
                        onClick = {},
                        onLongClick = {},
                        cardWidth = 196.dp,
                        cardHeight = 98.dp
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                TvGlassButton(
                    label = "Save Device",
                    icon = Icons.Rounded.Check,
                    primary = true,
                    onClick = {
                        onSave(selectedType, customLabel.trim(), isFavorite)
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                TvGlassButton(
                    label = if (isFavorite) "Shown in Top Dock" else "Hidden from Top Dock",
                    icon = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    highlighted = isFavorite,
                    onClick = { isFavorite = !isFavorite },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "DISPLAY NAME",
                    style = MaterialTheme.typography.labelMedium,
                    color = TvOsColors.TextMuted
                )
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = customLabel,
                    onValueChange = { customLabel = it },
                    singleLine = true,
                    placeholder = { Text(selectedType.defaultLabel, color = TvOsColors.TextMuted) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TvOsColors.TextPrimary,
                        unfocusedTextColor = TvOsColors.TextPrimary,
                        focusedBorderColor = Color.White.copy(alpha = 0.85f),
                        unfocusedBorderColor = TvOsColors.GlassBorderTop.copy(alpha = 0.35f),
                        cursorColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Right pane: Curated Device Style Grid
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "DEVICE DESIGN",
                    style = MaterialTheme.typography.labelMedium,
                    color = TvOsColors.TextMuted,
                    modifier = Modifier.padding(top = 6.dp, bottom = 14.dp)
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 20.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    val types = DeviceType.entries
                    items(types.size, key = { types[it].name }) { idx ->
                        val type = types[idx]
                        DeviceTypeOptionCard(
                            deviceType = type,
                            isSelected = type == selectedType,
                            onClick = {
                                val knownDefaults = DeviceType.entries.map { it.defaultLabel }.toSet()
                                val wasPreviousDefault =
                                    customLabel.isBlank() ||
                                        customLabel in knownDefaults ||
                                        customLabel == input.hardwareLabel ||
                                        customLabel == input.cecLabel
                                selectedType = type
                                if (wasPreviousDefault) {
                                    customLabel = type.defaultLabel
                                }
                            },
                            modifier = if (idx == 0) Modifier.focusRequester(firstDeviceFocus) else Modifier
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceTypeOptionCard(
    deviceType: DeviceType,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.06f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "deviceOptionScale"
    )
    val shape = RoundedCornerShape(16.dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(deviceType.cardGradientStart, deviceType.cardGradientEnd)
                )
            )
            .border(
                width = when {
                    isFocused -> 2.dp
                    isSelected -> 1.5.dp
                    else -> 1.dp
                },
                color = when {
                    isFocused -> Color.White
                    isSelected -> deviceType.accentColor
                    else -> TvOsColors.GlassBorderTop.copy(alpha = 0.25f)
                },
                shape = shape
            )
            .tvSelectable(
                onFocusChanged = { isFocused = it },
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            DeviceEmblemArtwork(
                deviceType = deviceType,
                modifier = Modifier.size(width = 76.dp, height = 44.dp)
            )
            if (isSelected) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(deviceType.accentColor)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = deviceType.defaultLabel,
            fontSize = 12.5.sp,
            fontWeight = if (isFocused || isSelected) FontWeight.SemiBold else FontWeight.Medium,
            color = TvOsColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AppActionsOverlay(
    app: AppItem,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    onHide: () -> Unit,
    onAppInfo: () -> Unit,
    onDismiss: () -> Unit
) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(50)
        runCatching { firstFocus.requestFocus() }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB805070C))
    ) {
        val sheetShape = RoundedCornerShape(26.dp)
        Column(
            modifier = Modifier
                .width(360.dp)
                .clip(sheetShape)
                .background(TvOsColors.GlassSheet)
                .border(1.dp, TvOsColors.GlassBorderTop.copy(alpha = 0.45f), sheetShape)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.headlineMedium,
                color = TvOsColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = app.packageName,
                style = MaterialTheme.typography.bodyMedium,
                color = TvOsColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            TvGlassButton(
                label = "Open ${app.label}",
                icon = Icons.Rounded.Launch,
                primary = true,
                onClick = onOpen,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(firstFocus)
            )
            TvGlassButton(
                label = if (app.isPinned) "Unpin from Front" else "Pin to Front of Recents",
                icon = Icons.Rounded.PushPin,
                onClick = onTogglePin,
                modifier = Modifier.fillMaxWidth()
            )
            TvGlassButton(
                label = "Remove from Recent Apps",
                icon = Icons.Rounded.VisibilityOff,
                onClick = onHide,
                modifier = Modifier.fillMaxWidth()
            )
            TvGlassButton(
                label = "App Info",
                icon = Icons.Rounded.Info,
                onClick = onAppInfo,
                modifier = Modifier.fillMaxWidth()
            )
            TvGlassButton(
                label = "Close",
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun SettingsOverlay(
    state: LauncherUiState,
    onSelectTheme: (AmbientTheme) -> Unit,
    onToggleLiveInputsOnly: (Boolean) -> Unit,
    onToggle24hClock: (Boolean) -> Unit,
    onToggleDemoInputs: (Boolean) -> Unit,
    onOpenInputsManager: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(60)
        runCatching { firstFocus.requestFocus() }
    }

    FullScreenGlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 56.dp, vertical = 34.dp)
        ) {
            OverlayHeader(
                title = "Launcher Settings",
                subtitle = "Minimal TV  ·  Apple TV-inspired Android TV Home",
                onBack = onDismiss
            )

            Spacer(modifier = Modifier.height(24.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Text(
                        text = "AMBIENT APPEARANCE",
                        style = MaterialTheme.typography.labelMedium,
                        color = TvOsColors.TextMuted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AmbientTheme.entries.forEachIndexed { idx, theme ->
                            val selected = state.ambientTheme == theme
                            TvGlassButton(
                                label = theme.displayName,
                                icon = if (selected) Icons.Rounded.Check else null,
                                highlighted = selected,
                                onClick = { onSelectTheme(theme) },
                                modifier = Modifier
                                    .weight(1f)
                                    .then(if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier)
                            )
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "GENERAL",
                        style = MaterialTheme.typography.labelMedium,
                        color = TvOsColors.TextMuted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsActionRow(
                            title = "Manage Favorite Inputs",
                            description = "Map HDMI ports to PlayStation, Switch, Apple TV, PC, and more",
                            actionLabel = "Configure",
                            onClick = onOpenInputsManager
                        )
                        SettingsActionRow(
                            title = "Live Connected Inputs Only",
                            description = if (state.liveInputsOnly) {
                                "Top Dock shows only active live devices — standby and unplugged ports stay hidden"
                            } else {
                                "Top Dock shows all pinned inputs, including standby ports"
                            },
                            actionLabel = if (state.liveInputsOnly) "Live Only" else "Show All",
                            highlighted = state.liveInputsOnly,
                            onClick = { onToggleLiveInputsOnly(!state.liveInputsOnly) }
                        )
                        SettingsActionRow(
                            title = "Clock Format",
                            description = if (state.use24HourClock) "Showing 24-hour time (e.g. 22:30)" else "Showing 12-hour time (e.g. 10:30 PM)",
                            actionLabel = if (state.use24HourClock) "24-Hour" else "12-Hour",
                            onClick = { onToggle24hClock(!state.use24HourClock) }
                        )
                        SettingsActionRow(
                            title = "System-Wide Recent Apps Sync",
                            description = if (state.hasUsageStatsAccess) {
                                "Active — tracks apps launched from remote shortcut keys too"
                            } else {
                                "Optional — grant Usage Access to also track hardware remote shortcut launches"
                            },
                            actionLabel = if (state.hasUsageStatsAccess) "Enabled" else "Enable",
                            highlighted = state.hasUsageStatsAccess,
                            onClick = onOpenUsageAccess
                        )
                        if (!state.hasHardwareInputs) {
                            SettingsActionRow(
                                title = "Show Preview Inputs",
                                description = "Display sample HDMI device cards when no physical TV ports are exposed",
                                actionLabel = if (state.useDemoInputsWhenEmpty) "On" else "Off",
                                highlighted = state.useDemoInputsWhenEmpty,
                                onClick = { onToggleDemoInputs(!state.useDemoInputsWhenEmpty) }
                            )
                        }
                        SettingsActionRow(
                            title = "Android TV System Settings",
                            description = "Open device Wi-Fi, Display & Sound, Remotes, and Default Home settings",
                            actionLabel = "Open",
                            onClick = onOpenSystemSettings
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    description: String,
    actionLabel: String,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.055f))
            .border(1.dp, TvOsColors.GlassBorderTop.copy(alpha = 0.25f), shape)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TvOsColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = TvOsColors.TextSecondary.copy(alpha = 0.72f)
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        TvGlassButton(
            label = actionLabel,
            highlighted = highlighted,
            onClick = onClick
        )
    }
}

@Composable
private fun FullScreenGlassBackdrop(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xF50B0F18), Color(0xFA06080D))
                )
            )
    ) {
        content()
    }
}

@Composable
private fun OverlayHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        TvGlassButton(
            label = null,
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            onClick = onBack
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = TvOsColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TvOsColors.TextSecondary.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
fun TvGlassButton(
    label: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = false,
    highlighted: Boolean = false
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.05f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glassBtnScale"
    )
    val bg by animateColorAsState(
        targetValue = when {
            isFocused -> Color.White.copy(alpha = 0.94f)
            primary -> Color.White.copy(alpha = 0.22f)
            highlighted -> Color(0x383B82F6)
            else -> TvOsColors.GlassFill
        },
        animationSpec = tween(150),
        label = "glassBtnBg"
    )
    val fg by animateColorAsState(
        targetValue = if (isFocused) Color(0xFF0A0D14) else TvOsColors.TextPrimary,
        animationSpec = tween(150),
        label = "glassBtnFg"
    )
    val shape = RoundedCornerShape(14.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bg)
            .border(
                width = 1.dp,
                color = when {
                    isFocused -> Color.White
                    highlighted -> Color(0xAA60A5FA)
                    else -> TvOsColors.GlassBorderTop.copy(alpha = 0.35f)
                },
                shape = shape
            )
            .tvSelectable(
                onFocusChanged = { isFocused = it },
                onClick = onClick
            )
            .padding(
                horizontal = if (label != null) 16.dp else 12.dp,
                vertical = 11.dp
            )
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
            if (label != null) {
                Spacer(modifier = Modifier.width(8.dp))
            }
        }
        if (label != null) {
            Text(
                text = label,
                color = fg,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
