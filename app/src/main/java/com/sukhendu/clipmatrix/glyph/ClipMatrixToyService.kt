package com.sukhendu.clipmatrix.glyph

import android.Manifest
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.TriggerEvent
import android.hardware.TriggerEventListener
import android.media.audiofx.Visualizer
import android.os.BatteryManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.SystemClock
import android.text.format.DateFormat
import android.util.Log
import com.nothing.ketchum.Common
import com.nothing.ketchum.Glyph
import com.nothing.ketchum.GlyphMatrixFrame
import com.nothing.ketchum.GlyphMatrixManager
import com.nothing.ketchum.GlyphMatrixObject
import com.nothing.ketchum.GlyphToy
import com.sukhendu.clipmatrix.media.MusicState
import com.sukhendu.clipmatrix.media.NotificationState
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.random.Random

class ClipMatrixToyService : Service() {
    private var manager: GlyphMatrixManager? = null
    private var registered = false
    private var receiverRegistered = false
    private var charging = false
    private var batteryLevel = -1
    private var lastMilestone = 0
    private var activeMilestone = 0
    private var milestoneUntil = 0L
    private var lowBatteryAlertLevel = -1
    private var lowBatteryAlertUntil = 0L
    private var lowBatteryAlertShown = false
    private var audioVisualizer: Visualizer? = null
    private var latestWaveform = ByteArray(0)
    private var lastWaveformRender = 0L
    private var notificationUntil = 0L
    private var displayNotificationCount = 0
    private var notificationUrgent = false
    private var lowBatteryPuppyShown = false
    private var puppyFrame = -1
    private var puppyMood = PuppyMood.PLAYFUL
    private var pendingPuppyMood: PuppyMood? = null
    private var musicWasPlaying = false
    private var ambientDark = false
    private var phoneCovered = false
    private var puppyGlance = PuppyGlance.CENTER
    private var sensorAwarenessStarted = false
    private var puppyTiltListening = false
    private var lastPickupReactionAt = -1L

    private val sensorManager by lazy { getSystemService(SensorManager::class.java) }
    private val lightSensor by lazy { sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT) }
    private val proximitySensor by lazy {
        sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY, true)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)
    }
    private val accelerometer by lazy { sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }
    private val significantMotionSensor by lazy {
        sensorManager.getDefaultSensor(Sensor.TYPE_SIGNIFICANT_MOTION)
    }

    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val value = event.values.firstOrNull() ?: return
            when (event.sensor.type) {
                Sensor.TYPE_LIGHT -> {
                    val wasDark = ambientDark
                    ambientDark = when {
                        value <= DARK_LUX_THRESHOLD -> true
                        value >= LIGHT_LUX_THRESHOLD -> false
                        else -> ambientDark
                    }
                    if (wasDark != ambientDark && puppyFrame >= 0) render()
                }
                Sensor.TYPE_PROXIMITY -> {
                    val wasCovered = phoneCovered
                    phoneCovered = value < event.sensor.maximumRange
                    when {
                        phoneCovered && puppyFrame >= 0 -> hidePuppyForPocket()
                        wasCovered && !phoneCovered -> showPendingPuppyOrRender()
                    }
                }
                Sensor.TYPE_ACCELEROMETER -> {
                    val glance = puppyGlanceForAcceleration(puppyGlance, value)
                    if (glance != puppyGlance) {
                        puppyGlance = glance
                        if (puppyFrame >= 0) render()
                    }
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
    }
    private val pickupListener = object : TriggerEventListener() {
        override fun onTrigger(event: TriggerEvent) {
            serviceHandler.post {
                val now = SystemClock.elapsedRealtime()
                if (
                    registered &&
                    ClipMatrixPreferences.puppyEnabled(this@ClipMatrixToyService) &&
                    ClipMatrixPreferences.puppySmartReactions(this@ClipMatrixToyService) &&
                    shouldReactToPickup(now, lastPickupReactionAt, phoneCovered)
                ) {
                    lastPickupReactionAt = now
                    queuePuppy(PuppyMood.CURIOUS)
                }
                armPickupSensor()
            }
        }
    }

    private val puppyArrival = Runnable {
        queuePuppy(currentPuppyMood())
    }
    private val retryPendingPuppy = object : Runnable {
        override fun run() {
            if (pendingPuppyMood == null || tryShowPendingPuppy()) return
            serviceHandler.postDelayed(this, PUPPY_RETRY_DURATION)
        }
    }
    private val advancePuppy = object : Runnable {
        override fun run() {
            if (puppyFrame < 0) return
            val lastFrame = puppyFrameCount(puppyMood) - 1
            if (puppyFrame == lastFrame) {
                puppyFrame = -1
                stopPuppyTiltTracking()
                showPendingPuppyOrRender()
                if (pendingPuppyMood == null && puppyFrame < 0) {
                    schedulePuppy(resetWindow = true)
                }
            } else {
                puppyFrame++
                render()
                serviceHandler.postDelayed(
                    this,
                    if (puppyFrame == lastFrame) {
                        puppyLookDuration()
                    } else {
                        puppyFrameDuration(puppyMood)
                    },
                )
            }
        }
    }

    private val musicChanged: () -> Unit = {
        serviceHandler.post {
            val reaction = musicPuppyReaction(musicWasPlaying, MusicState.playing)
            musicWasPlaying = MusicState.playing
            updateMusicLoop()
            if (
                reaction != null &&
                ClipMatrixPreferences.puppyEnabled(this@ClipMatrixToyService) &&
                ClipMatrixPreferences.puppySmartReactions(this@ClipMatrixToyService)
            ) {
                queuePuppy(reaction)
            } else if (!MusicState.playing) {
                showPendingPuppyOrRender()
            }
        }
    }
    private val settingsChanged: () -> Unit = {
        serviceHandler.post {
            if (
                !ClipMatrixPreferences.chargingEnabled(this@ClipMatrixToyService) ||
                activeMilestone !in ClipMatrixPreferences.chargeMilestones(this@ClipMatrixToyService)
            ) {
                milestoneUntil = 0
                activeMilestone = 0
                serviceHandler.removeCallbacks(returnToClock)
            }
            updateLowBatteryAlert()
            if (!ClipMatrixPreferences.puppySmartReactions(this@ClipMatrixToyService)) {
                pendingPuppyMood = pendingPuppyMood?.takeUnless(PUPPY_REACTION_MOODS::contains)
            }
            if (!ClipMatrixPreferences.puppyEnabled(this@ClipMatrixToyService) || puppyFrame < 0) {
                schedulePuppy()
            }
            updateMusicLoop()
        }
    }
    private val notificationChanged: (Int, Boolean, Boolean) -> Unit = { count, interrupt, urgent ->
        serviceHandler.post {
            val wasConcerned = notificationUrgent ||
                displayNotificationCount >= CONCERNED_NOTIFICATION_COUNT
            displayNotificationCount = count
            notificationUrgent = urgent
            if (count == 0) {
                notificationUntil = 0
                serviceHandler.removeCallbacks(returnFromNotification)
            } else if (interrupt) {
                val duration = ClipMatrixPreferences.notificationDurationSeconds(
                    this@ClipMatrixToyService,
                ) * 1_000L
                notificationUntil = maxOf(
                    System.currentTimeMillis() + duration,
                    if (chargeAlertActive() && chargingOutranksNotifications()) {
                        maxOf(milestoneUntil, lowBatteryAlertUntil) + duration
                    } else {
                        0
                    },
                )
                serviceHandler.removeCallbacks(returnFromNotification)
                serviceHandler.postDelayed(
                    returnFromNotification,
                    notificationUntil - System.currentTimeMillis(),
                )
            }
            val concerned = urgent || count >= CONCERNED_NOTIFICATION_COUNT
            if (ClipMatrixPreferences.puppySmartReactions(this@ClipMatrixToyService)) {
                notificationPuppyReaction(wasConcerned, concerned)?.let(::queuePuppy)
            }
            render()
        }
    }
    private val returnFromNotification = Runnable {
        notificationUntil = 0
        val concerned = notificationUrgent || displayNotificationCount >= CONCERNED_NOTIFICATION_COUNT
        if (
            concerned &&
            ClipMatrixPreferences.puppyEnabled(this@ClipMatrixToyService) &&
            ClipMatrixPreferences.puppySmartReactions(this@ClipMatrixToyService)
        ) {
            queuePuppy(PuppyMood.CONCERNED)
        } else {
            showPendingPuppyOrRender()
        }
    }
    private val returnToClock = Runnable {
        milestoneUntil = 0
        activeMilestone = 0
        showPendingPuppyOrRender()
    }
    private val returnFromLowBatteryAlert = Runnable {
        lowBatteryAlertLevel = -1
        lowBatteryAlertUntil = 0
        showPendingPuppyOrRender()
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val previousLevel = batteryLevel
            val wasCharging = charging
            if (intent.action == Intent.ACTION_BATTERY_CHANGED) {
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                batteryLevel = (intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / scale)
                    .coerceIn(0, 100)
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                charging = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0 && status in setOf(
                    BatteryManager.BATTERY_STATUS_CHARGING,
                    BatteryManager.BATTERY_STATUS_FULL,
                )
            } else {
                charging = intent.action == Intent.ACTION_POWER_CONNECTED
            }

            if (!charging || !ClipMatrixPreferences.chargingEnabled(this@ClipMatrixToyService)) {
                lastMilestone = 0
                milestoneUntil = 0
                activeMilestone = 0
                serviceHandler.removeCallbacks(returnToClock)
            } else {
                crossedMilestone(
                    previous = previousLevel,
                    current = batteryLevel,
                    lastShown = lastMilestone,
                    milestones = ClipMatrixPreferences.chargeMilestones(this@ClipMatrixToyService),
                )?.let { milestone ->
                    val duration = ClipMatrixPreferences.chargeDurationSeconds(
                        this@ClipMatrixToyService,
                    ) * 1_000L
                    lastMilestone = milestone
                    activeMilestone = milestone
                    milestoneUntil = System.currentTimeMillis() + duration
                    serviceHandler.removeCallbacks(returnToClock)
                    serviceHandler.postDelayed(returnToClock, duration)
                }
            }

            updateLowBatteryAlert()
            val smartReactions = ClipMatrixPreferences.puppySmartReactions(
                this@ClipMatrixToyService,
            )
            if (charging || batteryLevel > LOW_BATTERY_LEVEL || !smartReactions) {
                lowBatteryPuppyShown = false
                if (pendingPuppyMood == PuppyMood.ANGRY) pendingPuppyMood = null
            }
            if (
                ClipMatrixPreferences.puppyEnabled(this@ClipMatrixToyService) &&
                smartReactions
            ) {
                batteryPuppyReaction(
                    previousLevel = previousLevel,
                    level = batteryLevel,
                    wasCharging = wasCharging,
                    charging = charging,
                    lowBatteryAlreadyShown = lowBatteryPuppyShown,
                    lowBatteryLevel = LOW_BATTERY_LEVEL,
                )?.let { reaction ->
                    queuePuppy(reaction)
                    if (reaction == PuppyMood.ANGRY) lowBatteryPuppyShown = true
                }
            }

            Log.d(
                TAG,
                "battery=$batteryLevel charging=$charging milestone=$activeMilestone lowAlert=$lowBatteryAlertLevel",
            )
            render()
        }
    }

    private val serviceHandler = object : Handler(Looper.getMainLooper()) {
        override fun handleMessage(message: Message) {
            if (message.what == GlyphToy.MSG_GLYPH_TOY) {
                val event = message.data.getString(GlyphToy.MSG_GLYPH_TOY_DATA)
                Log.d(TAG, "event=$event")
                if (event == GlyphToy.EVENT_AOD) showPendingPuppyOrRender()
            } else {
                super.handleMessage(message)
            }
        }
    }
    private val messenger = Messenger(serviceHandler)

    override fun onBind(intent: Intent): IBinder {
        if (!Common.is25111p()) {
            Log.w(TAG, "unsupported device")
            stopSelf()
            return messenger.binder
        }
        musicWasPlaying = MusicState.playing
        MusicState.onChange = musicChanged
        NotificationState.onChange = notificationChanged
        ClipMatrixPreferences.addListener(settingsChanged)
        registerReceiver(
            batteryReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
            },
            RECEIVER_NOT_EXPORTED,
        )
        receiverRegistered = true

        manager = GlyphMatrixManager.getInstance(applicationContext).also { matrixManager ->
            matrixManager.init(object : GlyphMatrixManager.Callback {
                override fun onServiceConnected(componentName: ComponentName) {
                    registered = matrixManager.register(Glyph.DEVICE_25111p)
                    Log.d(TAG, "sdk connected; registered=$registered")
                    if (registered) startSensorAwareness()
                    if (
                        batteryLevel in 0..LOW_BATTERY_LEVEL && !charging &&
                        ClipMatrixPreferences.puppyEnabled(this@ClipMatrixToyService) &&
                        ClipMatrixPreferences.puppySmartReactions(this@ClipMatrixToyService)
                    ) {
                        queuePuppy(PuppyMood.ANGRY)
                        lowBatteryPuppyShown = true
                    } else {
                        schedulePuppy()
                    }
                    updateMusicLoop()
                }

                override fun onServiceDisconnected(componentName: ComponentName) {
                    registered = false
                    puppyFrame = -1
                    pendingPuppyMood = null
                    stopSensorAwareness()
                    serviceHandler.removeCallbacks(puppyArrival)
                    serviceHandler.removeCallbacks(advancePuppy)
                    serviceHandler.removeCallbacks(retryPendingPuppy)
                    Log.d(TAG, "sdk disconnected")
                }
            })
        }
        return messenger.binder
    }

    override fun onUnbind(intent: Intent): Boolean {
        cleanUp()
        return false
    }

    override fun onDestroy() {
        cleanUp()
        super.onDestroy()
    }

    private fun render() {
        val matrixManager = manager ?: return
        if (!registered) return

        val face = selectedFace()
        val puppyVisible = face == FaceState.CLOCK && puppyFrame >= 0
        val frame = if (puppyVisible) {
            val now = LocalTime.now()
            pixelFrame(
                puppyPixels(puppyMood, puppyFrame, puppyGlance),
                brightness = puppyBrightnessForHour(
                    brightness = ClipMatrixPreferences.puppyBrightness(this),
                    hour = now.hour,
                    nightMode = ClipMatrixPreferences.puppyNightMode(this),
                    isDark = ambientDark,
                ),
            )
        } else when (face) {
            FaceState.CLOCK -> clockFrame()
            FaceState.CHARGING -> pixelFrame(
                chargingPixels(ClipMatrixPreferences.chargeFace(this), activeChargeLevel()),
                brightness = ClipMatrixPreferences.chargeBrightness(this),
            )
            FaceState.NOTIFICATION -> pixelFrame(
                notificationPixels(
                    ClipMatrixPreferences.notificationFace(this),
                    displayNotificationCount,
                ),
                brightness = ClipMatrixPreferences.notificationBrightness(this),
            )
            FaceState.MUSIC -> pixelFrame(
                musicPixels(ClipMatrixPreferences.musicFace(this), latestWaveform),
                brightness = ClipMatrixPreferences.musicBrightness(this),
            )
        }

        runCatching { matrixManager.setMatrixFrame(frame) }
            .onSuccess {
                if (face != FaceState.MUSIC) Log.d(TAG, "rendered=${if (puppyVisible) "PUPPY" else face}")
            }
            .onFailure { Log.e(TAG, "render failed", it) }
    }

    private fun clockFrame(): GlyphMatrixFrame {
        val now = LocalTime.now()
        val hourFormat = when (ClipMatrixPreferences.clockFormat(this)) {
            ClockFormat.SYSTEM -> if (DateFormat.is24HourFormat(this)) HOUR_24 else HOUR_12
            ClockFormat.HOUR_12 -> HOUR_12
            ClockFormat.HOUR_24 -> HOUR_24
        }
        val hours = GlyphMatrixObject.Builder()
            .setText(now.format(hourFormat))
            .setPosition(2, 0)
            .setReverse(true)
            .build()
        val minutes = GlyphMatrixObject.Builder()
            .setText(now.format(MINUTE))
            .setPosition(2, 6)
            .setReverse(true)
            .build()
        return GlyphMatrixFrame.Builder().addTop(hours).addMid(minutes).build(this)
    }

    private fun pixelFrame(pixels: IntArray, brightness: Int = 200): GlyphMatrixFrame {
        val glyph = GlyphMatrixObject.Builder()
            .setImageSource(Bitmap.createBitmap(pixels, 13, 13, Bitmap.Config.ARGB_8888))
            .setBrightness(brightness)
            .build()
        return GlyphMatrixFrame.Builder().addTop(glyph).build(this)
    }

    private fun milestoneActive() = activeMilestone > 0 && System.currentTimeMillis() < milestoneUntil

    private fun lowBatteryAlertActive() =
        lowBatteryAlertLevel >= 0 && System.currentTimeMillis() < lowBatteryAlertUntil

    private fun chargeAlertActive() = milestoneActive() || lowBatteryAlertActive()

    private fun activeChargeLevel() =
        if (lowBatteryAlertActive()) lowBatteryAlertLevel else activeMilestone

    private fun notificationActive() =
        displayNotificationCount > 0 && System.currentTimeMillis() < notificationUntil

    private fun selectedFace() = selectFace(
        charging = charging || lowBatteryAlertActive(),
        milestoneActive = chargeAlertActive(),
        musicPlaying = MusicState.playing,
        notificationActive = notificationActive(),
        priority = ClipMatrixPreferences.priority(this),
    )

    private fun chargingOutranksNotifications(): Boolean {
        val priority = ClipMatrixPreferences.priority(this)
        return priority.indexOf(FaceState.CHARGING) < priority.indexOf(FaceState.NOTIFICATION)
    }

    private fun showPuppy(mood: PuppyMood): Boolean {
        if (!registered || phoneCovered || selectedFace() != FaceState.CLOCK) return false
        ClipMatrixPreferences.setPuppyNextAppearanceAt(this, 0L)
        serviceHandler.removeCallbacks(puppyArrival)
        serviceHandler.removeCallbacks(advancePuppy)
        serviceHandler.removeCallbacks(retryPendingPuppy)
        puppyMood = mood
        puppyFrame = 0
        updatePuppyTiltTracking()
        render()
        serviceHandler.postDelayed(advancePuppy, puppyFrameDuration(puppyMood))
        return true
    }

    private fun queuePuppy(mood: PuppyMood) {
        if (!ClipMatrixPreferences.puppyEnabled(this)) return
        pendingPuppyMood = preferredPuppyMood(pendingPuppyMood, mood)
        if (!tryShowPendingPuppy()) schedulePendingPuppyRetry()
    }

    private fun tryShowPendingPuppy(): Boolean {
        val mood = pendingPuppyMood ?: return false
        if (!showPuppy(mood)) return false
        pendingPuppyMood = null
        return true
    }

    private fun showPendingPuppyOrRender() {
        if (!tryShowPendingPuppy()) render()
        if (pendingPuppyMood != null) schedulePendingPuppyRetry()
    }

    private fun schedulePendingPuppyRetry() {
        serviceHandler.removeCallbacks(retryPendingPuppy)
        if (pendingPuppyMood != null && ClipMatrixPreferences.puppyEnabled(this)) {
            serviceHandler.postDelayed(retryPendingPuppy, PUPPY_RETRY_DURATION)
        }
    }

    private fun schedulePuppy(resetWindow: Boolean = false) {
        serviceHandler.removeCallbacks(puppyArrival)
        if (!ClipMatrixPreferences.puppyEnabled(this)) {
            serviceHandler.removeCallbacks(advancePuppy)
            serviceHandler.removeCallbacks(retryPendingPuppy)
            puppyFrame = -1
            pendingPuppyMood = null
            stopPuppyTiltTracking()
            ClipMatrixPreferences.setPuppyNextAppearanceAt(this, 0L)
            return
        }
        if (pendingPuppyMood != null) {
            schedulePendingPuppyRetry()
            return
        }
        val minimum = ClipMatrixPreferences.puppyMinIntervalMinutes(this) * 60_000L
        val maximum = ClipMatrixPreferences.puppyMaxIntervalMinutes(this) * 60_000L
        val now = System.currentTimeMillis()
        val savedAppearanceAt = ClipMatrixPreferences.puppyNextAppearanceAt(this)
        val appearanceAt = if (resetWindow) {
            now + Random.nextLong(minimum, maximum + 1)
        } else {
            restoredPuppyAppearanceAt(
                now = now,
                savedAppearanceAt = savedAppearanceAt,
                maximumDelay = maximum,
                firstGreetingDelay = FIRST_PUPPY_GREETING_DELAY,
            )
        }
        if (appearanceAt != savedAppearanceAt) {
            ClipMatrixPreferences.setPuppyNextAppearanceAt(this, appearanceAt)
        }
        val delay = (appearanceAt - now).coerceAtLeast(0L)
        Log.d(TAG, "puppy scheduled in=${delay / 1_000}s at=$appearanceAt")
        serviceHandler.postDelayed(puppyArrival, delay)
    }

    private fun puppyLookDuration() =
        ClipMatrixPreferences.puppyStayDurationSeconds(this) * 1_000L

    private fun currentPuppyMood(): PuppyMood {
        if (ClipMatrixPreferences.puppySmartReactions(this)) {
            if (!charging && batteryLevel in 0..LOW_BATTERY_LEVEL) return PuppyMood.ANGRY
            if (
                notificationUrgent || displayNotificationCount >= CONCERNED_NOTIFICATION_COUNT
            ) {
                return PuppyMood.CONCERNED
            }
        }
        return idlePuppyMood(
            hour = LocalTime.now().hour,
            nightMode = ClipMatrixPreferences.puppyNightMode(this),
            variation = Random.nextInt(4),
            isDark = ambientDark,
        )
    }

    private fun startSensorAwareness() {
        if (sensorAwarenessStarted) return
        sensorAwarenessStarted = true
        lightSensor?.let {
            sensorManager.registerListener(
                sensorListener,
                it,
                SensorManager.SENSOR_DELAY_NORMAL,
                serviceHandler,
            )
        }
        proximitySensor?.let {
            sensorManager.registerListener(
                sensorListener,
                it,
                SensorManager.SENSOR_DELAY_NORMAL,
                serviceHandler,
            )
        }
        armPickupSensor()
    }

    private fun stopSensorAwareness() {
        if (!sensorAwarenessStarted) return
        stopPuppyTiltTracking()
        sensorManager.unregisterListener(sensorListener)
        significantMotionSensor?.let { sensorManager.cancelTriggerSensor(pickupListener, it) }
        sensorAwarenessStarted = false
        phoneCovered = false
    }

    private fun armPickupSensor() {
        if (!sensorAwarenessStarted) return
        significantMotionSensor?.let { sensorManager.requestTriggerSensor(pickupListener, it) }
    }

    private fun updatePuppyTiltTracking() {
        val shouldListen = puppyFrame >= 0 &&
            (puppyMood == PuppyMood.PLAYFUL || puppyMood == PuppyMood.CURIOUS)
        if (shouldListen && !puppyTiltListening) {
            puppyGlance = PuppyGlance.CENTER
            accelerometer?.let {
                puppyTiltListening = sensorManager.registerListener(
                    sensorListener,
                    it,
                    SensorManager.SENSOR_DELAY_GAME,
                    serviceHandler,
                )
            }
        } else if (!shouldListen) {
            stopPuppyTiltTracking()
        }
    }

    private fun stopPuppyTiltTracking() {
        if (puppyTiltListening) {
            accelerometer?.let { sensorManager.unregisterListener(sensorListener, it) }
        }
        puppyTiltListening = false
        puppyGlance = PuppyGlance.CENTER
    }

    private fun hidePuppyForPocket() {
        pendingPuppyMood = preferredPuppyMood(pendingPuppyMood, puppyMood)
        serviceHandler.removeCallbacks(advancePuppy)
        puppyFrame = -1
        stopPuppyTiltTracking()
        render()
        schedulePendingPuppyRetry()
    }

    private fun updateLowBatteryAlert() {
        val enabled = ClipMatrixPreferences.lowBatteryAlertEnabled(this)
        val threshold = ClipMatrixPreferences.lowBatteryThreshold(this)
        if (!enabled || charging || batteryLevel !in 0..threshold) {
            lowBatteryAlertShown = false
            lowBatteryAlertLevel = -1
            lowBatteryAlertUntil = 0
            serviceHandler.removeCallbacks(returnFromLowBatteryAlert)
            return
        }
        if (lowBatteryAlertActive()) {
            lowBatteryAlertLevel = batteryLevel
        } else if (
            shouldShowLowBatteryAlert(
                level = batteryLevel,
                charging = charging,
                enabled = enabled,
                threshold = threshold,
                alreadyShown = lowBatteryAlertShown,
            )
        ) {
            val duration = ClipMatrixPreferences.chargeDurationSeconds(this) * 1_000L
            lowBatteryAlertShown = true
            lowBatteryAlertLevel = batteryLevel
            lowBatteryAlertUntil = System.currentTimeMillis() + duration
            serviceHandler.removeCallbacks(returnFromLowBatteryAlert)
            serviceHandler.postDelayed(returnFromLowBatteryAlert, duration)
        }
    }

    private fun updateMusicLoop() {
        if (MusicState.playing) startAudioCapture() else stopAudioCapture()
        render()
    }

    private fun startAudioCapture() {
        if (audioVisualizer != null || checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            return
        }
        runCatching {
            Visualizer(0).apply {
                captureSize = Visualizer.getCaptureSizeRange().first()
                scalingMode = Visualizer.SCALING_MODE_NORMALIZED
                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            visualizer: Visualizer,
                            waveform: ByteArray,
                            samplingRate: Int,
                        ) {
                            latestWaveform = waveform.copyOf()
                            serviceHandler.post {
                                val now = SystemClock.uptimeMillis()
                                if (
                                    registered &&
                                    selectedFace() == FaceState.MUSIC &&
                                    now - lastWaveformRender >=
                                    1_000L / ClipMatrixPreferences.musicFps(this@ClipMatrixToyService)
                                ) {
                                    lastWaveformRender = now
                                    render()
                                }
                            }
                        }

                        override fun onFftDataCapture(
                            visualizer: Visualizer,
                            fft: ByteArray,
                            samplingRate: Int,
                        ) = Unit
                    },
                    Visualizer.getMaxCaptureRate(),
                    true,
                    false,
                )
                enabled = true
            }
        }.onSuccess {
            audioVisualizer = it
            Log.d(TAG, "real audio capture started")
        }.onFailure {
            Log.e(TAG, "real audio capture unavailable", it)
        }
    }

    private fun stopAudioCapture() {
        audioVisualizer?.let { visualizer ->
            runCatching {
                visualizer.enabled = false
                visualizer.release()
            }
        }
        audioVisualizer = null
        latestWaveform = ByteArray(0)
        lastWaveformRender = 0
    }

    private fun cleanUp() {
        if (MusicState.onChange === musicChanged) MusicState.onChange = null
        if (NotificationState.onChange === notificationChanged) NotificationState.onChange = null
        ClipMatrixPreferences.removeListener(settingsChanged)
        stopAudioCapture()
        serviceHandler.removeCallbacks(returnFromNotification)
        serviceHandler.removeCallbacks(returnToClock)
        serviceHandler.removeCallbacks(returnFromLowBatteryAlert)
        serviceHandler.removeCallbacks(puppyArrival)
        serviceHandler.removeCallbacks(advancePuppy)
        serviceHandler.removeCallbacks(retryPendingPuppy)
        puppyFrame = -1
        pendingPuppyMood = null
        stopSensorAwareness()
        if (receiverRegistered) {
            unregisterReceiver(batteryReceiver)
            receiverRegistered = false
        }
        manager?.run {
            turnOff()
            unInit()
        }
        manager = null
        registered = false
    }

    private companion object {
        const val TAG = "ClipMatrixToy"
        val HOUR_24: DateTimeFormatter = DateTimeFormatter.ofPattern("HH")
        val HOUR_12: DateTimeFormatter = DateTimeFormatter.ofPattern("hh")
        val MINUTE: DateTimeFormatter = DateTimeFormatter.ofPattern("mm")
        const val PUPPY_RETRY_DURATION = 15_000L
        const val FIRST_PUPPY_GREETING_DELAY = 3_000L
        const val DARK_LUX_THRESHOLD = 5f
        const val LIGHT_LUX_THRESHOLD = 15f
        const val LOW_BATTERY_LEVEL = 15
        const val CONCERNED_NOTIFICATION_COUNT = 5
        val PUPPY_REACTION_MOODS = setOf(
            PuppyMood.CURIOUS,
            PuppyMood.HAPPY,
            PuppyMood.DANCING,
            PuppyMood.CONCERNED,
            PuppyMood.ANGRY,
        )
    }
}
