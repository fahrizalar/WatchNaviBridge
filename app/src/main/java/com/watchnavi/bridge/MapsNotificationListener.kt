package com.watchnavi.bridge

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class MapsNotificationListener : NotificationListenerService() {

    private var lastSentCue: WatchCue? = null

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName !in SUPPORTED_NAV_PACKAGES) return

        val extras = sbn.notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val text = bigText.ifBlank {
            extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        }
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()

        val useAscii = WatchPrefs.useAsciiArrows(applicationContext)
        val cue = NavigationFormatter.parseAndFormat(title, text, subText, useAscii) ?: return
        if (NavigationFormatter.shouldNotifyWatch(lastSentCue, cue)) {
            lastSentCue = cue
            WatchNotifier.sendCue(applicationContext, cue)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn?.packageName in SUPPORTED_NAV_PACKAGES) {
            lastSentCue = null
        }
    }

    companion object {
        private val SUPPORTED_NAV_PACKAGES = setOf(
            "com.google.android.apps.maps",
            "com.google.android.apps.mapslite",
            "com.waze"
        )
    }
}
