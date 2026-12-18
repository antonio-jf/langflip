package io.github.antoniojf.langflip

import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import android.util.Log
import java.lang.reflect.InvocationTargetException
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

    private const val TAG = "Langflip"

    /** Thrown when every way of switching failed; [message] says how each one failed. */
    class SwitchFailed(message: String, cause: Throwable?) : Exception(message, cause)

    fun apply(context: Context, locale: Locale): Result<Unit> {
        val failures = mutableListOf<Pair<String, Throwable>>()

        if (!hasPermission(context)) {
            return Result.failure(
                SwitchFailed("CHANGE_CONFIGURATION is not granted. Run the adb grant command again.", null),
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { HiddenApiBypass.addHiddenApiExemptions("") }
                .onFailure { Log.w(TAG, "Hidden API exemption failed", it) }
        }
        val locales = LocaleList(locale)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            attempt("LocaleManager") { viaLocaleManager(context, locales) }
                ?.let { failures += it } ?: return Result.success(Unit)
        }
        attempt("ActivityManager") { viaActivityManager(locales) }
            ?.let { failures += it } ?: return Result.success(Unit)

        val summary = failures.joinToString("; ") { (path, e) -> "$path: ${describe(e)}" }
        return Result.failure(SwitchFailed(summary, failures.lastOrNull()?.second))
    }

    /** Runs one way of switching; returns null on success, or what went wrong. */
    private inline fun attempt(path: String, block: () -> Unit): Pair<String, Throwable>? = try {
        block()
        Log.i(TAG, "Switched via $path")
        null
    } catch (e: Throwable) {
        val real = unwrap(e)
        Log.e(TAG, "Switch via $path failed", real)
        path to real
    }

    /** Reflection wraps the real error in InvocationTargetException; dig it out. */
    private fun unwrap(e: Throwable): Throwable {
        var t = e
        while (t is InvocationTargetException && t.targetException != null) t = t.targetException
        return t
    }

    fun describe(e: Throwable): String =
        "${e.javaClass.simpleName}${e.message?.let { ": $it" } ?: ""}".take(300)

    /** Android 13+: LocaleManager.setSystemLocales (a system API). */
    private fun viaLocaleManager(context: Context, locales: LocaleList) {
        val manager = context.getSystemService(Context.LOCALE_SERVICE)
            ?: throw IllegalStateException("No LocaleManager")
        manager.javaClass
            .getMethod("setSystemLocales", LocaleList::class.java)
            .invoke(manager, locales)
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
