package com.networkanalyzer.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.networkanalyzer.MainActivity
import com.networkanalyzer.R

class NetworkTaskService : Service() {

    companion object {
        const val CHANNEL_ID = "network_tasks"
        const val NOTIFICATION_ID = 1
        const val EXTRA_TASK_NAME = "task_name"

        private const val ACTION_STOP = "com.networkanalyzer.action.STOP_TASK"

        fun start(context: Context, taskName: String) {
            val intent = Intent(context, NetworkTaskService::class.java).apply {
                putExtra(EXTRA_TASK_NAME, taskName)
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, NetworkTaskService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val taskName = intent?.getStringExtra(EXTRA_TASK_NAME) ?: "Network task"
        startForeground(NOTIFICATION_ID, buildNotification(taskName))
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Network Tasks",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows progress of long-running network operations"
            setShowBadge(false)
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(taskName: String): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, NetworkTaskService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(taskName)
            .setContentText("Running in background...")
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setContentIntent(contentPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Cancel",
                stopPendingIntent
            )
            .build()
    }
}
