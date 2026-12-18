package io.github.antoniojf.langflip

import android.app.Activity
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Notifier.ensureChannel(this)
        Scheduler.schedule(this)
        setContent { LangflipApp() }
    }
}

private data class Tab(@StringRes val label: Int, val icon: ImageVector)

private val tabs = listOf(
    Tab(R.string.tab_today, Icons.Filled.DateRange),
    Tab(R.string.tab_languages, Icons.AutoMirrored.Filled.List),
    Tab(R.string.tab_schedule, Icons.Filled.Notifications),
    Tab(R.string.tab_theme, Icons.Filled.Star),
)

@Composable
fun LangflipApp() {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }

    // Bumped after every settings change so screens re-read Prefs.
    var version by remember { mutableIntStateOf(0) }
    var configGranted by remember { mutableStateOf(LocaleSwitcher.hasConfigPermission(context)) }
    var canWrite by remember { mutableStateOf(LocaleSwitcher.canWriteSettings(context)) }
    val granted = configGranted && canWrite
    val recheck = {
        configGranted = LocaleSwitcher.hasConfigPermission(context)
        canWrite = LocaleSwitcher.canWriteSettings(context)
    }
    var tab by rememberSaveable { mutableIntStateOf(0) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                recheck()
                version++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    val changed: () -> Unit = {
        Scheduler.schedule(context)
        version++
    }

    val pal = Palettes.byId(remember(version) { prefs.theme })
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !pal.isDark
        controller.isAppearanceLightNavigationBars = !pal.isDark
    }

    val scheme = if (pal.isDark) {
        darkColorScheme(primary = pal.accent, onPrimary = pal.onAccent, background = pal.bg, surface = pal.surface)
    } else {
        lightColorScheme(primary = pal.accent, onPrimary = pal.onAccent, background = pal.bg, surface = pal.surface)
    }

    MaterialTheme(colorScheme = scheme) {
        Column(
            Modifier
                .fillMaxSize()
                .background(pal.bg)
                .systemBarsPadding(),
        ) {
            if (!granted || !prefs.onboarded) {
                SetupScreen(
                    pal = pal,
                    granted = granted,
                    configGranted = configGranted,
                    canWrite = canWrite,
                    onOpenWriteSettings = { LocaleSwitcher.openWriteSettings(context) },
                    onCheck = recheck,
                    onStart = {
                        prefs.onboarded = true
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermission.launch("android.permission.POST_NOTIFICATIONS")
                        }
                        changed()
                    },
                )
            } else {
                Box(Modifier.weight(1f)) {
                    // key(version) rebuilds the screen after a change so it re-reads Prefs.
                    key(version) {
                        when (tab) {
                            0 -> TodayScreen(prefs, pal)
                            1 -> LanguagesScreen(prefs, pal, changed)
                            2 -> ScheduleScreen(prefs, pal, changed)
                            else -> ThemeScreen(prefs, pal, changed)
                        }
                    }
                }
                BottomBar(pal, tab) { tab = it }
            }
        }
    }
}

@Composable
private fun BottomBar(pal: Palette, selected: Int, onSelect: (Int) -> Unit) {
    Column {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(pal.line),
        )
        Row(
            Modifier
                .fillMaxWidth()
                .height(72.dp)
                .padding(horizontal = 8.dp),
        ) {
            tabs.forEachIndexed { index, item ->
                val color = if (index == selected) pal.accent else pal.muted
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clickable { onSelect(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                ) {
                    Icon(item.icon, contentDescription = null, tint = color)
                    Text(
                        stringResource(item.label),
                        color = color,
                        fontSize = 12.sp,
                        fontWeight = if (index == selected) FontWeight.SemiBold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}

/** Thin outline helper reused by a few screens. */
internal fun Modifier.outline(width: androidx.compose.ui.unit.Dp, color: androidx.compose.ui.graphics.Color, radius: androidx.compose.ui.unit.Dp) =
    this.border(width, color, androidx.compose.foundation.shape.RoundedCornerShape(radius))
