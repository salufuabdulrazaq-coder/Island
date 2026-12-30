package com.example.island.service

import android.app.Notification
import android.media.session.MediaSession
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.island.state.IslandActivityItem
import com.example.island.state.IslandStateManager

class IslandNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        val extras = notification.extras

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()

        if (title.isNullOrEmpty() && text.isNullOrEmpty()) return

        val isMedia = extras.containsKey(Notification.EXTRA_MEDIA_SESSION) ||
            notification.category == Notification.CATEGORY_TRANSPORT ||
            extras.getParcelable<MediaSession.Token>(Notification.EXTRA_MEDIA_SESSION) != null

        val displayTitle = title ?: text ?: "Notification"
        val displaySubtitle = if (title != null && !text.isNullOrEmpty()) text else ""

        IslandStateManager.upsertActivity(
            IslandActivityItem(
                id = "${sbn.packageName}:${sbn.id}",
                packageName = sbn.packageName,
                title = displayTitle,
                subtitle = displaySubtitle,
                isMedia = isMedia
            )
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val notificationId = sbn ?: return
        IslandStateManager.removeActivity("${notificationId.packageName}:${notificationId.id}")
    }
}
