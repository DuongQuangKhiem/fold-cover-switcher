package com.foldcover.switcher.controller

import android.app.Activity
import androidx.core.content.ContextCompat
import androidx.window.area.WindowAreaCapability
import androidx.window.area.WindowAreaController
import androidx.window.area.WindowAreaInfo
import androidx.window.area.WindowAreaSession
import androidx.window.area.WindowAreaSessionCallback
import androidx.window.core.ExperimentalWindowApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class RearDisplayAvailability(val label: String) {
    UNSUPPORTED("Không hỗ trợ trên thiết bị này"),
    UNAVAILABLE("Hiện không khả dụng (hãy mở máy ra)"),
    AVAILABLE("Sẵn sàng chuyển sang màn ngoài"),
    ACTIVE("Đang hoạt động trên màn ngoài"),
}

/**
 * Official Jetpack WindowManager Rear Display Mode helper.
 * Works WITHOUT Shizuku or Root on supported Android 13+ foldables (moves this app's activity
 * to the outer cover screen while turning off the inner screen).
 */
@OptIn(ExperimentalWindowApi::class)
class RearDisplayHelper(private val activity: Activity) {

    private val controller: WindowAreaController = WindowAreaController.getOrCreate()
    private var currentAreaInfo: WindowAreaInfo? = null
    private var activeSession: WindowAreaSession? = null

    val availabilityFlow: Flow<RearDisplayAvailability> = controller.windowAreaInfos.map { infos ->
        val rearInfo = infos.firstOrNull { it.type == WindowAreaInfo.Type.TYPE_REAR_FACING }
        currentAreaInfo = rearInfo
        val status = rearInfo?.getCapability(WindowAreaCapability.Operation.OPERATION_TRANSFER_ACTIVITY_TO_AREA)?.status
        when (status) {
            WindowAreaCapability.Status.WINDOW_AREA_STATUS_AVAILABLE -> RearDisplayAvailability.AVAILABLE
            WindowAreaCapability.Status.WINDOW_AREA_STATUS_ACTIVE -> RearDisplayAvailability.ACTIVE
            WindowAreaCapability.Status.WINDOW_AREA_STATUS_UNAVAILABLE -> RearDisplayAvailability.UNAVAILABLE
            else -> RearDisplayAvailability.UNSUPPORTED
        }
    }

    fun toggleRearDisplay(
        onStatusMessage: (String) -> Unit,
    ) {
        val existing = activeSession
        if (existing != null) {
            existing.close()
            activeSession = null
            onStatusMessage("Đã thoát Rear Display Mode.")
            return
        }

        val info = currentAreaInfo
        if (info == null) {
            onStatusMessage("Thiết bị không công bố Rear Display Area (hãy dùng chế độ Shizuku).")
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        try {
            controller.transferActivityToWindowArea(
                token = info.token,
                activity = activity,
                executor = executor,
                windowAreaSessionCallback = object : WindowAreaSessionCallback {
                    override fun onSessionStarted(session: WindowAreaSession) {
                        activeSession = session
                        onStatusMessage("Đã chuyển ứng dụng sang màn ngoài (Rear Display Mode).")
                    }

                    override fun onSessionEnded(t: Throwable?) {
                        activeSession = null
                        val detail = t?.message?.let { ": $it" } ?: ""
                        onStatusMessage("Đã kết thúc Rear Display Mode$detail")
                    }
                },
            )
        } catch (e: Throwable) {
            onStatusMessage("Không thể bật Rear Display Mode: ${e.message ?: e.javaClass.simpleName}")
        }
    }
}
