package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.FileManagerApp
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class OperationService : Service() {

    companion object {
        const val CHANNEL_OPERATIONS = "channel_operations"
        const val CHANNEL_INDEXING = "channel_indexing"
        const val CHANNEL_REMINDERS = "channel_reminders"
        private const val NOTIFICATION_ID = 1001

        fun ensureChannels(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_OPERATIONS,
                        context.getString(R.string.channel_operations),
                        NotificationManager.IMPORTANCE_LOW
                    )
                )
                nm.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_INDEXING,
                        context.getString(R.string.channel_indexing),
                        NotificationManager.IMPORTANCE_MIN
                    )
                )
                nm.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_REMINDERS,
                        context.getString(R.string.channel_reminders),
                        NotificationManager.IMPORTANCE_DEFAULT
                    )
                )
            }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var observerJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannels(this)
        val initial = NotificationCompat.Builder(this, CHANNEL_OPERATIONS)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(getString(R.string.app_name))
            .setContentText("Preparing file operation…")
            .setOngoing(true)
            .build()
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else 0
        runCatching {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, initial, fgsType)
        }

        val engine = (application as FileManagerApp).container.operationsEngine
        observerJob?.cancel()
        observerJob = serviceScope.launch {
            var lastEmit = 0L
            engine.activeProgress.collectLatest { prog ->
                if (prog == null) {
                    ServiceCompat.stopForeground(this@OperationService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    stopSelf()
                } else {
                    val now = System.currentTimeMillis()
                    if (now - lastEmit >= 100L) {
                        lastEmit = now
                        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        val notif = NotificationCompat.Builder(this@OperationService, CHANNEL_OPERATIONS)
                            .setSmallIcon(android.R.drawable.stat_sys_download)
                            .setContentTitle("${prog.type.displayName} (${prog.filesDone}/${prog.totalFiles})")
                            .setContentText(prog.currentFileName)
                            .setProgress(100, (prog.fraction * 100).toInt(), false)
                            .setOngoing(true)
                            .build()
                        runCatching { nm.notify(NOTIFICATION_ID, notif) }
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
