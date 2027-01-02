package com.teledrive.app.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.teledrive.app.MainActivity
import com.teledrive.app.R
import com.teledrive.app.model.TransferItem
import com.teledrive.app.model.TransferStatus
import com.teledrive.app.ui.formatBytes
import com.teledrive.app.ui.formatSpeed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class TransferForegroundService : Service() {

    companion object {
        private const val CHANNEL_ID = "teledrive_transfers"
        private const val NOTIF_ID = 4102
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectorJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    private var lastNotifyElapsedMs = 0L

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "TeleDrive::TransferWakeLock").apply {
            setReferenceCounted(false)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val repo = TelegramRepository.getInstance(applicationContext)
        val currentList = repo.transfers.value
        if (currentList.isNotEmpty()) {
            acquireWakeLock()
        }
        val initial = buildNotification(currentList)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, initial, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIF_ID, initial)
        }
        lastNotifyElapsedMs = SystemClock.elapsedRealtime()

        if (collectorJob == null) {
            collectorJob = serviceScope.launch {
                val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
                repo.transfers.collectLatest { list ->
                    if (list.isEmpty()) {
                        releaseWakeLock()
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    } else {
                        val hasRunning = list.any { it.status == TransferStatus.ACTIVE || it.status == TransferStatus.QUEUED }
                        if (hasRunning) acquireWakeLock() else releaseWakeLock()
                        val elapsed = SystemClock.elapsedRealtime() - lastNotifyElapsedMs
                        if (elapsed < 350L) {
                            delay(350L - elapsed)
                        }
                        nm.notify(NOTIF_ID, buildNotification(list))
                        lastNotifyElapsedMs = SystemClock.elapsedRealtime()
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun buildNotification(transfers: List<TransferItem>): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val active = transfers.firstOrNull { it.status == TransferStatus.ACTIVE } ?: transfers.firstOrNull()
        if (active == null) {
            return NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("TeleDrive")
                .setContentText("Syncing transfers...")
                .setOngoing(true)
                .setSilent(true)
                .setContentIntent(pi)
                .build()
        }

        val pct = if (active.totalBytes > 0) {
            ((active.transferredBytes * 100L) / active.totalBytes).toInt().coerceIn(0, 100)
        } else 0
        val arrow = if (active.isUpload) "Uploading" else "Downloading"
        val title = if (transfers.size > 1) {
            "$arrow ${transfers.size} files · ${active.name}"
        } else {
            "$arrow · ${active.name}"
        }
        val leftBytes = (active.totalBytes - active.transferredBytes).coerceAtLeast(0L)
        val detail = if (active.status == TransferStatus.QUEUED) {
            "Queued · ${formatBytes(active.totalBytes)} left"
        } else {
            "$pct% · ${formatBytes(active.transferredBytes)} done · ${formatBytes(leftBytes)} left · ${formatSpeed(active.speedBytesPerSec)}"
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(detail)
            .setSubText("$pct%")
            .setProgress(100, pct, active.totalBytes <= 0L)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(pi)

        if (transfers.size > 1) {
            val inbox = NotificationCompat.InboxStyle().setBigContentTitle(title)
            transfers.take(5).forEach { item ->
                val p = if (item.totalBytes > 0L) ((item.transferredBytes * 100L) / item.totalBytes).toInt().coerceIn(0, 100) else 0
                val rem = (item.totalBytes - item.transferredBytes).coerceAtLeast(0L)
                val tag = if (item.isUpload) "↑" else "↓"
                val st = if (item.status == TransferStatus.QUEUED) "Queued · ${formatBytes(item.totalBytes)}" else "$p% · ${formatBytes(item.transferredBytes)} done · ${formatBytes(rem)} left"
                inbox.addLine("$tag ${item.name} · $st")
            }
            builder.setStyle(inbox)
        }
        return builder.build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Background Transfers",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps TeleDrive uploads & downloads running in the background"
                setShowBadge(false)
            }
            nm.createNotificationChannel(ch)
        }
    }

    private fun acquireWakeLock() {
        try {
            val wl = wakeLock ?: return
            if (!wl.isHeld) {
                wl.acquire(60 * 60 * 1000L)
            }
        } catch (_: Throwable) {}
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Throwable) {}
    }

    override fun onDestroy() {
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }
}
