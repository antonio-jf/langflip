package io.github.antoniojf.langflip

import android.content.Context
import java.time.LocalDate

/** Everything the app remembers, kept in one SharedPreferences file. */
class Prefs(context: Context) {
    private val p = context.applicationContext.getSharedPreferences("langflip", Context.MODE_PRIVATE)

    var active: Set<String>
        get() = p.getStringSet("active", null)?.toSet() ?: Langs.all.map { it.id }.toSet()
        set(value) = p.edit().putStringSet("active", value.toSet()).apply()

    var hour: Int
        get() = p.getInt("hour", 6)
        set(value) = p.edit().putInt("hour", value).apply()

    var minute: Int
        get() = p.getInt("minute", 0)
        set(value) = p.edit().putInt("minute", value).apply()

    /** Bit 0 = Monday … bit 6 = Sunday. */
    var days: Int
        get() = p.getInt("days", 0x7F)
        set(value) = p.edit().putInt("days", value).apply()

    var randomMode: Boolean
        get() = p.getBoolean("random", true)
        set(value) = p.edit().putBoolean("random", value).apply()

    var noRepeat: Boolean
        get() = p.getBoolean("noRepeat", true)
        set(value) = p.edit().putBoolean("noRepeat", value).apply()

    var theme: String
        get() = p.getString("theme", "departure") ?: "departure"
        set(value) = p.edit().putString("theme", value).apply()

    /** The language the last successful switch landed on. */
    var current: String?
        get() = p.getString("current", null)
        set(value) = p.edit().putString("current", value).apply()

    /** What went wrong on the last failed switch, shown on the Today screen; null after a success. */
    var lastError: String?
        get() = p.getString("lastError", null)
        set(value) = p.edit().putString("lastError", value).apply()

    var onboarded: Boolean
        get() = p.getBoolean("onboarded", false)
        set(value) = p.edit().putBoolean("onboarded", value).apply()

    fun history(): Map<LocalDate, String> =
        (p.getString("history", "") ?: "")
            .split(',')
            .mapNotNull { entry ->
                val parts = entry.split(':')
                if (parts.size != 2) return@mapNotNull null
                runCatching { LocalDate.parse(parts[0]) to parts[1] }.getOrNull()
            }
            .toMap()

    fun addHistory(date: LocalDate, id: String) {
        val updated = (history() + (date to id))
            .entries
            .sortedByDescending { it.key }
            .take(21)
            .joinToString(",") { "${it.key}:${it.value}" }
        p.edit().putString("history", updated).apply()
    }
}
