package com.sukhendu.clipmatrix

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.sukhendu.clipmatrix.media.NotificationPreferences
import com.sukhendu.clipmatrix.media.NotificationState
import com.sukhendu.clipmatrix.ui.theme.ClipMatrixTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ClipMatrixTheme {
                ClipMatrixScreen(
                    onActivate = ::openToyManager,
                    onEnableMusic = ::openMusicAccess,
                    onTestNotification = NotificationState::test,
                )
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
    onTestNotification: () -> Boolean,
) {
    var showActivationError by remember { mutableStateOf(false) }
    var showNotificationPicker by remember { mutableStateOf(false) }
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

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { insets ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(insets)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.app_name).uppercase(),
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(R.string.tagline),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(32.dp))
            Image(
                painter = painterResource(R.drawable.clipmatrix_toy_preview),
                contentDescription = stringResource(R.string.preview_description),
                modifier = Modifier.size(248.dp),
            )
            Spacer(Modifier.height(24.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = stringResource(R.string.active_faces),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    FaceRow("01", stringResource(R.string.clock_face), stringResource(R.string.clock_detail))
                    FaceRow("02", stringResource(R.string.charge_face), stringResource(R.string.charge_detail))
                    FaceRow("03", stringResource(R.string.full_face), stringResource(R.string.full_detail))
                    FaceRow("04", stringResource(R.string.music_face), stringResource(R.string.music_detail))
                    FaceRow(
                        "05",
                        stringResource(R.string.notification_face),
                        stringResource(R.string.notification_detail),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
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
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Text(stringResource(R.string.enable_music_access), fontWeight = FontWeight.Bold)
            }
            Text(
                text = stringResource(R.string.music_access_hint),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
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
                        .padding(16.dp),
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
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = { showNotificationPicker = true },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Text(stringResource(R.string.choose_notification_apps), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = {
                    Toast.makeText(
                        context,
                        if (onTestNotification()) R.string.test_notification_sent
                        else R.string.test_notification_unavailable,
                        Toast.LENGTH_SHORT,
                    ).show()
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Text(stringResource(R.string.test_notification), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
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
                modifier = Modifier.padding(16.dp),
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
private fun FaceRow(index: String, title: String, detail: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(index, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            onTestNotification = { true },
        )
    }
}
