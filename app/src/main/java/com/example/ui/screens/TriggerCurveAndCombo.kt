package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Hardware
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.HapticWaveform
import com.example.model.MappingPointOperation
import com.example.model.RovVirtualButton
import com.example.model.TriggerActionMode
import com.example.model.TriggerConfig
import com.example.model.TriggerCurve
import com.example.model.TriggerPressType
import com.example.model.TriggerSide
import com.example.ui.components.GtPanelCard
import com.example.ui.components.GtSectionHeader
import com.example.ui.components.GtToggleRow
import com.example.ui.components.SegmentedChoicePill
import com.example.ui.theme.LocalGtColors
import kotlin.math.pow
import kotlin.math.roundToInt

@Composable
fun ComboChainBuilderCard(
    trigger: TriggerConfig,
    accentColor: Color,
    onSelectFollowUp: (RovVirtualButton) -> Unit,
    onUpdateComboDelay: (Int) -> Unit,
    onApplyQuickBuySwap: () -> Unit,
    modifier: Modifier = Modifier
) {
    GtPanelCard(
        modifier = modifier,
        accentColor = accentColor,
        highlighted = trigger.actionMode == TriggerActionMode.DUAL_COMBO
    ) {
        GtSectionHeader(
            icon = Icons.Filled.Bolt,
            title = "ROV Pro Combo Chain",
            subtitle = "Auto-sequence ${trigger.mappedButton.shortBadge} → delay → follow-up skill on 1 shoulder press",
            accentColor = accentColor
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onApplyQuickBuySwap,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("preset_quick_buy_swap"),
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f))
        ) {
            Icon(
                imageVector = Icons.Filled.ShoppingBag,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Load Quick-Buy → Active Swap Macro (BUY → ACT)",
                style = MaterialTheme.typography.labelLarge,
                color = accentColor
            )
        }

        AnimatedVisibility(visible = trigger.actionMode == TriggerActionMode.DUAL_COMBO) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Step 2 Follow-Up Target (${trigger.mappedButton.shortBadge} → ? )",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(
                        RovVirtualButton.entries.filter { it != RovVirtualButton.CUSTOM_COORD }
                    ) { btn ->
                        SegmentedChoicePill(
                            label = btn.displayName,
                            sublabel = btn.shortBadge,
                            selected = trigger.comboFollowUpButton == btn,
                            accentColor = accentColor,
                            onClick = { onSelectFollowUp(btn) },
                            testTag = "combo_followup_${btn.name.lowercase()}"
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Inter-Skill Delay",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${trigger.comboDelayMs} ms",
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor
                    )
                }
                Slider(
                    value = trigger.comboDelayMs.toFloat(),
                    onValueChange = { onUpdateComboDelay(it.roundToInt()) },
                    valueRange = 30f..250f,
                    modifier = Modifier.testTag("slider_combo_delay"),
                    colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor)
                )
            }
        }
    }
}

@Composable
fun TriggerCurveAndGyroCard(
    trigger: TriggerConfig,
    accentColor: Color,
    onSelectCurve: (TriggerCurve) -> Unit,
    onUpdateDeadzone: (Int) -> Unit,
    onUpdateGyroAssist: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val gtColors = LocalGtColors.current
    val gridColor = gtColors.hairlineBorder.copy(alpha = 0.5f)
    val deadzoneShade = gtColors.telemetryWarning.copy(alpha = 0.16f)

    GtPanelCard(
        modifier = modifier,
        accentColor = accentColor
    ) {
        GtSectionHeader(
            icon = Icons.Filled.AutoFixHigh,
            title = "Actuation Curve & Gyro Aim",
            subtitle = "Calibrate ${trigger.side.shortLabel}1 force response, deadzone & Hold-Aim gyro",
            accentColor = accentColor
        )

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, gtColors.hairlineBorder)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)
            ) {
                val dzFrac = (trigger.deadzonePct / 100f).coerceIn(0f, 0.35f)
                val dzWidth = size.width * dzFrac
                drawRect(
                    color = deadzoneShade,
                    topLeft = Offset.Zero,
                    size = Size(dzWidth, size.height)
                )
                drawLine(gridColor, Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f))
                drawLine(gridColor, Offset(size.width * 0.5f, 0f), Offset(size.width * 0.5f, size.height))

                val path = Path()
                val steps = 36
                for (i in 0..steps) {
                    val xNorm = i.toFloat() / steps
                    val activeX = ((xNorm - dzFrac) / (1f - dzFrac).coerceAtLeast(0.1f)).coerceIn(0f, 1f)
                    val yNorm = when (trigger.triggerCurve) {
                        TriggerCurve.LINEAR -> activeX
                        TriggerCurve.HAIR_TRIGGER -> if (activeX <= 0f) 0f else activeX.pow(0.32f)
                        TriggerCurve.EXPONENTIAL -> activeX.pow(1.85f)
                    }
                    val px = xNorm * size.width
                    val py = size.height - (yNorm * size.height * 0.88f + size.height * 0.06f)
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                drawPath(
                    path = path,
                    color = accentColor,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TriggerCurve.entries.forEach { curve ->
                SegmentedChoicePill(
                    label = curve.label,
                    selected = trigger.triggerCurve == curve,
                    accentColor = accentColor,
                    onClick = { onSelectCurve(curve) },
                    testTag = "curve_${curve.name.lowercase()}",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = trigger.triggerCurve.summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Anti-Mistouch Deadzone",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${trigger.deadzonePct}%",
                style = MaterialTheme.typography.labelMedium,
                color = gtColors.telemetryWarning
            )
        }
        Slider(
            value = trigger.deadzonePct.toFloat(),
            onValueChange = { onUpdateDeadzone(it.roundToInt()) },
            valueRange = 0f..25f,
            modifier = Modifier.testTag("slider_deadzone"),
            colors = SliderDefaults.colors(
                thumbColor = gtColors.telemetryWarning,
                activeTrackColor = gtColors.telemetryWarning
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Explore,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "6-Axis Gyro Skill Aim Assist",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "${trigger.gyroAimAssist}%",
                style = MaterialTheme.typography.labelMedium,
                color = accentColor
            )
        }
        Slider(
            value = trigger.gyroAimAssist.toFloat(),
            onValueChange = { onUpdateGyroAssist(it.roundToInt()) },
            valueRange = 0f..100f,
            modifier = Modifier.testTag("slider_gyro_assist"),
            colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor)
        )
    }
}

@Composable
fun Gt50HardwareChassisCard(
    leftTrigger: TriggerConfig,
    rightTrigger: TriggerConfig,
    selectedSide: TriggerSide,
    leftPulseActive: Boolean,
    rightPulseActive: Boolean,
    onSelectWaveform: (TriggerSide, HapticWaveform) -> Unit,
    modifier: Modifier = Modifier
) {
    val gtColors = LocalGtColors.current
    val activeTrigger = if (selectedSide == TriggerSide.LEFT) leftTrigger else rightTrigger
    val activeAccent = if (selectedSide == TriggerSide.LEFT) gtColors.leftTriggerAccent else gtColors.rightTriggerAccent
    val chassisColor = MaterialTheme.colorScheme.surfaceVariant
    val borderColor = gtColors.hairlineBorder

    GtPanelCard(modifier = modifier, accentColor = activeAccent) {
        GtSectionHeader(
            icon = Icons.Filled.Hardware,
            title = "GT 50 Pro Shoulder Rail & 4D Haptics",
            subtitle = "Top-edge capacitive/ultrasonic L1 & R1 trigger waveform tuning",
            accentColor = activeAccent
        )

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                val railY = size.height * 0.56f
                val railHeight = size.height * 0.36f
                val trigWidth = size.width * 0.22f
                val trigHeight = size.height * 0.28f

                // Left L1 trigger bump
                drawRoundRect(
                    color = if (leftPulseActive) gtColors.leftTriggerAccent else gtColors.leftTriggerAccent.copy(alpha = if (leftTrigger.enabled) 0.5f else 0.15f),
                    topLeft = Offset(size.width * 0.06f, railY - trigHeight * 0.72f),
                    size = Size(trigWidth, trigHeight),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
                )

                // Right R1 trigger bump
                drawRoundRect(
                    color = if (rightPulseActive) gtColors.rightTriggerAccent else gtColors.rightTriggerAccent.copy(alpha = if (rightTrigger.enabled) 0.5f else 0.15f),
                    topLeft = Offset(size.width * 0.72f, railY - trigHeight * 0.72f),
                    size = Size(trigWidth, trigHeight),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
                )

                // GT 50 Pro aluminum top edge chassis
                drawRoundRect(
                    color = chassisColor,
                    topLeft = Offset(0f, railY),
                    size = Size(size.width, railHeight),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(18f, 18f)
                )
                drawRoundRect(
                    color = borderColor,
                    topLeft = Offset(0f, railY),
                    size = Size(size.width, railHeight),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(18f, 18f),
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // Center glowing LED strip
                drawLine(
                    color = activeAccent,
                    start = Offset(size.width * 0.38f, railY + railHeight * 0.5f),
                    end = Offset(size.width * 0.62f, railY + railHeight * 0.5f),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.Vibration,
                contentDescription = null,
                tint = activeAccent,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "${activeTrigger.side.shortLabel}1 4D Haptic Waveform",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(HapticWaveform.entries) { wave ->
                SegmentedChoicePill(
                    label = wave.label,
                    selected = activeTrigger.hapticWaveform == wave,
                    accentColor = activeAccent,
                    onClick = { onSelectWaveform(selectedSide, wave) },
                    testTag = "haptic_wave_${wave.name.lowercase()}"
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = activeTrigger.hapticWaveform.summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun DualStageAndAimControlCard(
    trigger: TriggerConfig,
    accentColor: Color,
    onUpdatePressType: (TriggerPressType) -> Unit,
    onUpdateMappingOperation: (MappingPointOperation) -> Unit,
    onSnapHeavyToButton: (RovVirtualButton) -> Unit,
    onUpdateRecoilAssist: (Int) -> Unit,
    onToggleFloatingAdjustment: (Boolean) -> Unit,
    onTestHeavyFire: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gtColors = LocalGtColors.current
    val isDualStage = trigger.pressType == TriggerPressType.LIGHT_HEAVY_PRESS

    GtPanelCard(
        modifier = modifier,
        accentColor = accentColor,
        highlighted = isDualStage || trigger.recoilAssistStrength > 0
    ) {
        GtSectionHeader(
            icon = Icons.Filled.Tune,
            title = "Dual-Stage & Recoil Aim Control",
            subtitle = "Configure ${trigger.side.shortLabel}1 Press Mode, Mapping Point Operation & Aim Assist",
            accentColor = accentColor
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Trigger Press Mode",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TriggerPressType.entries.forEach { pressType ->
                SegmentedChoicePill(
                    label = pressType.label,
                    selected = trigger.pressType == pressType,
                    accentColor = accentColor,
                    onClick = { onUpdatePressType(pressType) },
                    testTag = "press_type_${pressType.name.lowercase()}",
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = trigger.pressType.summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Mapping Point Operation",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(MappingPointOperation.entries) { op ->
                SegmentedChoicePill(
                    label = op.label,
                    selected = trigger.mappingOperation == op,
                    accentColor = accentColor,
                    onClick = { onUpdateMappingOperation(op) },
                    testTag = "mapping_op_${op.name.lowercase()}"
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = trigger.mappingOperation.summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        AnimatedVisibility(visible = isDualStage) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Heavy Press Target (${trigger.side.shortLabel.lowercase()}1 Deep Press → ${trigger.heavyMappedButton.shortBadge})",
                    style = MaterialTheme.typography.titleSmall,
                    color = gtColors.telemetryWarning
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(
                        RovVirtualButton.entries.filter { it != RovVirtualButton.CUSTOM_COORD }
                    ) { btn ->
                        SegmentedChoicePill(
                            label = btn.displayName,
                            sublabel = btn.shortBadge,
                            selected = trigger.heavyMappedButton == btn,
                            accentColor = gtColors.telemetryWarning,
                            onClick = { onSnapHeavyToButton(btn) },
                            testTag = "heavy_snap_btn_${btn.name.lowercase()}"
                        )
                    }
                }
                OutlinedButton(
                    onClick = onTestHeavyFire,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("test_heavy_stage_button"),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, gtColors.telemetryWarning.copy(alpha = 0.7f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = gtColors.telemetryWarning,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Test Heavy (${trigger.side.shortLabel.lowercase()}1) → ${trigger.heavyMappedButton.displayName}",
                        style = MaterialTheme.typography.labelLarge,
                        color = gtColors.telemetryWarning
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Recoil / Aim Control Strength",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${trigger.recoilAssistStrength} / 10",
                style = MaterialTheme.typography.labelMedium,
                color = accentColor
            )
        }
        Slider(
            value = trigger.recoilAssistStrength.toFloat(),
            onValueChange = { onUpdateRecoilAssist(it.roundToInt()) },
            valueRange = 0f..10f,
            steps = 9,
            modifier = Modifier.testTag("slider_recoil_strength"),
            colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor)
        )

        GtToggleRow(
            title = "Floating Adjustment",
            subtitle = "Enable live micro-drag adjustments on active ROV match overlay",
            checked = trigger.floatingAdjustment,
            onCheckedChange = onToggleFloatingAdjustment,
            testTag = "toggle_studio_floating_adjustment",
            icon = Icons.Filled.Tune,
            accentColor = accentColor
        )
    }
}
