package com.foldcover.switcher

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.foldcover.switcher.controller.RearDisplayHelper
import com.foldcover.switcher.shizuku.PrivilegedShellExecutor
import com.foldcover.switcher.ui.MainScreen
import com.foldcover.switcher.ui.MainViewModel
import com.foldcover.switcher.ui.theme.FoldCoverTheme
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private lateinit var rearDisplayHelper: RearDisplayHelper

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Optional safety notification permission */ }

    private val shizukuPermissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == SHIZUKU_PERMISSION_REQUEST_CODE) {
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                viewModel.setStatusBanner("Đã cấp quyền Shizuku thành công!")
            } else {
                viewModel.setStatusBanner("Bạn đã từ chối quyền Shizuku.")
            }
            viewModel.refreshEnvironmentAndStates()
        }
    }

    private val shizukuBinderReceivedListener = Shizuku.OnBinderReceivedListener {
        viewModel.refreshEnvironmentAndStates()
    }

    private val shizukuBinderDeadListener = Shizuku.OnBinderDeadListener {
        viewModel.refreshEnvironmentAndStates()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        rearDisplayHelper = RearDisplayHelper(this)

        Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)
        Shizuku.addBinderReceivedListenerSticky(shizukuBinderReceivedListener)
        Shizuku.addBinderDeadListener(shizukuBinderDeadListener)

        requestNotificationPermissionIfNeeded()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                rearDisplayHelper.availabilityFlow.collect { availability ->
                    viewModel.updateRearDisplayAvailability(availability)
                }
            }
        }

        setContent {
            FoldCoverTheme {
                val uiState by viewModel.uiState.collectAsState()
                MainScreen(
                    uiState = uiState,
                    onRefresh = { viewModel.refreshEnvironmentAndStates() },
                    onRequestShizukuPermission = { requestShizukuPermission() },
                    onOpenShizukuApp = { openOrDownloadShizuku() },
                    onForceCoverScreen = { viewModel.forceCoverScreen() },
                    onResetToAuto = { viewModel.resetToAuto() },
                    onSelectStateId = { viewModel.selectCoverStateId(it) },
                    onSelectBackend = { viewModel.selectBackend(it) },
                    onToggleSafetyNotification = { viewModel.setShowSafetyNotification(it) },
                    onToggleRearDisplay = {
                        rearDisplayHelper.toggleRearDisplay { msg ->
                            viewModel.setStatusBanner(msg)
                        }
                    },
                    onCopiedAdbCommand = { msg ->
                        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshEnvironmentAndStates()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
        Shizuku.removeBinderReceivedListener(shizukuBinderReceivedListener)
        Shizuku.removeBinderDeadListener(shizukuBinderDeadListener)
        PrivilegedShellExecutor.unbind()
        super.onDestroy()
    }

    private fun requestShizukuPermission() {
        try {
            if (!Shizuku.pingBinder()) {
                Toast.makeText(this, "Shizuku chưa chạy. Hãy mở Shizuku và khởi chạy trước.", Toast.LENGTH_LONG).show()
                return
            }
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                viewModel.refreshEnvironmentAndStates()
            } else {
                Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST_CODE)
            }
        } catch (e: Throwable) {
            Toast.makeText(this, "Không thể yêu cầu quyền Shizuku: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun openOrDownloadShizuku() {
        val launchIntent = packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
        if (launchIntent != null) {
            startActivity(launchIntent)
        } else {
            val storeIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api"),
            )
            startActivity(storeIntent)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    companion object {
        private const val SHIZUKU_PERMISSION_REQUEST_CODE = 10042
    }
}
