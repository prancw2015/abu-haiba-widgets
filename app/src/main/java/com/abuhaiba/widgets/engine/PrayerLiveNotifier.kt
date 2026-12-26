package com.abuhaiba.widgets.engine

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.abuhaiba.widgets.MainActivity
import com.abuhaiba.widgets.data.AppGlobalSettings

/**
 * Lightweight, silent ongoing prayer notification updated alongside the existing
 * 15-minute widget refresh job (zero extra background wakeups or battery drain).
 * Automatically highlights Ramadan status when inside the month of Ramadan.
 */
object PrayerLiveNotifier {

    private const val CHANNEL_ID = "abu_haiba_widgets_prayer_live"
    private const val NOTIFICATION_ID = 8830

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "مواقيت الصلاة الحية",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "إشعار هادئ يعرض الصلاة القادمة والوقت المتبقي"
                setShowBadge(false)
                enableLights(false)
                enableVibration(false)
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(ch)
        }
    }

    fun showOrUpdate(context: Context, settings: AppGlobalSettings) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannel(context)
        val info = PrayerEngine.computeToday(settings)
        val next = info.prayers.getOrNull(info.nextPrayerIndex) ?: return
        val nextTime = if (settings.use24Hour) next.time24 else next.time12

        val title = "${next.nameAr} • $nextTime (بعد ${info.remainingFormatted})"
        val hijri = "${info.hijriDay} ${info.hijriMonthAr} ${info.hijriYear}"
        val ramadanNote = if (info.daysToRamadan == 0) {
            val fastingLabel = when (next.id) {
                "fajr" -> " • موعد السحور"
                "maghrib" -> " • موعد الإفطار"
                else -> " • رمضان مبارك"
            }
            fastingLabel
        } else {
            ""
        }
        val body = "$hijri$ramadanNote"

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            95,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pi)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        runCatching { nm.notify(NOTIFICATION_ID, notif) }
    }

    fun clear(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        runCatching { nm.cancel(NOTIFICATION_ID) }
    }
}
