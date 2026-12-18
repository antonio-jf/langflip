package io.github.antoniojf.langflip

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.LocalDate

object Switcher {
    /** Picks today's language, switches the phone to it and announces it. */
    fun run(context: Context): Lang? {
        val prefs = Prefs(context)
        val lang = Picker.pick(prefs) ?: return null
        val result = LocaleSwitcher.apply(context, lang.locale)
        if (result.isSuccess) {
            prefs.current = lang.id
            prefs.lastError = null
            prefs.addHistory(LocalDate.now(), lang.id)
            Notifier.announce(context, lang)
        } else {
            val detail = result.exceptionOrNull()?.let { (it as? LocaleSwitcher.SwitchFailed)?.message ?: LocaleSwitcher.describe(it) }
                ?: "unknown"
            prefs.lastError = "${java.time.LocalDateTime.now().withNano(0)} → ${lang.tag}: $detail"
            Notifier.failed(context, detail)
        }
        return lang
    }
}

/** Fired by the alarm at the chosen time. */
class SwitchReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Switcher.run(context)
        Scheduler.schedule(context)
    }
}

/** Puts the alarm back after a reboot, an app update or a clock change. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Scheduler.schedule(context)
    }
}
