package io.github.antoniojf.langflip

import java.util.Locale

/** One language in the draw, plus the notification written in that language. */
data class Lang(
    val id: String,
    val code: String,
    val native: String,
    val english: String,
    val tag: String,
    val headline: String,
    val body: String,
) {
    val locale: Locale get() = Locale.forLanguageTag(tag)

    /** This language's name in the phone's current language, e.g. "italiano", "Italienisch", "意大利文". */
    fun displayName(inLocale: Locale = Locale.getDefault()): String = locale.getDisplayLanguage(inLocale)

    /** Same, capitalised for use as a label. */
    fun displayLabel(inLocale: Locale = Locale.getDefault()): String =
        displayName(inLocale).replaceFirstChar { it.titlecase(inLocale) }
}

object Langs {
    val all: List<Lang> = listOf(
        Lang(
            "IT", "IT", "Italiano", "Italian", "it-IT",
            "Oggi: italiano",
            "Il tuo telefono parla italiano fino al prossimo cambio. In bocca al lupo!",
        ),
        Lang(
            "FR", "FR", "Français", "French", "fr-FR",
            "Aujourd'hui : français",
            "Ton téléphone parle français jusqu'au prochain changement. Bon courage !",
        ),
        Lang(
            "DE", "DE", "Deutsch", "German", "de-DE",
            "Heute: Deutsch",
            "Dein Handy spricht Deutsch bis zum nächsten Wechsel. Viel Erfolg!",
        ),
        Lang(
            "ES", "ES", "Español", "Spanish", "es-MX",
            "Hoy: español",
            "Tu teléfono habla español hasta el próximo cambio. ¡Suerte!",
        ),
        Lang(
            "EN", "EN", "English", "English", "en-US",
            "Today: English",
            "Your phone speaks English until the next switch. Good luck!",
        ),
        Lang(
            "ZH", "中", "中文", "Mandarin", "zh-CN",
            "今天：中文",
            "你的手机现在说中文，到下次切换为止。加油！",
        ),
        Lang(
            "RU", "RU", "Русский", "Russian", "ru-RU",
            "Сегодня: русский",
            "Твой телефон говорит по-русски до следующей смены. Удачи!",
        ),
        Lang(
            "KO", "한", "한국어", "Korean", "ko-KR",
            "오늘: 한국어",
            "다음 전환까지 휴대폰이 한국어로 말해요. 화이팅!",
        ),
    )

    fun byId(id: String?): Lang? = all.firstOrNull { it.id == id }
}
