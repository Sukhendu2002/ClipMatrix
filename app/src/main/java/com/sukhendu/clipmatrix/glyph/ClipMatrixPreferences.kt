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
    private const val CHARGE_FACE = "charge_face"
    private const val LOW_BATTERY_ALERT_ENABLED = "low_battery_alert_enabled"
    private const val LOW_BATTERY_THRESHOLD = "low_battery_threshold"
    private const val NOTIFICATION_DURATION = "notification_duration_seconds"
    private const val NOTIFICATION_BRIGHTNESS = "notification_brightness"
    private const val NOTIFICATION_FACE = "notification_face"
    private const val MUSIC_ENABLED = "music_enabled"
    private const val MUSIC_APPS = "music_apps"
    private const val MUSIC_FACE = "music_face"
    private const val MUSIC_FPS = "music_fps"
    private const val MUSIC_BRIGHTNESS = "music_brightness"
    private const val PUPPY_ENABLED = "puppy_enabled"
    private const val PUPPY_INTERVAL = "puppy_interval_minutes"
    private const val PUPPY_MIN_INTERVAL = "puppy_min_interval_minutes"
    private const val PUPPY_MAX_INTERVAL = "puppy_max_interval_minutes"
    private const val PUPPY_STAY_DURATION = "puppy_stay_duration_seconds"
    private const val PUPPY_BRIGHTNESS = "puppy_brightness"
    private const val PUPPY_SMART_REACTIONS = "puppy_smart_reactions"
    private const val PUPPY_NIGHT_MODE = "puppy_night_mode"
    private const val PUPPY_NEXT_APPEARANCE_AT = "puppy_next_appearance_at"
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

    fun chargeFace(context: Context): ChargingFace = runCatching {
        ChargingFace.valueOf(prefs(context).getString(CHARGE_FACE, null) ?: ChargingFace.RING.name)
    }.getOrDefault(ChargingFace.RING)

    fun setChargeFace(context: Context, value: ChargingFace) = set(context, CHARGE_FACE, value.name)

    fun lowBatteryAlertEnabled(context: Context) =
        prefs(context).getBoolean(LOW_BATTERY_ALERT_ENABLED, false)

    fun setLowBatteryAlertEnabled(context: Context, value: Boolean) =
        set(context, LOW_BATTERY_ALERT_ENABLED, value)

    fun lowBatteryThreshold(context: Context) =
        prefs(context).getInt(LOW_BATTERY_THRESHOLD, 20).coerceIn(5, 50)

    fun setLowBatteryThreshold(context: Context, value: Int) =
        set(context, LOW_BATTERY_THRESHOLD, value.coerceIn(5, 50))

    fun notificationDurationSeconds(context: Context) = prefs(context).getInt(NOTIFICATION_DURATION, 10)
    fun setNotificationDurationSeconds(context: Context, value: Int) =
        set(context, NOTIFICATION_DURATION, value)

    fun notificationBrightness(context: Context) = prefs(context).getInt(NOTIFICATION_BRIGHTNESS, 220)
    fun setNotificationBrightness(context: Context, value: Int) =
        set(context, NOTIFICATION_BRIGHTNESS, value)

    fun notificationFace(context: Context): NotificationFace = runCatching {
        NotificationFace.valueOf(
            prefs(context).getString(NOTIFICATION_FACE, null) ?: NotificationFace.NUMBER.name,
        )
    }.getOrDefault(NotificationFace.NUMBER)

    fun setNotificationFace(context: Context, value: NotificationFace) =
        set(context, NOTIFICATION_FACE, value.name)

    fun musicEnabled(context: Context) = prefs(context).getBoolean(MUSIC_ENABLED, true)
    fun setMusicEnabled(context: Context, value: Boolean) = set(context, MUSIC_ENABLED, value)

    fun musicApps(context: Context): Set<String> =
        prefs(context).getStringSet(MUSIC_APPS, DEFAULT_MUSIC_APPS).orEmpty().toSet()

    fun setMusicApps(context: Context, value: Set<String>) = set(context, MUSIC_APPS, value)

    fun musicFace(context: Context): MusicFace = runCatching {
        MusicFace.valueOf(prefs(context).getString(MUSIC_FACE, null) ?: MusicFace.WAVE.name)
    }.getOrDefault(MusicFace.WAVE)

    fun setMusicFace(context: Context, value: MusicFace) = set(context, MUSIC_FACE, value.name)

    fun musicFps(context: Context) = prefs(context).getInt(MUSIC_FPS, 10)
    fun setMusicFps(context: Context, value: Int) = set(context, MUSIC_FPS, value)

    fun musicBrightness(context: Context) = prefs(context).getInt(MUSIC_BRIGHTNESS, 170)
    fun setMusicBrightness(context: Context, value: Int) = set(context, MUSIC_BRIGHTNESS, value)

    fun puppyEnabled(context: Context) = prefs(context).getBoolean(PUPPY_ENABLED, true)
    fun setPuppyEnabled(context: Context, value: Boolean) = set(context, PUPPY_ENABLED, value)

    fun puppyMinIntervalMinutes(context: Context) = prefs(context)
        .let { it.getInt(PUPPY_MIN_INTERVAL, it.getInt(PUPPY_INTERVAL, 15)) }
        .coerceIn(5, 120)

    fun setPuppyMinIntervalMinutes(context: Context, value: Int) =
        set(context, PUPPY_MIN_INTERVAL, value)

    fun puppyMaxIntervalMinutes(context: Context): Int {
        val minimum = puppyMinIntervalMinutes(context)
        return prefs(context).getInt(PUPPY_MAX_INTERVAL, (minimum * 3).coerceAtMost(180))
            .coerceIn(minimum, 180)
    }

    fun setPuppyMaxIntervalMinutes(context: Context, value: Int) =
        set(context, PUPPY_MAX_INTERVAL, value)

    fun puppyStayDurationSeconds(context: Context) =
        prefs(context).getInt(PUPPY_STAY_DURATION, 2).coerceIn(1, 5)

    fun setPuppyStayDurationSeconds(context: Context, value: Int) =
        set(context, PUPPY_STAY_DURATION, value)

    fun puppyBrightness(context: Context) = prefs(context).getInt(PUPPY_BRIGHTNESS, 180).coerceIn(25, 255)
    fun setPuppyBrightness(context: Context, value: Int) = set(context, PUPPY_BRIGHTNESS, value)

    fun puppySmartReactions(context: Context) =
        prefs(context).getBoolean(PUPPY_SMART_REACTIONS, true)

    fun setPuppySmartReactions(context: Context, value: Boolean) =
        set(context, PUPPY_SMART_REACTIONS, value)

    fun puppyNightMode(context: Context) = prefs(context).getBoolean(PUPPY_NIGHT_MODE, true)
    fun setPuppyNightMode(context: Context, value: Boolean) =
        set(context, PUPPY_NIGHT_MODE, value)

    fun puppyNextAppearanceAt(context: Context) =
        prefs(context).getLong(PUPPY_NEXT_APPEARANCE_AT, 0L)

    fun setPuppyNextAppearanceAt(context: Context, value: Long) {
        prefs(context).edit { putLong(PUPPY_NEXT_APPEARANCE_AT, value) }
    }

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
                is Long -> putLong(key, value)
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
