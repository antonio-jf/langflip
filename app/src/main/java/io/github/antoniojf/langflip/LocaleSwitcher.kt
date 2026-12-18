package io.github.antoniojf.langflip

import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import org.lsposed.hiddenapibypass.HiddenApiBypass
import java.util.Locale

/**
 * Changes the phone's system language. Android only allows this for apps holding
 * CHANGE_CONFIGURATION, which is granted once with:
 *   adb shell pm grant io.github.antoniojf.langflip android.permission.CHANGE_CONFIGURATION
 */
object LocaleSwitcher {
    const val PERMISSION = "android.permission.CHANGE_CONFIGURATION"
    const val GRANT_COMMAND =
        "adb shell pm grant io.github.antoniojf.langflip android.permission.CHANGE_CONFIGURATION"

    fun hasPermission(context: Context): Boolean =
        context.checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED

    fun apply(context: Context, locale: Locale): Result<Unit> = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            HiddenApiBypass.addHiddenApiExemptions("")
        }
        val locales = LocaleList(locale)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && viaLocaleManager(context, locales)) {
            return@runCatching
        }
        viaActivityManager(locales)
    }

    /** Android 13+: LocaleManager.setSystemLocales (a system API). */
    private fun viaLocaleManager(context: Context, locales: LocaleList): Boolean = try {
        val manager = context.getSystemService(Context.LOCALE_SERVICE)
            ?: throw IllegalStateException("No LocaleManager")
        manager.javaClass
            .getMethod("setSystemLocales", LocaleList::class.java)
            .invoke(manager, locales)
        true
    } catch (e: Throwable) {
        false
    }

    /** The classic path used by locale-switcher apps since Android 7. */
    private fun viaActivityManager(locales: LocaleList) {
        val service = Class.forName("android.app.ActivityManager")
            .getMethod("getService")
            .invoke(null) ?: throw IllegalStateException("No ActivityManager service")
        val iface = Class.forName("android.app.IActivityManager")
        val config = iface.getMethod("getConfiguration").invoke(service) as Configuration
        config.setLocales(locales)
        runCatching { Configuration::class.java.getField("userSetLocale").setBoolean(config, true) }
        iface.getMethod("updatePersistentConfiguration", Configuration::class.java)
            .invoke(service, config)
    }
}
