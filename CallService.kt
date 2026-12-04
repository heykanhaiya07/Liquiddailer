package com.kanhaiya.liquidglassdialer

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
import androidx.core.app.NotificationCompat

/**
 * Call ke dauraan background me chalne wali Foreground Service.
 * Isi ki wajah se call ke time app background me mara nahi jaata
 * aur notification bar me "call chal rahi hai" dikhta rehta hai.
 *
 * Chalane ke liye: CallService.start(context, "Naam", "Number")
 * Band karne ke liye: CallService.stop(context)
 */
class CallService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val name = intent?.getStringExtra(EXTRA_NAME).orEmpty()
        val number = intent?.getStringExtra(EXTRA_NUMBER).orEmpty()
        val notification = buildNotification(name.ifEmpty { number })
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIF_ID, notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL or
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIF_ID, notification)
        }
        // System mare to service khud wapas start ho
        return START_STICKY
    }

    private fun buildNotification(title: String): Notification {
        val channelId = "ongoing_call"
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(channelId, "Ongoing Call", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.sym_action_call)
            .setContentTitle("Call chal rahi hai")
            .setContentText(title)
            .setContentIntent(openApp)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val NOTIF_ID = 42
        private const val EXTRA_NAME = "name"
        private const val EXTRA_NUMBER = "number"

        fun start(context: Context, name: String, number: String) {
            val intent = Intent(context, CallService::class.java)
                .putExtra(EXTRA_NAME, name)
                .putExtra(EXTRA_NUMBER, number)
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, CallService::class.java)) }
        }
    }
}
