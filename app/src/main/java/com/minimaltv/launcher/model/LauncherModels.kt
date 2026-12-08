package com.minimaltv.launcher.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.serialization.Serializable

enum class InputConnectionState(val label: String) {
    CONNECTED("Connected"),
    STANDBY("Standby"),
    DISCONNECTED("No Signal"),
    UNKNOWN("Ready")
}

@Serializable
data class TvInputConfig(
    val inputId: String,
    val deviceTypeName: String = DeviceType.GENERIC_HDMI.name,
    val customLabel: String? = null,
    val isFavorite: Boolean = true,
    val sortOrder: Int = 0
)

data class HardwareTvInput(
    val id: String,
    val hardwareLabel: String,
    val cecLabel: String?,
    val portBadge: String,
    val connectionState: InputConnectionState,
    val isHdmi: Boolean = true,
    val isDemo: Boolean = false
)

@Immutable
data class TvInputItem(
    val id: String,
    val hardwareLabel: String,
    val cecLabel: String?,
    val displayName: String,
    val portBadge: String,
    val deviceType: DeviceType,
    val connectionState: InputConnectionState,
    val isFavorite: Boolean,
    val sortOrder: Int,
    val isDemo: Boolean = false
)

@Immutable
data class AppItem(
    val packageName: String,
    val activityName: String,
    val label: String,
    val banner: ImageBitmap?,
    val icon: ImageBitmap?,
    val accentColor: Color,
    val cardGradientStart: Color,
    val cardGradientEnd: Color,
    val lastUsedMillis: Long,
    val isPinned: Boolean,
    val isLeanback: Boolean
)

enum class AmbientTheme(
    val displayName: String,
    val description: String,
    val baseTop: Color,
    val baseBottom: Color,
    val fixedGlow: Color?
) {
    DYNAMIC(
        displayName = "Dynamic Ambient",
        description = "Atmosphere gently shifts to match the focused device or app",
        baseTop = Color(0xFF0C111C),
        baseBottom = Color(0xFF07090E),
        fixedGlow = null
    ),
    OBSIDIAN(
        displayName = "Obsidian Night",
        description = "Minimalist deep charcoal with quiet silver highlights",
        baseTop = Color(0xFF0E1015),
        baseBottom = Color(0xFF06070A),
        fixedGlow = Color(0xFF273043)
    ),
    MIDNIGHT_AURORA(
        displayName = "Midnight Aurora",
        description = "Deep indigo cinema glow inspired by tvOS dark mode",
        baseTop = Color(0xFF0C1426),
        baseBottom = Color(0xFF060911),
        fixedGlow = Color(0xFF1E3A8A)
    ),
    WARM_GRAPHITE(
        displayName = "Warm Graphite",
        description = "Subtle anodized titanium with a warm studio undertone",
        baseTop = Color(0xFF171514),
        baseBottom = Color(0xFF0A0909),
        fixedGlow = Color(0xFF44372E)
    );

    companion object {
        fun fromName(name: String?): AmbientTheme {
            return entries.firstOrNull { it.name == name } ?: DYNAMIC
        }
    }
}

@Immutable
sealed interface SpotlightItem {
    val title: String
    val eyebrow: String
    val subtitle: String
    val ambientGlow: Color

    data class Input(val item: TvInputItem) : SpotlightItem {
        override val title: String = item.displayName
        override val eyebrow: String = buildString {
            append(item.deviceType.subtitle.uppercase())
            append("  ·  ")
            append(if (item.isDemo) "PREVIEW" else item.connectionState.label.uppercase())
        }
        override val subtitle: String = "Press OK to switch  ·  Hold OK to customize"
        override val ambientGlow: Color = item.deviceType.ambientGlow
    }

    data class App(val item: AppItem, val recencyText: String) : SpotlightItem {
        override val title: String = item.label
        override val eyebrow: String = "APP"
        override val subtitle: String = "$recencyText  ·  Hold OK for options"
        override val ambientGlow: Color = item.accentColor
    }
}
