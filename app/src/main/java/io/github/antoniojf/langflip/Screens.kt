package io.github.antoniojf.langflip

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.annotation.StringRes
import android.text.format.DateFormat
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private val Mono = FontFamily.Monospace

// ---------------------------------------------------------------- shared pieces

@Composable
private fun ScreenColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        content = content,
    )
}

@Composable
private fun Header(title: String, subtitle: String, pal: Palette) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, color = pal.text, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = pal.muted, fontSize = 15.sp)
    }
}

@Composable
private fun Label(text: String, pal: Palette) {
    Text(
        text.uppercase(Locale.ROOT),
        color = pal.muted,
        fontFamily = Mono,
        fontSize = 12.sp,
        letterSpacing = 1.5.sp,
    )
}

@Composable
private fun Card(pal: Palette, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(pal.surface)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}

@Composable
private fun CodeTile(
    code: String,
    modifier: Modifier,
    bg: Color,
    fg: Color,
    border: Color = Color.Transparent,
    strike: Boolean = false,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            code,
            color = fg,
            fontFamily = Mono,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            textDecoration = if (strike) TextDecoration.LineThrough else null,
        )
    }
}

@Composable
private fun Toggle(checked: Boolean, pal: Palette, onChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedTrackColor = pal.accent,
            checkedThumbColor = pal.onAccent,
            checkedBorderColor = pal.accent,
            uncheckedTrackColor = pal.line,
            uncheckedThumbColor = pal.muted,
            uncheckedBorderColor = pal.line,
        ),
    )
}

/** The split-flap word, sized to fit the screen. */
@Composable
private fun FlapBoard(word: String, pal: Palette) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val n = word.length.coerceAtLeast(1)
        val gap = 3.dp
        val tileWidth: Dp = ((maxWidth - gap * (n - 1)) / n).coerceAtMost(40.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            word.forEach { ch ->
                Box(
                    Modifier
                        .width(tileWidth)
                        .height(tileWidth * 1.45f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(pal.tile),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        ch.toString(),
                        color = pal.accent,
                        fontFamily = Mono,
                        fontWeight = FontWeight.Bold,
                        fontSize = (tileWidth.value * 0.78f).sp,
                    )
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(pal.bg),
                    )
                }
            }
        }
    }
}

private val hhmm: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/** A short weekday + date in the phone's language, e.g. "Thu, Dec 18", "gio 18 dic", "12月18日周四". */
private fun shortDate(date: java.time.temporal.TemporalAccessor): String {
    val locale = Locale.getDefault()
    return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEdMMM"), locale).format(date)
}

private fun dayLetter(day: DayOfWeek): String = day.getDisplayName(TextStyle.NARROW, Locale.getDefault())

@Composable
private fun formatNext(next: ZonedDateTime): String {
    val today = LocalDate.now()
    val time = next.format(hhmm)
    return when (next.toLocalDate()) {
        today -> stringResource(R.string.next_today, time)
        today.plusDays(1) -> stringResource(R.string.next_tomorrow, time)
        else -> stringResource(R.string.next_date, shortDate(next), time)
    }
}

// ---------------------------------------------------------------- Today

@Composable
fun TodayScreen(prefs: Prefs, pal: Palette) {
    val current = Langs.byId(prefs.current)
    val next = Scheduler.nextTrigger(prefs)
    val active = Langs.all.filter { it.id in prefs.active }
    val excluded = Picker.excluded(prefs)
    val res = LocalContext.current.resources

    ScreenColumn {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "LANGFLIP",
                color = pal.accent,
                fontFamily = Mono,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 2.5.sp,
            )
            Text(
                shortDate(LocalDate.now()),
                color = pal.muted,
                fontSize = 13.sp,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Label(stringResource(R.string.today_label), pal)
            if (current != null) {
                FlapBoard(current.native.uppercase(current.locale), pal)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(R.string.today_phone_in, current.displayName()),
                        color = pal.text,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(stringResource(R.string.today_sink), color = pal.muted, fontSize = 15.sp)
                }
            } else {
                FlapBoard("??????", pal)
                Text(
                    stringResource(R.string.today_none),
                    color = pal.muted,
                    fontSize = 15.sp,
                )
            }
        }

        Card(pal) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.next_switch), color = pal.muted, fontSize = 13.sp)
                Text(
                    next?.let { formatNext(it) } ?: stringResource(R.string.next_off),
                    color = pal.text,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            val pool = when {
                active.isEmpty() -> stringResource(R.string.pool_none)
                !prefs.randomMode -> res.getQuantityString(R.plurals.pool_order, active.size, active.size)
                excluded != null -> res.getQuantityString(R.plurals.pool_random, active.size, active.size) + " " +
                    stringResource(R.string.pool_sits_out, Langs.byId(excluded)?.displayLabel() ?: excluded)
                else -> res.getQuantityString(R.plurals.pool_random, active.size, active.size)
            }
            Text(pool, color = pal.muted, fontSize = 14.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Langs.all.forEach { lang ->
                    val on = lang.id in prefs.active && lang.id != excluded
                    CodeTile(
                        lang.code,
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f),
                        bg = if (on) pal.tile else Color.Transparent,
                        fg = if (on) pal.text else pal.muted,
                        strike = !on,
                    )
                }
            }
        }

        prefs.lastError?.let { error ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, pal.accent, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.today_last_error), color = pal.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                SelectionContainer {
                    Text(error, color = pal.text, fontFamily = Mono, fontSize = 12.sp, lineHeight = 17.sp)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Label(stringResource(R.string.this_week), pal)
            WeekRow(prefs, pal)
        }
    }
}

@Composable
private fun WeekRow(prefs: Prefs, pal: Palette) {
    val today = LocalDate.now()
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val history = prefs.history()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        (0L until 7L).forEach { offset ->
            val date = monday.plusDays(offset)
            val code = history[date]?.let { Langs.byId(it)?.code }
            val isToday = date == today
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    dayLetter(date.dayOfWeek),
                    color = pal.muted,
                    fontSize = 12.sp,
                )
                when {
                    isToday && code != null -> CodeTile(
                        code, Modifier.fillMaxWidth().height(44.dp),
                        bg = pal.accent, fg = pal.onAccent,
                    )
                    code != null -> CodeTile(
                        code, Modifier.fillMaxWidth().height(44.dp),
                        bg = pal.surface, fg = pal.text,
                    )
                    else -> CodeTile(
                        if (date.isBefore(today)) "·" else "?",
                        Modifier.fillMaxWidth().height(44.dp),
                        bg = Color.Transparent, fg = pal.muted, border = pal.line,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Languages

@Composable
fun LanguagesScreen(prefs: Prefs, pal: Palette, changed: () -> Unit) {
    val active = prefs.active
    ScreenColumn {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.langs_title), color = pal.text, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Row {
                Text(stringResource(R.string.langs_subtitle) + " ", color = pal.muted, fontSize = 15.sp)
                Text(
                    stringResource(R.string.langs_active, active.size, Langs.all.size),
                    color = pal.accent,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        Column {
            Langs.all.forEach { lang ->
                val on = lang.id in active
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    CodeTile(
                        lang.code,
                        Modifier.size(44.dp),
                        bg = if (on) pal.tile else Color.Transparent,
                        fg = if (on) pal.accent else pal.muted,
                    )
                    Column(Modifier.weight(1f)) {
                        Text(lang.native, color = pal.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text(lang.displayLabel(), color = pal.muted, fontSize = 13.sp)
                    }
                    Toggle(on, pal) { checked ->
                        prefs.active = if (checked) active + lang.id else active - lang.id
                        changed()
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(pal.line),
                )
            }
        }

        if (active.size < 2) {
            Text(
                stringResource(R.string.langs_min),
                color = pal.accent,
                fontSize = 14.sp,
            )
        }
    }
}

// ---------------------------------------------------------------- Schedule

/** Morning 5:00–11:59, afternoon 12:00–16:59, evening 17:00–18:59, night 19:00–4:59. */
@StringRes
internal fun switchEveryLabel(hour: Int): Int = when (hour) {
    in 5..11 -> R.string.sched_every_morning
    in 12..16 -> R.string.sched_every_afternoon
    in 17..18 -> R.string.sched_every_evening
    else -> R.string.sched_every_night
}

@Composable
fun ScheduleScreen(prefs: Prefs, pal: Palette, changed: () -> Unit) {
    val context = LocalContext.current

    // The time on screen. While − / + is held it changes here only; it's saved
    // (and the alarm rescheduled) when the button is let go, so the screen
    // isn't rebuilt mid-press.
    var minutes by remember { mutableIntStateOf(prefs.hour * 60 + prefs.minute) }

    fun preview(m: Int) {
        minutes = ((m % 1440) + 1440) % 1440
    }

    fun commit() {
        prefs.hour = minutes / 60
        prefs.minute = minutes % 60
        changed()
    }

    ScreenColumn {
        Header(stringResource(R.string.sched_title), stringResource(R.string.sched_subtitle), pal)

        Card(pal) {
            Text(stringResource(switchEveryLabel(minutes / 60)), color = pal.muted, fontSize = 13.sp)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundButton("−", stringResource(R.string.sched_minus), pal, onStep = { preview(minutes - 1) }, onRelease = ::commit)
                Text(
                    String.format(Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60),
                    color = pal.accent,
                    fontFamily = Mono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 52.sp,
                    modifier = Modifier.clickable {
                        TimePickerDialog(
                            context,
                            { _, h, m ->
                                preview(h * 60 + m)
                                commit()
                            },
                            minutes / 60,
                            minutes % 60,
                            true,
                        ).show()
                    },
                )
                RoundButton("+", stringResource(R.string.sched_plus), pal, onStep = { preview(minutes + 1) }, onRelease = ::commit)
            }
            Text(
                stringResource(R.string.sched_hint),
                color = pal.muted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Label(stringResource(R.string.sched_days), pal)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DayOfWeek.values().forEach { day ->
                    val bit = 1 shl (day.value - 1)
                    val on = prefs.days and bit != 0
                    Box(
                        Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (on) pal.tile else Color.Transparent)
                            .border(1.dp, if (on) pal.tile else pal.line, RoundedCornerShape(10.dp))
                            .clickable {
                                prefs.days = prefs.days xor bit
                                changed()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            dayLetter(day),
                            color = if (on) pal.accent else pal.muted,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Label(stringResource(R.string.sched_how), pal)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(pal.surface)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Segment(stringResource(R.string.sched_random), prefs.randomMode, pal, Modifier.weight(1f)) {
                    prefs.randomMode = true
                    changed()
                }
                Segment(stringResource(R.string.sched_in_order), !prefs.randomMode, pal, Modifier.weight(1f)) {
                    prefs.randomMode = false
                    changed()
                }
            }
        }

        Card(pal) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.sched_no_repeat), color = pal.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.sched_no_repeat_detail), color = pal.muted, fontSize = 13.sp)
                }
                Toggle(prefs.noRepeat, pal) {
                    prefs.noRepeat = it
                    changed()
                }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(pal.line),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.sched_no_way_back), color = pal.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        stringResource(R.string.sched_no_way_back_detail),
                        color = pal.muted,
                        fontSize = 13.sp,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Icon(Icons.Filled.Lock, contentDescription = stringResource(R.string.locked), tint = pal.accent)
            }
        }
    }
}

/**
 * A tap steps once. Holding repeats, getting faster the longer it's held
 * (about 8 steps a second at first, up to about 30). [onRelease] runs when it's let go.
 */
@Composable
private fun RoundButton(
    label: String,
    description: String,
    pal: Palette,
    onStep: () -> Unit,
    onRelease: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val step by rememberUpdatedState(onStep)
    val release by rememberUpdatedState(onRelease)
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .border(1.dp, pal.line, CircleShape)
            .semantics {
                contentDescription = description
                role = Role.Button
                onClick {
                    step()
                    release()
                    true
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        step()
                        val repeater = scope.launch {
                            delay(400)
                            var interval = 120L
                            while (isActive) {
                                step()
                                delay(interval)
                                interval = (interval * 0.92).toLong().coerceAtLeast(30L)
                            }
                        }
                        tryAwaitRelease()
                        repeater.cancel()
                        release()
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = pal.text, fontSize = 22.sp)
    }
}

@Composable
private fun Segment(label: String, selected: Boolean, pal: Palette, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(44.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) pal.accent else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (selected) pal.onAccent else pal.muted,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

// ---------------------------------------------------------------- Theme

@Composable
fun ThemeScreen(prefs: Prefs, pal: Palette, changed: () -> Unit) {
    ScreenColumn {
        Header(stringResource(R.string.theme_title), stringResource(R.string.theme_subtitle), pal)

        Card(pal) {
            Label(stringResource(R.string.theme_preview), pal)
            FlapBoard("FRANÇAIS", pal)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.theme_next, "06:00"), color = pal.muted, fontSize = 14.sp)
                Box(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(pal.accent)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(stringResource(R.string.theme_button), color = pal.onAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Label(stringResource(R.string.theme_palettes), pal)
            Palettes.all.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { option ->
                        val selected = option.id == pal.id
                        Column(
                            Modifier
                                .weight(1f)
                                .height(96.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(option.bg)
                                .border(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) pal.accent else pal.line,
                                    RoundedCornerShape(14.dp),
                                )
                                .clickable {
                                    prefs.theme = option.id
                                    changed()
                                }
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(option.name, color = option.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(option.accent, option.tile, option.text).forEach { swatch ->
                                    Box(
                                        Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(1.dp, option.muted, CircleShape),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Setup

@Composable
fun SetupScreen(
    pal: Palette,
    granted: Boolean,
    configGranted: Boolean,
    canWrite: Boolean,
    onOpenWriteSettings: () -> Unit,
    onCheck: () -> Unit,
    onStart: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text(
            "LANGFLIP",
            color = pal.accent,
            fontFamily = Mono,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            letterSpacing = 2.5.sp,
        )
        Header(
            stringResource(R.string.setup_title),
            stringResource(R.string.setup_body),
            pal,
        )

        Step(1, stringResource(R.string.setup_step1), stringResource(R.string.setup_step1_detail), pal)
        Step(2, stringResource(R.string.setup_step2), stringResource(R.string.setup_step2_detail), pal)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(pal.surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                StepNumber(3, pal)
                Text(stringResource(R.string.setup_step3), color = pal.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
            SelectionContainer {
                Text(
                    LocaleSwitcher.GRANT_COMMAND,
                    color = pal.text,
                    fontFamily = Mono,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(pal.bg)
                        .padding(12.dp),
                )
            }
            if (configGranted) DoneMark(pal)
        }

        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(pal.surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                StepNumber(4, pal)
                Column {
                    Text(stringResource(R.string.setup_step4), color = pal.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.setup_step4_detail), color = pal.muted, fontSize = 13.sp)
                }
            }
            if (canWrite) {
                DoneMark(pal)
            } else {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, pal.accent, RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenWriteSettings),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(R.string.setup_open_settings), color = pal.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.setup_permission), color = pal.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Box(
                Modifier
                    .clip(RoundedCornerShape(15.dp))
                    .border(1.dp, if (granted) Color(0xFF3FB87F) else pal.accent, RoundedCornerShape(15.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    stringResource(if (granted) R.string.setup_granted else R.string.setup_not_granted),
                    color = if (granted) Color(0xFF3FB87F) else pal.accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(pal.accent)
                .clickable { if (granted) onStart() else onCheck() },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(if (granted) R.string.setup_start else R.string.setup_check),
                color = pal.onAccent,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun DoneMark(pal: Palette) {
    Text(
        "✓ " + stringResource(R.string.setup_granted),
        color = Color(0xFF3FB87F),
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun StepNumber(n: Int, pal: Palette) {
    Box(
        Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(pal.tile),
        contentAlignment = Alignment.Center,
    ) {
        Text("$n", color = pal.accent, fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
private fun Step(n: Int, title: String, detail: String, pal: Palette) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(pal.surface)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepNumber(n, pal)
        Column {
            Text(title, color = pal.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(detail, color = pal.muted, fontSize = 13.sp)
        }
    }
}
