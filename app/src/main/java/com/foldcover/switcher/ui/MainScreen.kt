package com.foldcover.switcher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foldcover.switcher.controller.RearDisplayAvailability
import com.foldcover.switcher.data.ExecutionBackend
import com.foldcover.switcher.data.FoldDeviceState
import com.foldcover.switcher.shizuku.ShizukuStatus
import com.foldcover.switcher.ui.theme.AmberWarn
import com.foldcover.switcher.ui.theme.CyanAccent
import com.foldcover.switcher.ui.theme.CyanContainer
import com.foldcover.switcher.ui.theme.EmeraldOk
import com.foldcover.switcher.ui.theme.ObsidianBg
import com.foldcover.switcher.ui.theme.RoseError
import com.foldcover.switcher.ui.theme.SlateBorder
import com.foldcover.switcher.ui.theme.SlateCard
import com.foldcover.switcher.ui.theme.SlateSurface
import com.foldcover.switcher.ui.theme.TextPrimary
import com.foldcover.switcher.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    uiState: MainUiState,
    onRefresh: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onOpenShizukuApp: () -> Unit,
    onForceCoverScreen: () -> Unit,
    onResetToAuto: () -> Unit,
    onSelectStateId: (Int) -> Unit,
    onSelectBackend: (ExecutionBackend) -> Unit,
    onToggleSafetyNotification: (Boolean) -> Unit,
    onToggleRearDisplay: () -> Unit,
    onCopiedAdbCommand: (String) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var showGuide by remember { mutableStateOf(uiState.shizukuStatus != ShizukuStatus.READY && !uiState.isRootAvailable) }
    var showLogs by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ObsidianBg,
                    titleContentColor = TextPrimary,
                ),
                title = {
                    Column {
                        Text(
                            text = "FoldCover Switcher",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                        )
                        Text(
                            text = "${uiState.deviceTitle} • ${uiState.androidVersion}",
                            fontSize = 12.sp,
                            color = TextSecondary,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh, enabled = !uiState.isBusy) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Làm mới",
                            tint = CyanAccent,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (uiState.isBusy) {
                item {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp)),
                        color = CyanAccent,
                        trackColor = SlateCard,
                    )
                }
            }

            // 1. Visual Foldable Display Card + Main Action Buttons
            item {
                FoldDisplayHeroCard(
                    isCoverForced = uiState.isCoverForced,
                    selectedStateId = uiState.selectedCoverStateId,
                    selectedStateName = uiState.supportedStates
                        .firstOrNull { it.id == uiState.selectedCoverStateId }?.name,
                    statusBanner = uiState.statusBanner,
                    isBusy = uiState.isBusy,
                    onForceCoverScreen = onForceCoverScreen,
                    onResetToAuto = onResetToAuto,
                )
            }

            // 2. Shizuku / Root Permission & Backend Card
            item {
                PrivilegeStatusCard(
                    shizukuStatus = uiState.shizukuStatus,
                    isRootAvailable = uiState.isRootAvailable,
                    selectedBackend = uiState.selectedBackend,
                    onRequestShizukuPermission = onRequestShizukuPermission,
                    onOpenShizukuApp = onOpenShizukuApp,
                    onSelectBackend = onSelectBackend,
                )
            }

            // 3. Hardware States Selector (Vivo X Fold 5 / Z Fold 6,7)
            item {
                HardwareStatesCard(
                    states = uiState.supportedStates,
                    selectedStateId = uiState.selectedCoverStateId,
                    currentStateRaw = uiState.currentState?.rawOutput,
                    onSelectStateId = onSelectStateId,
                    onRefresh = onRefresh,
                )
            }

            // 4. Official Rear Display Mode (No Shizuku / No Root)
            item {
                RearDisplayModeCard(
                    availability = uiState.rearDisplayAvailability,
                    onToggleRearDisplay = onToggleRearDisplay,
                )
            }

            // 5. Safety & Convenience Settings
            item {
                SafetyAndQuickAccessCard(
                    showSafetyNotification = uiState.showSafetyNotification,
                    onToggleSafetyNotification = onToggleSafetyNotification,
                )
            }

            // 6. Collapsible Setup Guide (Shizuku + ADB Fallback)
            item {
                ExpandableSectionCard(
                    title = "Hướng dẫn bật Shizuku & lệnh ADB",
                    subtitle = "Cho vivo X Fold 5, Samsung Z Fold 6 / 7 (không cần Root)",
                    expanded = showGuide,
                    onToggle = { showGuide = !showGuide },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GuideStep(
                            step = "1",
                            text = "Cài ứng dụng Shizuku từ CH Play (hoặc GitHub) trên điện thoại gập của bạn.",
                        )
                        GuideStep(
                            step = "2",
                            text = "Vào Cài đặt → Tùy chọn nhà phát triển → bật Gỡ lỗi không dây (Wireless Debugging), sau đó ghép nối và khởi chạy Shizuku.",
                        )
                        GuideStep(
                            step = "3",
                            text = "Quay lại FoldCover Switcher → nhấn 'Cấp quyền Shizuku' → nhấn 'Tắt màn trong • Bật màn ngoài'.",
                        )
                        GuideStep(
                            step = "4",
                            text = "Mẹo: Kéo thanh thông báo xuống, thêm ô 'Màn ngoài' vào Cài đặt nhanh (Quick Settings) để bật/tắt 1 chạm khi đang mở máy!",
                        )

                        HorizontalDivider(color = SlateBorder)

                        Text(
                            text = "Hoặc chạy nhanh qua ADB máy tính:",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                        )
                        val adbCmd = "adb shell cmd device_state state ${uiState.selectedCoverStateId}"
                        AdbCommandRow(
                            command = adbCmd,
                            onCopy = {
                                clipboard.setText(AnnotatedString(adbCmd))
                                onCopiedAdbCommand("Đã sao chép lệnh bật màn ngoài")
                            },
                        )
                        val resetCmd = "adb shell cmd device_state state reset"
                        AdbCommandRow(
                            command = resetCmd,
                            onCopy = {
                                clipboard.setText(AnnotatedString(resetCmd))
                                onCopiedAdbCommand("Đã sao chép lệnh khôi phục")
                            },
                        )
                    }
                }
            }

            // 7. Collapsible Logs
            item {
                ExpandableSectionCard(
                    title = "Nhật ký chẩn đoán (${uiState.logs.size})",
                    subtitle = "Xem kết quả chạy cmd device_state",
                    expanded = showLogs,
                    onToggle = { showLogs = !showLogs },
                ) {
                    if (uiState.logs.isEmpty()) {
                        Text(
                            text = "Chưa có nhật ký nào.",
                            color = TextSecondary,
                            fontSize = 13.sp,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            uiState.logs.forEach { log ->
                                Text(
                                    text = log,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = Color(0xFFCBD5E1),
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun FoldDisplayHeroCard(
    isCoverForced: Boolean,
    selectedStateId: Int,
    selectedStateName: String?,
    statusBanner: String?,
    isBusy: Boolean,
    onForceCoverScreen: () -> Unit,
    onResetToAuto: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = BorderStroke(1.dp, if (isCoverForced) CyanAccent else SlateBorder),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Visual representation of Inner vs Outer screen
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ScreenStatusTile(
                    modifier = Modifier.weight(1.3f),
                    title = "Màn hình trong",
                    subtitle = if (isCoverForced) "ĐÃ TẮT" else "Tự động (Bản lề)",
                    isActive = !isCoverForced,
                    accentColor = if (isCoverForced) SlateBorder else EmeraldOk,
                )
                ScreenStatusTile(
                    modifier = Modifier.weight(1f),
                    title = "Màn phụ ngoài",
                    subtitle = if (isCoverForced) "ĐANG BẬT" else "Tắt khi mở máy",
                    isActive = isCoverForced,
                    accentColor = CyanAccent,
                )
            }

            // Target state badge
            val stateLabel = if (!selectedStateName.isNullOrBlank()) {
                "$selectedStateName (ID $selectedStateId)"
            } else {
                "State ID $selectedStateId"
            }
            Text(
                text = "Trạng thái đích: $stateLabel",
                fontSize = 12.sp,
                color = TextSecondary,
            )

            // Main Action Buttons
            Button(
                onClick = onForceCoverScreen,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyanAccent,
                    contentColor = Color(0xFF042F40),
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Smartphone,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Tắt màn trong • Bật màn ngoài",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }

            OutlinedButton(
                onClick = onResetToAuto,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SlateBorder),
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Khôi phục mặc định (Theo cảm biến gập)",
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium,
                )
            }

            if (!statusBanner.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(SlateCard)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = statusBanner,
                        fontSize = 12.sp,
                        color = Color(0xFFE2E8F0),
                    )
                }
            }
        }
    }
}

@Composable
private fun ScreenStatusTile(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    isActive: Boolean,
    accentColor: Color,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (isActive) accentColor.copy(alpha = 0.14f) else ObsidianBg)
            .border(
                width = 1.dp,
                color = if (isActive) accentColor else SlateBorder,
                shape = RoundedCornerShape(14.dp),
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (isActive) accentColor else Color(0xFF475569)),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
        }
        Text(
            text = subtitle,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (isActive) accentColor else TextSecondary,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrivilegeStatusCard(
    shizukuStatus: ShizukuStatus,
    isRootAvailable: Boolean,
    selectedBackend: ExecutionBackend,
    onRequestShizukuPermission: () -> Unit,
    onOpenShizukuApp: () -> Unit,
    onSelectBackend: (ExecutionBackend) -> Unit,
) {
    val (statusText, statusColor, statusIcon) = when (shizukuStatus) {
        ShizukuStatus.READY -> Triple("Shizuku: Sẵn sàng (Đã cấp quyền)", EmeraldOk, Icons.Rounded.CheckCircle)
        ShizukuStatus.PERMISSION_REQUIRED -> Triple("Shizuku: Đang chạy — cần cấp quyền", AmberWarn, Icons.Rounded.Security)
        ShizukuStatus.NOT_RUNNING -> Triple("Shizuku: Đã cài nhưng chưa khởi chạy", AmberWarn, Icons.Rounded.WarningAmber)
        ShizukuStatus.NOT_INSTALLED -> Triple("Shizuku: Chưa cài đặt", RoseError, Icons.Rounded.WarningAmber)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = BorderStroke(1.dp, SlateBorder),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(imageVector = statusIcon, contentDescription = null, tint = statusColor, modifier = Modifier.size(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = statusText, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
                    Text(
                        text = if (isRootAvailable) "Root (su): Có sẵn" else "Root (su): Không có (dùng Shizuku là đủ)",
                        fontSize = 12.sp,
                        color = TextSecondary,
                    )
                }
            }

            if (shizukuStatus == ShizukuStatus.PERMISSION_REQUIRED) {
                Button(
                    onClick = onRequestShizukuPermission,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyanContainer, contentColor = Color.White),
                ) {
                    Text("Cấp quyền Shizuku ngay", fontWeight = FontWeight.SemiBold)
                }
            } else if (shizukuStatus == ShizukuStatus.NOT_RUNNING || shizukuStatus == ShizukuStatus.NOT_INSTALLED) {
                OutlinedButton(
                    onClick = onOpenShizukuApp,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.6f)),
                ) {
                    Text(
                        text = if (shizukuStatus == ShizukuStatus.NOT_INSTALLED) "Tải Shizuku" else "Mở ứng dụng Shizuku",
                        color = AmberWarn,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Text(
                text = "Phương thức thực thi:",
                fontSize = 12.sp,
                color = TextSecondary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ExecutionBackend.entries.forEach { backend ->
                    FilterChip(
                        selected = selectedBackend == backend,
                        onClick = { onSelectBackend(backend) },
                        label = { Text(backend.label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanContainer,
                            selectedLabelColor = Color.White,
                        ),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HardwareStatesCard(
    states: List<FoldDeviceState>,
    selectedStateId: Int,
    currentStateRaw: String?,
    onSelectStateId: (Int) -> Unit,
    onRefresh: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = BorderStroke(1.dp, SlateBorder),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Chọn trạng thái màn ngoài (Device State)",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Mỗi hãng (vivo X Fold 5, Z Fold 6/7) có thể dùng ID 0 (CLOSED), TENT hoặc REAR_DISPLAY",
                        fontSize = 12.sp,
                        color = TextSecondary,
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Quét lại trạng thái",
                        tint = CyanAccent,
                    )
                }
            }

            if (states.isEmpty()) {
                // Fallback manual presets when states haven't been queried yet
                Text(
                    text = "Chưa quét được danh sách từ máy. Bạn có thể chọn nhanh ID phổ biến hoặc nhấn làm mới sau khi bật Shizuku:",
                    fontSize = 12.sp,
                    color = TextSecondary,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "0: CLOSED (Phổ biến)", 4 to "4: REAR / TENT", 5 to "5: COVER").forEach { (id, label) ->
                        FilterChip(
                            selected = selectedStateId == id,
                            onClick = { onSelectStateId(id) },
                            label = { Text(label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanContainer,
                                selectedLabelColor = Color.White,
                            ),
                        )
                    }
                }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    states.forEach { state ->
                        val label = buildString {
                            append("${state.id}: ${state.name}")
                            if (state.isRecommendedCover) append(" ★")
                        }
                        FilterChip(
                            selected = selectedStateId == state.id,
                            onClick = { onSelectStateId(state.id) },
                            label = { Text(label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanContainer,
                                selectedLabelColor = Color.White,
                            ),
                        )
                    }
                }
            }

            if (!currentStateRaw.isNullOrBlank()) {
                Text(
                    text = "Hiện tại: ${currentStateRaw.replace("\n", " • ")}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun RearDisplayModeCard(
    availability: RearDisplayAvailability,
    onToggleRearDisplay: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = BorderStroke(1.dp, SlateBorder),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Rounded.ScreenRotation,
                    contentDescription = null,
                    tint = CyanAccent,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Rear Display Mode (Không cần Shizuku/Root)",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = TextPrimary,
                )
            }
            Text(
                text = "API chuẩn Android Jetpack WindowManager. Chỉ chuyển cửa sổ ứng dụng hiện tại sang màn ngoài (không áp dụng toàn hệ thống như Shizuku).",
                fontSize = 12.sp,
                color = TextSecondary,
            )
            Text(
                text = "Trạng thái: ${availability.label}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (availability == RearDisplayAvailability.AVAILABLE || availability == RearDisplayAvailability.ACTIVE) {
                    EmeraldOk
                } else {
                    TextSecondary
                },
            )
            OutlinedButton(
                onClick = onToggleRearDisplay,
                enabled = availability == RearDisplayAvailability.AVAILABLE || availability == RearDisplayAvailability.ACTIVE,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(
                    text = if (availability == RearDisplayAvailability.ACTIVE) {
                        "Thoát Rear Display Mode"
                    } else {
                        "Thử chuyển sang màn ngoài (Rear Display)"
                    },
                )
            }
        }
    }
}

@Composable
private fun SafetyAndQuickAccessCard(
    showSafetyNotification: Boolean,
    onToggleSafetyNotification: (Boolean) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = BorderStroke(1.dp, SlateBorder),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Thông báo khôi phục nhanh",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Ghim nút 'Khôi phục mặc định' trên thanh thông báo khi đang bật màn ngoài",
                        fontSize = 12.sp,
                        color = TextSecondary,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = showSafetyNotification,
                    onCheckedChange = onToggleSafetyNotification,
                )
            }

            HorizontalDivider(color = SlateBorder)

            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Rounded.AutoMode,
                    contentDescription = null,
                    tint = CyanAccent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Tích hợp nhanh: Hỗ trợ Quick Settings Tile ('Màn ngoài'), Shortcut màn hình chính (nhấn giữ icon app) và gán phím cạnh qua Samsung Modes & Routines / vivo Shortcut.",
                    fontSize = 12.sp,
                    color = TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun ExpandableSectionCard(
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = BorderStroke(1.dp, SlateBorder),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
                    Text(text = subtitle, fontSize = 12.sp, color = TextSecondary)
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = TextSecondary,
                )
            }
            AnimatedVisibility(visible = expanded) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun GuideStep(step: String, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(CyanContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = step, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Text(text = text, fontSize = 13.sp, color = Color(0xFFE2E8F0), modifier = Modifier.weight(1f))
    }
}

@Composable
private fun AdbCommandRow(command: String, onCopy: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ObsidianBg)
            .border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Terminal,
            contentDescription = null,
            tint = CyanAccent,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = command,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            color = Color(0xFFE2E8F0),
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onCopy, modifier = Modifier.size(32.dp)) {
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "Sao chép",
                tint = TextSecondary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
