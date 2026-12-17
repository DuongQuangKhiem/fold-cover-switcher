package com.foldcover.switcher.controller

import android.content.ComponentName
import android.content.Context
import android.service.quicksettings.TileService
import com.foldcover.switcher.data.CurrentStateInfo
import com.foldcover.switcher.data.DeviceStateParser
import com.foldcover.switcher.data.ExecutionBackend
import com.foldcover.switcher.data.FoldDeviceState
import com.foldcover.switcher.data.PreferencesRepository
import com.foldcover.switcher.notification.SafetyNotificationHelper
import com.foldcover.switcher.shizuku.PrivilegedShellExecutor
import com.foldcover.switcher.shizuku.ShellResult
import com.foldcover.switcher.shizuku.ShizukuStatus
import com.foldcover.switcher.tile.CoverScreenTileService

data class DeviceInspectionResult(
    val states: List<FoldDeviceState>,
    val currentState: CurrentStateInfo?,
    val rawPrintStates: String,
    val rawCurrentState: String,
    val error: String? = null,
)

/**
 * Core controller for switching foldable devices (vivo X Fold 5, Samsung Galaxy Z Fold 6/7, etc.)
 * to outer/cover display while physically unfolded using `cmd device_state`.
 */
class FoldDisplayController(private val context: Context) {

    private val prefs = PreferencesRepository(context)

    suspend fun executePrivileged(command: String): ShellResult {
        val settings = prefs.getSnapshot()
        return when (settings.backend) {
            ExecutionBackend.SHIZUKU -> PrivilegedShellExecutor.execViaShizuku(command)
            ExecutionBackend.ROOT -> PrivilegedShellExecutor.execViaRoot(command)
            ExecutionBackend.AUTO -> {
                val shizukuStatus = PrivilegedShellExecutor.getShizukuStatus(context)
                if (shizukuStatus == ShizukuStatus.READY) {
                    PrivilegedShellExecutor.execViaShizuku(command)
                } else if (PrivilegedShellExecutor.isRootAvailable()) {
                    PrivilegedShellExecutor.execViaRoot(command)
                } else {
                    ShellResult(
                        exitCode = -1,
                        output = "Chưa có quyền Shizuku hoặc Root. Hãy bật Shizuku và cấp quyền cho ứng dụng.",
                        backendUsed = "None",
                    )
                }
            }
        }
    }

    suspend fun inspectDeviceStates(): DeviceInspectionResult {
        val printResult = executePrivileged("cmd device_state print-states")
        if (!printResult.isSuccess) {
            return DeviceInspectionResult(
                states = emptyList(),
                currentState = null,
                rawPrintStates = printResult.output,
                rawCurrentState = "",
                error = printResult.output,
            )
        }

        val currentResult = executePrivileged("cmd device_state state")
        val states = DeviceStateParser.parseSupportedStates(printResult.output)
        val currentState = if (currentResult.isSuccess) {
            DeviceStateParser.parseCurrentState(currentResult.output)
        } else {
            null
        }

        if (currentState != null) {
            prefs.setCoverForced(currentState.isOverridden)
        }

        return DeviceInspectionResult(
            states = states,
            currentState = currentState,
            rawPrintStates = printResult.output,
            rawCurrentState = currentResult.output,
            error = null,
        )
    }

    suspend fun forceCoverScreen(explicitStateId: Int? = null, stateName: String? = null): ShellResult {
        val settings = prefs.getSnapshot()
        val targetId = explicitStateId ?: settings.preferredCoverStateId ?: resolveDefaultCoverStateId()

        val result = executePrivileged("cmd device_state state $targetId")
        if (result.isSuccess) {
            prefs.setCoverForced(true)
            if (settings.showSafetyNotification) {
                SafetyNotificationHelper.showCoverActiveNotification(context, targetId, stateName)
            }
            requestTileRefresh()
        }
        return result
    }

    suspend fun resetToAuto(): ShellResult {
        val result = executePrivileged("cmd device_state state reset")
        if (result.isSuccess) {
            prefs.setCoverForced(false)
            SafetyNotificationHelper.cancelCoverActiveNotification(context)
            requestTileRefresh()
        }
        return result
    }

    suspend fun toggleCoverScreen(): Pair<Boolean, ShellResult> {
        val settings = prefs.getSnapshot()
        // Also check live state if possible to stay synchronized with physical hinge resets
        val liveCheck = executePrivileged("cmd device_state state")
        val isCurrentlyForced = if (liveCheck.isSuccess) {
            DeviceStateParser.parseCurrentState(liveCheck.output).isOverridden
        } else {
            settings.isCoverForced
        }

        return if (isCurrentlyForced) {
            false to resetToAuto()
        } else {
            true to forceCoverScreen()
        }
    }

    private suspend fun resolveDefaultCoverStateId(): Int {
        val printResult = executePrivileged("cmd device_state print-states")
        if (printResult.isSuccess) {
            val states = DeviceStateParser.parseSupportedStates(printResult.output)
            val recommended = DeviceStateParser.pickRecommendedCoverStateId(states)
            if (recommended != null) {
                prefs.setPreferredCoverStateId(recommended)
                return recommended
            }
        }
        // State 0 is CLOSED (outer cover display) on almost all Android foldables
        return 0
    }

    private fun requestTileRefresh() {
        try {
            TileService.requestListeningState(
                context,
                ComponentName(context, CoverScreenTileService::class.java),
            )
        } catch (_: Throwable) {
            // Safe to ignore if tile hasn't been added yet
        }
    }
}
