package com.foldcover.switcher.ui

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.foldcover.switcher.controller.FoldDisplayController
import com.foldcover.switcher.controller.RearDisplayAvailability
import com.foldcover.switcher.data.CurrentStateInfo
import com.foldcover.switcher.data.ExecutionBackend
import com.foldcover.switcher.data.FoldDeviceState
import com.foldcover.switcher.data.PreferencesRepository
import com.foldcover.switcher.shizuku.PrivilegedShellExecutor
import com.foldcover.switcher.shizuku.ShizukuStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MainUiState(
    val deviceTitle: String = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
    val androidVersion: String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
    val shizukuStatus: ShizukuStatus = ShizukuStatus.NOT_INSTALLED,
    val isRootAvailable: Boolean = false,
    val selectedBackend: ExecutionBackend = ExecutionBackend.AUTO,
    val showSafetyNotification: Boolean = true,
    val isCoverForced: Boolean = false,
    val supportedStates: List<FoldDeviceState> = emptyList(),
    val selectedCoverStateId: Int = 0,
    val currentState: CurrentStateInfo? = null,
    val rearDisplayAvailability: RearDisplayAvailability = RearDisplayAvailability.UNSUPPORTED,
    val isBusy: Boolean = false,
    val statusBanner: String? = null,
    val logs: List<String> = emptyList(),
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefs = PreferencesRepository(appContext)
    private val controller = FoldDisplayController(appContext)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    init {
        observePreferences()
        refreshEnvironmentAndStates()
    }

    private fun observePreferences() {
        viewModelScope.launch {
            prefs.settingsFlow.collect { settings ->
                _uiState.update { state ->
                    state.copy(
                        selectedBackend = settings.backend,
                        isCoverForced = settings.isCoverForced,
                        showSafetyNotification = settings.showSafetyNotification,
                        selectedCoverStateId = settings.preferredCoverStateId ?: state.selectedCoverStateId,
                    )
                }
            }
        }
    }

    fun updateRearDisplayAvailability(availability: RearDisplayAvailability) {
        _uiState.update { it.copy(rearDisplayAvailability = availability) }
    }

    fun refreshEnvironmentAndStates() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val shizukuStatus = PrivilegedShellExecutor.getShizukuStatus(appContext)
            val rootAvailable = PrivilegedShellExecutor.isRootAvailable()
            _uiState.update {
                it.copy(
                    shizukuStatus = shizukuStatus,
                    isRootAvailable = rootAvailable,
                )
            }

            if (shizukuStatus == ShizukuStatus.READY || rootAvailable) {
                val inspection = controller.inspectDeviceStates()
                if (inspection.error == null) {
                    val savedId = prefs.getSnapshot().preferredCoverStateId
                    val recommended = inspection.states.firstOrNull { it.isRecommendedCover }?.id
                    val resolvedId = savedId ?: recommended ?: 0
                    if (savedId == null && recommended != null) {
                        prefs.setPreferredCoverStateId(recommended)
                    }

                    _uiState.update { state ->
                        state.copy(
                            supportedStates = inspection.states,
                            currentState = inspection.currentState,
                            selectedCoverStateId = resolvedId,
                            isCoverForced = inspection.currentState?.isOverridden ?: state.isCoverForced,
                            statusBanner = "Đã đọc ${inspection.states.size} trạng thái màn hình từ thiết bị.",
                            isBusy = false,
                        )
                    }
                    appendLog("print-states: tìm thấy ${inspection.states.size} trạng thái")
                    inspection.currentState?.let {
                        appendLog("state hiện tại: ${it.rawOutput.replace("\n", " | ")}")
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            statusBanner = inspection.error,
                            isBusy = false,
                        )
                    }
                    appendLog("Lỗi đọc device_state: ${inspection.error}")
                }
            } else {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusBanner = "Hãy bật Shizuku (không cần Root) để chuyển màn hình toàn hệ thống.",
                    )
                }
            }
        }
    }

    fun selectCoverStateId(stateId: Int) {
        viewModelScope.launch {
            prefs.setPreferredCoverStateId(stateId)
            _uiState.update { it.copy(selectedCoverStateId = stateId) }
            appendLog("Đã chọn trạng thái màn ngoài: ID $stateId")
        }
    }

    fun selectBackend(backend: ExecutionBackend) {
        viewModelScope.launch {
            prefs.setBackend(backend)
            appendLog("Đã chọn chế độ thực thi: ${backend.label}")
        }
    }

    fun setShowSafetyNotification(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setShowSafetyNotification(enabled)
        }
    }

    fun forceCoverScreen() {
        viewModelScope.launch {
            val stateId = _uiState.value.selectedCoverStateId
            val stateName = _uiState.value.supportedStates.firstOrNull { it.id == stateId }?.name
            _uiState.update { it.copy(isBusy = true) }
            appendLog("Chạy: cmd device_state state $stateId")
            val result = controller.forceCoverScreen(stateId, stateName)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        isCoverForced = true,
                        statusBanner = "Đã bật màn ngoài & tắt màn trong (State $stateId via ${result.backendUsed}).",
                    )
                }
                appendLog("Thành công (${result.backendUsed}): ${result.output.ifBlank { "OK" }}")
            } else {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusBanner = "Không thể chuyển màn hình: ${result.output}",
                    )
                }
                appendLog("Thất bại: ${result.output}")
            }
        }
    }

    fun resetToAuto() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            appendLog("Chạy: cmd device_state state reset")
            val result = controller.resetToAuto()
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        isCoverForced = false,
                        statusBanner = "Đã khôi phục tự động theo cảm biến bản lề (${result.backendUsed}).",
                    )
                }
                appendLog("Khôi phục thành công (${result.backendUsed})")
            } else {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusBanner = "Lỗi khôi phục: ${result.output}",
                    )
                }
                appendLog("Lỗi khôi phục: ${result.output}")
            }
        }
    }

    fun appendLog(message: String) {
        val ts = timeFormat.format(Date())
        _uiState.update { state ->
            state.copy(logs = (listOf("[$ts] $message") + state.logs).take(40))
        }
    }

    fun setStatusBanner(message: String) {
        _uiState.update { it.copy(statusBanner = message) }
        appendLog(message)
    }
}
