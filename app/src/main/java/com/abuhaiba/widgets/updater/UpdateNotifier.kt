package com.abuhaiba.widgets.updater

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.abuhaiba.widgets.MainActivity

object UpdateNotifier {

    private const val CHANNEL_ID = "abu_haiba_widgets_updates"
    private const val NOTIFICATION_ID = 8821
    private const val PREFS = "widgets_update_notif_prefs"
    private const val KEY_LAST_VERSION = "last_notified_version"
    const val EXTRA_OPEN_UPDATE = "extra_open_update"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "تحديثات Abu Haiba Widgets",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات توفر إصدار جديد من تطبيق الويدجت"
                setShowBadge(true)
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(ch)
        }
    }

    fun showUpdateAvailable(context: Context, info: AppUpdateInfo) {
        ensureChannel(context)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_LAST_VERSION, null) == info.versionName) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_UPDATE, true)
        }
        val pi = PendingIntent.getActivity(
            context,
            92,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("تحديث جديد متوفر — v${info.versionName}")
            .setContentText(info.releaseTitle.ifBlank { "اضغط لتنزيل وتثبيت التحديث الجديد" })
            .setStyle(NotificationCompat.BigTextStyle().bigText(info.releaseNotes.take(360)))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        runCatching {
            nm.notify(NOTIFICATION_ID, notif)
            prefs.edit().putString(KEY_LAST_VERSION, info.versionName).apply()
        }
    }

    fun clear(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(NOTIFICATION_ID)
    }

    fun resetLastNotified(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_LAST_VERSION).apply()
    }
}
