package com.foldcover.switcher

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import com.foldcover.switcher.controller.FoldDisplayController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Transparent 1-tap activity triggered by Home Screen Shortcuts, Samsung Modes & Routines,
 * vivo shortcuts, or side-button double-press automations.
 */
class ToggleCoverActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val action = intent?.action ?: ACTION_TOGGLE_COVER
        val appContext = applicationContext

        CoroutineScope(Dispatchers.Main).launch {
            val controller = FoldDisplayController(appContext)
            val message = when (action) {
                ACTION_FORCE_COVER -> {
                    val res = controller.forceCoverScreen()
                    if (res.isSuccess) "Đã bật màn ngoài (tắt màn trong)" else "Lỗi: ${res.output}"
                }
                ACTION_RESET_AUTO -> {
                    val res = controller.resetToAuto()
                    if (res.isSuccess) "Đã khôi phục chế độ mặc định" else "Lỗi: ${res.output}"
                }
                else -> {
                    val (nowForced, res) = controller.toggleCoverScreen()
                    if (res.isSuccess) {
                        if (nowForced) "Đã bật màn ngoài (tắt màn trong)" else "Đã khôi phục chế độ mặc định"
                    } else {
                        "Lỗi: ${res.output}"
                    }
                }
            }
            Toast.makeText(appContext, message, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    companion object {
        const val ACTION_TOGGLE_COVER = "com.foldcover.switcher.ACTION_TOGGLE_COVER"
        const val ACTION_FORCE_COVER = "com.foldcover.switcher.ACTION_FORCE_COVER"
        const val ACTION_RESET_AUTO = "com.foldcover.switcher.ACTION_RESET_AUTO"
    }
}
