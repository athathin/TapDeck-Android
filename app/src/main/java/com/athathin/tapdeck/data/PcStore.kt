package com.athathin.tapdeck.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.serialization.encodeToString

/** When the app keeps the screen on. */
enum class ScreenOn { Never, WhileCharging, Always }

/** The paired PCs (with their last deck), the one shown now, and the app's few settings. Kept in the app's private storage. */
class PcStore(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("tapdeck", Context.MODE_PRIVATE)

    fun pcs(): List<SavedPc> =
        prefs.getString("pcs", null)?.let { runCatching { json.decodeFromString<List<SavedPc>>(it) }.getOrNull() }.orEmpty()

    fun savePcs(pcs: List<SavedPc>) = prefs.edit().putString("pcs", json.encodeToString(pcs)).apply()

    /** The fingerprint of the PC shown now. */
    var current: String?
        get() = prefs.getString("current", null)
        set(value) = prefs.edit().putString("current", value).apply()

    /** The page last shown for a PC (its id), so the app opens where it was. */
    fun page(fingerprint: String): String? = prefs.getString("page:$fingerprint", null)

    fun setPage(fingerprint: String, page: String) = prefs.edit().putString("page:$fingerprint", page).apply()

    var screenOn: ScreenOn
        get() = prefs.getString("screenOn", null)?.let { runCatching { ScreenOn.valueOf(it) }.getOrNull() }
            // (before the choice, it was a switch)
            ?: if (prefs.getBoolean("keepScreenOn", false)) ScreenOn.Always else ScreenOn.Never
        set(value) = prefs.edit().putString("screenOn", value.name).apply()

    /** Dim the screen after this many minutes without a touch (0 = never). Only while the app keeps the screen on. */
    var dimMinutes: Int
        get() = prefs.getInt("dimMinutes", 0)
        set(value) = prefs.edit().putInt("dimMinutes", value).apply()

    /** Show the clock screen after this many minutes without a touch (0 = never). */
    var clockMinutes: Int
        get() = prefs.getInt("clockMinutes", 0)
        set(value) = prefs.edit().putInt("clockMinutes", value).apply()

    /** The clock screen dimmed and moved a few pixels every minute (against OLED burn-in). */
    var oledCare: Boolean
        get() = prefs.getBoolean("oledCare", true)
        set(value) = prefs.edit().putBoolean("oledCare", value).apply()

    var fullScreen: Boolean
        get() = prefs.getBoolean("fullScreen", false)
        set(value) = prefs.edit().putBoolean("fullScreen", value).apply()

    /** Go to the page for the app in front on the PC (and back afterwards). */
    var followFront: Boolean
        get() = prefs.getBoolean("followFront", true)
        set(value) = prefs.edit().putBoolean("followFront", value).apply()

    var vibrate: Boolean
        get() = prefs.getBoolean("vibrate", true)
        set(value) = prefs.edit().putBoolean("vibrate", value).apply()
}
