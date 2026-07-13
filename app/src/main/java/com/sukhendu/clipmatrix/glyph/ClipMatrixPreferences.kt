package com.sukhendu.clipmatrix.glyph

import android.content.Context
import androidx.core.content.edit

internal enum class ClockFormat { SYSTEM, HOUR_12, HOUR_24 }

internal object ClipMatrixPreferences {
    private const val PREFS = "clipmatrix_preferences"
    private const val CHARGING_ENABLED = "charging_enabled"
    private const val CHARGE_DURATION = "charge_duration_seconds"
    private const val CHARGE_MILESTONES = "charge_milestones"
    private const val CHARGE_BRIGHTNESS = "charge_brightness"
    private const val NOTIFICATION_DURATION = "notification_duration_seconds"
    private const val NOTIFICATION_BRIGHTNESS = "notification_brightness"
    private const val MUSIC_ENABLED = "music_enabled"
    private const val MUSIC_APPS = "music_apps"
    private const val MUSIC_FPS = "music_fps"
    private const val MUSIC_BRIGHTNESS = "music_brightness"
    private const val PUPPY_ENABLED = "puppy_enabled"
    private const val PUPPY_INTERVAL = "puppy_interval_minutes"
    private const val CLOCK_FORMAT = "clock_format"
    private const val PRIORITY = "priority"

    private val listeners = mutableSetOf<() -> Unit>()

    fun addListener(listener: () -> Unit) {
        listeners += listener
    }

    fun removeListener(listener: () -> Unit) {
        listeners -= listener
    }

    fun chargingEnabled(context: Context) = prefs(context).getBoolean(CHARGING_ENABLED, true)
    fun setChargingEnabled(context: Context, value: Boolean) = set(context, CHARGING_ENABLED, value)

    fun chargeDurationSeconds(context: Context) = prefs(context).getInt(CHARGE_DURATION, 60)
    fun setChargeDurationSeconds(context: Context, value: Int) = set(context, CHARGE_DURATION, value)

    fun chargeMilestones(context: Context): Set<Int> =
        prefs(context).getStringSet(
            CHARGE_MILESTONES,
            DEFAULT_CHARGE_MILESTONES.map(Int::toString).toSet(),
        )
            .orEmpty()
            .mapNotNull(String::toIntOrNull)
            .toSet()

    fun setChargeMilestones(context: Context, value: Set<Int>) =
        set(context, CHARGE_MILESTONES, value.map(Int::toString).toSet())

    fun chargeBrightness(context: Context) = prefs(context).getInt(CHARGE_BRIGHTNESS, 220)
    fun setChargeBrightness(context: Context, value: Int) = set(context, CHARGE_BRIGHTNESS, value)

    fun notificationDurationSeconds(context: Context) = prefs(context).getInt(NOTIFICATION_DURATION, 10)
    fun setNotificationDurationSeconds(context: Context, value: Int) =
        set(context, NOTIFICATION_DURATION, value)

    fun notificationBrightness(context: Context) = prefs(context).getInt(NOTIFICATION_BRIGHTNESS, 220)
    fun setNotificationBrightness(context: Context, value: Int) =
        set(context, NOTIFICATION_BRIGHTNESS, value)

    fun musicEnabled(context: Context) = prefs(context).getBoolean(MUSIC_ENABLED, true)
    fun setMusicEnabled(context: Context, value: Boolean) = set(context, MUSIC_ENABLED, value)

    fun musicApps(context: Context): Set<String> =
        prefs(context).getStringSet(MUSIC_APPS, DEFAULT_MUSIC_APPS).orEmpty().toSet()

    fun setMusicApps(context: Context, value: Set<String>) = set(context, MUSIC_APPS, value)

    fun musicFps(context: Context) = prefs(context).getInt(MUSIC_FPS, 10)
    fun setMusicFps(context: Context, value: Int) = set(context, MUSIC_FPS, value)

    fun musicBrightness(context: Context) = prefs(context).getInt(MUSIC_BRIGHTNESS, 170)
    fun setMusicBrightness(context: Context, value: Int) = set(context, MUSIC_BRIGHTNESS, value)

    fun puppyEnabled(context: Context) = prefs(context).getBoolean(PUPPY_ENABLED, true)
    fun setPuppyEnabled(context: Context, value: Boolean) = set(context, PUPPY_ENABLED, value)

    fun puppyIntervalMinutes(context: Context) = prefs(context).getInt(PUPPY_INTERVAL, 15).coerceIn(15, 60)
    fun setPuppyIntervalMinutes(context: Context, value: Int) = set(context, PUPPY_INTERVAL, value)

    fun clockFormat(context: Context): ClockFormat = runCatching {
        ClockFormat.valueOf(prefs(context).getString(CLOCK_FORMAT, null) ?: ClockFormat.SYSTEM.name)
    }.getOrDefault(ClockFormat.SYSTEM)

    fun setClockFormat(context: Context, value: ClockFormat) = set(context, CLOCK_FORMAT, value.name)

    fun priority(context: Context): List<FaceState> {
        val saved = prefs(context).getString(PRIORITY, null)
            ?.split(',')
            ?.mapNotNull { runCatching { FaceState.valueOf(it) }.getOrNull() }
            .orEmpty()
        return (saved + DEFAULT_FACE_PRIORITY).distinct().filter { it != FaceState.CLOCK }
    }

    fun setPriority(context: Context, value: List<FaceState>) =
        set(context, PRIORITY, value.joinToString(",", transform = FaceState::name))

    private fun set(context: Context, key: String, value: Any) {
        prefs(context).edit {
            when (value) {
                is Boolean -> putBoolean(key, value)
                is Int -> putInt(key, value)
                is String -> putString(key, value)
                is Set<*> -> putStringSet(key, value.filterIsInstance<String>().toSet())
            }
        }
        listeners.toList().forEach { it() }
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    val milestoneOptions = (5..100 step 5).toList()
    const val YOUTUBE_MUSIC = "com.google.android.apps.youtube.music"
    const val SPOTIFY = "com.spotify.music"

    private val DEFAULT_MUSIC_APPS = setOf(YOUTUBE_MUSIC, SPOTIFY)
}
