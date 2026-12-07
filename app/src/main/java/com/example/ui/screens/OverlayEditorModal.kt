package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.MappingPointOperation
import com.example.model.RovVirtualButton
import com.example.model.TriggerActionMode
import com.example.model.TriggerConfig
import com.example.model.TriggerPressType
import com.example.model.TriggerSide
import com.example.ui.UiState
import com.example.ui.components.GtToggleRow
import com.example.ui.components.SegmentedChoicePill
import com.example.ui.theme.LocalGtColors
import kotlin.math.hypot
import kotlin.math.roundToInt

private enum class DragStageTarget {
    LEFT_LIGHT,
    LEFT_HEAVY,
    RIGHT_LIGHT,
    RIGHT_HEAVY
}

@Composable
fun OverlayEditorDialog(
    state: UiState.Ready,
    onSelectSide: (TriggerSide) -> Unit,
    onUpdateCoordinates: (TriggerSide, Float, Float, Boolean) -> Unit,
    onUpdateHeavyCoordinates: (TriggerSide, Float, Float, Boolean) -> Unit,
    onUpdateZoneRadius: (TriggerSide, Int) -> Unit,
    onUpdatePressType: (TriggerSide, TriggerPressType) -> Unit,
    onUpdateMappingOperation: (TriggerSide, MappingPointOperation) -> Unit,
    onUpdateRecoilAssist: (TriggerSide, Int) -> Unit,
    onToggleFloatingAdjustment: (TriggerSide, Boolean) -> Unit,
    onUpdateOverlayOpacity: (Float) -> Unit,
    onToggleOverlayGridSnap: (Boolean) -> Unit,
    onCycleStrategy: () -> Unit,
    onTestFireStage: (TriggerSide, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val gtColors = LocalGtColors.current
    val profile = state.activeProfile
    val booster = profile.booster
    val selectedSide = state.selectedTriggerSide
    val activeTrigger = if (selectedSide == TriggerSide.LEFT) {
        profile.leftTrigger
    } else {
        profile.rightTrigger
    }
    val activeAccent = if (selectedSide == TriggerSide.LEFT) {
        gtColors.leftTriggerAccent
    } else {
        gtColors.rightTriggerAccent
    }

    var editingHeavyStage by remember { mutableStateOf(false) }
    var showRecoilPanel by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp)
                .testTag("overlay_editor_dialog"),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.5.dp, activeAccent.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Strategy Pill & Close Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(onClick = onCycleStrategy)
                            .testTag("overlay_cycle_strategy_pill"),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, gtColors.hairlineBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "L1:${profile.leftTrigger.mappedButton.shortBadge} • R1:${profile.rightTrigger.mappedButton.shortBadge} • Tap to switch",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = activeAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.SwapHoriz,
                                contentDescription = "Switch trigger strategy",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    FilterChip(
                        selected = booster.overlayGridSnap,
                        onClick = { onToggleOverlayGridSnap(!booster.overlayGridSnap) },
                        label = { Text("Snap", style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.GridOn,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("toggle_overlay_grid_snap"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }

                // Dual-Wing LEFT-1 & RIGHT-1 Control Wings (from GT 50 Pro HUD)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TriggerWingHeaderCard(
                        title = "LEFT - 1",
                        trigger = profile.leftTrigger,
                        accent = gtColors.leftTriggerAccent,
                        selected = selectedSide == TriggerSide.LEFT,
                        onSelect = {
                            onSelectSide(TriggerSide.LEFT)
                            if (profile.leftTrigger.pressType != TriggerPressType.LIGHT_HEAVY_PRESS) {
                                editingHeavyStage = false
                            }
                        },
                        onCyclePressType = {
                            val next = if (profile.leftTrigger.pressType == TriggerPressType.PRESS) {
                                TriggerPressType.LIGHT_HEAVY_PRESS
                            } else {
                                TriggerPressType.PRESS
                            }
                            onUpdatePressType(TriggerSide.LEFT, next)
                        },
                        onCycleOperation = {
                            val ops = MappingPointOperation.entries
                            val next = ops[(profile.leftTrigger.mappingOperation.ordinal + 1) % ops.size]
                            onUpdateMappingOperation(TriggerSide.LEFT, next)
                        },
                        onOpenRecoilPanel = {
                            onSelectSide(TriggerSide.LEFT)
                            showRecoilPanel = !showRecoilPanel
                        },
                        testTagPrefix = "wing_left",
                        modifier = Modifier.weight(1f)
                    )

                    TriggerWingHeaderCard(
                        title = "RIGHT - 1",
                        trigger = profile.rightTrigger,
                        accent = gtColors.rightTriggerAccent,
                        selected = selectedSide == TriggerSide.RIGHT,
                        onSelect = {
                            onSelectSide(TriggerSide.RIGHT)
                            if (profile.rightTrigger.pressType != TriggerPressType.LIGHT_HEAVY_PRESS) {
                                editingHeavyStage = false
                            }
                        },
                        onCyclePressType = {
                            val next = if (profile.rightTrigger.pressType == TriggerPressType.PRESS) {
                                TriggerPressType.LIGHT_HEAVY_PRESS
                            } else {
                                TriggerPressType.PRESS
                            }
                            onUpdatePressType(TriggerSide.RIGHT, next)
                        },
                        onCycleOperation = {
                            val ops = MappingPointOperation.entries
                            val next = ops[(profile.rightTrigger.mappingOperation.ordinal + 1) % ops.size]
                            onUpdateMappingOperation(TriggerSide.RIGHT, next)
                        },
                        onOpenRecoilPanel = {
                            onSelectSide(TriggerSide.RIGHT)
                            showRecoilPanel = !showRecoilPanel
                        },
                        testTagPrefix = "wing_right",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Expandable Recoil Control Assist & Dual-Stage Target Selector
                AnimatedVisibility(visible = showRecoilPanel) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("overlay_recoil_assist_panel"),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${activeTrigger.side.shortLabel}1 Recoil / Aim Control Assist",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = activeAccent
                                )
                                IconButton(
                                    onClick = { showRecoilPanel = false },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Hide recoil control panel",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Recoil Control Strength",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${activeTrigger.recoilAssistStrength} / 10",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = activeAccent
                                )
                            }
                            Slider(
                                value = activeTrigger.recoilAssistStrength.toFloat(),
                                onValueChange = { onUpdateRecoilAssist(selectedSide, it.roundToInt()) },
                                valueRange = 0f..10f,
                                steps = 9,
                                modifier = Modifier.testTag("slider_overlay_recoil_strength"),
                                colors = SliderDefaults.colors(
                                    thumbColor = activeAccent,
                                    activeTrackColor = activeAccent
                                )
                            )
                            GtToggleRow(
                                title = "Floating Adjustment",
                                subtitle = "Allow live micro-drag tuning over active RoV match HUD",
                                checked = activeTrigger.floatingAdjustment,
                                onCheckedChange = { onToggleFloatingAdjustment(selectedSide, it) },
                                testTag = "toggle_floating_adjustment",
                                icon = Icons.Filled.Tune,
                                accentColor = activeAccent
                            )
                        }
                    }
                }

                // Light / Heavy Stage Pill Selector when active trigger is Light/Heavy Press
                if (activeTrigger.pressType == TriggerPressType.LIGHT_HEAVY_PRESS) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SegmentedChoicePill(
                            label = "Tap Target: Light (${activeTrigger.side.shortLabel}) → ${activeTrigger.mappedButton.shortBadge}",
                            selected = !editingHeavyStage,
                            accentColor = activeAccent,
                            onClick = { editingHeavyStage = false },
                            testTag = "stage_select_light",
                            modifier = Modifier.weight(1f)
                        )
                        SegmentedChoicePill(
                            label = "Deep Target: Heavy (${activeTrigger.side.shortLabel.lowercase()}) → ${activeTrigger.heavyMappedButton.shortBadge}",
                            selected = editingHeavyStage,
                            accentColor = gtColors.telemetryWarning,
                            onClick = { editingHeavyStage = true },
                            testTag = "stage_select_heavy",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Interactive Dual-Stage ROV Game HUD Overlay Viewport
                OverlayGameViewport(
                    state = state,
                    editingHeavyStage = editingHeavyStage && activeTrigger.pressType == TriggerPressType.LIGHT_HEAVY_PRESS,
                    onSelectTarget = { side, isHeavy ->
                        onSelectSide(side)
                        editingHeavyStage = isHeavy
                    },
                    onUpdateLightCoordinates = onUpdateCoordinates,
                    onUpdateHeavyCoordinates = onUpdateHeavyCoordinates
                )

                // Compact Opacity & Hitbox Radius Bar
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, gtColors.hairlineBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Opacity,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Slider(
                                value = booster.overlayOpacity,
                                onValueChange = onUpdateOverlayOpacity,
                                valueRange = 0.35f..1.0f,
                                modifier = Modifier.weight(1f).testTag("slider_overlay_opacity"),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${activeTrigger.zoneRadiusDp}dp",
                                style = MaterialTheme.typography.labelSmall,
                                color = activeAccent
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Slider(
                                value = activeTrigger.zoneRadiusDp.toFloat(),
                                onValueChange = { onUpdateZoneRadius(selectedSide, it.roundToInt()) },
                                valueRange = 18f..46f,
                                modifier = Modifier.weight(1f).testTag("slider_overlay_zone_size"),
                                colors = SliderDefaults.colors(
                                    thumbColor = activeAccent,
                                    activeTrackColor = activeAccent
                                )
                            )
                        }
                    }
                }

                // Dual-Stage Fire Test Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { onTestFireStage(TriggerSide.LEFT, false) },
                        modifier = Modifier.weight(1f).height(44.dp).testTag("overlay_test_l1"),
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, gtColors.leftTriggerAccent.copy(alpha = 0.7f))
                    ) {
                        Text("L1 Light", style = MaterialTheme.typography.labelMedium, color = gtColors.leftTriggerAccent)
                    }
                    if (profile.leftTrigger.pressType == TriggerPressType.LIGHT_HEAVY_PRESS) {
                        OutlinedButton(
                            onClick = { onTestFireStage(TriggerSide.LEFT, true) },
                            modifier = Modifier.weight(1f).height(44.dp).testTag("overlay_test_l1_heavy"),
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, gtColors.telemetryWarning.copy(alpha = 0.7f))
                        ) {
                            Text("l1 Heavy", style = MaterialTheme.typography.labelMedium, color = gtColors.telemetryWarning)
                        }
                    }
                    OutlinedButton(
                        onClick = { onTestFireStage(TriggerSide.RIGHT, false) },
                        modifier = Modifier.weight(1f).height(44.dp).testTag("overlay_test_r1"),
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, gtColors.rightTriggerAccent.copy(alpha = 0.7f))
                    ) {
                        Text("R1 Light", style = MaterialTheme.typography.labelMedium, color = gtColors.rightTriggerAccent)
                    }
                    if (profile.rightTrigger.pressType == TriggerPressType.LIGHT_HEAVY_PRESS) {
                        OutlinedButton(
                            onClick = { onTestFireStage(TriggerSide.RIGHT, true) },
                            modifier = Modifier.weight(1f).height(44.dp).testTag("overlay_test_r1_heavy"),
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, gtColors.telemetryWarning.copy(alpha = 0.7f))
                        ) {
                            Text("r1 Heavy", style = MaterialTheme.typography.labelMedium, color = gtColors.telemetryWarning)
                        }
                    }
                }

                // Bottom Split Cancel / Save Action Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("close_overlay_editor_button"),
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, gtColors.leftTriggerAccent.copy(alpha = 0.7f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = null,
                            tint = gtColors.leftTriggerAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Close", style = MaterialTheme.typography.labelLarge, color = gtColors.leftTriggerAccent)
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("overlay_editor_done_button"),
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = gtColors.telemetrySuccess,
                            contentColor = MaterialTheme.colorScheme.background
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Strategy", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun TriggerWingHeaderCard(
    title: String,
    trigger: TriggerConfig,
    accent: Color,
    selected: Boolean,
    onSelect: () -> Unit,
    onCyclePressType: () -> Unit,
    onCycleOperation: () -> Unit,
    onOpenRecoilPanel: () -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    val gtColors = LocalGtColors.current
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onSelect)
            .testTag("${testTagPrefix}_card"),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else gtColors.hairlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent
                )
                Surface(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenRecoilPanel)
                        .testTag("${testTagPrefix}_recoil_btn"),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Configure $title Recoil Assist",
                            tint = accent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable(onClick = onCyclePressType)
                    .testTag("${testTagPrefix}_press_type"),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
            ) {
                Text(
                    text = trigger.pressType.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable(onClick = onCycleOperation)
                    .testTag("${testTagPrefix}_operation"),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, gtColors.hairlineBorder)
            ) {
                Text(
                    text = "${trigger.mappingOperation.shortBadge} • Lv.${trigger.recoilAssistStrength}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun OverlayGameViewport(
    state: UiState.Ready,
    editingHeavyStage: Boolean,
    onSelectTarget: (TriggerSide, Boolean) -> Unit,
    onUpdateLightCoordinates: (TriggerSide, Float, Float, Boolean) -> Unit,
    onUpdateHeavyCoordinates: (TriggerSide, Float, Float, Boolean) -> Unit
) {
    val gtColors = LocalGtColors.current
    val density = LocalDensity.current
    val profile = state.activeProfile
    val booster = profile.booster
    val leftTrigger = profile.leftTrigger
    val rightTrigger = profile.rightTrigger

    val latestLeft by rememberUpdatedState(leftTrigger)
    val latestRight by rememberUpdatedState(rightTrigger)
    val latestSelected by rememberUpdatedState(state.selectedTriggerSide)
    val latestEditingHeavy by rememberUpdatedState(editingHeavyStage)
    val latestGridSnap by rememberUpdatedState(booster.overlayGridSnap)

    val leftLightRipple = remember { Animatable(0f) }
    val leftHeavyRipple = remember { Animatable(0f) }
    val rightLightRipple = remember { Animatable(0f) }
    val rightHeavyRipple = remember { Animatable(0f) }

    LaunchedEffect(state.leftPulseEpoch) {
        if (state.leftPulseEpoch > 0L) {
            leftLightRipple.snapTo(0.05f)
            leftLightRipple.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
            leftLightRipple.snapTo(0f)
        }
    }
    LaunchedEffect(state.leftFollowUpPulseEpoch) {
        if (state.leftFollowUpPulseEpoch > 0L) {
            leftHeavyRipple.snapTo(0.05f)
            leftHeavyRipple.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
            leftHeavyRipple.snapTo(0f)
        }
    }
    LaunchedEffect(state.rightPulseEpoch) {
        if (state.rightPulseEpoch > 0L) {
            rightLightRipple.snapTo(0.05f)
            rightLightRipple.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
            rightLightRipple.snapTo(0f)
        }
    }
    LaunchedEffect(state.rightFollowUpPulseEpoch) {
        if (state.rightFollowUpPulseEpoch > 0L) {
            rightHeavyRipple.snapTo(0.05f)
            rightHeavyRipple.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
            rightHeavyRipple.snapTo(0f)
        }
    }

    fun applySnap(rawX: Float, rawY: Float): Pair<Float, Float> {
        val clampedX = rawX.coerceIn(0.05f, 0.95f)
        val clampedY = rawY.coerceIn(0.08f, 0.92f)
        if (!latestGridSnap) return clampedX to clampedY
        val snappedX = ((clampedX * 20f).roundToInt() / 20f).coerceIn(0.05f, 0.95f)
        val snappedY = ((clampedY * 20f).roundToInt() / 20f).coerceIn(0.08f, 0.92f)
        return snappedX to snappedY
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.background)
            .testTag("overlay_editor_viewport")
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        var draggingTarget by remember { mutableStateOf<DragStageTarget?>(null) }

        Image(
            painter = painterResource(id = R.drawable.img_rov_hud_backdrop),
            contentDescription = stringResource(R.string.rov_arena_desc),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.34f))
                .pointerInput(widthPx, heightPx) {
                    detectTapGestures { offset ->
                        val (nx, ny) = applySnap(offset.x / widthPx, offset.y / heightPx)
                        if (latestEditingHeavy) {
                            onUpdateHeavyCoordinates(latestSelected, nx, ny, true)
                        } else {
                            onUpdateLightCoordinates(latestSelected, nx, ny, true)
                        }
                    }
                }
                .pointerInput(widthPx, heightPx) {
                    detectDragGestures(
                        onDragStart = { start ->
                            val candidates = buildList {
                                add(DragStageTarget.LEFT_LIGHT to Offset(latestLeft.normX * widthPx, latestLeft.normY * heightPx))
                                if (latestLeft.pressType == TriggerPressType.LIGHT_HEAVY_PRESS) {
                                    add(DragStageTarget.LEFT_HEAVY to Offset(latestLeft.heavyNormX * widthPx, latestLeft.heavyNormY * heightPx))
                                }
                                add(DragStageTarget.RIGHT_LIGHT to Offset(latestRight.normX * widthPx, latestRight.normY * heightPx))
                                if (latestRight.pressType == TriggerPressType.LIGHT_HEAVY_PRESS) {
                                    add(DragStageTarget.RIGHT_HEAVY to Offset(latestRight.heavyNormX * widthPx, latestRight.heavyNormY * heightPx))
                                }
                            }
                            val hitPx = with(density) { 46.dp.toPx() }
                            val closest = candidates.minByOrNull { (_, pt) ->
                                hypot(start.x - pt.x, start.y - pt.y)
                            }
                            val target = if (closest != null && hypot(start.x - closest.second.x, start.y - closest.second.y) <= hitPx) {
                                closest.first
                            } else {
                                when {
                                    latestSelected == TriggerSide.LEFT && latestEditingHeavy -> DragStageTarget.LEFT_HEAVY
                                    latestSelected == TriggerSide.LEFT -> DragStageTarget.LEFT_LIGHT
                                    latestEditingHeavy -> DragStageTarget.RIGHT_HEAVY
                                    else -> DragStageTarget.RIGHT_LIGHT
                                }
                            }
                            draggingTarget = target
                            when (target) {
                                DragStageTarget.LEFT_LIGHT -> onSelectTarget(TriggerSide.LEFT, false)
                                DragStageTarget.LEFT_HEAVY -> onSelectTarget(TriggerSide.LEFT, true)
                                DragStageTarget.RIGHT_LIGHT -> onSelectTarget(TriggerSide.RIGHT, false)
                                DragStageTarget.RIGHT_HEAVY -> onSelectTarget(TriggerSide.RIGHT, true)
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val (nx, ny) = applySnap(change.position.x / widthPx, change.position.y / heightPx)
                            when (draggingTarget) {
                                DragStageTarget.LEFT_LIGHT -> onUpdateLightCoordinates(TriggerSide.LEFT, nx, ny, false)
                                DragStageTarget.LEFT_HEAVY -> onUpdateHeavyCoordinates(TriggerSide.LEFT, nx, ny, false)
                                DragStageTarget.RIGHT_LIGHT -> onUpdateLightCoordinates(TriggerSide.RIGHT, nx, ny, false)
                                DragStageTarget.RIGHT_HEAVY -> onUpdateHeavyCoordinates(TriggerSide.RIGHT, nx, ny, false)
                                null -> Unit
                            }
                        },
                        onDragEnd = {
                            when (draggingTarget) {
                                DragStageTarget.LEFT_LIGHT -> onUpdateLightCoordinates(TriggerSide.LEFT, latestLeft.normX, latestLeft.normY, true)
                                DragStageTarget.LEFT_HEAVY -> onUpdateHeavyCoordinates(TriggerSide.LEFT, latestLeft.heavyNormX, latestLeft.heavyNormY, true)
                                DragStageTarget.RIGHT_LIGHT -> onUpdateLightCoordinates(TriggerSide.RIGHT, latestRight.normX, latestRight.normY, true)
                                DragStageTarget.RIGHT_HEAVY -> onUpdateHeavyCoordinates(TriggerSide.RIGHT, latestRight.heavyNormX, latestRight.heavyNormY, true)
                                null -> Unit
                            }
                            draggingTarget = null
                        }
                    )
                }
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, gtColors.hairlineBorder)
                ) {
                    Text(
                        text = "${state.telemetry.liveFps} FPS • ${state.telemetry.measuredPingMs}ms",
                        style = MaterialTheme.typography.labelSmall,
                        color = gtColors.telemetrySuccess,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            val gridColor = MaterialTheme.colorScheme.outline.copy(
                alpha = if (booster.overlayGridSnap) 0.42f else 0.16f
            )
            val hudColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f)
            val leftColor = gtColors.leftTriggerAccent
            val rightColor = gtColors.rightTriggerAccent
            val heavyColor = gtColors.telemetryWarning
            val chainColor = gtColors.telemetrySuccess
            val zoneAlpha = booster.overlayOpacity

            Canvas(modifier = Modifier.fillMaxSize()) {
                val cols = 10
                val rows = 5
                for (c in 1 until cols) {
                    val x = size.width * c / cols
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                }
                for (r in 1 until rows) {
                    val y = size.height * r / rows
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }

                val joyCenter = Offset(size.width * 0.16f, size.height * 0.72f)
                drawCircle(hudColor, radius = size.height * 0.17f, center = joyCenter, style = Stroke(width = 2.dp.toPx()))
                drawCircle(hudColor.copy(alpha = 0.25f), radius = size.height * 0.08f, center = joyCenter)

                drawRect(
                    color = hudColor,
                    topLeft = Offset(size.width * 0.03f, size.height * 0.07f),
                    size = Size(size.width * 0.18f, size.height * 0.30f),
                    style = Stroke(width = 1.5.dp.toPx())
                )

                fun drawTriggerZones(
                    trigger: TriggerConfig,
                    color: Color,
                    lightRippleVal: Float,
                    heavyRippleVal: Float
                ) {
                    if (!trigger.enabled) return
                    val cx = trigger.normX * size.width
                    val cy = trigger.normY * size.height
                    val rPx = trigger.zoneRadiusDp.dp.toPx()

                    drawCircle(color = color.copy(alpha = 0.28f * zoneAlpha), radius = rPx, center = Offset(cx, cy))
                    drawCircle(color = color.copy(alpha = zoneAlpha), radius = rPx, center = Offset(cx, cy), style = Stroke(width = 2.2.dp.toPx()))

                    if (trigger.pressType == TriggerPressType.LIGHT_HEAVY_PRESS) {
                        val hx = trigger.heavyNormX * size.width
                        val hy = trigger.heavyNormY * size.height
                        drawLine(
                            color = heavyColor.copy(alpha = 0.9f * zoneAlpha),
                            start = Offset(cx, cy),
                            end = Offset(hx, hy),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                        )
                        drawCircle(color = heavyColor.copy(alpha = 0.22f * zoneAlpha), radius = rPx * 0.86f, center = Offset(hx, hy))
                        drawCircle(color = heavyColor.copy(alpha = zoneAlpha), radius = rPx * 0.86f, center = Offset(hx, hy), style = Stroke(width = 2.dp.toPx()))
                        if (heavyRippleVal > 0f) {
                            drawCircle(
                                color = heavyColor.copy(alpha = (1f - heavyRippleVal) * 0.9f),
                                radius = rPx * 0.86f + (heavyRippleVal * 38.dp.toPx()),
                                center = Offset(hx, hy),
                                style = Stroke(width = 3.dp.toPx())
                            )
                        }
                    }

                    val macroSteps = trigger.parsedMacroSteps()
                    if (macroSteps.isNotEmpty()) {
                        var prev = Offset(cx, cy)
                        macroSteps.forEach { stepBtn ->
                            val next = Offset(stepBtn.defaultX * size.width, stepBtn.defaultY * size.height)
                            drawLine(
                                color = chainColor.copy(alpha = 0.85f * zoneAlpha),
                                start = prev,
                                end = next,
                                strokeWidth = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                            )
                            drawCircle(color = chainColor.copy(alpha = zoneAlpha), radius = 10.dp.toPx(), center = next, style = Stroke(width = 2.dp.toPx()))
                            prev = next
                        }
                    } else if (trigger.pressType != TriggerPressType.LIGHT_HEAVY_PRESS &&
                        trigger.actionMode == TriggerActionMode.DUAL_COMBO
                    ) {
                        val fx = trigger.comboFollowUpButton.defaultX * size.width
                        val fy = trigger.comboFollowUpButton.defaultY * size.height
                        drawLine(
                            color = chainColor.copy(alpha = 0.85f * zoneAlpha),
                            start = Offset(cx, cy),
                            end = Offset(fx, fy),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                        )
                    }

                    if (kotlin.math.abs(trigger.slideOffsetX) > 0.01f || kotlin.math.abs(trigger.slideOffsetY) > 0.01f) {
                        val slideEnd = Offset(
                            (trigger.normX + trigger.slideOffsetX).coerceIn(0.05f, 0.95f) * size.width,
                            (trigger.normY + trigger.slideOffsetY).coerceIn(0.08f, 0.92f) * size.height
                        )
                        drawLine(
                            color = heavyColor.copy(alpha = zoneAlpha),
                            start = Offset(cx, cy),
                            end = slideEnd,
                            strokeWidth = 3.dp.toPx()
                        )
                        drawCircle(color = heavyColor.copy(alpha = zoneAlpha), radius = 5.dp.toPx(), center = slideEnd)
                    }

                    if (lightRippleVal > 0f) {
                        drawCircle(
                            color = color.copy(alpha = (1f - lightRippleVal) * 0.9f),
                            radius = rPx + (lightRippleVal * 42.dp.toPx()),
                            center = Offset(cx, cy),
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }

                drawTriggerZones(leftTrigger, leftColor, leftLightRipple.value, leftHeavyRipple.value)
                drawTriggerZones(rightTrigger, rightColor, rightLightRipple.value, rightHeavyRipple.value)
            }

            RovVirtualButton.entries
                .filter { it != RovVirtualButton.CUSTOM_COORD }
                .forEach { btn ->
                    val bx = (btn.defaultX * widthPx).roundToInt()
                    val by = (btn.defaultY * heightPx).roundToInt()
                    val nodePx = with(density) { 26.dp.toPx() }.roundToInt()
                    Surface(
                        modifier = Modifier
                            .offset { IntOffset(bx - nodePx / 2, by - nodePx / 2) }
                            .size(26.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = btn.shortBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

            if (leftTrigger.enabled) {
                OverlayTriggerHandle(
                    label = "L",
                    normX = leftTrigger.normX,
                    normY = leftTrigger.normY,
                    widthPx = widthPx,
                    heightPx = heightPx,
                    accent = leftColor,
                    opacity = zoneAlpha,
                    selected = state.selectedTriggerSide == TriggerSide.LEFT && !editingHeavyStage
                )
                if (leftTrigger.pressType == TriggerPressType.LIGHT_HEAVY_PRESS) {
                    OverlayTriggerHandle(
                        label = "l",
                        normX = leftTrigger.heavyNormX,
                        normY = leftTrigger.heavyNormY,
                        widthPx = widthPx,
                        heightPx = heightPx,
                        accent = heavyColor,
                        opacity = zoneAlpha,
                        selected = state.selectedTriggerSide == TriggerSide.LEFT && editingHeavyStage
                    )
                }
            }
            if (rightTrigger.enabled) {
                OverlayTriggerHandle(
                    label = "R",
                    normX = rightTrigger.normX,
                    normY = rightTrigger.normY,
                    widthPx = widthPx,
                    heightPx = heightPx,
                    accent = rightColor,
                    opacity = zoneAlpha,
                    selected = state.selectedTriggerSide == TriggerSide.RIGHT && !editingHeavyStage
                )
                if (rightTrigger.pressType == TriggerPressType.LIGHT_HEAVY_PRESS) {
                    OverlayTriggerHandle(
                        label = "r",
                        normX = rightTrigger.heavyNormX,
                        normY = rightTrigger.heavyNormY,
                        widthPx = widthPx,
                        heightPx = heightPx,
                        accent = heavyColor,
                        opacity = zoneAlpha,
                        selected = state.selectedTriggerSide == TriggerSide.RIGHT && editingHeavyStage
                    )
                }
            }
        }
    }
}

@Composable
private fun OverlayTriggerHandle(
    label: String,
    normX: Float,
    normY: Float,
    widthPx: Float,
    heightPx: Float,
    accent: Color,
    opacity: Float,
    selected: Boolean
) {
    val density = LocalDensity.current
    val sizeDp = if (selected) 32.dp else 28.dp
    val halfPx = with(density) { (sizeDp / 2).toPx() }.roundToInt()
    val xPx = (normX * widthPx).roundToInt()
    val yPx = (normY * heightPx).roundToInt()

    Surface(
        modifier = Modifier
            .offset { IntOffset(xPx - halfPx, yPx - halfPx) }
            .size(sizeDp)
            .alpha(opacity),
        shape = CircleShape,
        color = accent,
        border = BorderStroke(if (selected) 2.5.dp else 1.5.dp, MaterialTheme.colorScheme.background),
        shadowElevation = if (selected) 8.dp else 3.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.background
            )
        }
    }
}
