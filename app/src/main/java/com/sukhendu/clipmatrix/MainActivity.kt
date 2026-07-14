package com.sukhendu.clipmatrix

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.nothing.ketchum.Common
import com.sukhendu.clipmatrix.glyph.ClipMatrixPreferences
import com.sukhendu.clipmatrix.glyph.ClockFormat
import com.sukhendu.clipmatrix.glyph.chargingPixels
import com.sukhendu.clipmatrix.glyph.clockPreviewPixels
import com.sukhendu.clipmatrix.glyph.musicPreviewPixels
import com.sukhendu.clipmatrix.glyph.notificationPixels
import com.sukhendu.clipmatrix.glyph.puppyPixels
import com.sukhendu.clipmatrix.media.NotificationPreferences
import com.sukhendu.clipmatrix.ui.theme.ClipMatrixTheme
import java.time.LocalTime

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ClipMatrixTheme {
                if (Common.is25111p()) {
                    ClipMatrixScreen(
                        onActivate = ::openToyManager,
                        onEnableMusic = ::openMusicAccess,
                    )
                } else {
                    UnsupportedDeviceScreen()
                }
            }
        }
    }

    private fun openMusicAccess() = runCatching {
        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }.isSuccess

    private fun openToyManager() = runCatching {
        startActivity(
            Intent().setComponent(
                ComponentName(
                    "com.nothing.thirdparty",
                    "com.nothing.thirdparty.matrix.toys.manager.AodToySelectActivity",
                )
            )
        )
    }.isSuccess
}

@Composable
private fun ClipMatrixScreen(
    onActivate: () -> Boolean,
    onEnableMusic: () -> Boolean,
) {
    var showActivationError by rememberSaveable { mutableStateOf(false) }
    var showNotificationPicker by rememberSaveable { mutableStateOf(false) }
    var customizationSection by rememberSaveable {
        mutableStateOf<CustomizationSection?>(null)
    }
    val context = LocalContext.current
    var notificationsEnabled by remember {
        mutableStateOf(NotificationPreferences.enabled(context))
    }
    val audioPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) showActivationError = !onEnableMusic()
    }

    if (showNotificationPicker) {
        NotificationPicker(
            onBack = { showNotificationPicker = false },
            onOpenAccess = { showActivationError = !onEnableMusic() },
        )
        return
    }
    customizationSection?.let { section ->
        CustomizationScreen(
            section = section,
            onBack = { customizationSection = null },
        )
        return
    }

    val now = LocalTime.now()
    val use24Hour = when (ClipMatrixPreferences.clockFormat(context)) {
        ClockFormat.SYSTEM -> DateFormat.is24HourFormat(context)
        ClockFormat.HOUR_12 -> false
        ClockFormat.HOUR_24 -> true
    }
    val previewHour = if (use24Hour) now.hour else (now.hour % 12).let { if (it == 0) 12 else it }
    val clockValue = "${previewHour.toString().padStart(2, '0')}:${now.minute.toString().padStart(2, '0')}"
    val chargingFace = ClipMatrixPreferences.chargeFace(context)
    val musicFace = ClipMatrixPreferences.musicFace(context)
    val notificationFace = ClipMatrixPreferences.notificationFace(context)

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { insets ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(insets)
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.app_name).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                )
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(100.dp),
                ) {
                    Text(
                        text = stringResource(R.string.device_badge),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            Spacer(Modifier.height(32.dp))
            Text(
                text = stringResource(R.string.hero_title),
                style = MaterialTheme.typography.headlineLarge,
            )
            Text(
                text = stringResource(R.string.hero_detail),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(top = 8.dp),
            )

            Spacer(Modifier.height(32.dp))
            Text(
                text = stringResource(R.string.face_previews),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.face_preview_hint),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val puppyMinInterval = ClipMatrixPreferences.puppyMinIntervalMinutes(context)
                val puppyMaxInterval = ClipMatrixPreferences.puppyMaxIntervalMinutes(context)
                GlyphFaceCard(
                    title = stringResource(R.string.puppy_face),
                    value = if (ClipMatrixPreferences.puppyEnabled(context)) {
                        stringResource(R.string.minutes_range, puppyMinInterval, puppyMaxInterval)
                    } else {
                        stringResource(R.string.off)
                    },
                    pixels = puppyPixels(0),
                    onClick = { customizationSection = CustomizationSection.PUPPY },
                    modifier = Modifier.weight(1f),
                )
                GlyphFaceCard(
                    title = stringResource(R.string.clock_face),
                    value = clockValue,
                    pixels = clockPreviewPixels(previewHour, now.minute),
                    onClick = { customizationSection = CustomizationSection.CLOCK },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlyphFaceCard(
                    title = stringResource(R.string.preview_charge),
                    value = if (
                        ClipMatrixPreferences.chargingEnabled(context) ||
                        ClipMatrixPreferences.lowBatteryAlertEnabled(context)
                    ) {
                        stringResource(chargingFace.labelResource())
                    } else {
                        stringResource(R.string.off)
                    },
                    pixels = chargingPixels(chargingFace, 80),
                    onClick = { customizationSection = CustomizationSection.CHARGING },
                    modifier = Modifier.weight(1f),
                )
                GlyphFaceCard(
                    title = stringResource(R.string.preview_alerts),
                    value = if (notificationsEnabled) {
                        stringResource(notificationFace.labelResource())
                    } else {
                        stringResource(R.string.off)
                    },
                    pixels = notificationPixels(notificationFace, 7),
                    onClick = { customizationSection = CustomizationSection.NOTIFICATIONS },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlyphFaceCard(
                    title = stringResource(R.string.music_face),
                    value = if (ClipMatrixPreferences.musicEnabled(context)) {
                        stringResource(musicFace.labelResource())
                    } else {
                        stringResource(R.string.off)
                    },
                    pixels = musicPreviewPixels(musicFace),
                    onClick = { customizationSection = CustomizationSection.MUSIC },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.weight(1f))
            }

            Spacer(Modifier.height(16.dp))
            OutlinedButton(
                onClick = { customizationSection = CustomizationSection.ALL },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Text(stringResource(R.string.customize_faces), fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(24.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.quick_controls),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = notificationsEnabled,
                                role = Role.Switch,
                                onValueChange = {
                                    notificationsEnabled = it
                                    NotificationPreferences.setEnabled(context, it)
                                },
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.notification_alerts),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                stringResource(R.string.notification_alerts_detail),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Switch(checked = notificationsEnabled, onCheckedChange = null)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                    OutlinedButton(
                        onClick = { showNotificationPicker = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Text(stringResource(R.string.choose_notification_apps), fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            if (ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO,
                                ) == PackageManager.PERMISSION_GRANTED
                            ) {
                                showActivationError = !onEnableMusic()
                            } else {
                                audioPermission.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Text(stringResource(R.string.enable_music_access), fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = stringResource(R.string.music_access_hint),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { showActivationError = !onActivate() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Text(stringResource(R.string.activate_toy), fontWeight = FontWeight.Bold)
            }
            Text(
                text = stringResource(R.string.activation_hint),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            )
        }
    }

    if (showActivationError) {
        AlertDialog(
            onDismissRequest = { showActivationError = false },
            title = { Text(stringResource(R.string.activation_error_title)) },
            text = { Text(stringResource(R.string.activation_error_body)) },
            confirmButton = {
                TextButton(onClick = { showActivationError = false }) {
                    Text(stringResource(android.R.string.ok))
                }
            },
        )
    }
}

@Composable
private fun UnsupportedDeviceScreen() {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { insets ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(insets)
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.unsupported_title),
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.unsupported_detail),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun ClipMatrixPreview() {
    ClipMatrixTheme {
        ClipMatrixScreen(
            onActivate = { true },
            onEnableMusic = { true },
        )
    }
}
