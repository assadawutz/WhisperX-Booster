package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.CloudProfile
import com.example.data.MatchSession
import com.example.model.RovProfile
import com.example.ui.CloudStreamState
import com.example.ui.UiState
import com.example.ui.components.GtPanelCard
import com.example.ui.components.GtSectionHeader
import com.example.ui.components.GtToggleRow
import com.example.ui.components.TelemetryPill
import com.example.ui.theme.LocalGtColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CloudSyncLoadoutsCard(
    cloudProfilesState: CloudStreamState<List<CloudProfile>>,
    activeProfile: RovProfile,
    cloudActionMessage: String?,
    onSyncActive: () -> Unit,
    onRestoreCloudProfile: (CloudProfile) -> Unit,
    onDeleteCloudProfile: (String) -> Unit,
    onDismissMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gtColors = LocalGtColors.current

    GtPanelCard(
        modifier = modifier,
        accentColor = MaterialTheme.colorScheme.primary,
        highlighted = true
    ) {
        GtSectionHeader(
            icon = Icons.Filled.CloudUpload,
            title = "Encrypted Cloud Sync",
            subtitle = "Real-time Firebase Firestore backup for GT 50 Pro L/R trigger loadouts",
            accentColor = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onSyncActive,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("cloud_sync_active_button"),
            shape = MaterialTheme.shapes.small,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.background
            )
        ) {
            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Sync '${activeProfile.name}' to Cloud", style = MaterialTheme.typography.labelLarge)
        }

        if (!cloudActionMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant,
                onClick = onDismissMessage
            ) {
                Text(
                    text = cloudActionMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = gtColors.telemetrySuccess,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (cloudProfilesState) {
            CloudStreamState.Loading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Syncing cloud loadouts...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            is CloudStreamState.Error -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = cloudProfilesState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            is CloudStreamState.Success -> {
                val items = cloudProfilesState.data
                if (items.isEmpty()) {
                    Text(
                        text = "No cloud backups yet. Tap the sync button above to upload your active ROV setup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items.take(8).forEach { cloud ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cloud_profile_row_${cloud.id}"),
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, gtColors.hairlineBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cloud.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${cloud.heroName} • ${cloud.role}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onRestoreCloudProfile(cloud) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("restore_cloud_${cloud.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.CloudDownload,
                                                contentDescription = "Restore cloud profile",
                                                tint = gtColors.telemetrySuccess
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteCloudProfile(cloud.id) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("delete_cloud_${cloud.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete cloud backup",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MatchSessionHistoryCard(
    sessionsState: CloudStreamState<List<MatchSession>>,
    currentState: UiState.Ready,
    isTh: Boolean,
    onRecordSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gtColors = LocalGtColors.current
    val telemetry = currentState.telemetry
    val dateFormat = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }

    GtPanelCard(
        modifier = modifier,
        accentColor = gtColors.telemetrySuccess
    ) {
        GtSectionHeader(
            icon = Icons.Filled.History,
            title = if (isTh) "ประวัติเซสชันและสถิติแรงค์" else "Match Telemetry History",
            subtitle = if (isTh) {
                "บันทึก FPS, อุณหภูมิ CPU/GPU, Ping และจำนวนกดปุ่มไหล่ขึ้นคลาวด์"
            } else {
                "Log live FPS, thermal ceiling, ping & L/R trigger presses to Firestore"
            },
            accentColor = gtColors.telemetrySuccess
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TelemetryPill(
                label = "LIVE FPS",
                value = "${telemetry.liveFps}",
                accentColor = gtColors.telemetrySuccess,
                modifier = Modifier.weight(1f)
            )
            TelemetryPill(
                label = "CPU PEAK",
                value = "${telemetry.cpuTempC.roundToInt()}°C",
                accentColor = gtColors.telemetryWarning,
                modifier = Modifier.weight(1f)
            )
            TelemetryPill(
                label = "PRESSES",
                value = "${telemetry.sessionTriggerPresses}",
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = onRecordSession,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("record_match_session_button"),
            shape = MaterialTheme.shapes.small,
            colors = ButtonDefaults.buttonColors(
                containerColor = gtColors.telemetrySuccess,
                contentColor = MaterialTheme.colorScheme.background
            )
        ) {
            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isTh) "บันทึกสถิติแมตช์นี้ลงคลาวด์" else "Record Match Session",
                style = MaterialTheme.typography.labelLarge
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (sessionsState) {
            CloudStreamState.Loading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Loading match logs...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            is CloudStreamState.Error -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = sessionsState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            is CloudStreamState.Success -> {
                val logs = sessionsState.data
                if (logs.isEmpty()) {
                    Text(
                        text = "No saved match logs yet. Tap 'Record Match Session' after a warmup or game.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        logs.take(6).forEach { session ->
                            val timestampLabel = session.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "Syncing..."
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("match_session_row_${session.id}"),
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, gtColors.hairlineBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${session.profileName} • ${session.heroName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = timestampLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${session.avgFps} FPS • CPU ${session.peakCpuTempC.roundToInt()}°C • ${session.avgPingMs}ms • ${session.triggerPressCount} taps • Ready ${session.readinessScore}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = gtColors.telemetrySuccess
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SystemOverlayAndAccessibilityCard(
    userLabel: String,
    overlayRunning: Boolean,
    accessibilityEnabled: Boolean,
    canDrawOverlays: Boolean,
    externalDispatchEnabled: Boolean,
    isTh: Boolean,
    onStartOverlay: () -> Unit,
    onStopOverlay: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onToggleExternalDispatch: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val gtColors = LocalGtColors.current

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        if (canDrawOverlays) {
            onStartOverlay()
        } else {
            onOpenOverlaySettings()
        }
    }

    GtPanelCard(
        modifier = modifier,
        accentColor = gtColors.rightTriggerAccent
    ) {
        GtSectionHeader(
            icon = Icons.Filled.Layers,
            title = if (isTh) "โอเวอร์เลย์ลอยตัว & ปุ่มไหล่ระบบ" else "System Floating HUD & Accessibility",
            subtitle = if (isTh) {
                "ควบคุมหน้าต่างลอย XBOOST และการส่งคำสั่ง L1/R1 นอกแอป"
            } else {
                "Optional user-consented Floating XBOOST HUD & hardware key mapper"
            },
            accentColor = gtColors.rightTriggerAccent
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TelemetryPill(
                label = "OVERLAY HUD",
                value = if (overlayRunning) "Running" else if (canDrawOverlays) "Permitted" else "Permission Needed",
                accentColor = if (overlayRunning) gtColors.telemetrySuccess else MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            TelemetryPill(
                label = "ACCESSIBILITY",
                value = if (accessibilityEnabled) "Active" else "Off",
                accentColor = if (accessibilityEnabled) gtColors.telemetrySuccess else gtColors.telemetryWarning,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    if (overlayRunning) {
                        onStopOverlay()
                    } else if (!canDrawOverlays) {
                        onOpenOverlaySettings()
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onStartOverlay()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("toggle_floating_overlay_button"),
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (overlayRunning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    contentColor = if (overlayRunning) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.background
                )
            ) {
                Icon(
                    imageVector = if (overlayRunning) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when {
                        overlayRunning -> "Stop Floating HUD"
                        !canDrawOverlays -> "Grant Overlay Access"
                        else -> "Start Floating HUD"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, gtColors.hairlineBorder)
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Accessibility Gesture Injector (Optional)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "When enabled in Android Accessibility Settings, GT50 Booster translates physical volume/shoulder inputs into coordinate taps and macro gestures over active games.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onOpenAccessibilitySettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_accessibility_settings_button"),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(Icons.Filled.AccessibilityNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (accessibilityEnabled) "Manage Accessibility Service" else "Enable Accessibility Mapper",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                GtToggleRow(
                    title = "External Trigger Gesture Dispatch",
                    subtitle = "Dispatch L1/R1 tap & macro paths when Accessibility Service is connected",
                    checked = externalDispatchEnabled,
                    onCheckedChange = onToggleExternalDispatch,
                    testTag = "toggle_external_trigger_dispatch",
                    accentColor = gtColors.telemetrySuccess
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Signed in Account",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = userLabel,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("sign_out_button"),
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Sign Out",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
