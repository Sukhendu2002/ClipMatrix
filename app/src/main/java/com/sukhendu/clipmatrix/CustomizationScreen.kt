package com.sukhendu.clipmatrix

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sukhendu.clipmatrix.glyph.ChargingFace
import com.sukhendu.clipmatrix.glyph.ClipMatrixPreferences
import com.sukhendu.clipmatrix.glyph.ClockFormat
import com.sukhendu.clipmatrix.glyph.FaceState
import com.sukhendu.clipmatrix.glyph.MusicFace
import com.sukhendu.clipmatrix.glyph.NotificationFace
import com.sukhendu.clipmatrix.glyph.PuppyMood
import com.sukhendu.clipmatrix.glyph.chargingPixels
import com.sukhendu.clipmatrix.glyph.musicPreviewPixels
import com.sukhendu.clipmatrix.glyph.notificationPixels
import com.sukhendu.clipmatrix.glyph.puppyPixels
import kotlin.math.roundToInt

internal enum class CustomizationSection {
    ALL,
    PUPPY,
    CLOCK,
    CHARGING,
    NOTIFICATIONS,
    MUSIC,
}

internal fun CustomizationSection.includes(section: CustomizationSection) =
    this == CustomizationSection.ALL || this == section

@Composable
internal fun CustomizationScreen(
    section: CustomizationSection,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var clockFormat by remember { mutableStateOf(ClipMatrixPreferences.clockFormat(context)) }
    var chargingEnabled by remember { mutableStateOf(ClipMatrixPreferences.chargingEnabled(context)) }
    var chargeDuration by remember { mutableIntStateOf(ClipMatrixPreferences.chargeDurationSeconds(context)) }
    var chargeMilestones by remember { mutableStateOf(ClipMatrixPreferences.chargeMilestones(context)) }
    var chargeBrightness by remember { mutableIntStateOf(ClipMatrixPreferences.chargeBrightness(context)) }
    var chargingFace by remember { mutableStateOf(ClipMatrixPreferences.chargeFace(context)) }
    var lowBatteryAlertEnabled by remember {
        mutableStateOf(ClipMatrixPreferences.lowBatteryAlertEnabled(context))
    }
    var lowBatteryThreshold by remember {
        mutableIntStateOf(ClipMatrixPreferences.lowBatteryThreshold(context))
    }
    var notificationDuration by remember {
        mutableIntStateOf(ClipMatrixPreferences.notificationDurationSeconds(context))
    }
    var notificationBrightness by remember {
        mutableIntStateOf(ClipMatrixPreferences.notificationBrightness(context))
    }
    var notificationFace by remember {
        mutableStateOf(ClipMatrixPreferences.notificationFace(context))
    }
    var musicEnabled by remember { mutableStateOf(ClipMatrixPreferences.musicEnabled(context)) }
    var musicApps by remember { mutableStateOf(ClipMatrixPreferences.musicApps(context)) }
    var musicFace by remember { mutableStateOf(ClipMatrixPreferences.musicFace(context)) }
    var musicFps by remember { mutableIntStateOf(ClipMatrixPreferences.musicFps(context)) }
    var musicBrightness by remember { mutableIntStateOf(ClipMatrixPreferences.musicBrightness(context)) }
    var puppyEnabled by remember { mutableStateOf(ClipMatrixPreferences.puppyEnabled(context)) }
    var puppyMinInterval by remember {
        mutableIntStateOf(ClipMatrixPreferences.puppyMinIntervalMinutes(context))
    }
    var puppyMaxInterval by remember {
        mutableIntStateOf(ClipMatrixPreferences.puppyMaxIntervalMinutes(context))
    }
    var puppyStayDuration by remember {
        mutableIntStateOf(ClipMatrixPreferences.puppyStayDurationSeconds(context))
    }
    var puppyBrightness by remember {
        mutableIntStateOf(ClipMatrixPreferences.puppyBrightness(context))
    }
    var puppySmartReactions by remember {
        mutableStateOf(ClipMatrixPreferences.puppySmartReactions(context))
    }
    var puppyNightMode by remember {
        mutableStateOf(ClipMatrixPreferences.puppyNightMode(context))
    }
    var puppyPreviewMood by remember { mutableStateOf(PuppyMood.PLAYFUL) }
    var priority by remember { mutableStateOf(ClipMatrixPreferences.priority(context)) }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { insets ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(insets),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 20.dp,
                end = 20.dp,
                bottom = 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
                    Text(
                        if (section == CustomizationSection.ALL) {
                            stringResource(R.string.customize_title)
                        } else {
                            stringResource(
                                R.string.face_settings_title,
                                customizationSectionLabel(section),
                            )
                        },
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
            item {
                Text(
                    stringResource(R.string.customize_detail),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (section.includes(CustomizationSection.PUPPY)) {
                item {
                    SettingsCard(stringResource(R.string.puppy_settings)) {
                    ToggleSetting(
                        title = stringResource(R.string.puppy_enabled),
                        detail = stringResource(R.string.puppy_enabled_detail),
                        checked = puppyEnabled,
                        onCheckedChange = {
                            puppyEnabled = it
                            ClipMatrixPreferences.setPuppyEnabled(context, it)
                        },
                    )
                    Text(
                        stringResource(R.string.puppy_mood_preview),
                        fontWeight = FontWeight.Medium,
                    )
                    GlyphFacePreview(
                        pixels = puppyPixels(puppyPreviewMood, 0),
                        contentDescription = stringResource(
                            R.string.puppy_mood_preview_description,
                            stringResource(puppyPreviewMood.labelResource()),
                        ),
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(180.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(puppyPreviewMood.labelResource()),
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium,
                        )
                        TextButton(
                            onClick = {
                                puppyPreviewMood = PuppyMood.entries[
                                    (puppyPreviewMood.ordinal + 1) % PuppyMood.entries.size
                                ]
                            },
                        ) {
                            Text(stringResource(R.string.next_mood))
                        }
                    }
                    ToggleSetting(
                        title = stringResource(R.string.puppy_smart_reactions),
                        detail = stringResource(R.string.puppy_smart_reactions_detail),
                        checked = puppySmartReactions,
                        enabled = puppyEnabled,
                        onCheckedChange = {
                            puppySmartReactions = it
                            ClipMatrixPreferences.setPuppySmartReactions(context, it)
                        },
                    )
                    ToggleSetting(
                        title = stringResource(R.string.puppy_night_mode),
                        detail = stringResource(R.string.puppy_night_mode_detail),
                        checked = puppyNightMode,
                        enabled = puppyEnabled,
                        onCheckedChange = {
                            puppyNightMode = it
                            ClipMatrixPreferences.setPuppyNightMode(context, it)
                        },
                    )
                    Text(
                        stringResource(R.string.appearance_window),
                        fontWeight = FontWeight.Medium,
                    )
                    SliderSetting(
                        title = stringResource(R.string.minimum_wait),
                        valueLabel = stringResource(R.string.minutes_value, puppyMinInterval),
                        value = puppyMinInterval.toFloat(),
                        range = 5f..120f,
                        enabled = puppyEnabled,
                        steps = 22,
                        onValueChange = {
                            puppyMinInterval = (it / 5).roundToInt() * 5
                            puppyMaxInterval = maxOf(puppyMaxInterval, puppyMinInterval)
                        },
                        onValueChangeFinished = {
                            ClipMatrixPreferences.setPuppyMinIntervalMinutes(
                                context,
                                puppyMinInterval,
                            )
                            ClipMatrixPreferences.setPuppyMaxIntervalMinutes(
                                context,
                                puppyMaxInterval,
                            )
                        },
                    )
                    SliderSetting(
                        title = stringResource(R.string.maximum_wait),
                        valueLabel = stringResource(R.string.minutes_value, puppyMaxInterval),
                        value = puppyMaxInterval.toFloat(),
                        range = 5f..180f,
                        enabled = puppyEnabled,
                        steps = 34,
                        onValueChange = {
                            puppyMaxInterval = maxOf(
                                puppyMinInterval,
                                (it / 5).roundToInt() * 5,
                            )
                        },
                        onValueChangeFinished = {
                            ClipMatrixPreferences.setPuppyMaxIntervalMinutes(
                                context,
                                puppyMaxInterval,
                            )
                        },
                    )
                    SliderSetting(
                        title = stringResource(R.string.puppy_stay_duration),
                        valueLabel = pluralStringResource(
                            R.plurals.seconds_value,
                            puppyStayDuration,
                            puppyStayDuration,
                        ),
                        value = puppyStayDuration.toFloat(),
                        range = 1f..5f,
                        enabled = puppyEnabled,
                        steps = 3,
                        onValueChange = { puppyStayDuration = it.roundToInt() },
                        onValueChangeFinished = {
                            ClipMatrixPreferences.setPuppyStayDurationSeconds(
                                context,
                                puppyStayDuration,
                            )
                        },
                    )
                    SliderSetting(
                        title = stringResource(R.string.brightness),
                        valueLabel = brightnessLabel(puppyBrightness),
                        value = puppyBrightness.toFloat(),
                        range = 25f..255f,
                        enabled = puppyEnabled,
                        steps = 45,
                        onValueChange = { puppyBrightness = it.roundToInt() },
                        onValueChangeFinished = {
                            ClipMatrixPreferences.setPuppyBrightness(context, puppyBrightness)
                        },
                    )
                    }
                }
            }
            if (section.includes(CustomizationSection.CLOCK)) {
                item {
                    SettingsCard(stringResource(R.string.clock_settings)) {
                    Text(stringResource(R.string.clock_format), fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ClockFormat.entries.forEach { format ->
                            FilterChip(
                                selected = clockFormat == format,
                                onClick = {
                                    clockFormat = format
                                    ClipMatrixPreferences.setClockFormat(context, format)
                                },
                                label = {
                                    Text(
                                        stringResource(
                                            when (format) {
                                                ClockFormat.SYSTEM -> R.string.clock_system
                                                ClockFormat.HOUR_12 -> R.string.clock_12_hour
                                                ClockFormat.HOUR_24 -> R.string.clock_24_hour
                                            },
                                        ),
                                    )
                                },
                            )
                        }
                    }
                    }
                }
            }
            if (section.includes(CustomizationSection.CHARGING)) {
                item {
                    SettingsCard(stringResource(R.string.charging_settings)) {
                    ToggleSetting(
                        title = stringResource(R.string.charging_alerts),
                        detail = stringResource(R.string.charging_alerts_detail),
                        checked = chargingEnabled,
                        onCheckedChange = {
                            chargingEnabled = it
                            ClipMatrixPreferences.setChargingEnabled(context, it)
                        },
                    )
                    Text(stringResource(R.string.face_style), fontWeight = FontWeight.Medium)
                    GlyphFacePreview(
                        pixels = chargingPixels(chargingFace, 80),
                        contentDescription = stringResource(
                            R.string.face_preview_description,
                            stringResource(R.string.charge_face),
                            stringResource(chargingFace.labelResource()),
                        ),
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(180.dp),
                    )
                    ChargingFace.entries.chunked(3).forEach { faces ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            faces.forEach { face ->
                                FilterChip(
                                    selected = chargingFace == face,
                                    onClick = {
                                        chargingFace = face
                                        ClipMatrixPreferences.setChargeFace(context, face)
                                    },
                                    label = { Text(stringResource(face.labelResource())) },
                                    enabled = chargingEnabled || lowBatteryAlertEnabled,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                    ToggleSetting(
                        title = stringResource(R.string.low_battery_alert),
                        detail = stringResource(R.string.low_battery_alert_detail),
                        checked = lowBatteryAlertEnabled,
                        onCheckedChange = {
                            lowBatteryAlertEnabled = it
                            ClipMatrixPreferences.setLowBatteryAlertEnabled(context, it)
                        },
                    )
                    SliderSetting(
                        title = stringResource(R.string.low_battery_threshold),
                        valueLabel = stringResource(R.string.percent_value, lowBatteryThreshold),
                        value = lowBatteryThreshold.toFloat(),
                        range = 5f..50f,
                        enabled = lowBatteryAlertEnabled,
                        steps = 8,
                        onValueChange = {
                            lowBatteryThreshold = (it / 5).roundToInt() * 5
                        },
                        onValueChangeFinished = {
                            ClipMatrixPreferences.setLowBatteryThreshold(
                                context,
                                lowBatteryThreshold,
                            )
                        },
                    )
                    SliderSetting(
                        title = stringResource(R.string.animation_duration),
                        valueLabel = pluralStringResource(
                            R.plurals.seconds_value,
                            chargeDuration,
                            chargeDuration,
                        ),
                        value = chargeDuration.toFloat(),
                        range = 5f..120f,
                        steps = 22,
                        onValueChange = { chargeDuration = it.roundToInt() },
                        onValueChangeFinished = {
                            ClipMatrixPreferences.setChargeDurationSeconds(context, chargeDuration)
                        },
                    )
                    SliderSetting(
                        title = stringResource(R.string.brightness),
                        valueLabel = brightnessLabel(chargeBrightness),
                        value = chargeBrightness.toFloat(),
                        range = 25f..255f,
                        steps = 45,
                        onValueChange = { chargeBrightness = it.roundToInt() },
                        onValueChangeFinished = {
                            ClipMatrixPreferences.setChargeBrightness(context, chargeBrightness)
                        },
                    )
                    Text(stringResource(R.string.charge_milestones), fontWeight = FontWeight.Medium)
                    ClipMatrixPreferences.milestoneOptions.chunked(4).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            row.forEach { milestone ->
                                FilterChip(
                                    selected = milestone in chargeMilestones,
                                    onClick = {
                                        chargeMilestones = if (milestone in chargeMilestones) {
                                            chargeMilestones - milestone
                                        } else {
                                            chargeMilestones + milestone
                                        }
                                        ClipMatrixPreferences.setChargeMilestones(
                                            context,
                                            chargeMilestones,
                                        )
                                    },
                                    label = { Text("$milestone%") },
                                )
                            }
                        }
                    }
                    }
                }
            }
            if (section.includes(CustomizationSection.NOTIFICATIONS)) {
                item {
                    SettingsCard(stringResource(R.string.notification_settings)) {
                    Text(stringResource(R.string.face_style), fontWeight = FontWeight.Medium)
                    GlyphFacePreview(
                        pixels = notificationPixels(notificationFace, 7),
                        contentDescription = stringResource(
                            R.string.face_preview_description,
                            stringResource(R.string.notification_face),
                            stringResource(notificationFace.labelResource()),
                        ),
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(180.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NotificationFace.entries.forEach { face ->
                            FilterChip(
                                selected = notificationFace == face,
                                onClick = {
                                    notificationFace = face
                                    ClipMatrixPreferences.setNotificationFace(context, face)
                                },
                                label = { Text(stringResource(face.labelResource())) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    SliderSetting(
                        title = stringResource(R.string.display_duration),
                        valueLabel = pluralStringResource(
                            R.plurals.seconds_value,
                            notificationDuration,
                            notificationDuration,
                        ),
                        value = notificationDuration.toFloat(),
                        range = 5f..60f,
                        steps = 10,
                        onValueChange = { notificationDuration = it.roundToInt() },
                        onValueChangeFinished = {
                            ClipMatrixPreferences.setNotificationDurationSeconds(
                                context,
                                notificationDuration,
                            )
                        },
                    )
                    SliderSetting(
                        title = stringResource(R.string.brightness),
                        valueLabel = brightnessLabel(notificationBrightness),
                        value = notificationBrightness.toFloat(),
                        range = 25f..255f,
                        steps = 45,
                        onValueChange = { notificationBrightness = it.roundToInt() },
                        onValueChangeFinished = {
                            ClipMatrixPreferences.setNotificationBrightness(
                                context,
                                notificationBrightness,
                            )
                        },
                    )
                    }
                }
            }
            if (section.includes(CustomizationSection.MUSIC)) {
                item {
                    SettingsCard(stringResource(R.string.music_settings)) {
                    ToggleSetting(
                        title = stringResource(R.string.music_visualizer),
                        detail = stringResource(R.string.music_visualizer_detail),
                        checked = musicEnabled,
                        onCheckedChange = {
                            musicEnabled = it
                            ClipMatrixPreferences.setMusicEnabled(context, it)
                        },
                    )
                    Text(stringResource(R.string.face_style), fontWeight = FontWeight.Medium)
                    GlyphFacePreview(
                        pixels = musicPreviewPixels(musicFace),
                        contentDescription = stringResource(
                            R.string.face_preview_description,
                            stringResource(R.string.music_face),
                            stringResource(musicFace.labelResource()),
                        ),
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(180.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MusicFace.entries.forEach { face ->
                            FilterChip(
                                selected = musicFace == face,
                                onClick = {
                                    musicFace = face
                                    ClipMatrixPreferences.setMusicFace(context, face)
                                },
                                label = { Text(stringResource(face.labelResource())) },
                                enabled = musicEnabled,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    ToggleSetting(
                        title = stringResource(R.string.youtube_music),
                        detail = stringResource(R.string.music_source),
                        checked = ClipMatrixPreferences.YOUTUBE_MUSIC in musicApps,
                        onCheckedChange = {
                            musicApps = musicApps.toggle(ClipMatrixPreferences.YOUTUBE_MUSIC, it)
                            ClipMatrixPreferences.setMusicApps(context, musicApps)
                        },
                    )
                    ToggleSetting(
                        title = stringResource(R.string.spotify),
                        detail = stringResource(R.string.music_source),
                        checked = ClipMatrixPreferences.SPOTIFY in musicApps,
                        onCheckedChange = {
                            musicApps = musicApps.toggle(ClipMatrixPreferences.SPOTIFY, it)
                            ClipMatrixPreferences.setMusicApps(context, musicApps)
                        },
                    )
                    SliderSetting(
                        title = stringResource(R.string.frame_rate),
                        valueLabel = stringResource(R.string.fps_value, musicFps),
                        value = musicFps.toFloat(),
                        range = 5f..20f,
                        steps = 14,
                        onValueChange = { musicFps = it.roundToInt() },
                        onValueChangeFinished = {
                            ClipMatrixPreferences.setMusicFps(context, musicFps)
                        },
                    )
                    SliderSetting(
                        title = stringResource(R.string.brightness),
                        valueLabel = brightnessLabel(musicBrightness),
                        value = musicBrightness.toFloat(),
                        range = 25f..255f,
                        steps = 45,
                        onValueChange = { musicBrightness = it.roundToInt() },
                        onValueChangeFinished = {
                            ClipMatrixPreferences.setMusicBrightness(context, musicBrightness)
                        },
                    )
                    }
                }
            }
            if (section == CustomizationSection.ALL) {
                item {
                    SettingsCard(stringResource(R.string.priority_settings)) {
                    Text(
                        stringResource(R.string.priority_detail),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    priority.forEachIndexed { index, face ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${index + 1}. ${faceLabel(face)}",
                                modifier = Modifier.weight(1f),
                                fontWeight = FontWeight.Medium,
                            )
                            TextButton(
                                enabled = index > 0,
                                onClick = {
                                    priority = priority.moved(index, index - 1)
                                    ClipMatrixPreferences.setPriority(context, priority)
                                },
                            ) { Text(stringResource(R.string.move_up)) }
                            TextButton(
                                enabled = index < priority.lastIndex,
                                onClick = {
                                    priority = priority.moved(index, index + 1)
                                    ClipMatrixPreferences.setPriority(context, priority)
                                },
                            ) { Text(stringResource(R.string.move_down)) }
                        }
                    }
                    Text(
                        stringResource(R.string.clock_fallback_detail),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    }
                }
            }
        }
    }
}

@Composable
private fun customizationSectionLabel(section: CustomizationSection) = stringResource(
    when (section) {
        CustomizationSection.PUPPY -> R.string.puppy_face
        CustomizationSection.CLOCK -> R.string.clock_face
        CustomizationSection.CHARGING -> R.string.charge_face
        CustomizationSection.NOTIFICATIONS -> R.string.notification_face
        CustomizationSection.MUSIC -> R.string.music_face
        CustomizationSection.ALL -> R.string.customize_title
    },
)

@Composable
private fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun ToggleSetting(
    title: String,
    detail: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .alpha(if (enabled) 1f else 0.45f)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium)
            Text(
                detail,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Switch(checked = checked, enabled = enabled, onCheckedChange = null)
    }
}

@Composable
private fun SliderSetting(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    enabled: Boolean = true,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(title, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
            Text(valueLabel, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            enabled = enabled,
            onValueChangeFinished = onValueChangeFinished,
        )
    }
}

@Composable
private fun brightnessLabel(value: Int) = stringResource(R.string.percent_value, value * 100 / 255)

@Composable
private fun faceLabel(face: FaceState) = stringResource(
    when (face) {
        FaceState.CHARGING -> R.string.charge_face
        FaceState.NOTIFICATION -> R.string.notification_face
        FaceState.MUSIC -> R.string.music_face
        FaceState.CLOCK -> R.string.clock_face
    },
)

internal fun ChargingFace.labelResource() = when (this) {
    ChargingFace.RING -> R.string.charging_ring
    ChargingFace.GLOW -> R.string.charging_glow
    ChargingFace.LIQUID -> R.string.charging_liquid
    ChargingFace.BATTERY -> R.string.charging_battery
    ChargingFace.BOLT -> R.string.charging_bolt
}

internal fun MusicFace.labelResource() = when (this) {
    MusicFace.BARS -> R.string.music_bars
    MusicFace.WAVE -> R.string.music_wave
    MusicFace.BEAT -> R.string.music_beat
}

internal fun NotificationFace.labelResource() = when (this) {
    NotificationFace.NUMBER -> R.string.notification_number
    NotificationFace.FILL -> R.string.notification_fill
}

internal fun PuppyMood.labelResource() = when (this) {
    PuppyMood.PLAYFUL -> R.string.puppy_playful
    PuppyMood.CURIOUS -> R.string.puppy_curious
    PuppyMood.SLEEPY -> R.string.puppy_sleepy
    PuppyMood.HAPPY -> R.string.puppy_happy
    PuppyMood.DANCING -> R.string.puppy_dancing
    PuppyMood.CONCERNED -> R.string.puppy_concerned
    PuppyMood.ANGRY -> R.string.puppy_angry
}

private fun Set<String>.toggle(value: String, enabled: Boolean) =
    if (enabled) this + value else this - value

private fun <T> List<T>.moved(from: Int, to: Int): List<T> = toMutableList().apply {
    add(to, removeAt(from))
}
