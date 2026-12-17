package com.foldcover.switcher.tile

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import com.foldcover.switcher.controller.FoldDisplayController
import com.foldcover.switcher.data.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Quick Settings Tile allowing 1-tap switching to the outer cover screen while unfolded,
 * and 1-tap reset back to default automatic hinge control.
 */
class CoverScreenTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onStartListening() {
        super.onStartListening()
        scope.launch {
            val prefs = PreferencesRepository(applicationContext)
            val isForced = prefs.getSnapshot().isCoverForced
            updateTileState(isForced)
        }
    }

    override fun onClick() {
        super.onClick()
        scope.launch {
            val controller = FoldDisplayController(applicationContext)
            val (nowForced, result) = controller.toggleCoverScreen()
            if (result.isSuccess) {
                updateTileState(nowForced)
            } else {
                Toast.makeText(
                    applicationContext,
                    "Lỗi chuyển màn hình: ${result.output}",
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun updateTileState(isCoverForced: Boolean) {
        val tile = qsTile ?: return
        tile.state = if (isCoverForced) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "Màn ngoài"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (isCoverForced) "Đang bật" else "Mặc định"
        }
        tile.updateTile()
    }
}
