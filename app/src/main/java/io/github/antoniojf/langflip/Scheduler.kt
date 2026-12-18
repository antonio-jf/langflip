package io.github.antoniojf.langflip

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.ZonedDateTime

object Scheduler {
    private const val ACTION = "io.github.antoniojf.langflip.SWITCH"

    /** The next time the switch should fire, or null if no day is selected. */
    fun nextTrigger(prefs: Prefs, now: ZonedDateTime = ZonedDateTime.now()): ZonedDateTime? {
        val days = prefs.days and 0x7F
        if (days == 0) return null
        var t = now.withHour(prefs.hour).withMinute(prefs.minute).withSecond(0).withNano(0)
        if (!t.isAfter(now)) t = t.plusDays(1)
        repeat(8) {
            val bit = 1 shl (t.dayOfWeek.value - 1)
            if (days and bit != 0) return t
            t = t.plusDays(1)
        }
        return null
    }

    fun schedule(context: Context) {
        val prefs = Prefs(context)
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = pendingIntent(context)
        alarms.cancel(pending)
        if (!prefs.onboarded) return
        val next = nextTrigger(prefs) ?: return
        val at = next.toInstant().toEpochMilli()

        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
        if (exactAllowed) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        }
    }

    private fun pendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, SwitchReceiver::class.java).setAction(ACTION),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}
