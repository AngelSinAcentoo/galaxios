package com.watchbridge.phone

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import org.json.JSONObject

/**
 * The watch's display and sound settings, changed from the iPhone as Galaxy Wearable does on
 * Android. The names are those Samsung's own Settings app uses. Display needs "modify system
 * settings" and the wake and Always On Display switches need secure settings: both are granted
 * once from a computer by install-watch.ps1. What isn't allowed is sent as missing, and the
 * iPhone leaves it out.
 */
object WatchSettings {
    private const val TAG = "WatchSettings"

    private const val BRIGHTNESS = Settings.System.SCREEN_BRIGHTNESS
    private const val AUTO_BRIGHTNESS = Settings.System.SCREEN_BRIGHTNESS_MODE
    private const val TIMEOUT = Settings.System.SCREEN_OFF_TIMEOUT
    private const val TOUCH_SENSITIVITY = "setting_touch_sensitivity_on"
    private const val ALWAYS_ON = "ambient_enabled"
    private const val RAISE_TO_WAKE = "ambient_tilt_to_wake"
    private const val TOUCH_TO_WAKE = "ambient_touch_to_wake"

    /** The screen timeouts the watch's own Settings offers, in seconds. */
    val timeouts = listOf(15, 30, 60, 120, 300, 600)

    fun canWriteSystem(context: Context) = Settings.System.canWrite(context)

    fun canWriteSecure(context: Context) =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    /** Into the "state" message: "disp" holds only what Galaxios may change. */
    fun fill(context: Context, json: JSONObject) {
        val resolver = context.contentResolver
        val values = JSONObject()
        runCatching {
            if (canWriteSystem(context)) {
                values.put("bright", Settings.System.getInt(resolver, BRIGHTNESS, 128))
                values.put("auto", Settings.System.getInt(resolver, AUTO_BRIGHTNESS, 0) == 1)
                values.put("timeout", Settings.System.getInt(resolver, TIMEOUT, 15_000) / 1000)
                values.put("touch", Settings.System.getInt(resolver, TOUCH_SENSITIVITY, 0) == 1)
            }
            if (canWriteSecure(context)) {
                values.put("aod", Settings.Global.getInt(resolver, ALWAYS_ON, 0) == 1)
                values.put("raise", Settings.Global.getInt(resolver, RAISE_TO_WAKE, 1) == 1)
                values.put("tap", Settings.Global.getInt(resolver, TOUCH_TO_WAKE, 1) == 1)
            }
            val audio = context.getSystemService(AudioManager::class.java)
            values.put("ring", when (audio.ringerMode) {
                AudioManager.RINGER_MODE_SILENT -> "mute"
                AudioManager.RINGER_MODE_VIBRATE -> "vibrate"
                else -> "sound"
            })
        }.onFailure { Log.w(TAG, "Couldn't read the watch's settings", it) }
        json.put("disp", values)
    }

    /** From the iPhone's "set" message. Returns whether anything changed. */
    fun apply(context: Context, key: String, json: JSONObject): Boolean = runCatching {
        val resolver = context.contentResolver
        fun system(name: String, value: Int) = canWriteSystem(context) && Settings.System.putInt(resolver, name, value)
        fun global(name: String, value: Boolean) =
            canWriteSecure(context) && Settings.Global.putInt(resolver, name, if (value) 1 else 0)
        when (key) {
            "bright" -> system(BRIGHTNESS, json.getInt("v").coerceIn(1, 255)) && system(AUTO_BRIGHTNESS, 0)
            "auto" -> system(AUTO_BRIGHTNESS, if (json.getBoolean("v")) 1 else 0)
            "timeout" -> json.getInt("v").takeIf { it in timeouts }?.let { system(TIMEOUT, it * 1000) } ?: false
            "touch" -> system(TOUCH_SENSITIVITY, if (json.getBoolean("v")) 1 else 0)
            "aod" -> global(ALWAYS_ON, json.getBoolean("v"))
            "raise" -> global(RAISE_TO_WAKE, json.getBoolean("v"))
            "tap" -> global(TOUCH_TO_WAKE, json.getBoolean("v"))
            "ring" -> {
                val audio = context.getSystemService(AudioManager::class.java)
                audio.ringerMode = when (json.getString("v")) {
                    "mute" -> AudioManager.RINGER_MODE_SILENT
                    "vibrate" -> AudioManager.RINGER_MODE_VIBRATE
                    else -> AudioManager.RINGER_MODE_NORMAL
                }
                true
            }
            else -> false
        }
    }.onFailure { Log.w(TAG, "Couldn't change $key", it) }.getOrDefault(false)

    /** Calls [changed] when any of them changes on the watch itself. */
    fun watch(context: Context, changed: () -> Unit) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = changed()
        }
        val resolver = context.contentResolver
        listOf(BRIGHTNESS, AUTO_BRIGHTNESS, TIMEOUT, TOUCH_SENSITIVITY).forEach {
            resolver.registerContentObserver(Settings.System.getUriFor(it), false, observer)
        }
        listOf(ALWAYS_ON, RAISE_TO_WAKE, TOUCH_TO_WAKE).forEach {
            resolver.registerContentObserver(Settings.Global.getUriFor(it), false, observer)
        }
    }
}
