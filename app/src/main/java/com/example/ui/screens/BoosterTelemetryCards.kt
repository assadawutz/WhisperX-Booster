package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.RovServerRegion
import com.example.model.VoicePreset
import com.example.ui.UiState
import com.example.ui.components.GtPanelCard
import com.example.ui.components.GtSectionHeader
import com.example.ui.components.GtToggleRow
import com.example.ui.components.SegmentedChoicePill
import com.example.ui.theme.LocalGtColors

@Composable
fun Gt50HardwareMonitorCard(
    state: UiState.Ready,
    onClearRamNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gtColors = LocalGtColors.current
    val booster = state.activeProfile.booster
    val telemetry = state.telemetry
    val cpuColor = gtColors.rightTriggerAccent
    val gpuColor = MaterialTheme.colorScheme.primary
    val gridColor = gtColors.hairlineBorder.copy(alpha = 0.45f)
    val ceilingColor = gtColors.telemetryWarning
    val cpuHot = telemetry.cpuTempC > booster.thermalCeilingC

    GtPanelCard(
        modifier = modifier,
        accentColor = cpuColor,
        highlighted = true
    ) {
        GtSectionHeader(
            icon = Icons.Filled.Thermostat,
            title = "GT 50 Pro Hardware Monitor",
            subtitle = "Real-time CPU/GPU thermals, frame rate & RAM pool",
            accentColor = cpuColor,
            trailing = {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = gtColors.telemetrySuccessContainer
                ) {
                    Text(
                        text = "${telemetry.liveFps} FPS",
                        style = MaterialTheme.typography.labelMedium,
                        color = gtColors.telemetrySuccess,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MonitorMetricTile(
                label = "CPU TEMP",
                value = "${"%.1f".format(telemetry.cpuTempC)}°C",
                accent = if (cpuHot) gtColors.telemetryWarning else cpuColor,
                icon = Icons.Filled.Thermostat,
                modifier = Modifier.weight(1f)
            )
            MonitorMetricTile(
                label = "GPU TEMP",
                value = "${"%.1f".format(telemetry.gpuTempC)}°C",
                accent = gpuColor,
                icon = Icons.Filled.Memory,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MonitorMetricTile(
                label = "LIVE FPS",
                value = "${telemetry.liveFps} / ${booster.performanceMode.fpsCap}",
                accent = gtColors.telemetrySuccess,
                icon = Icons.Filled.Speed,
                modifier = Modifier.weight(1f)
            )
            MonitorMetricTile(
                label = if (telemetry.lastRamClearedMb > 0L) "RAM (+${telemetry.lastRamClearedMb}M)" else "FREE RAM",
                value = "${telemetry.availableRamMb} MB",
                accent = MaterialTheme.colorScheme.primary,
                icon = Icons.Filled.CleaningServices,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .testTag("hardware_thermal_chart"),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, gtColors.hairlineBorder)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                val minT = 30f
                val maxT = 55f
                val span = maxT - minT

                listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                    val y = size.height * frac
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }

                // Thermal ceiling line
                val capNorm = ((booster.thermalCeilingC - minT) / span).coerceIn(0f, 1f)
                val capY = size.height - (capNorm * size.height * 0.84f + size.height * 0.08f)
                drawLine(
                    color = ceilingColor.copy(alpha = 0.7f),
                    start = Offset(0f, capY),
                    end = Offset(size.width, capY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                )

                fun drawTempSeries(samples: List<Float>, color: Color) {
                    if (samples.size < 2) return
                    val path = Path()
                    samples.forEachIndexed { idx, temp ->
                        val x = (idx.toFloat() / (samples.size - 1)) * size.width
                        val norm = ((temp - minT) / span).coerceIn(0f, 1f)
                        val y = size.height - (norm * size.height * 0.84f + size.height * 0.08f)
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = color,
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    )
                    val lastNorm = ((samples.last() - minT) / span).coerceIn(0f, 1f)
                    val lastY = size.height - (lastNorm * size.height * 0.84f + size.height * 0.08f)
                    drawCircle(color = color, radius = 3.8.dp.toPx(), center = Offset(size.width, lastY))
                }

                drawTempSeries(telemetry.gpuTempHistory, gpuColor)
                drawTempSeries(telemetry.cpuTempHistory, cpuColor)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                LegendChip(label = "CPU", color = cpuColor)
                LegendChip(label = "GPU", color = gpuColor)
                LegendChip(label = "Cap ${booster.thermalCeilingC}°C", color = ceilingColor)
            }
            OutlinedButton(
                onClick = onClearRamNow,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("monitor_clear_ram_button"),
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            ) {
                Icon(
                    imageVector = Icons.Filled.CleaningServices,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text("Clear RAM", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun MonitorMetricTile(
    label: String,
    value: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val gtColors = LocalGtColors.current
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, gtColors.hairlineBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun LegendChip(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun LiveTelemetryWaveformCard(
    state: UiState.Ready,
    onSelectServerRegion: (RovServerRegion) -> Unit,
    modifier: Modifier = Modifier
) {
    val gtColors = LocalGtColors.current
    val booster = state.activeProfile.booster
    val telemetry = state.telemetry
    val history = telemetry.pingHistory
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = gtColors.hairlineBorder.copy(alpha = 0.45f)
    val stabilityFraction = when {
        booster.frameStabilization && booster.performanceMode.fpsCap >= 120 -> 0.96f
        booster.frameStabilization -> 0.91f
        else -> 0.78f
    }

    GtPanelCard(
        modifier = modifier,
        accentColor = MaterialTheme.colorScheme.primary,
        highlighted = true
    ) {
        GtSectionHeader(
            icon = Icons.Filled.Timeline,
            title = "Live Latency & Frame Pacing",
            subtitle = "Real TCP route probe • Jitter ${telemetry.jitterMs}ms • Stability ${(stabilityFraction * 100).toInt()}%",
            accentColor = MaterialTheme.colorScheme.primary,
            trailing = {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = gtColors.telemetrySuccessContainer
                ) {
                    Text(
                        text = if (telemetry.measuredPingMs > 0) "${telemetry.measuredPingMs} ms" else "Offline",
                        style = MaterialTheme.typography.labelMedium,
                        color = gtColors.telemetrySuccess,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Ping Sparkline Canvas
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, gtColors.hairlineBorder)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                // Horizontal reference guides
                listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                    val y = size.height * frac
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }

                if (history.size >= 2) {
                    val minPing = (history.minOrNull() ?: 10).coerceAtLeast(1)
                    val maxPing = (history.maxOrNull() ?: 40).coerceAtLeast(minPing + 10)
                    val span = (maxPing - minPing).toFloat().coerceAtLeast(10f)

                    val path = Path()
                    val fillPath = Path()
                    history.forEachIndexed { idx, ping ->
                        val x = (idx.toFloat() / (history.size - 1)) * size.width
                        val normalized = ((ping - minPing) / span).coerceIn(0f, 1f)
                        val y = size.height - (normalized * size.height * 0.78f + size.height * 0.11f)
                        if (idx == 0) {
                            path.moveTo(x, y)
                            fillPath.moveTo(x, size.height)
                            fillPath.lineTo(x, y)
                        } else {
                            path.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                        if (idx == history.lastIndex) {
                            fillPath.lineTo(x, size.height)
                            fillPath.close()
                        }
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                lineColor.copy(alpha = 0.28f),
                                lineColor.copy(alpha = 0.0f)
                            )
                        )
                    )
                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    val lastX = size.width
                    val lastNorm = ((history.last() - minPing) / span).coerceIn(0f, 1f)
                    val lastY = size.height - (lastNorm * size.height * 0.78f + size.height * 0.11f)
                    drawCircle(
                        color = lineColor,
                        radius = 4.dp.toPx(),
                        center = Offset(lastX, lastY)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Frame-Time Lock (${booster.performanceMode.fpsCap} FPS Target)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${"%.1f".format(1000f / booster.performanceMode.fpsCap)} ms/frame",
                style = MaterialTheme.typography.labelSmall,
                color = gtColors.telemetrySuccess
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { stabilityFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = gtColors.telemetrySuccess,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.Public,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "ROV Match Server Route",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(RovServerRegion.entries) { region ->
                SegmentedChoicePill(
                    label = region.label,
                    selected = booster.serverRegion == region,
                    accentColor = MaterialTheme.colorScheme.primary,
                    onClick = { onSelectServerRegion(region) },
                    testTag = "server_region_${region.name.lowercase()}"
                )
            }
        }
    }
}

@Composable
fun TacticalSidebarPreviewCard(
    state: UiState.Ready,
    onToggleBrightnessLock: (Boolean) -> Unit,
    onToggleEyeCareGaming: (Boolean) -> Unit,
    onToggleImageStabilization: (Boolean) -> Unit,
    onSelectVoicePreset: (VoicePreset) -> Unit,
    onOpenXboostDock: () -> Unit,
    onLaunchRov: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gtColors = LocalGtColors.current
    val booster = state.activeProfile.booster

    GtPanelCard(
        modifier = modifier,
        accentColor = gtColors.rightTriggerAccent
    ) {
        GtSectionHeader(
            icon = Icons.Filled.GraphicEq,
            title = "In-Game Tactical Sidebar & Voice",
            subtitle = "Pre-arm GT 50 Pro XBOOST AI overlay tools & comms EQ for ROV",
            accentColor = gtColors.rightTriggerAccent
        )

        Spacer(modifier = Modifier.height(10.dp))

        GtToggleRow(
            title = "Brightness Auto-Dim Lock",
            subtitle = "Locks screen luminance against thermal dimming in late-game",
            checked = booster.brightnessLockEnabled,
            onCheckedChange = onToggleBrightnessLock,
            testTag = "toggle_brightness_lock",
            icon = Icons.Filled.BrightnessHigh,
            accentColor = gtColors.telemetryWarning
        )

        GtToggleRow(
            title = "Eye Care for Gaming",
            subtitle = "Reduces eye fatigue during long ranked sessions",
            checked = booster.eyeCareGaming,
            onCheckedChange = onToggleEyeCareGaming,
            testTag = "toggle_eye_care_gaming",
            accentColor = gtColors.telemetryWarning
        )

        GtToggleRow(
            title = "Image Stabilization",
            subtitle = "Reduces motion jitter during fast teamfight camera pans",
            checked = booster.imageStabilization,
            onCheckedChange = onToggleImageStabilization,
            testTag = "toggle_image_stabilization",
            accentColor = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.Mic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Team Voice Comms Filter",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(VoicePreset.entries) { preset ->
                SegmentedChoicePill(
                    label = preset.label,
                    selected = booster.voicePreset == preset,
                    accentColor = MaterialTheme.colorScheme.primary,
                    onClick = { onSelectVoicePreset(preset) },
                    testTag = "voice_preset_${preset.name.lowercase()}"
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Compact floating sidebar preview strip
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, gtColors.hairlineBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SidebarPill("FPS", "${booster.performanceMode.fpsCap}", gtColors.rightTriggerAccent)
                SidebarPill("L1", state.activeProfile.leftTrigger.mappedButton.shortBadge, gtColors.leftTriggerAccent)
                SidebarPill("R1", state.activeProfile.rightTrigger.mappedButton.shortBadge, gtColors.rightTriggerAccent)
                SidebarPill("DND", if (booster.dndEnabled) "ON" else "OFF", gtColors.telemetrySuccess)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onOpenXboostDock,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("sidebar_open_xboost_dock"),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, gtColors.rightTriggerAccent.copy(alpha = 0.65f))
            ) {
                Text(
                    text = "XBOOST AI",
                    style = MaterialTheme.typography.labelLarge,
                    color = gtColors.rightTriggerAccent
                )
            }

            Button(
                onClick = onLaunchRov,
                modifier = Modifier
                    .weight(1.35f)
                    .height(48.dp)
                    .testTag("launch_rov_button"),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.background
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.SportsEsports,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (state.telemetry.rovInstalled) "LAUNCH ROV" else "ARM SANDBOX",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun SidebarPill(
    tag: String,
    value: String,
    color: androidx.compose.ui.graphics.Color
) {
    Box(
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$tag $value",
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}
