package com.minimaltv.launcher.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.minimaltv.launcher.model.AmbientTheme
import com.minimaltv.launcher.model.DeviceType
import com.minimaltv.launcher.model.TvInputConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "minimal_tv_launcher_prefs")

data class LauncherPrefsSnapshot(
    val inputConfigs: Map<String, TvInputConfig> = emptyMap(),
    val recentAppTimestamps: Map<String, Long> = emptyMap(),
    val pinnedApps: List<String> = emptyList(),
    val hiddenApps: Set<String> = emptySet(),
    val ambientTheme: AmbientTheme = AmbientTheme.DYNAMIC,
    val liveInputsOnly: Boolean = true,
    val useDemoInputsWhenEmpty: Boolean = true,
    val use24HourClock: Boolean = true
)

class LauncherPreferences(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val INPUT_CONFIGS = stringPreferencesKey("input_configs_json")
        val RECENT_APPS = stringPreferencesKey("recent_apps_json")
        val PINNED_APPS = stringPreferencesKey("pinned_apps_json")
        val HIDDEN_APPS = stringPreferencesKey("hidden_apps_json")
        val AMBIENT_THEME = stringPreferencesKey("ambient_theme")
        val LIVE_INPUTS_ONLY = booleanPreferencesKey("live_inputs_only")
        val USE_DEMO_INPUTS = booleanPreferencesKey("use_demo_inputs_when_empty")
        val USE_24H_CLOCK = booleanPreferencesKey("use_24h_clock")
    }

    val snapshotFlow: Flow<LauncherPrefsSnapshot> = context.dataStore.data.map { prefs ->
        val inputConfigs = prefs[Keys.INPUT_CONFIGS]?.let { raw ->
            runCatching { json.decodeFromString<Map<String, TvInputConfig>>(raw) }.getOrNull()
        } ?: emptyMap()

        val recentApps = prefs[Keys.RECENT_APPS]?.let { raw ->
            runCatching { json.decodeFromString<Map<String, Long>>(raw) }.getOrNull()
        } ?: emptyMap()

        val pinnedApps = prefs[Keys.PINNED_APPS]?.let { raw ->
            runCatching { json.decodeFromString<List<String>>(raw) }.getOrNull()
        } ?: emptyList()

        val hiddenApps = prefs[Keys.HIDDEN_APPS]?.let { raw ->
            runCatching { json.decodeFromString<Set<String>>(raw) }.getOrNull()
        } ?: emptySet()

        LauncherPrefsSnapshot(
            inputConfigs = inputConfigs,
            recentAppTimestamps = recentApps,
            pinnedApps = pinnedApps,
            hiddenApps = hiddenApps,
            ambientTheme = AmbientTheme.fromName(prefs[Keys.AMBIENT_THEME]),
            liveInputsOnly = prefs[Keys.LIVE_INPUTS_ONLY] ?: true,
            useDemoInputsWhenEmpty = prefs[Keys.USE_DEMO_INPUTS] ?: true,
            use24HourClock = prefs[Keys.USE_24H_CLOCK] ?: true
        )
    }

    suspend fun saveInputConfig(
        inputId: String,
        deviceType: DeviceType,
        customLabel: String?,
        isFavorite: Boolean,
        sortOrder: Int
    ) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.INPUT_CONFIGS]?.let {
                runCatching { json.decodeFromString<Map<String, TvInputConfig>>(it) }.getOrNull()
            }?.toMutableMap() ?: mutableMapOf()

            current[inputId] = TvInputConfig(
                inputId = inputId,
                deviceTypeName = deviceType.name,
                customLabel = customLabel?.takeIf { it.isNotBlank() },
                isFavorite = isFavorite,
                sortOrder = sortOrder
            )
            prefs[Keys.INPUT_CONFIGS] = json.encodeToString(current)
        }
    }

    suspend fun updateInputOrders(orderedIds: List<String>, existingConfigs: Map<String, TvInputConfig>) {
        context.dataStore.edit { prefs ->
            val current = existingConfigs.toMutableMap()
            orderedIds.forEachIndexed { index, id ->
                val prev = current[id] ?: TvInputConfig(inputId = id)
                current[id] = prev.copy(sortOrder = index)
            }
            prefs[Keys.INPUT_CONFIGS] = json.encodeToString(current)
        }
    }

    suspend fun recordAppLaunch(packageName: String, timestamp: Long = System.currentTimeMillis()) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_APPS]?.let {
                runCatching { json.decodeFromString<Map<String, Long>>(it) }.getOrNull()
            }?.toMutableMap() ?: mutableMapOf()

            current[packageName] = timestamp
            // Keep at most 40 recent timestamps
            val trimmed = current.entries
                .sortedByDescending { it.value }
                .take(40)
                .associate { it.key to it.value }
            prefs[Keys.RECENT_APPS] = json.encodeToString(trimmed)

            // Un-hide if user explicitly launched from All Apps
            val hidden = prefs[Keys.HIDDEN_APPS]?.let {
                runCatching { json.decodeFromString<Set<String>>(it) }.getOrNull()
            }?.toMutableSet()
            if (hidden != null && hidden.remove(packageName)) {
                prefs[Keys.HIDDEN_APPS] = json.encodeToString(hidden)
            }
        }
    }

    suspend fun togglePinApp(packageName: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_APPS]?.let {
                runCatching { json.decodeFromString<List<String>>(it) }.getOrNull()
            }?.toMutableList() ?: mutableListOf()

            if (current.contains(packageName)) {
                current.remove(packageName)
            } else {
                current.add(0, packageName)
            }
            prefs[Keys.PINNED_APPS] = json.encodeToString(current)
        }
    }

    suspend fun hideAppFromRecents(packageName: String) {
        context.dataStore.edit { prefs ->
            val hidden = prefs[Keys.HIDDEN_APPS]?.let {
                runCatching { json.decodeFromString<Set<String>>(it) }.getOrNull()
            }?.toMutableSet() ?: mutableSetOf()
            hidden.add(packageName)
            prefs[Keys.HIDDEN_APPS] = json.encodeToString(hidden)

            val pinned = prefs[Keys.PINNED_APPS]?.let {
                runCatching { json.decodeFromString<List<String>>(it) }.getOrNull()
            }?.toMutableList() ?: mutableListOf()
            if (pinned.remove(packageName)) {
                prefs[Keys.PINNED_APPS] = json.encodeToString(pinned)
            }
        }
    }

    suspend fun setAmbientTheme(theme: AmbientTheme) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AMBIENT_THEME] = theme.name
        }
    }

    suspend fun setLiveInputsOnly(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LIVE_INPUTS_ONLY] = enabled
        }
    }

    suspend fun setUseDemoInputsWhenEmpty(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USE_DEMO_INPUTS] = enabled
        }
    }

    suspend fun setUse24HourClock(use24h: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USE_24H_CLOCK] = use24h
        }
    }
}
