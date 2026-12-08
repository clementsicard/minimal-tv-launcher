package com.minimaltv.launcher.data

import android.content.Context
import android.content.Intent
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.minimaltv.launcher.model.HardwareTvInput
import com.minimaltv.launcher.model.InputConnectionState
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Discovers real hardware HDMI / AV passthrough inputs on built-in Android TV / Google TV sets
 * via [TvInputManager], tracks live HDMI connection state, merges HDMI-CEC device labels,
 * and launches passthrough inputs cleanly.
 */
class TvInputRepository(private val context: Context) {

    private val tvInputManager: TvInputManager? =
        context.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager

    fun observeHardwareInputs(): Flow<List<HardwareTvInput>> = callbackFlow {
        val manager = tvInputManager
        if (manager == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        fun emitCurrent() {
            trySend(readHardwareInputs(manager))
        }

        val callback = object : TvInputManager.TvInputCallback() {
            override fun onInputStateChanged(inputId: String, state: Int) {
                emitCurrent()
            }

            override fun onInputAdded(inputId: String) {
                emitCurrent()
            }

            override fun onInputRemoved(inputId: String) {
                emitCurrent()
            }

            override fun onTvInputInfoUpdated(inputInfo: TvInputInfo) {
                emitCurrent()
            }
        }

        emitCurrent()
        manager.registerCallback(callback, Handler(Looper.getMainLooper()))

        awaitClose {
            manager.unregisterCallback(callback)
        }
    }

    fun getHardwareInputsNow(): List<HardwareTvInput> {
        val manager = tvInputManager ?: return emptyList()
        return readHardwareInputs(manager)
    }

    private fun readHardwareInputs(manager: TvInputManager): List<HardwareTvInput> {
        val allInputs = runCatching { manager.tvInputList }.getOrDefault(emptyList())
        val passthroughInputs = allInputs.filter { it.isPassthroughInput }

        // Child CEC inputs often reference their physical parent HDMI port via parentId.
        val childrenByParent = passthroughInputs
            .filter { !it.parentId.isNullOrBlank() }
            .groupBy { it.parentId!! }

        // Physical ports have parentId == null (or if a TV only exposes flat inputs, all of them).
        val physicalPorts = passthroughInputs
            .filter { it.parentId.isNullOrBlank() }
            .ifEmpty { passthroughInputs }
            .filter { info ->
                // Filter out hidden internal system inputs where possible
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    !info.isHidden(context)
                } else {
                    true
                }
            }

        return physicalPorts
            .sortedWith(compareBy<TvInputInfo> { typePriority(it.type) }.thenBy {
                it.loadLabel(context)?.toString().orEmpty()
            })
            .mapIndexed { idx, info ->
                val rawLabel = info.loadLabel(context)?.toString()?.trim().orEmpty()
                    .ifBlank { fallbackLabelForType(info.type, idx + 1) }

                val ownCustomLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    info.loadCustomLabel(context)?.toString()?.trim()?.takeIf { it.isNotBlank() && it != rawLabel }
                } else {
                    null
                }

                // Prefer an active HDMI-CEC child label if present on this port
                val cecChild = childrenByParent[info.id]?.firstOrNull()
                val cecChildLabel = cecChild?.let { child ->
                    val custom = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        child.loadCustomLabel(context)?.toString()?.trim()
                    } else null
                    (custom ?: child.loadLabel(context)?.toString()?.trim())
                        ?.takeIf { it.isNotBlank() && it != rawLabel }
                }

                val effectiveCecLabel = cecChildLabel ?: ownCustomLabel
                val state = resolveConnectionState(manager, info.id, cecChild?.id)

                HardwareTvInput(
                    id = info.id,
                    hardwareLabel = rawLabel,
                    cecLabel = effectiveCecLabel,
                    portBadge = formatPortBadge(rawLabel, info.type, idx + 1),
                    connectionState = state,
                    isHdmi = info.type == TvInputInfo.TYPE_HDMI,
                    isDemo = false
                )
            }
    }

    private fun resolveConnectionState(
        manager: TvInputManager,
        portId: String,
        cecChildId: String?
    ): InputConnectionState {
        val primaryState = runCatching { manager.getInputState(portId) }.getOrNull()
        val childState = cecChildId?.let { runCatching { manager.getInputState(it) }.getOrNull() }

        val effective = when {
            primaryState == TvInputManager.INPUT_STATE_CONNECTED ||
                childState == TvInputManager.INPUT_STATE_CONNECTED -> TvInputManager.INPUT_STATE_CONNECTED
            primaryState == TvInputManager.INPUT_STATE_CONNECTED_STANDBY ||
                childState == TvInputManager.INPUT_STATE_CONNECTED_STANDBY -> TvInputManager.INPUT_STATE_CONNECTED_STANDBY
            primaryState == TvInputManager.INPUT_STATE_DISCONNECTED -> TvInputManager.INPUT_STATE_DISCONNECTED
            else -> null
        }

        return when (effective) {
            TvInputManager.INPUT_STATE_CONNECTED -> InputConnectionState.CONNECTED
            TvInputManager.INPUT_STATE_CONNECTED_STANDBY -> InputConnectionState.STANDBY
            TvInputManager.INPUT_STATE_DISCONNECTED -> InputConnectionState.DISCONNECTED
            else -> InputConnectionState.UNKNOWN
        }
    }

    fun switchToInput(inputId: String): Result<Unit> {
        return runCatching {
            val uri = TvContract.buildChannelUriForPassthroughInput(inputId)
            val viewIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            if (viewIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(viewIntent)
                return@runCatching
            }

            // Fallback for OEM TVs that expect Live TV with explicit input extra
            val fallbackIntent = Intent(Intent.ACTION_VIEW).apply {
                data = uri
                putExtra("input_id", inputId)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallbackIntent)
        }
    }

    fun demoInputs(): List<HardwareTvInput> = listOf(
        HardwareTvInput(
            id = "demo://hdmi/1",
            hardwareLabel = "HDMI 1",
            cecLabel = "PlayStation 5",
            portBadge = "HDMI 1",
            connectionState = InputConnectionState.CONNECTED,
            isDemo = true
        ),
        HardwareTvInput(
            id = "demo://hdmi/2",
            hardwareLabel = "HDMI 2",
            cecLabel = "Nintendo Switch",
            portBadge = "HDMI 2",
            connectionState = InputConnectionState.STANDBY,
            isDemo = true
        ),
        HardwareTvInput(
            id = "demo://hdmi/3",
            hardwareLabel = "HDMI 3",
            cecLabel = "Apple TV",
            portBadge = "HDMI 3",
            connectionState = InputConnectionState.CONNECTED,
            isDemo = true
        ),
        HardwareTvInput(
            id = "demo://hdmi/4",
            hardwareLabel = "HDMI 4",
            cecLabel = "Mac / PC",
            portBadge = "HDMI 4",
            connectionState = InputConnectionState.DISCONNECTED,
            isDemo = true
        )
    )

    private fun typePriority(type: Int): Int = when (type) {
        TvInputInfo.TYPE_HDMI -> 0
        TvInputInfo.TYPE_DISPLAY_PORT -> 1
        TvInputInfo.TYPE_DVI -> 2
        TvInputInfo.TYPE_COMPONENT -> 3
        TvInputInfo.TYPE_COMPOSITE -> 4
        TvInputInfo.TYPE_TUNER -> 5
        else -> 6
    }

    private fun fallbackLabelForType(type: Int, index: Int): String = when (type) {
        TvInputInfo.TYPE_HDMI -> "HDMI $index"
        TvInputInfo.TYPE_DISPLAY_PORT -> "DisplayPort $index"
        TvInputInfo.TYPE_COMPONENT -> "Component"
        TvInputInfo.TYPE_COMPOSITE -> "AV"
        TvInputInfo.TYPE_TUNER -> "Live TV"
        else -> "Input $index"
    }

    private fun formatPortBadge(label: String, type: Int, index: Int): String {
        val hdmiMatch = Regex("""hdmi\s*[-:]?\s*(\d+)""", RegexOption.IGNORE_CASE).find(label)
        if (hdmiMatch != null) {
            val number = hdmiMatch.groupValues[1]
            val hasEarc = label.contains("earc", ignoreCase = true)
            val hasArc = !hasEarc && label.contains("arc", ignoreCase = true)
            return when {
                hasEarc -> "HDMI $number · eARC"
                hasArc -> "HDMI $number · ARC"
                else -> "HDMI $number"
            }
        }
        return if (label.length <= 14) label else fallbackLabelForType(type, index)
    }
}
