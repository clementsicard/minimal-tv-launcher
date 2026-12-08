package com.minimaltv.launcher.ui.theme

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object TvOsColors {
    val Background = Color(0xFF07090E)
    val SurfaceDark = Color(0xFF101520)
    val GlassFill = Color(0x17FFFFFF)
    val GlassFillStrong = Color(0x24FFFFFF)
    val GlassSheet = Color(0xEE111622)
    val GlassBorderTop = Color(0x45FFFFFF)
    val GlassBorderBottom = Color(0x12FFFFFF)
    val FocusBorderTop = Color(0xE6FFFFFF)
    val FocusBorderBottom = Color(0x55FFFFFF)
    val TextPrimary = Color(0xFFF5F7FA)
    val TextSecondary = Color(0xB8D0DAE8)
    val TextMuted = Color(0x78A8B6CC)
    val StatusConnected = Color(0xFF34D399)
    val StatusStandby = Color(0xFFFBBF24)
    val StatusDisconnected = Color(0x5594A3B8)
}

private val TvDarkColorScheme = darkColorScheme(
    primary = Color(0xFFF5F7FA),
    onPrimary = Color(0xFF0A0D14),
    secondary = Color(0xFF94A3B8),
    background = TvOsColors.Background,
    surface = TvOsColors.SurfaceDark,
    onBackground = TvOsColors.TextPrimary,
    onSurface = TvOsColors.TextPrimary
)

private val TvOsTypography = Typography(
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 36.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.7).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.3.sp
    )
)

@Composable
fun MinimalTvTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TvDarkColorScheme,
        typography = TvOsTypography,
        content = content
    )
}

/**
 * TV remote-friendly clickable + focusable modifier:
 * - Handles D-pad Center / Enter short press via [onClick]
 * - Handles long-press D-pad Center / Enter AND hardware Menu button via [onLongClick]
 * - Disables clunky Material ripple so custom tvOS glass elevation shines cleanly
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.tvSelectable(
    onFocusChanged: (Boolean) -> Unit = {},
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    var consumedLongPress by remember { mutableStateOf(false) }

    this
        .onFocusChanged { state -> onFocusChanged(state.isFocused) }
        .onPreviewKeyEvent { keyEvent ->
            if (onLongClick == null) return@onPreviewKeyEvent false

            val isSelectKey = keyEvent.key == Key.DirectionCenter ||
                keyEvent.key == Key.Enter ||
                keyEvent.key == Key.NumPadEnter

            when {
                keyEvent.type == KeyEventType.KeyUp && keyEvent.key == Key.Menu -> {
                    onLongClick()
                    true
                }
                isSelectKey && keyEvent.type == KeyEventType.KeyDown -> {
                    if (keyEvent.nativeKeyEvent.repeatCount == 0) {
                        consumedLongPress = false
                        false
                    } else if (!consumedLongPress &&
                        (keyEvent.nativeKeyEvent.isLongPress || keyEvent.nativeKeyEvent.repeatCount >= 4)
                    ) {
                        consumedLongPress = true
                        onLongClick()
                        true
                    } else {
                        consumedLongPress
                    }
                }
                isSelectKey && keyEvent.type == KeyEventType.KeyUp && consumedLongPress -> {
                    consumedLongPress = false
                    true
                }
                else -> false
            }
        }
        .combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick,
            onLongClick = onLongClick
        )
}
