package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MatchSession
import com.example.model.GtAccentTheme
import com.example.model.GtShapeStyle
import com.example.model.TriggerSide
import com.example.model.VoicePreset
import com.example.ui.CloudStreamState
import com.example.ui.UiState
import com.example.ui.components.GtPanelCard
import com.example.ui.components.GtSectionHeader
import com.example.ui.components.SegmentedChoicePill
import com.example.ui.components.TelemetryPill
import com.example.ui.theme.LocalGtColors
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun MatchLabScreen(
    state: UiState.Ready,
    userLabel: String,
    matchSessionsState: CloudStreamState<List<MatchSession>>,
    overlayRunning: Boolean,
    accessibilityEnabled: Boolean,
    canDrawOverlays: Boolean,
    externalDispatchEnabled: Boolean,
    onSelectAccentTheme: (GtAccentTheme) -> Unit,
    onSelectShapeStyle: (GtShapeStyle) -> Unit,
    onUpdateOverlayOpacity: (Float) -> Unit,
    onToggleOverlayGridSnap: (Boolean) -> Unit,
    onToggleSwipeToSwitch: (Boolean) -> Unit,
    onSelectVoicePreset: (VoicePreset) -> Unit,
    onUpdateCommanderIgn: (String) -> Unit,
    onToggleThaiMode: (Boolean) -> Unit,
    onBuildLoadoutsBundleJson: () -> String,
    onRefreshTelemetry: () -> Unit,
    onRunBoostSweep: () -> Unit,
    onFireTrigger: (TriggerSide) -> Unit,
    onRecordMatchSession: () -> Unit,
    onStartOverlay: () -> Unit,
    onStopOverlay: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onToggleExternalDispatch: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gtColors = LocalGtColors.current
    val booster = state.activeProfile.booster
    val telemetry = state.telemetry
    val isTh = booster.thaiMode

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 700.dp

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 1040.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (isWide) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ReadinessDiagnosticCard(
                                state = state,
                                isTh = isTh,
                                onRefreshTelemetry = onRefreshTelemetry,
                                onRunBoostSweep = onRunBoostSweep
                            )
                            WarmupTriggerDrillCard(
                                state = state,
                                isTh = isTh,
                                onFireTrigger = onFireTrigger
                            )
                            MatchSessionHistoryCard(
                                sessionsState = matchSessionsState,
                                currentState = state,
                                isTh = isTh,
                                onRecordSession = onRecordMatchSession
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ApkAndXapkExportCard(
                                isTh = isTh,
                                onBuildLoadoutsBundleJson = onBuildLoadoutsBundleJson
                            )
                            AppCustomizationSuiteCard(
                                booster = booster,
                                isTh = isTh,
                                onUpdateCommanderIgn = onUpdateCommanderIgn,
                                onSelectAccentTheme = onSelectAccentTheme,
                                onSelectShapeStyle = onSelectShapeStyle,
                                onUpdateOverlayOpacity = onUpdateOverlayOpacity,
                                onToggleOverlayGridSnap = onToggleOverlayGridSnap,
                                onToggleSwipeToSwitch = onToggleSwipeToSwitch,
                                onSelectVoicePreset = onSelectVoicePreset,
                                onToggleThaiMode = onToggleThaiMode
                            )
                             SystemOverlayAndAccessibilityCard(
                                userLabel = userLabel,
                                overlayRunning = overlayRunning,
                                accessibilityEnabled = accessibilityEnabled,
                                canDrawOverlays = canDrawOverlays,
                                externalDispatchEnabled = externalDispatchEnabled,
                                isTh = isTh,
                                onStartOverlay = onStartOverlay,
                                onStopOverlay = onStopOverlay,
                                onOpenOverlaySettings = onOpenOverlaySettings,
                                onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                                onToggleExternalDispatch = onToggleExternalDispatch,
                                onSignOut = onSignOut
                            )
                            GamingBoosterConfigGuideCard(isTh = isTh)
                            InGameSandboxCard(
                                state = state,
                                isTh = isTh,
                                onFireTrigger = onFireTrigger
                            )
                        }
                    }
                }
            } else {
                item {
                    ReadinessDiagnosticCard(
                        state = state,
                        isTh = isTh,
                        onRefreshTelemetry = onRefreshTelemetry,
                        onRunBoostSweep = onRunBoostSweep
                    )
                }
                item {
                    InGameSandboxCard(
                        state = state,
                        isTh = isTh,
                        onFireTrigger = onFireTrigger
                    )
                }
                item {
                    GamingBoosterConfigGuideCard(isTh = isTh)
                }
                item {
                    ApkAndXapkExportCard(
                        isTh = isTh,
                        onBuildLoadoutsBundleJson = onBuildLoadoutsBundleJson
                    )
                }
                item {
                    AppCustomizationSuiteCard(
                        booster = booster,
                        isTh = isTh,
                        onUpdateCommanderIgn = onUpdateCommanderIgn,
                        onSelectAccentTheme = onSelectAccentTheme,
                        onSelectShapeStyle = onSelectShapeStyle,
                        onUpdateOverlayOpacity = onUpdateOverlayOpacity,
                        onToggleOverlayGridSnap = onToggleOverlayGridSnap,
                        onToggleSwipeToSwitch = onToggleSwipeToSwitch,
                        onSelectVoicePreset = onSelectVoicePreset,
                        onToggleThaiMode = onToggleThaiMode
                    )
                }
                item {
                    MatchSessionHistoryCard(
                        sessionsState = matchSessionsState,
                        currentState = state,
                        isTh = isTh,
                        onRecordSession = onRecordMatchSession
                    )
                }
                item {
                    WarmupTriggerDrillCard(
                        state = state,
                        isTh = isTh,
                        onFireTrigger = onFireTrigger
                    )
                }
                item {
                    SystemOverlayAndAccessibilityCard(
                        userLabel = userLabel,
                        overlayRunning = overlayRunning,
                        accessibilityEnabled = accessibilityEnabled,
                        canDrawOverlays = canDrawOverlays,
                        externalDispatchEnabled = externalDispatchEnabled,
                        isTh = isTh,
                        onStartOverlay = onStartOverlay,
                        onStopOverlay = onStopOverlay,
                        onOpenOverlaySettings = onOpenOverlaySettings,
                        onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                        onToggleExternalDispatch = onToggleExternalDispatch,
                        onSignOut = onSignOut
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ReadinessDiagnosticCard(
    state: UiState.Ready,
    isTh: Boolean,
    onRefreshTelemetry: () -> Unit,
    onRunBoostSweep: () -> Unit
) {
    val gtColors = LocalGtColors.current
    val telemetry = state.telemetry
    val booster = state.activeProfile.booster
    val animatedSweep by animateFloatAsState(
        targetValue = (telemetry.readinessScore / 100f) * 260f,
        animationSpec = tween(700),
        label = "readiness_sweep"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val gaugeColor = when {
        telemetry.readinessScore >= 85 -> gtColors.telemetrySuccess
        telemetry.readinessScore >= 65 -> MaterialTheme.colorScheme.primary
        else -> gtColors.telemetryWarning
    }

    GtPanelCard(accentColor = gaugeColor, highlighted = true) {
        GtSectionHeader(
            icon = Icons.Filled.Verified,
            title = if (isTh) "ความพร้อมก่อนลงแรงค์ ROV" else "Ranked Match Readiness",
            subtitle = if (isTh) {
                "สแกน RAM, ความร้อน, ปิง และ DND สำหรับ ${booster.commanderIgn}"
            } else {
                "Live GT 50 Pro diagnostics for ${booster.commanderIgn}"
            },
            accentColor = gaugeColor
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(118.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    drawArc(
                        color = trackColor,
                        startAngle = 140f,
                        sweepAngle = 260f,
                        useCenter = false,
                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = gaugeColor,
                        startAngle = 140f,
                        sweepAngle = animatedSweep,
                        useCenter = false,
                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${telemetry.readinessScore}",
                        style = MaterialTheme.typography.displaySmall,
                        color = gaugeColor
                    )
                    Text(
                        text = "READY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChecklistRow(
                    label = if (isTh) "เฟรมเรตล็อก ${booster.performanceMode.fpsCap} FPS" else "${booster.performanceMode.fpsCap} FPS Pipeline",
                    ok = true
                )
                ChecklistRow(
                    label = if (isTh) "ความร้อน ${telemetry.batteryTempC.roundToInt()}°C (เพดาน ${booster.thermalCeilingC}°C)" else "Thermal ${telemetry.batteryTempC.roundToInt()}°C / ${booster.thermalCeilingC}°C",
                    ok = telemetry.batteryTempC <= booster.thermalCeilingC
                )
                ChecklistRow(
                    label = if (isTh) "RAM ว่าง ${telemetry.availableRamMb} MB" else "Free RAM ${telemetry.availableRamMb} MB",
                    ok = telemetry.availableRamMb >= 1500
                )
                ChecklistRow(
                    label = if (telemetry.dndPolicyGranted) {
                        if (isTh) "DND พร้อมตัดแจ้งเตือน" else "System DND Synced"
                    } else {
                        if (isTh) "โหมด DND ในแอปเปิดอยู่" else "Profile DND Armed"
                    },
                    ok = booster.dndEnabled
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onRefreshTelemetry,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("lab_scan_button"),
                shape = MaterialTheme.shapes.small
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isTh) "สแกนเครื่อง" else "Re-Scan", style = MaterialTheme.typography.labelLarge)
            }
            Button(
                onClick = onRunBoostSweep,
                modifier = Modifier.weight(1.25f).minimumInteractiveComponentSize().testTag("lab_boost_button"),
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = gaugeColor,
                    contentColor = MaterialTheme.colorScheme.background
                )
            ) {
                Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isTh) "เคลียร์ RAM & บูสต์" else "Boost & Lock", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun ChecklistRow(label: String, ok: Boolean) {
    val gtColors = LocalGtColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = if (ok) gtColors.telemetrySuccess else gtColors.telemetryWarning,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun WarmupTriggerDrillCard(
    state: UiState.Ready,
    isTh: Boolean,
    onFireTrigger: (TriggerSide) -> Unit
) {
    val gtColors = LocalGtColors.current
    var drillRunning by remember { mutableStateOf(false) }
    var remainingSec by remember { mutableIntStateOf(10) }
    var hitCount by remember { mutableIntStateOf(0) }
    var bestCps by remember { mutableIntStateOf(0) }
    var lastTapTime by remember { mutableLongStateOf(0L) }

    LaunchedEffect(drillRunning) {
        if (drillRunning) {
            remainingSec = 10
            hitCount = 0
            lastTapTime = 0L
            while (remainingSec > 0 && drillRunning) {
                delay(1000L)
                remainingSec--
            }
            val finalCps = (hitCount / 10f).roundToInt()
            if (finalCps > bestCps) bestCps = finalCps
            drillRunning = false
        }
    }

    GtPanelCard(accentColor = gtColors.rightTriggerAccent) {
        GtSectionHeader(
            icon = Icons.Filled.Timer,
            title = if (isTh) "วอร์มนิ้ว L1 / R1 10 วินาที" else "10s Pre-Match L1/R1 Warm-Up",
            subtitle = if (isTh) {
                "ฝึกความเร็วคอมโบปุ่มไหล่ L1 + R1 ก่อนกดเข้าห้อง"
            } else {
                "Test burst cadence & haptic speed before queuing Ranked"
            },
            accentColor = gtColors.rightTriggerAccent
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TelemetryPill(
                label = "TIMER",
                value = "${remainingSec}s",
                accentColor = gtColors.telemetryWarning,
                modifier = Modifier.weight(1f)
            )
            TelemetryPill(
                label = "HITS",
                value = "$hitCount",
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            TelemetryPill(
                label = "PEAK CPS",
                value = if (bestCps > 0) "$bestCps/s" else "--",
                accentColor = gtColors.telemetrySuccess,
                icon = Icons.Filled.Speed,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (!drillRunning) {
            Button(
                onClick = { drillRunning = true },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("start_warmup_drill_button"),
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = gtColors.rightTriggerAccent,
                    contentColor = MaterialTheme.colorScheme.background
                )
            ) {
                Text(
                    text = if (isTh) "เริ่มจับเวลาวอร์ม L1 / R1 (10 วิ)" else "START 10S TRIGGER WARM-UP",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        hitCount++
                        lastTapTime = System.currentTimeMillis()
                        onFireTrigger(TriggerSide.LEFT)
                    },
                    modifier = Modifier.weight(1f).height(56.dp).testTag("drill_fire_left"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = gtColors.leftTriggerAccent,
                        contentColor = MaterialTheme.colorScheme.background
                    )
                ) {
                    Text(
                        text = "L1 • ${state.activeProfile.leftTrigger.mappedButton.shortBadge}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
                Button(
                    onClick = {
                        hitCount++
                        lastTapTime = System.currentTimeMillis()
                        onFireTrigger(TriggerSide.RIGHT)
                    },
                    modifier = Modifier.weight(1f).height(56.dp).testTag("drill_fire_right"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = gtColors.rightTriggerAccent,
                        contentColor = MaterialTheme.colorScheme.background
                    )
                ) {
                    Text(
                        text = "R1 • ${state.activeProfile.rightTrigger.mappedButton.shortBadge}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
