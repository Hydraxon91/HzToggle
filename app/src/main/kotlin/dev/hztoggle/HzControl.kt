package dev.hztoggle

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Point
import android.net.Uri
import android.os.Process
import android.provider.Settings
import org.lsposed.hiddenapibypass.HiddenApiBypass

/**
 * Samsung One UI settings found on a Galaxy S25 (One UI 8):
 * - global `pms_settings_refresh_rate_enabled`: 1 = power saving limits the refresh rate to 60Hz, 0 = it doesn't.
 * - secure `refresh_rate_mode`: 0 = Standard (60Hz), 1 = Adaptive (up to 120Hz).
 *
 * Resolution goes through the hidden IWindowManager API, the same thing `adb shell wm size` uses.
 * Both need WRITE_SECURE_SETTINGS, granted once over ADB.
 */
object HzControl {
    private const val PSM_LIMIT_KEY = "pms_settings_refresh_rate_enabled"
    private const val REFRESH_MODE_KEY = "refresh_rate_mode"
    private const val MODE_ADAPTIVE = 1
    private const val DISPLAY_ID = 0

    /**
     * This app's own user id. USER_CURRENT (-2), which `wm density` uses, needs
     * INTERACT_ACROSS_USERS_FULL; an app may only act as its own user.
     */
    private val userId get() = Process.myUid() / 100_000

    enum class Resolution(val label: String, val width: Int, val height: Int, val density: Int) {
        HD_PLUS("HD+", 720, 1560, 320),
        FHD_PLUS("FHD+", 1080, 2340, 480),
    }

    fun hasPermission(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED

    /** True when power saving is allowed to keep 120Hz. */
    fun isHighHzInPsm(context: Context): Boolean {
        val limit = Settings.Global.getInt(context.contentResolver, PSM_LIMIT_KEY, 1)
        val mode = Settings.Secure.getInt(context.contentResolver, REFRESH_MODE_KEY, 0)
        return limit == 0 && mode == MODE_ADAPTIVE
    }

    /** The settings KeepHzService watches for One UI resetting them. */
    val watchedUris: List<Uri> = listOf(
        Settings.Global.getUriFor(PSM_LIMIT_KEY),
        Settings.Secure.getUriFor(REFRESH_MODE_KEY),
    )

    private const val PREFS = "hz_toggle"
    private const val KEEP_KEY = "keep_high_hz"

    /** Until the switch is first used, follow whatever the phone is set to now. */
    fun isKeepEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEEP_KEY, isHighHzInPsm(context))

    /** The user's switch: applies the setting and starts or stops the watcher that keeps it applied. */
    fun setKeepHighHz(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEEP_KEY, enabled).apply()
        setHighHzInPsm(context, enabled)
        KeepHzService.sync(context)
    }

    fun setHighHzInPsm(context: Context, enabled: Boolean) {
        val resolver = context.contentResolver
        if (enabled) {
            Settings.Secure.putInt(resolver, REFRESH_MODE_KEY, MODE_ADAPTIVE)
        }
        Settings.Global.putInt(resolver, PSM_LIMIT_KEY, if (enabled) 0 else 1)
    }

    private val hiddenApiExempted by lazy { HiddenApiBypass.addHiddenApiExemptions("L") }

    private fun windowManager(): Any =
        Class.forName("android.view.WindowManagerGlobal")
            .also { check(hiddenApiExempted) { "Hidden API exemption failed" } }
            .getMethod("getWindowManagerService")
            .invoke(null)!!

    fun currentResolution(): Resolution {
        val size = Point()
        val wm = windowManager()
        wm.javaClass.getMethod("getBaseDisplaySize", Int::class.javaPrimitiveType, Point::class.java)
            .invoke(wm, DISPLAY_ID, size)
        return if (minOf(size.x, size.y) <= Resolution.HD_PLUS.width) Resolution.HD_PLUS else Resolution.FHD_PLUS
    }

    fun setResolution(resolution: Resolution) {
        val wm = windowManager()
        val int = Int::class.javaPrimitiveType
        if (resolution == Resolution.FHD_PLUS) {
            // Native panel size: clear the overrides instead of forcing the same values.
            wm.javaClass.getMethod("clearForcedDisplaySize", int).invoke(wm, DISPLAY_ID)
            wm.javaClass.getMethod("clearForcedDisplayDensityForUser", int, int)
                .invoke(wm, DISPLAY_ID, userId)
        } else {
            wm.javaClass.getMethod("setForcedDisplaySize", int, int, int)
                .invoke(wm, DISPLAY_ID, resolution.width, resolution.height)
            wm.javaClass.getMethod("setForcedDisplayDensityForUser", int, int, int)
                .invoke(wm, DISPLAY_ID, resolution.density, userId)
        }
    }

    fun otherResolution(): Resolution =
        if (currentResolution() == Resolution.FHD_PLUS) Resolution.HD_PLUS else Resolution.FHD_PLUS
}
