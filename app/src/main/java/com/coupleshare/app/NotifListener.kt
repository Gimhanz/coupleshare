package com.coupleshare.app

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.google.firebase.database.FirebaseDatabase

/**
 * Forwards notifications to the partner ONLY while "share notifications"
 * is turned on by the owner of this phone. The owner must grant
 * "Notification access" in Android Settings themselves — Android shows
 * this app in the Notification access list, so it is never hidden.
 */
class NotifListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!Prefs.shareNotifications(this)) return

        // Never forward our own app's notifications (avoids loops).
        if (sbn.packageName == packageName) return

        val pair = Prefs.getPairCode(this) ?: return
        val dev = Prefs.deviceId(this)

        val extras = sbn.notification.extras
        val title = extras.getCharSequence("android.title")?.toString() ?: ""
        val text = extras.getCharSequence("android.text")?.toString() ?: ""
        if (title.isBlank() && text.isBlank()) return

        FirebaseDatabase.getInstance()
            .getReference("pairs").child(pair).child(dev)
            .child("notifications").push()
            .setValue(
                mapOf(
                    "app" to sbn.packageName,
                    "title" to title,
                    "text" to text,
                    "time" to System.currentTimeMillis()
                )
            )
    }
}
