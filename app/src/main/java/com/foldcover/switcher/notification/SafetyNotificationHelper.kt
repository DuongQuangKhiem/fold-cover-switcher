package com.foldcover.switcher.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.foldcover.switcher.MainActivity
import com.foldcover.switcher.R
import com.foldcover.switcher.receiver.ResetDisplayReceiver

/**
 * Displays a persistent status notification while Cover Screen Override is active,
 * giving the user a 1-tap button to restore default hinge-sensor display switching.
 */
object SafetyNotificationHelper {

    private const val CHANNEL_ID = "cover_screen_active"
    private const val NOTIFICATION_ID = 1001

    fun showCoverActiveNotification(context: Context, stateId: Int, stateName: String?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val resetIntent = Intent(context, ResetDisplayReceiver::class.java)
        val resetPendingIntent = PendingIntent.getBroadcast(
            context,
            1,
            resetIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stateLabel = if (!stateName.isNullOrBlank()) "$stateName (ID $stateId)" else "ID $stateId"

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_cover_screen)
            .setContentTitle("Đang dùng màn ngoài (Tắt màn trong)")
            .setContentText("Trạng thái đang ép: $stateLabel • Nhấn để khôi phục mặc định")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setContentIntent(openPendingIntent)
            .addAction(
                R.drawable.ic_cover_screen,
                "Khôi phục mặc định",
                resetPendingIntent,
            )
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    fun cancelCoverActiveNotification(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Trạng thái màn ngoài",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Hiển thị nút khôi phục nhanh khi đang bật chế độ màn ngoài"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }
}
