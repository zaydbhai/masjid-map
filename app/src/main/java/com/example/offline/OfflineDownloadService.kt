package com.example.offline

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.example.MainActivity
import com.example.R

/**
 * Foreground dataSync service keeping bulk offline downloads alive cleanly with a live
 * progress notification and Cancel action even if the user backgrounds or closes the app UI.
 */
class OfflineDownloadService : Service() {

    private lateinit var controller: OfflineDownloadController

    override fun onCreate() {
        super.onCreate()
        controller = OfflineDownloadController.getInstance(applicationContext)
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            controller.cancelDownload()
            stopSelfSafely()
            return START_NOT_STICKY
        }

        val state = controller.state.value
        val notification = buildProgressNotification(state)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            }
        } else {
            runCatching {
                startForeground(NOTIFICATION_ID, notification)
            }
        }

        if (!state.isDownloading) {
            stopSelfSafely()
        }
        return START_NOT_STICKY
    }

    private fun buildProgressNotification(state: OfflineBatchUiState): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            this,
            951,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = Intent(this, OfflineDownloadService::class.java).apply {
            action = ACTION_CANCEL
        }
        val cancelPi = PendingIntent.getService(
            this,
            952,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pct = (state.progressFraction * 100f).toInt().coerceIn(0, 100)
        val statusText = state.progressText ?: "Downloading offline library…"

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        return builder
            .setSmallIcon(R.drawable.ic_prayer_notification)
            .setContentTitle("Offline Library Download ($pct%)")
            .setContentText(statusText)
            .setOngoing(state.isDownloading)
            .setOnlyAlertOnce(true)
            .setProgress(100, pct, pct <= 0)
            .setContentIntent(contentPi)
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    "Cancel",
                    cancelPi
                ).build()
            )
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Offline Library Downloads",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows progress for background offline Qur'an, Tafsir, Hadith, and map downloads"
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
    }

    private fun stopSelfSafely() {
        runCatching {
            stopForeground(STOP_FOREGROUND_REMOVE)
        }
        stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "offline_library_downloads"
        private const val NOTIFICATION_ID = 4302

        const val ACTION_SYNC = "com.example.offline.ACTION_SYNC"
        const val ACTION_CANCEL = "com.example.offline.ACTION_CANCEL"
    }
}
