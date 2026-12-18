package io.github.antoniojf.langflip

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

object Notifier {
    /*
     * Android fixes a channel's importance when the channel is first created; the app
     * can't raise it later. The first channel ("switch") was DEFAULT importance, which
     * never pops up. So that one is deleted and replaced by a HIGH-importance channel
     * under a new id, which pops up and shows its full text on the lock screen.
     */
    private const val CHANNEL = "switch_alert"
    private const val OLD_CHANNEL = "switch"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.deleteNotificationChannel(OLD_CHANNEL)
        val channel = NotificationChannel(
            CHANNEL,
            context.getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun announce(context: Context, lang: Lang) = post(context, 1, lang.headline, lang.body)

    fun failed(context: Context, error: Throwable?) = post(
        context,
        2,
        context.getString(R.string.failed_title),
        context.getString(R.string.failed_body, error?.javaClass?.simpleName ?: "unknown"),
    )

    private fun post(context: Context, id: Int, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED
        ) return
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            // Nothing private here, so show the full text on the lock screen,
            // even when "hide sensitive content" is on.
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCategory(Notification.CATEGORY_REMINDER)
            .build()
        context.getSystemService(NotificationManager::class.java)?.notify(id, notification)
    }
}
