package com.watchnavi.bridge

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object WatchNotifier {

    const val CHANNEL_ID = "watch_nav_channel"
    const val BASE_NOTIFICATION_ID = 5001
    private var legacyIdOffset = 0
    private var lastPostedId = BASE_NOTIFICATION_ID
    const val ACTION_CUE_UPDATED = "com.watchnavi.bridge.CUE_UPDATED"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_ARROW = "extra_arrow"
    const val EXTRA_DISTANCE = "extra_distance"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Navigasi Smartwatch",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Mengirim arahan belok ringkas ke semua smartwatch (Redmi, Amazfit, Huawei, Universal)"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun sendCue(context: Context, cue: WatchCue) {
        ensureChannel(context)

        // Broadcast to MainActivity for live watch preview
        val previewIntent = Intent(ACTION_CUE_UPDATED).apply {
            setPackage(context.packageName)
            putExtra(EXTRA_TITLE, cue.watchTitle)
            putExtra(EXTRA_BODY, cue.watchBody)
            putExtra(EXTRA_ARROW, cue.arrow)
            putExtra(EXTRA_DISTANCE, cue.distanceLabel)
        }
        context.sendBroadcast(previewIntent)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val legacyMode = WatchPrefs.isLegacyRepostMode(context)
        val notificationManager = NotificationManagerCompat.from(context)

        val targetId = if (legacyMode) {
            // Cancel previous notification and rotate ID so older companion apps
            // (FitPro, Da Fit, VeryFit, Huawei Health, Zepp Life lawas) treat it as a fresh alert.
            notificationManager.cancel(lastPostedId)
            legacyIdOffset = (legacyIdOffset + 1) % 20
            BASE_NOTIFICATION_ID + 1 + legacyIdOffset
        } else {
            BASE_NOTIFICATION_ID
        }
        lastPostedId = targetId

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_nav_notification)
            .setContentTitle(cue.watchTitle)
            .setContentText(cue.watchBody.replace("\n", " | "))
            .setStyle(NotificationCompat.BigTextStyle().bigText(cue.watchBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(
                if (legacyMode) NotificationCompat.CATEGORY_MESSAGE
                else NotificationCompat.CATEGORY_NAVIGATION
            )
            .setOnlyAlertOnce(false)
            .setContentIntent(openAppIntent)
            .setAutoCancel(legacyMode)

        if (legacyMode) {
            builder.setDefaults(NotificationCompat.DEFAULT_VIBRATE)
        }

        notificationManager.notify(targetId, builder.build())
    }
}
