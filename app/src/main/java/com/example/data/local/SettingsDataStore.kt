package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ImageQualityPreference
import com.example.domain.model.ThemePreference
import com.example.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mars_raw_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val IMAGE_QUALITY = stringPreferencesKey("image_quality")
        val WIFI_ONLY_DOWNLOADS = booleanPreferencesKey("wifi_only_downloads")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val AUTO_REFRESH_HOME = booleanPreferencesKey("auto_refresh_home")
        val MAX_DISK_CACHE_MB = intPreferencesKey("max_disk_cache_mb")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            imageQuality = prefs[Keys.IMAGE_QUALITY]
                ?.let { runCatching { ImageQualityPreference.valueOf(it) }.getOrNull() }
                ?: ImageQualityPreference.BALANCED,
            wifiOnlyDownloads = prefs[Keys.WIFI_ONLY_DOWNLOADS] ?: false,
            themePreference = prefs[Keys.THEME_PREFERENCE]
                ?.let { runCatching { ThemePreference.valueOf(it) }.getOrNull() }
                ?: ThemePreference.OBSIDIAN_DARK,
            autoRefreshHome = prefs[Keys.AUTO_REFRESH_HOME] ?: true,
            maxDiskCacheMb = prefs[Keys.MAX_DISK_CACHE_MB] ?: 250
        )
    }

    suspend fun setImageQuality(quality: ImageQualityPreference) {
        context.dataStore.edit { it[Keys.IMAGE_QUALITY] = quality.name }
    }

    suspend fun setWifiOnlyDownloads(wifiOnly: Boolean) {
        context.dataStore.edit { it[Keys.WIFI_ONLY_DOWNLOADS] = wifiOnly }
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.dataStore.edit { it[Keys.THEME_PREFERENCE] = theme.name }
    }

    suspend fun setAutoRefreshHome(autoRefresh: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_REFRESH_HOME] = autoRefresh }
    }

    suspend fun setMaxDiskCacheMb(mb: Int) {
        context.dataStore.edit { it[Keys.MAX_DISK_CACHE_MB] = mb.coerceIn(50, 1000) }
    }
}
