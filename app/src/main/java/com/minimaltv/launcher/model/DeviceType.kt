package com.minimaltv.launcher.model

import androidx.compose.ui.graphics.Color

/**
 * Curated hardware device profiles for TV HDMI inputs.
 * Each profile supplies bespoke tvOS color grading, ambient Top Shelf tinting,
 * vector emblem styling, and HDMI-CEC auto-detection keywords.
 */
enum class DeviceType(
    val defaultLabel: String,
    val subtitle: String,
    val dockPriority: Int,
    val accentColor: Color,
    val cardGradientStart: Color,
    val cardGradientEnd: Color,
    val ambientGlow: Color,
    val cecKeywords: List<String>
) {
    APPLE_TV(
        defaultLabel = "Apple TV",
        subtitle = "Apple TV",
        dockPriority = 0,
        accentColor = Color(0xFFE2E8F0),
        cardGradientStart = Color(0xFF1F2430),
        cardGradientEnd = Color(0xFF0C0E14),
        ambientGlow = Color(0xFF64748B),
        cecKeywords = listOf("apple tv", "appletv", "apple")
    ),
    XBOX(
        defaultLabel = "Xbox",
        subtitle = "Xbox Console",
        dockPriority = 0,
        accentColor = Color(0xFF22C55E),
        cardGradientStart = Color(0xFF0E2B17),
        cardGradientEnd = Color(0xFF08140D),
        ambientGlow = Color(0xFF16A34A),
        cecKeywords = listOf("xbox", "console de jeux")
    ),
    PLAYSTATION_5(
        defaultLabel = "PlayStation 5",
        subtitle = "Gaming Console",
        dockPriority = 0,
        accentColor = Color(0xFF4D8DFF),
        cardGradientStart = Color(0xFF102247),
        cardGradientEnd = Color(0xFF091021),
        ambientGlow = Color(0xFF1D4ED8),
        cecKeywords = listOf("playstation", "ps5", "ps4", "ps3", "sony interactive")
    ),
    NINTENDO_SWITCH(
        defaultLabel = "Nintendo Switch",
        subtitle = "Gaming Console",
        dockPriority = 0,
        accentColor = Color(0xFFFF4D5A),
        cardGradientStart = Color(0xFF2B1218),
        cardGradientEnd = Color(0xFF111521),
        ambientGlow = Color(0xFFDC2626),
        cecKeywords = listOf("switch", "nintendo")
    ),
    GAME_CONSOLE(
        defaultLabel = "Game Console",
        subtitle = "Gaming Console",
        dockPriority = 0,
        accentColor = Color(0xFF818CF8),
        cardGradientStart = Color(0xFF1A1B3A),
        cardGradientEnd = Color(0xFF0B0D1C),
        ambientGlow = Color(0xFF4F46E5),
        cecKeywords = listOf("console", "jeux", "gaming", "gamepad", "steam deck")
    ),
    RETRO_CONSOLE(
        defaultLabel = "Retro Console",
        subtitle = "Gaming Console",
        dockPriority = 1,
        accentColor = Color(0xFFF472B6),
        cardGradientStart = Color(0xFF291426),
        cardGradientEnd = Color(0xFF120B13),
        ambientGlow = Color(0xFFBE185D),
        cecKeywords = listOf("retro", "mister", "analogue", "snes", "nes", "sega", "gamecube", "wii")
    ),
    PC_MAC(
        defaultLabel = "Mac / PC",
        subtitle = "Desktop & HTPC",
        dockPriority = 2,
        accentColor = Color(0xFF60A5FA),
        cardGradientStart = Color(0xFF1A2230),
        cardGradientEnd = Color(0xFF0C1018),
        ambientGlow = Color(0xFF2563EB),
        cecKeywords = listOf("mac", "pc", "htpc", "steam", "windows", "linux", "computer", "nvidia")
    ),
    STREAMING_STICK(
        defaultLabel = "Streaming",
        subtitle = "Media Player",
        dockPriority = 3,
        accentColor = Color(0xFF2DD4BF),
        cardGradientStart = Color(0xFF10292A),
        cardGradientEnd = Color(0xFF091416),
        ambientGlow = Color(0xFF0F766E),
        cecKeywords = listOf("chromecast", "shield", "fire tv", "roku", "mi box", "google tv")
    ),
    CABLE_IPTV(
        defaultLabel = "TV Box",
        subtitle = "Cable & IPTV",
        dockPriority = 4,
        accentColor = Color(0xFFA78BFA),
        cardGradientStart = Color(0xFF1E1833),
        cardGradientEnd = Color(0xFF0D0B17),
        ambientGlow = Color(0xFF6D28D9),
        cecKeywords = listOf(
            "cable", "iptv", "tuner", "freebox", "livebox", "bbox", "sfr",
            "canal", "sky", "satellite", "set-top", "stb", "dvb", "tv box"
        )
    ),
    BLURAY(
        defaultLabel = "Blu-ray 4K",
        subtitle = "Optical Player",
        dockPriority = 5,
        accentColor = Color(0xFF38BDF8),
        cardGradientStart = Color(0xFF0E2438),
        cardGradientEnd = Color(0xFF08111B),
        ambientGlow = Color(0xFF0284C7),
        cecKeywords = listOf("blu-ray", "bluray", "bd player", "dvd", "panasonic", "oppo")
    ),
    GENERIC_HDMI(
        defaultLabel = "External Device",
        subtitle = "External Device",
        dockPriority = 6,
        accentColor = Color(0xFF94A3B8),
        cardGradientStart = Color(0xFF1C2029),
        cardGradientEnd = Color(0xFF0D1017),
        ambientGlow = Color(0xFF334155),
        cecKeywords = emptyList()
    ),
    SOUNDBAR_AVR(
        defaultLabel = "Audio / AVR",
        subtitle = "Home Cinema",
        dockPriority = 7,
        accentColor = Color(0xFFF59E0B),
        cardGradientStart = Color(0xFF281F12),
        cardGradientEnd = Color(0xFF120F0B),
        ambientGlow = Color(0xFFB45309),
        cecKeywords = listOf(
            "sonos", "denon", "marantz", "yamaha", "onkyo", "bose",
            "soundbar", "avr", "receiver", "earc", "arc", "audio"
        )
    );

    companion object {
        fun fromNameOrDefault(name: String?): DeviceType {
            if (name == null) return GENERIC_HDMI
            return entries.firstOrNull { it.name == name } ?: GENERIC_HDMI
        }

        fun inferFromLabel(rawLabel: String?): DeviceType {
            if (rawLabel.isNullOrBlank()) return GENERIC_HDMI
            val lower = rawLabel.lowercase()
            return entries.firstOrNull { type ->
                type.cecKeywords.any { kw -> lower.contains(kw) }
            } ?: GENERIC_HDMI
        }
    }
}
