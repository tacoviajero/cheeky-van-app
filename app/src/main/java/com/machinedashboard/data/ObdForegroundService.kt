package com.machinedashboard.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.machinedashboard.R
import com.machinedashboard.domain.ConnectionError
import com.machinedashboard.presentation.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ObdForegroundService : Service() {
    private val session get() = (application as TelemetryApplication).session
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observer: Job? = null
    private var renewal: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var ownedGeneration: Long? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_DISCONNECT) {
            session.selection.value.let { session.stopLive(it.generation) }
            stopSelf(startId)
            return START_NOT_STICKY
        }
        val selected = session.selection.value
        // Promote even if the user cancelled while the service launch was pending.
        try {
            val notification = notification()
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(
                    ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                )
            } else {
                startForeground(ID, notification)
            }
            if (!selected.liveRequested) {
                stopSelf(startId)
                return START_NOT_STICKY
            }
            ownedGeneration = selected.generation
            holdCpu()
            session.activate(selected.generation)
            observer?.cancel()
            observer = scope.launch {
                session.selection.collect {
                    if (!it.liveRequested) {
                        releaseCpu()
                        stopSelf(startId)
                    }
                }
            }
        } catch (_: SecurityException) {
            if (selected.liveRequested) {
                session.fail(
                    selected.generation,
                    ConnectionError.PERMISSION
                )
            }
            stopSelf(startId)
        } catch (_: IllegalStateException) {
            if (selected.liveRequested) {
                session.fail(
                    selected.generation,
                    ConnectionError.CONNECTION
                )
            }
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    private fun notification(): Notification {
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(
                NotificationChannel(
                    CHANNEL,
                    getString(R.string.obd_notification_channel),
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        }
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val disconnect = PendingIntent.getService(
            this,
            1,
            Intent(this, ObdForegroundService::class.java).setAction(ACTION_DISCONNECT),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_obd_notification)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.obd_notification_text))
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, getString(R.string.disconnect), disconnect)
            .build()
    }

    private fun holdCpu() {
        if (renewal != null) return
        val power = getSystemService(PowerManager::class.java) ?: return
        val lock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "CheekyVan:OBD")
        lock.setReferenceCounted(false)
        wakeLock = lock
        // Bound each lease; renew only while an explicitly requested live session exists.
        lock.acquire(600000L)
        renewal = scope.launch {
            while (true) {
                delay(300000L)
                lock.acquire(600000L)
            }
        }
    }

    private fun releaseCpu() {
        renewal?.cancel()
        renewal = null
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    override fun onDestroy() {
        observer?.cancel()
        releaseCpu()
        ownedGeneration?.let(session::stopLive)
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val ACTION_DISCONNECT = "com.machinedashboard.DISCONNECT_OBD"
        private const val CHANNEL = "obd_connection"
        private const val ID = 1

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, ObdForegroundService::class.java)
            )
        }
    }
}
