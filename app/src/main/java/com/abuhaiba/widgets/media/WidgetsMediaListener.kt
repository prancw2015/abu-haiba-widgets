package com.abuhaiba.widgets.media

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

data class ActiveMediaInfo(
    val title: String = "لا يوجد تشغيل حالياً",
    val artist: String = "اضغط لفتح المشغّل",
    val isPlaying: Boolean = false
)

class WidgetsMediaListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        updateFromNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        updateFromNotifications()
    }

    private fun updateFromNotifications() {
        runCatching {
            val active = activeNotifications ?: return
            for (sbn in active) {
                val n = sbn.notification ?: continue
                if (n.category == Notification.CATEGORY_TRANSPORT ||
                    n.extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true
                ) {
                    val title = n.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
                    val artist = n.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
                    if (title.isNotBlank()) {
                        currentMedia = ActiveMediaInfo(
                            title = title,
                            artist = artist.ifBlank { sbn.packageName },
                            isPlaying = true
                        )
                        return
                    }
                }
            }
            currentMedia = ActiveMediaInfo()
        }
    }

    companion object {
        @Volatile
        var currentMedia: ActiveMediaInfo = ActiveMediaInfo()
            private set

        fun isListenerEnabled(context: Context): Boolean {
            val cn = ComponentName(context, WidgetsMediaListener::class.java)
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
            return flat.contains(cn.flattenToString())
        }
    }
}
