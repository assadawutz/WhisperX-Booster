package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.BoosterSettings
import com.example.model.PerformanceMode
import com.example.ui.UiState
import com.example.ui.components.GtPanelCard
import com.example.ui.components.GtSectionHeader
import com.example.ui.components.GtToggleRow
import com.example.ui.components.SegmentedChoicePill
import com.example.ui.theme.LocalGtColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun XboostPentagonRadarCard(
    state: UiState.Ready,
    onSelectPerformanceMode: (PerformanceMode) -> Unit,
    onToggleLiquidCooling: (Boolean) -> Unit,
    onToggleGraphicOptimization: (Boolean) -> Unit,
    onOpenTriggerStudio: () -> Unit,
    onOpenXboostDock: () -> Unit,
    onRestoreDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gtColors = LocalGtColors.current
    val profile = state.activeProfile
    val booster = profile.booster

    val baseScores = when (booster.performanceMode) {
        PerformanceMode.ECO -> floatArrayOf(0.54f, 0.94f, 0.88f, 0.62f, 0.72f)
        PerformanceMode.BALANCED -> floatArrayOf(0.76f, 0.74f, 0.76f, 0.78f, 0.84f)
        PerformanceMode.GT_TURBO -> floatArrayOf(0.91f, 0.56f, 0.66f, 0.89f, 0.93f)
        PerformanceMode.ESPORTS_PRO -> floatArrayOf(1.00f, 0.42f, 0.58f, 0.96f, 0.99f)
    }

    val perfScore by animateFloatAsState(
        targetValue = (baseScores[0] + if (booster.frameStabilization) 0.04f else -0.06f).coerceIn(0.2f, 1f),
        animationSpec = tween(420),
        label = "radar_perf"
    )
    val batteryScore by animateFloatAsState(
        targetValue = (baseScores[1] + if (booster.bypassCharging) 0.08f else 0f).coerceIn(0.2f, 1f),
        animationSpec = tween(420),
        label = "radar_bat"
    )
    val thermalScore by animateFloatAsState(
        targetValue = (baseScores[2] + if (booster.liquidCoolingEnabled) 0.14f else -0.08f).coerceIn(0.2f, 1f),
        animationSpec = tween(420),
        label = "radar_temp"
    )
    val visualScore by animateFloatAsState(
        targetValue = (baseScores[3] + if (booster.graphicOptimization) 0.06f else -0.10f).coerceIn(0.2f, 1f),
        animationSpec = tween(420),
        label = "radar_vis"
    )
    val controlScore by animateFloatAsState(
        targetValue = (baseScores[4] + if (profile.leftTrigger.enabled && profile.rightTrigger.enabled) 0.05f else -0.12f).coerceIn(0.2f, 1f),
        animationSpec = tween(420),
        label = "radar_ctrl"
    )

    val radarAccent = when (booster.performanceMode) {
        PerformanceMode.ECO -> gtColors.telemetrySuccess
        PerformanceMode.BALANCED -> MaterialTheme.colorScheme.primary
        PerformanceMode.GT_TURBO, PerformanceMode.ESPORTS_PRO -> gtColors.rightTriggerAccent
    }

    GtPanelCard(
        modifier = modifier,
        accentColor = radarAccent,
        highlighted = true
    ) {
        GtSectionHeader(
            icon = Icons.Filled.Tune,
            title = "XBOOST Control Panel",
            subtitle = "5-axis GT 50 Pro performance & esports tuning matrix",
            accentColor = radarAccent,
            trailing = {
                OutlinedButton(
                    onClick = onRestoreDefaults,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("restore_defaults_button"),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, gtColors.hairlineBorder)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Restore,
                        contentDescription = "Restore default settings",
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset", style = MaterialTheme.typography.labelMedium)
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                PerformanceMode.ECO to "Saving",
                PerformanceMode.BALANCED to "Equilibrium",
                PerformanceMode.GT_TURBO to "GT Turbo",
                PerformanceMode.ESPORTS_PRO to "Esports"
            ).forEach { (mode, shortName) ->
                SegmentedChoicePill(
                    label = shortName,
                    selected = booster.performanceMode == mode,
                    accentColor = radarAccent,
                    onClick = { onSelectPerformanceMode(mode) },
                    testTag = "radar_mode_${mode.name.lowercase()}",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Pentagon Radar Chart with 5 Axis Labels
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("xboost_pentagon_radar"),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, gtColors.hairlineBorder)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Performance (${(perfScore * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelSmall,
                    color = radarAccent
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(186.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val gridColor = gtColors.hairlineBorder.copy(alpha = 0.7f)
                    val values = listOf(perfScore, batteryScore, thermalScore, visualScore, controlScore)
                    Canvas(modifier = Modifier.size(164.dp)) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxR = size.minDimension * 0.44f
                        val angles = List(5) { idx ->
                            -PI / 2.0 + idx * (2.0 * PI / 5.0)
                        }

                        // 3 concentric pentagon web rings
                        listOf(0.35f, 0.68f, 1.0f).forEach { scale ->
                            val ringPath = Path()
                            angles.forEachIndexed { idx, angle ->
                                val r = maxR * scale
                                val pt = Offset(
                                    center.x + (r * cos(angle)).toFloat(),
                                    center.y + (r * sin(angle)).toFloat()
                                )
                                if (idx == 0) ringPath.moveTo(pt.x, pt.y) else ringPath.lineTo(pt.x, pt.y)
                            }
                            ringPath.close()
                            drawPath(
                                path = ringPath,
                                color = gridColor,
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }

                        // Radial spokes
                        angles.forEach { angle ->
                            val end = Offset(
                                center.x + (maxR * cos(angle)).toFloat(),
                                center.y + (maxR * sin(angle)).toFloat()
                            )
                            drawLine(gridColor, center, end, strokeWidth = 1f)
                        }

                        // Active mode data polygon
                        val dataPoints = values.mapIndexed { idx, value ->
                            val r = maxR * value
                            val angle = angles[idx]
                            Offset(
                                center.x + (r * cos(angle)).toFloat(),
                                center.y + (r * sin(angle)).toFloat()
                            )
                        }
                        val dataPath = Path()
                        dataPoints.forEachIndexed { idx, pt ->
                            if (idx == 0) dataPath.moveTo(pt.x, pt.y) else dataPath.lineTo(pt.x, pt.y)
                        }
                        dataPath.close()

                        drawPath(
                            path = dataPath,
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    radarAccent.copy(alpha = 0.42f),
                                    radarAccent.copy(alpha = 0.14f)
                                ),
                                center = center,
                                radius = maxR
                            )
                        )
                        drawPath(
                            path = dataPath,
                            color = radarAccent,
                            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                        )
                        dataPoints.forEach { pt ->
                            drawCircle(color = radarAccent, radius = 3.5.dp.toPx(), center = pt)
                        }
                    }

                    Text(
                        text = "Control\n${(controlScore * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp)
                    )
                    Text(
                        text = "Battery\n${(batteryScore * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Video Quality (${(visualScore * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Thermal Headroom (${(thermalScore * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Esports Mode Capability Matrix (from Screenshot 3)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MatrixTileButton(
                title = "GT Trigger",
                subtitle = "L1:${profile.leftTrigger.mappedButton.shortBadge} R1:${profile.rightTrigger.mappedButton.shortBadge}",
                active = profile.leftTrigger.enabled || profile.rightTrigger.enabled,
                accent = gtColors.leftTriggerAccent,
                icon = Icons.Filled.Gamepad,
                onClick = onOpenTriggerStudio,
                testTag = "matrix_gt_trigger",
                modifier = Modifier.weight(1f)
            )
            MatrixTileButton(
                title = "Liquid Cooling",
                subtitle = if (booster.liquidCoolingEnabled) "Active • Cap ${booster.thermalCeilingC}°C" else "Standby",
                active = booster.liquidCoolingEnabled,
                accent = gtColors.rightTriggerAccent,
                icon = Icons.Filled.AcUnit,
                onClick = { onToggleLiquidCooling(!booster.liquidCoolingEnabled) },
                testTag = "matrix_liquid_cooling",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MatrixTileButton(
                title = "Graphic Optimization",
                subtitle = if (booster.graphicOptimization) "HDR Contrast On" else "Native",
                active = booster.graphicOptimization,
                accent = MaterialTheme.colorScheme.primary,
                icon = Icons.Filled.AutoAwesome,
                onClick = { onToggleGraphicOptimization(!booster.graphicOptimization) },
                testTag = "matrix_graphic_opt",
                modifier = Modifier.weight(1f)
            )
            MatrixTileButton(
                title = "XBOOST AI Dock",
                subtitle = "Quick Access Tools",
                active = true,
                accent = gtColors.telemetrySuccess,
                icon = Icons.Filled.Bolt,
                onClick = onOpenXboostDock,
                testTag = "open_xboost_dock_button",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MatrixTileButton(
    title: String,
    subtitle: String,
    active: Boolean,
    accent: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val gtColors = LocalGtColors.current
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = MaterialTheme.shapes.small,
        color = if (active) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (active) 1.2.dp else 1.dp,
            color = if (active) accent.copy(alpha = 0.7f) else gtColors.hairlineBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun XboostFloatingDockDialog(
    state: UiState.Ready,
    onToggleLiquidCooling: (Boolean) -> Unit,
    onToggleEyeCareGaming: (Boolean) -> Unit,
    onToggleImageStabilization: (Boolean) -> Unit,
    onToggleGraphicOptimization: (Boolean) -> Unit,
    onToggleDnd: (Boolean) -> Unit,
    onToggleMistouchGuard: (Boolean) -> Unit,
    onToggleAutoClearRam: (Boolean) -> Unit,
    onSelectStrategy: (Long) -> Unit,
    onAddQuickStrategy: (String) -> Unit,
    onToggleSwipeToSwitch: (Boolean) -> Unit,
    onCycleStrategy: () -> Unit,
    onClearRamNow: () -> Unit,
    onOpenTriggerStudio: () -> Unit,
    onLaunchRov: () -> Unit,
    onDismiss: () -> Unit
) {
    val gtColors = LocalGtColors.current
    val profile = state.activeProfile
    val booster: BoosterSettings = profile.booster
    var activeTab by remember { mutableIntStateOf(0) }
    var showAddStrategyInput by remember { androidx.compose.runtime.mutableStateOf(false) }
    var newStrategyName by remember { androidx.compose.runtime.mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .testTag("xboost_floating_dock_dialog"),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = gtColors.rightTriggerContainer
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = gtColors.rightTriggerAccent,
                                modifier = Modifier.padding(6.dp).size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "XBOOST AI • QUICK ACCESS",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${state.telemetry.liveFps} FPS • ${state.telemetry.batteryPercent}% • ${state.telemetry.measuredPingMs}ms",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_xboost_dock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close XBOOST dock",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Category Rail Chips (Quick Access / Anti-Interference / Add-ons)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("GT Strategies", "Anti-Interfere", "Add-ons").forEachIndexed { idx, label ->
                        SegmentedChoicePill(
                            label = label,
                            selected = activeTab == idx,
                            accentColor = MaterialTheme.colorScheme.primary,
                            onClick = { activeTab = idx },
                            testTag = "xboost_dock_tab_$idx",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, gtColors.hairlineBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        when (activeTab) {
                            0 -> {
                                // Select GT Trigger Strategy Radio Section
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Select GT Trigger Strategy",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    OutlinedButton(
                                        onClick = { showAddStrategyInput = !showAddStrategyInput },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("xboost_add_strategy_toggle"),
                                        shape = MaterialTheme.shapes.small,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
                                    ) {
                                        Text(
                                            text = if (showAddStrategyInput) "Cancel" else "Add Strategy +",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                if (showAddStrategyInput) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        androidx.compose.material3.OutlinedTextField(
                                            value = newStrategyName,
                                            onValueChange = { newStrategyName = it },
                                            placeholder = { Text("e.g. Hayate Recoil Pro") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("xboost_new_strategy_input")
                                        )
                                        Button(
                                            onClick = {
                                                val trimmed = newStrategyName.trim()
                                                if (trimmed.isNotEmpty()) {
                                                    onAddQuickStrategy(trimmed)
                                                    newStrategyName = ""
                                                    showAddStrategyInput = false
                                                }
                                            },
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("xboost_confirm_add_strategy"),
                                            shape = MaterialTheme.shapes.small
                                        ) {
                                            Text("Save", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }

                                state.profiles.forEach { item ->
                                    val isSelected = item.id == profile.id
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .clip(MaterialTheme.shapes.small)
                                            .clickable { onSelectStrategy(item.id) }
                                            .testTag("xboost_strategy_row_${item.id}"),
                                        shape = MaterialTheme.shapes.small,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                        } else {
                                            MaterialTheme.colorScheme.background
                                        },
                                        border = BorderStroke(
                                            width = if (isSelected) 1.3.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else gtColors.hairlineBorder
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                androidx.compose.material3.RadioButton(
                                                    selected = isSelected,
                                                    onClick = { onSelectStrategy(item.id) }
                                                )
                                                Column {
                                                    Text(
                                                        text = item.name,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "L1:${item.leftTrigger.mappedButton.shortBadge} (${item.leftTrigger.mappingOperation.shortBadge}) • R1:${item.rightTrigger.mappedButton.shortBadge}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    onSelectStrategy(item.id)
                                                    onDismiss()
                                                    onOpenTriggerStudio()
                                                },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("xboost_edit_strategy_${item.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Tune,
                                                    contentDescription = "Edit ${item.name}",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        GtToggleRow(
                                            title = "Swipe to Switch",
                                            subtitle = "Quick-cycle trigger strategies in match",
                                            checked = booster.swipeToSwitchStrategy,
                                            onCheckedChange = onToggleSwipeToSwitch,
                                            testTag = "xboost_toggle_swipe_switch",
                                            icon = Icons.Filled.Gamepad,
                                            accentColor = gtColors.leftTriggerAccent
                                        )
                                    }
                                    if (booster.swipeToSwitchStrategy && state.profiles.size > 1) {
                                        OutlinedButton(
                                            onClick = onCycleStrategy,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("xboost_swipe_next_btn"),
                                            shape = MaterialTheme.shapes.small,
                                            border = BorderStroke(1.dp, gtColors.leftTriggerAccent.copy(alpha = 0.65f))
                                        ) {
                                            Text("Next", style = MaterialTheme.typography.labelMedium, color = gtColors.leftTriggerAccent)
                                        }
                                    }
                                }

                                DockShortcutRow(
                                    title = "Memory Cleanup",
                                    subtitle = "${state.telemetry.availableRamMb} MB free • Tap to trim background apps now",
                                    icon = Icons.Filled.Bolt,
                                    accent = gtColors.telemetrySuccess,
                                    onClick = onClearRamNow,
                                    testTag = "xboost_memory_cleanup_btn"
                                )

                                DockShortcutRow(
                                    title = "GT Trigger & Dual-Stage Editor",
                                    subtitle = "L1:${profile.leftTrigger.pressType.label} • R1:${profile.rightTrigger.pressType.label}",
                                    icon = Icons.Filled.Gamepad,
                                    accent = gtColors.rightTriggerAccent,
                                    onClick = {
                                        onDismiss()
                                        onOpenTriggerStudio()
                                    }
                                )
                            }
                            1 -> {
                                GtToggleRow(
                                    title = "Disable Notifications During Gameplay",
                                    subtitle = booster.dndLevel.summary,
                                    checked = booster.dndEnabled,
                                    onCheckedChange = onToggleDnd,
                                    testTag = "xboost_toggle_dnd",
                                    icon = Icons.Filled.DoNotDisturbOn,
                                    accentColor = gtColors.telemetrySuccess
                                )
                                GtToggleRow(
                                    title = "Edge Mistouch Prevention",
                                    subtitle = "Suppresses accidental palm touches near screen corners",
                                    checked = booster.mistouchGuard,
                                    onCheckedChange = onToggleMistouchGuard,
                                    testTag = "xboost_toggle_mistouch",
                                    icon = Icons.Filled.Tune,
                                    accentColor = MaterialTheme.colorScheme.primary
                                )
                                GtToggleRow(
                                    title = "Eye Care for Gaming",
                                    subtitle = "Reduces blue-light strain during marathon ranked pushes",
                                    checked = booster.eyeCareGaming,
                                    onCheckedChange = onToggleEyeCareGaming,
                                    testTag = "xboost_toggle_eye_care",
                                    icon = Icons.Filled.RemoveRedEye,
                                    accentColor = gtColors.telemetryWarning
                                )
                            }
                            else -> {
                                GtToggleRow(
                                    title = "Liquid Cooling",
                                    subtitle = "Boosts vapor-chamber cooling curve for sustained FPS",
                                    checked = booster.liquidCoolingEnabled,
                                    onCheckedChange = onToggleLiquidCooling,
                                    testTag = "xboost_toggle_liquid_cooling",
                                    icon = Icons.Filled.AcUnit,
                                    accentColor = gtColors.rightTriggerAccent
                                )
                                GtToggleRow(
                                    title = "Image Stabilization",
                                    subtitle = "Smooths fast camera pan jitter in teamfights",
                                    checked = booster.imageStabilization,
                                    onCheckedChange = onToggleImageStabilization,
                                    testTag = "xboost_toggle_image_stab",
                                    icon = Icons.Filled.Videocam,
                                    accentColor = MaterialTheme.colorScheme.primary
                                )
                                GtToggleRow(
                                    title = "Graphic Optimization",
                                    subtitle = "Enhances contrast & shadow visibility in ROV jungle brush",
                                    checked = booster.graphicOptimization,
                                    onCheckedChange = onToggleGraphicOptimization,
                                    testTag = "xboost_toggle_graphic_opt",
                                    icon = Icons.Filled.AutoAwesome,
                                    accentColor = MaterialTheme.colorScheme.primary
                                )
                                GtToggleRow(
                                    title = "Auto-Clear Background RAM",
                                    subtitle = "Reclaims idle memory before launching RoV",
                                    checked = booster.autoClearRam,
                                    onCheckedChange = onToggleAutoClearRam,
                                    testTag = "xboost_toggle_ram_clear",
                                    icon = Icons.Filled.Bolt,
                                    accentColor = gtColors.telemetrySuccess
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        onDismiss()
                        onLaunchRov()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("xboost_dock_start_rov"),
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
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (state.telemetry.rovInstalled) "START ROV WITH XBOOST AI" else "ARM XBOOST AI & SANDBOX",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun DockShortcutRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String? = null
) {
    val gtColors = LocalGtColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .let { if (testTag != null) it.testTag(testTag) else it },
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, gtColors.hairlineBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
