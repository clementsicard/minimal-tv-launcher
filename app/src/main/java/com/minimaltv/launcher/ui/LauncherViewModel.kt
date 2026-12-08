package com.minimaltv.launcher.ui

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.minimaltv.launcher.data.AppRepository
import com.minimaltv.launcher.data.LauncherPreferences
import com.minimaltv.launcher.data.LauncherPrefsSnapshot
import com.minimaltv.launcher.data.RawInstalledApp
import com.minimaltv.launcher.data.TvInputRepository
import com.minimaltv.launcher.data.toAppItem
import com.minimaltv.launcher.model.AmbientTheme
import com.minimaltv.launcher.model.AppItem
import com.minimaltv.launcher.model.DeviceType
import com.minimaltv.launcher.model.HardwareTvInput
import com.minimaltv.launcher.model.SpotlightItem
import com.minimaltv.launcher.model.TvInputItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

sealed interface LauncherOverlay {
    data object None : LauncherOverlay
    data object AllApps : LauncherOverlay
    data object InputsManager : LauncherOverlay
    data class InputEditor(val inputId: String) : LauncherOverlay
    data class AppActions(val packageName: String) : LauncherOverlay
    data object Settings : LauncherOverlay
}

@Immutable
data class LauncherUiState(
    val favoriteInputs: List<TvInputItem> = emptyList(),
    val allInputs: List<TvInputItem> = emptyList(),
    val hasHardwareInputs: Boolean = false,
    val recentApps: List<AppItem> = emptyList(),
    val allApps: List<AppItem> = emptyList(),
    val ambientTheme: AmbientTheme = AmbientTheme.DYNAMIC,
    val liveInputsOnly: Boolean = true,
    val useDemoInputsWhenEmpty: Boolean = true,
    val use24HourClock: Boolean = true,
    val hasUsageStatsAccess: Boolean = false,
    val overlay: LauncherOverlay = LauncherOverlay.None,
    val toastMessage: String? = null,
    val isLoading: Boolean = true
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val tvInputRepo = TvInputRepository(application)
    private val appRepo = AppRepository(application)
    private val prefs = LauncherPreferences(application)

    private val rawAppsFlow = MutableStateFlow<List<RawInstalledApp>>(emptyList())
    private val systemUsageFlow = MutableStateFlow<Map<String, Long>>(emptyMap())
    private val hardwareInputsFlow = MutableStateFlow<List<HardwareTvInput>>(emptyList())
    private val usagePermissionFlow = MutableStateFlow(false)
    private val focusedKeyFlow = MutableStateFlow<String?>(null)
    private val overlayFlow = MutableStateFlow<LauncherOverlay>(LauncherOverlay.None)
    private val toastFlow = MutableStateFlow<String?>(null)
    private val loadedFlow = MutableStateFlow(false)

    private var latestPrefs = LauncherPrefsSnapshot()

    val uiState: StateFlow<LauncherUiState> = combine(
        hardwareInputsFlow,
        rawAppsFlow,
        systemUsageFlow,
        prefs.snapshotFlow,
        combine(
            overlayFlow,
            toastFlow,
            usagePermissionFlow,
            loadedFlow
        ) { overlay, toast, hasUsage, loaded ->
            UiMeta(overlay, toast, hasUsage, loaded)
        }
    ) { hwInputs, rawApps, sysUsage, prefSnapshot, meta ->
        latestPrefs = prefSnapshot

        val hasRealHardware = hwInputs.isNotEmpty()
        val effectiveRawInputs = when {
            hasRealHardware -> hwInputs
            prefSnapshot.useDemoInputsWhenEmpty -> tvInputRepo.demoInputs()
            else -> emptyList()
        }

        val hasAnyNamedOrConnectedHdmi = effectiveRawInputs.any { hw ->
            val cfg = prefSnapshot.inputConfigs[hw.id]
            hw.isHdmi && (
                !hw.cecLabel.isNullOrBlank() ||
                    hw.connectionState == com.minimaltv.launcher.model.InputConnectionState.CONNECTED ||
                    !cfg?.customLabel.isNullOrBlank()
                )
        }

        val allInputs = effectiveRawInputs.mapIndexed { index, hw ->
            val cfg = prefSnapshot.inputConfigs[hw.id]
            val inferredType = DeviceType.inferFromLabel(hw.cecLabel ?: hw.hardwareLabel)
            val deviceType = cfg?.let { DeviceType.fromNameOrDefault(it.deviceTypeName) } ?: inferredType

            val displayName = cfg?.customLabel?.takeIf { it.isNotBlank() }
                ?: if (deviceType != DeviceType.GENERIC_HDMI && hw.cecLabel?.equals("Console de jeux", ignoreCase = true) == true) {
                    deviceType.defaultLabel
                } else {
                    hw.cecLabel?.takeIf { it.isNotBlank() }
                        ?: if (deviceType != DeviceType.GENERIC_HDMI) deviceType.defaultLabel else "External Device"
                }

            val defaultFavorite = if (hasAnyNamedOrConnectedHdmi) {
                hw.isHdmi && (
                    !hw.cecLabel.isNullOrBlank() ||
                        hw.connectionState == com.minimaltv.launcher.model.InputConnectionState.CONNECTED
                    )
            } else {
                hw.isHdmi || hw.connectionState == com.minimaltv.launcher.model.InputConnectionState.CONNECTED
            }

            TvInputItem(
                id = hw.id,
                hardwareLabel = hw.hardwareLabel,
                cecLabel = hw.cecLabel,
                displayName = displayName,
                portBadge = hw.portBadge,
                deviceType = deviceType,
                connectionState = hw.connectionState,
                isFavorite = cfg?.isFavorite ?: defaultFavorite,
                sortOrder = cfg?.sortOrder ?: (deviceType.dockPriority * 100 + index),
                isDemo = hw.isDemo
            )
        }.sortedWith(
            compareBy<TvInputItem> { it.sortOrder }
                .thenBy { it.deviceType.dockPriority }
                .thenBy { it.displayName.lowercase() }
        )

        val favoriteInputs = allInputs.filter { input ->
            input.isFavorite && (
                !prefSnapshot.liveInputsOnly ||
                    input.connectionState == com.minimaltv.launcher.model.InputConnectionState.CONNECTED
                )
        }

        val pinnedSet = prefSnapshot.pinnedApps.toSet()
        val hiddenSet = prefSnapshot.hiddenApps

        val allApps = rawApps.map { raw ->
            val localTs = prefSnapshot.recentAppTimestamps[raw.packageName] ?: 0L
            val systemTs = sysUsage[raw.packageName] ?: 0L
            raw.toAppItem(
                lastUsedMillis = maxOf(localTs, systemTs),
                isPinned = raw.packageName in pinnedSet
            )
        }

        val pinnedRank = prefSnapshot.pinnedApps.withIndex().associate { it.value to it.index }
        val homeRank = AppRepository.HOME_APP_PACKAGES.withIndex().associate { it.value to it.index }
        val homeAllowed = AppRepository.HOME_APP_PACKAGES.toSet()

        // Show only the curated Home apps (YouTube, Stremio, Tuner, Netflix, Paramètres)
        // plus any app explicitly pinned by the user, unless hidden.
        val curatedHomeApps = allApps
            .filter { app ->
                app.packageName !in hiddenSet && (app.packageName in homeAllowed || app.isPinned)
            }
            .sortedWith(
                compareBy<AppItem> { homeRank[it.packageName] ?: (100 + (pinnedRank[it.packageName] ?: Int.MAX_VALUE)) }
                    .thenBy { it.label.lowercase() }
            )

        val recentApps = curatedHomeApps.ifEmpty {
            allApps.filterNot { it.packageName in hiddenSet }.take(5)
        }

        LauncherUiState(
            favoriteInputs = favoriteInputs,
            allInputs = allInputs,
            hasHardwareInputs = hasRealHardware,
            recentApps = recentApps,
            allApps = allApps,
            ambientTheme = prefSnapshot.ambientTheme,
            liveInputsOnly = prefSnapshot.liveInputsOnly,
            useDemoInputsWhenEmpty = prefSnapshot.useDemoInputsWhenEmpty,
            use24HourClock = prefSnapshot.use24HourClock,
            hasUsageStatsAccess = meta.hasUsage,
            overlay = meta.overlay,
            toastMessage = meta.toast,
            isLoading = !meta.loaded
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LauncherUiState()
    )

    /**
     * Decoupled from [uiState] so D-pad focus navigation never rebuilds input/app lists
     * or recomposes the Top Dock and Recent Apps rows.
     */
    val spotlight: StateFlow<SpotlightItem?> = combine(
        focusedKeyFlow,
        uiState.map { it.favoriteInputs to it.recentApps }.distinctUntilChanged()
    ) { focusedKey, (favoriteInputs, recentApps) ->
        resolveSpotlight(
            focusedKey = focusedKey,
            favoriteInputs = favoriteInputs,
            recentApps = recentApps
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    init {
        viewModelScope.launch {
            tvInputRepo.observeHardwareInputs().collect { inputs ->
                hardwareInputsFlow.value = inputs
            }
        }
        viewModelScope.launch {
            appRepo.observePackageChanges().collect {
                refreshAppsAndUsage()
            }
        }
    }

    fun onResume() {
        viewModelScope.launch {
            hardwareInputsFlow.value = tvInputRepo.getHardwareInputsNow()
            refreshUsageStatsOnly()
        }
    }

    private suspend fun refreshAppsAndUsage() {
        val loaded = appRepo.loadInstalledApps()
        rawAppsFlow.value = loaded
        refreshUsageStatsOnly()
        loadedFlow.value = true
    }

    private suspend fun refreshUsageStatsOnly() = withContext(Dispatchers.IO) {
        val hasAccess = appRepo.hasUsageStatsPermission()
        usagePermissionFlow.value = hasAccess
        if (hasAccess) {
            systemUsageFlow.value = appRepo.readSystemUsageTimestamps()
        }
    }

    fun onInputFocused(inputId: String) {
        focusedKeyFlow.value = "input:$inputId"
    }

    fun onAppFocused(packageName: String) {
        focusedKeyFlow.value = "app:$packageName"
    }

    fun launchInput(input: TvInputItem) {
        if (input.isDemo) {
            showToast("Preview input (${input.displayName}) — connect on a TV with HDMI ports to switch")
            return
        }
        val result = tvInputRepo.switchToInput(input.id)
        if (result.isFailure) {
            showToast("Couldn't switch to ${input.displayName} (${input.portBadge})")
        }
    }

    fun launchApp(app: AppItem) {
        viewModelScope.launch {
            prefs.recordAppLaunch(app.packageName)
        }
        overlayFlow.value = LauncherOverlay.None
        val result = appRepo.launchApp(app.packageName)
        if (result.isFailure) {
            showToast("Couldn't open ${app.label}")
        }
    }

    fun openOverlay(overlay: LauncherOverlay) {
        overlayFlow.value = overlay
    }

    fun closeOverlay() {
        val current = overlayFlow.value
        overlayFlow.value = when (current) {
            is LauncherOverlay.InputEditor -> LauncherOverlay.InputsManager
            else -> LauncherOverlay.None
        }
    }

    fun dismissAllOverlays() {
        overlayFlow.value = LauncherOverlay.None
    }

    fun saveInputCustomization(
        inputId: String,
        deviceType: DeviceType,
        customLabel: String?,
        isFavorite: Boolean
    ) {
        val currentItem = uiState.value.allInputs.firstOrNull { it.id == inputId }
        val sortOrder = currentItem?.sortOrder ?: uiState.value.allInputs.size
        viewModelScope.launch {
            prefs.saveInputConfig(
                inputId = inputId,
                deviceType = deviceType,
                customLabel = customLabel,
                isFavorite = isFavorite,
                sortOrder = sortOrder
            )
            showToast("Saved ${customLabel?.takeIf { it.isNotBlank() } ?: deviceType.defaultLabel}")
        }
    }

    fun toggleInputFavorite(input: TvInputItem) {
        viewModelScope.launch {
            prefs.saveInputConfig(
                inputId = input.id,
                deviceType = input.deviceType,
                customLabel = latestPrefs.inputConfigs[input.id]?.customLabel,
                isFavorite = !input.isFavorite,
                sortOrder = input.sortOrder
            )
        }
    }

    fun moveInputOrder(inputId: String, delta: Int) {
        val list = uiState.value.allInputs.toMutableList()
        val index = list.indexOfFirst { it.id == inputId }
        if (index == -1) return
        val target = (index + delta).coerceIn(0, list.lastIndex)
        if (target == index) return
        val moved = list.removeAt(index)
        list.add(target, moved)

        val existingConfigs = list.associate { item ->
            item.id to (latestPrefs.inputConfigs[item.id] ?: com.minimaltv.launcher.model.TvInputConfig(
                inputId = item.id,
                deviceTypeName = item.deviceType.name,
                customLabel = item.displayName.takeIf { it != item.hardwareLabel && it != item.cecLabel },
                isFavorite = item.isFavorite,
                sortOrder = item.sortOrder
            ))
        }

        viewModelScope.launch {
            prefs.updateInputOrders(list.map { it.id }, existingConfigs)
        }
    }

    fun togglePinApp(packageName: String) {
        viewModelScope.launch {
            prefs.togglePinApp(packageName)
        }
    }

    fun hideAppFromRecents(packageName: String) {
        viewModelScope.launch {
            prefs.hideAppFromRecents(packageName)
            overlayFlow.value = LauncherOverlay.None
            showToast("Removed from Recent Apps")
        }
    }

    fun openAppInfo(packageName: String) {
        overlayFlow.value = LauncherOverlay.None
        if (appRepo.openAppInfo(packageName).isFailure) {
            showToast("App info unavailable")
        }
    }

    fun openSystemSettings() {
        if (appRepo.openSystemSettings().isFailure) {
            showToast("System settings unavailable")
        }
    }

    fun openUsageAccessSettings() {
        if (appRepo.openUsageAccessSettings().isFailure) {
            showToast("Grant via ADB: adb shell appops set com.minimaltv.launcher android:get_usage_stats allow")
        }
    }

    fun setAmbientTheme(theme: AmbientTheme) {
        viewModelScope.launch {
            prefs.setAmbientTheme(theme)
        }
    }

    fun setLiveInputsOnly(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setLiveInputsOnly(enabled)
        }
    }

    fun setUseDemoInputsWhenEmpty(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setUseDemoInputsWhenEmpty(enabled)
        }
    }

    fun setUse24HourClock(use24h: Boolean) {
        viewModelScope.launch {
            prefs.setUse24HourClock(use24h)
        }
    }

    fun showToast(message: String) {
        toastFlow.value = message
        viewModelScope.launch {
            delay(3_200)
            if (toastFlow.value == message) {
                toastFlow.value = null
            }
        }
    }

    private fun resolveSpotlight(
        focusedKey: String?,
        favoriteInputs: List<TvInputItem>,
        recentApps: List<AppItem>
    ): SpotlightItem? {
        if (focusedKey != null) {
            when {
                focusedKey.startsWith("input:") -> {
                    val id = focusedKey.removePrefix("input:")
                    favoriteInputs.firstOrNull { it.id == id }?.let {
                        return SpotlightItem.Input(it)
                    }
                }
                focusedKey.startsWith("app:") -> {
                    val pkg = focusedKey.removePrefix("app:")
                    recentApps.firstOrNull { it.packageName == pkg }?.let {
                        return SpotlightItem.App(it, formatRecency(it.lastUsedMillis))
                    }
                }
            }
        }
        // Default initial spotlight: first favorite input, or first recent app
        favoriteInputs.firstOrNull()?.let { return SpotlightItem.Input(it) }
        recentApps.firstOrNull()?.let { return SpotlightItem.App(it, formatRecency(it.lastUsedMillis)) }
        return null
    }

    private fun formatRecency(lastUsedMillis: Long): String {
        if (lastUsedMillis <= 0L) return "Ready to launch"
        val delta = (System.currentTimeMillis() - lastUsedMillis).coerceAtLeast(0L)
        return when {
            delta < TimeUnit.MINUTES.toMillis(2) -> "Used just now"
            delta < TimeUnit.HOURS.toMillis(1) -> "Used ${TimeUnit.MILLISECONDS.toMinutes(delta)}m ago"
            delta < TimeUnit.DAYS.toMillis(1) -> "Used ${TimeUnit.MILLISECONDS.toHours(delta)}h ago"
            delta < TimeUnit.DAYS.toMillis(2) -> "Used yesterday"
            else -> "Used ${TimeUnit.MILLISECONDS.toDays(delta)}d ago"
        }
    }

    private data class UiMeta(
        val overlay: LauncherOverlay,
        val toast: String?,
        val hasUsage: Boolean,
        val loaded: Boolean
    )
}
