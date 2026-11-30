package dev.hztoggle

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.database.ContentObserver
import android.os.Handler
import android.os.IBinder
import android.os.Looper

/**
 * Watches Samsung's power-saving refresh settings and puts 120Hz back whenever One UI re-applies
 * its 60Hz limit (for example after a power saving option is changed). Runs only while the
 * "120Hz in power saving" switch is on.
 */
class KeepHzService : Service() {
    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            if (HzControl.hasPermission(this@KeepHzService) && !HzControl.isHighHzInPsm(this@KeepHzService)) {
                HzControl.setHighHzInPsm(this@KeepHzService, true)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Keeping 120Hz", NotificationManager.IMPORTANCE_MIN),
        )
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("Keeping 120Hz in power saving")
            .setOngoing(true)
            .build()
        startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)

        HzControl.watchedUris.forEach { contentResolver.registerContentObserver(it, false, observer) }
        observer.onChange(false)
    }

    override fun onDestroy() {
        contentResolver.unregisterContentObserver(observer)
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "keep_hz"
        private const val NOTIFICATION_ID = 1

        /** Starts or stops the watcher to match the user's "120Hz in power saving" choice. */
        fun sync(context: Context) {
            val intent = Intent(context, KeepHzService::class.java)
            if (HzControl.isKeepEnabled(context) && HzControl.hasPermission(context)) {
                context.startForegroundService(intent)
            } else {
                context.stopService(intent)
            }
        }
    }
}

/** Restarts the watcher after a reboot or an app update. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        KeepHzService.sync(context)
    }
}
