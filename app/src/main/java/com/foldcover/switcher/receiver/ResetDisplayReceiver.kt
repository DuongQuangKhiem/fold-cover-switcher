package com.foldcover.switcher.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.foldcover.switcher.controller.FoldDisplayController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ResetDisplayReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val controller = FoldDisplayController(appContext)
                val result = controller.resetToAuto()
                val msg = if (result.isSuccess) {
                    "Đã khôi phục màn hình về chế độ mặc định"
                } else {
                    "Không thể khôi phục: ${result.output}"
                }
                Toast.makeText(appContext, msg, Toast.LENGTH_SHORT).show()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
