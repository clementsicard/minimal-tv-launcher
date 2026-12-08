package com.minimaltv.launcher.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.minimaltv.launcher.model.AppItem
import com.minimaltv.launcher.model.InputConnectionState
import com.minimaltv.launcher.model.TvInputItem
import com.minimaltv.launcher.ui.theme.TvOsColors
import com.minimaltv.launcher.ui.theme.tvSelectable

private val CardFocusSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMedium
)

private val FocusedBorderBrush = Brush.verticalGradient(
    listOf(TvOsColors.FocusBorderTop, TvOsColors.FocusBorderBottom)
)

private val UnfocusedBorderBrush = Brush.verticalGradient(
    listOf(TvOsColors.GlassBorderTop.copy(alpha = 0.24f), TvOsColors.GlassBorderBottom)
)

private val FocusedGlossBrush = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.16f), Color.Transparent, Color.Black.copy(alpha = 0.18f))
)

private val UnfocusedGlossBrush = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.05f), Color.Transparent, Color.Black.copy(alpha = 0.22f))
)

private val InputCardShape = RoundedCornerShape(18.dp)
private val AppCardShape = RoundedCornerShape(16.dp)

/**
 * Apple TV (tvOS)-inspired 16:9 favorite input card rendered with custom hardware artwork,
 * live signal indicator, and GPU-composited focus scaling (zero per-frame shadow re-blur).
 */
@Composable
fun InputDeviceCard(
    input: TvInputItem,
    onFocus: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 184.dp,
    cardHeight: Dp = 92.dp
) {
    var isFocused by remember { mutableStateOf(false) }

    val scaleState = animateFloatAsState(
        targetValue = if (isFocused) 1.08f else 1.0f,
        animationSpec = CardFocusSpring,
        label = "inputCardScale"
    )

    val device = input.deviceType
    val cardGradient = remember(device) {
        Brush.linearGradient(colors = listOf(device.cardGradientStart, device.cardGradientEnd))
    }

    val statusDotColor = when (input.connectionState) {
        InputConnectionState.CONNECTED -> TvOsColors.StatusConnected
        InputConnectionState.STANDBY -> TvOsColors.StatusStandby
        InputConnectionState.DISCONNECTED -> TvOsColors.StatusDisconnected
        InputConnectionState.UNKNOWN -> Color.White.copy(alpha = 0.35f)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(cardWidth)
            .zIndex(if (isFocused) 2f else 0f)
            .tvSelectable(
                onFocusChanged = { focused ->
                    isFocused = focused
                    if (focused) onFocus()
                },
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Box(
            modifier = Modifier
                .width(cardWidth)
                .height(cardHeight)
                .graphicsLayer {
                    val s = scaleState.value
                    scaleX = s
                    scaleY = s
                }
                .clip(InputCardShape)
                .background(cardGradient)
                .border(
                    width = if (isFocused) 2.dp else 1.dp,
                    brush = if (isFocused) FocusedBorderBrush else UnfocusedBorderBrush,
                    shape = InputCardShape
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (isFocused) FocusedGlossBrush else UnfocusedGlossBrush)
            )

            DeviceEmblemArtwork(
                deviceType = device,
                alpha = if (isFocused) 1f else 0.88f,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(width = 112.dp, height = 60.dp)
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(statusDotColor)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = input.displayName,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 13.5.sp
            ),
            color = if (isFocused) TvOsColors.TextPrimary else TvOsColors.TextSecondary.copy(alpha = 0.68f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
        )
    }
}

/**
 * Apple TV (tvOS)-inspired 16:9 app tile card optimized for 60fps Android TV GPU compositing.
 */
@Composable
fun AppTileCard(
    app: AppItem,
    onFocus: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 170.dp,
    cardHeight: Dp = 90.dp
) {
    var isFocused by remember { mutableStateOf(false) }

    val scaleState = animateFloatAsState(
        targetValue = if (isFocused) 1.08f else 1.0f,
        animationSpec = CardFocusSpring,
        label = "appCardScale"
    )

    val fallbackGradient = remember(app.packageName) {
        Brush.linearGradient(listOf(app.cardGradientStart, app.cardGradientEnd))
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(cardWidth)
            .zIndex(if (isFocused) 2f else 0f)
            .tvSelectable(
                onFocusChanged = { focused ->
                    isFocused = focused
                    if (focused) onFocus()
                },
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Box(
            modifier = Modifier
                .width(cardWidth)
                .height(cardHeight)
                .graphicsLayer {
                    val s = scaleState.value
                    scaleX = s
                    scaleY = s
                }
                .clip(AppCardShape)
                .background(fallbackGradient)
                .border(
                    width = if (isFocused) 2.dp else 1.dp,
                    brush = if (isFocused) FocusedBorderBrush else UnfocusedBorderBrush,
                    shape = AppCardShape
                )
        ) {
            if (app.banner != null) {
                Image(
                    bitmap = app.banner,
                    contentDescription = app.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (app.icon != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Image(
                        bitmap = app.icon,
                        contentDescription = app.label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
            } else {
                Text(
                    text = app.label.take(2).uppercase(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TvOsColors.TextPrimary,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            if (isFocused) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(FocusedGlossBrush)
                )
            }

            if (app.isPinned) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = "Pinned",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(9.dp))

        Text(
            text = app.label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = 13.sp
            ),
            color = if (isFocused) TvOsColors.TextPrimary else TvOsColors.TextSecondary.copy(alpha = 0.62f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
        )
    }
}
