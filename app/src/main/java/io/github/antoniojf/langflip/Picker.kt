package io.github.antoniojf.langflip

import kotlin.random.Random

object Picker {
    /** The language that sits out of tomorrow's random draw, if any. */
    fun excluded(prefs: Prefs): String? {
        val active = Langs.all.filter { it.id in prefs.active }
        return if (prefs.randomMode && prefs.noRepeat && active.size > 1) prefs.current else null
    }

    fun pick(prefs: Prefs, random: Random = Random.Default): Lang? {
        val order = Langs.all.map { it.id }
        val active = order.filter { it in prefs.active }
        if (active.isEmpty()) return null
        val last = prefs.current

        if (!prefs.randomMode) {
            val start = order.indexOf(last)
            for (step in 1..order.size) {
                val candidate = order[(start + step).mod(order.size)]
                if (candidate in active && (candidate != last || active.size == 1)) {
                    return Langs.byId(candidate)
                }
            }
            return Langs.byId(active.first())
        }

        val pool = if (prefs.noRepeat && active.size > 1) active.filter { it != last } else active
        return Langs.byId(pool.random(random))
    }
}
