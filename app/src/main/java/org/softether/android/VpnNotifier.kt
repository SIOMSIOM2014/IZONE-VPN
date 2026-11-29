package org.softether.android

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.izone.vpn.MainActivity

internal object VpnNotifier {
    const val CHANNEL_ID = "izone_softether_vpn"
    const val NOTIFICATION_ID = 42

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "IZONE VPN connection", NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    fun build(context: Context, text: String): Notification {
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val openApp = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            flags
        )
        val stop = PendingIntent.getService(
            context, 1,
            Intent(context, VpnEngine::class.java).setAction(VpnEngine.ACTION_STOP),
            flags
        )
        return Notification.Builder(context, CHANNEL_ID)
            .setContentTitle("IZONE VPN")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setOngoing(true)
            .setContentIntent(openApp)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Disconnect", stop)
            .build()
    }

    fun notifyText(context: Context, text: String) {
        runCatching {
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .notify(NOTIFICATION_ID, build(context, text))
        }
    }

    fun broadcastState(context: Context) {
        runCatching {
            context.sendBroadcast(Intent(VpnEngine.ACTION_STATE_CHANGED).setPackage(context.packageName))
        }
    }
}
