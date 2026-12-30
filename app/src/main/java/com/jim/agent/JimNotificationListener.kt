package com.jim.agent

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class JimNotificationListener : NotificationListenerService() {
    companion object {
        var lastSummary: String = "لا توجد إشعارات بعد"
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val pkg = sbn?.packageName ?: return
        val allowed = setOf(
            "com.whatsapp",
            "com.instagram.android",
            "com.facebook.katana",
            "com.facebook.orca",
            "org.telegram.messenger",
            "com.twitter.android",
            "com.zhiliaoapp.musically",
            "com.snapchat.android"
        )
        if (pkg !in allowed) return

        val extras = sbn.notification?.extras
        val title = extras?.getCharSequence("android.title")?.toString() ?: ""
        val text = extras?.getCharSequence("android.text")?.toString() ?: ""
        if (title.isNotBlank() || text.isNotBlank()) {
            lastSummary = "من $pkg: $title - $text"
        }
    }
}
