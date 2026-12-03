package com.w2t.app

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat

/**
 * Phone par aavta notifications vaanche che. Fakt WhatsApp / WhatsApp Business na.
 * WhatsApp ma kai pan send nathi thatu, ane WhatsApp account sathe koi connection nathi.
 */
class WaListenerService : NotificationListenerService() {

    private val packages = setOf("com.whatsapp", "com.whatsapp.w4b")
    private val countSuffix = Regex("\\s*\\(\\d+[^)]*\\)\\s*$")

    override fun onListenerConnected() {
        super.onListenerConnected()
        Engine.start(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName !in packages) return
        Engine.start(this)
        val n = sbn.notification ?: return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        val style = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(n) ?: return
        val title = style.conversationTitle?.toString()?.replace(countSuffix, "")?.trim()
        val isGroup = style.isGroupConversation ||
            (title != null && style.messages.any { it.person?.name != null && it.person?.name.toString() != title })
        val group = if (isGroup && !title.isNullOrBlank()) title else null

        for (m in style.messages) {
            Engine.onMessage(group, m.person?.name?.toString(), m.text, m.timestamp)
        }
    }
}
