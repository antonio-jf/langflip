package io.github.antoniojf.langflip

import androidx.compose.ui.graphics.Color

data class Palette(
    val id: String,
    val name: String,
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val tile: Color,
    val accent: Color,
    val onAccent: Color,
    val text: Color,
    val muted: Color,
    val line: Color,
)

object Palettes {
    val all = listOf(
        Palette(
            "departure", "Departure", true,
            bg = Color(0xFF121416), surface = Color(0xFF1C1F23), tile = Color(0xFF24282D),
            accent = Color(0xFFF2B43A), onAccent = Color(0xFF121416),
            text = Color(0xFFF2EFE8), muted = Color(0xFFA3A8AE), line = Color(0xFF2E3338),
        ),
        Palette(
            "paper", "Paper", false,
            bg = Color(0xFFF4F1EA), surface = Color(0xFFFFFFFF), tile = Color(0xFFE8E3D8),
            accent = Color(0xFFB4441F), onAccent = Color(0xFFFFFFFF),
            text = Color(0xFF1D1B18), muted = Color(0xFF5F5A52), line = Color(0xFFDDD7CA),
        ),
        Palette(
            "matcha", "Matcha", true,
            bg = Color(0xFF0F1A14), surface = Color(0xFF17251D), tile = Color(0xFF20322A),
            accent = Color(0xFF8FD694), onAccent = Color(0xFF0F1A14),
            text = Color(0xFFEEF3EC), muted = Color(0xFF9DB0A3), line = Color(0xFF26392F),
        ),
        Palette(
            "riviera", "Riviera", false,
            bg = Color(0xFFF2F6FA), surface = Color(0xFFFFFFFF), tile = Color(0xFFDDE7F1),
            accent = Color(0xFF1F5FA8), onAccent = Color(0xFFFFFFFF),
            text = Color(0xFF0F1B2A), muted = Color(0xFF4F5E70), line = Color(0xFFD3DEE9),
        ),
    )

    fun byId(id: String): Palette = all.firstOrNull { it.id == id } ?: all.first()
}
