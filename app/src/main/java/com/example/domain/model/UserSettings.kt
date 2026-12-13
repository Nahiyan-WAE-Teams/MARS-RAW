package com.example.domain.model

enum class ImageQualityPreference(val label: String, val description: String) {
    DATA_SAVER("Data Saver", "Loads compact thumbnails first to conserve mobile data"),
    BALANCED("Balanced", "Medium resolution previews in galleries, full-res on demand"),
    HIGH("High Resolution", "Large previews in galleries and immediate full-res inspection")
}

enum class ThemePreference(val label: String) {
    OBSIDIAN_DARK("Obsidian Dark"),
    HIGH_CONTRAST_DARK("High-Contrast Dark"),
    DAYLIGHT_LAB("Daylight Lab"),
    SYSTEM("System Default")
}

data class UserSettings(
    val imageQuality: ImageQualityPreference = ImageQualityPreference.BALANCED,
    val wifiOnlyDownloads: Boolean = false,
    val themePreference: ThemePreference = ThemePreference.OBSIDIAN_DARK,
    val autoRefreshHome: Boolean = true,
    val maxDiskCacheMb: Int = 250
)

data class SourceEndpointStatus(
    val id: String,
    val name: String,
    val endpointHost: String,
    val isAvailable: Boolean,
    val latencyMs: Long?,
    val note: String
)
