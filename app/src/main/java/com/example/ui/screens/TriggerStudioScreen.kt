package com.example.ui.screens

import android.graphics.Bitmap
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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdsClick
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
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
import com.example.R
import com.example.data.HudCalibrationResult
import com.example.model.HapticWaveform
import com.example.model.MappingPointOperation
import com.example.model.RovVirtualButton
import com.example.model.TriggerActionMode
import com.example.model.TriggerConfig
import com.example.model.TriggerCurve
import com.example.model.TriggerPressType
import com.example.model.TriggerSide
import com.example.system.GyroAimState
import com.example.ui.AiTaskState
import com.example.ui.UiState
import com.example.ui.components.GtPanelCard
import com.example.ui.components.GtSectionHeader
import com.example.ui.components.GtToggleRow
import com.example.ui.components.SegmentedChoicePill
import com.example.ui.theme.LocalGtColors
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun TriggerStudioScreen(
    state: UiState.Ready,
    gyroState: GyroAimState,
    hudCalibrationState: AiTaskState<HudCalibrationResult>,
    onSelectSide: (TriggerSide) -> Unit,
    onToggleEnabled: (TriggerSide, Boolean) -> Unit,
    onSnapToButton: (TriggerSide, RovVirtualButton) -> Unit,
    onUpdateCoordinates: (TriggerSide, Float, Float, Boolean) -> Unit,
    onUpdateZoneRadius: (TriggerSide, Int) -> Unit,
    onUpdateActionMode: (TriggerSide, TriggerActionMode) -> Unit,
    onUpdateSensitivity: (TriggerSide, Int) -> Unit,
    onUpdateResponseTime: (TriggerSide, Float) -> Unit,
    onUpdateRapidCps: (TriggerSide, Int) -> Unit,
    onUpdateHaptic: (TriggerSide, Int) -> Unit,
    onUpdateHapticWaveform: (TriggerSide, HapticWaveform) -> Unit,
    onUpdateCurve: (TriggerSide, TriggerCurve) -> Unit,
    onUpdateDeadzone: (TriggerSide, Int) -> Unit,
    onSelectComboFollowUp: (TriggerSide, RovVirtualButton) -> Unit,
    onUpdateComboDelay: (TriggerSide, Int) -> Unit,
    onUpdateGyroAssist: (TriggerSide, Int) -> Unit,
    onApplyQuickBuySwap: (TriggerSide) -> Unit,
    onUpdateOverlayOpacity: (Float) -> Unit,
    onToggleOverlayGridSnap: (Boolean) -> Unit,
    onUpdateHeavyCoordinates: (TriggerSide, Float, Float, Boolean) -> Unit,
    onSnapHeavyToButton: (TriggerSide, RovVirtualButton) -> Unit,
    onUpdatePressType: (TriggerSide, TriggerPressType) -> Unit,
    onUpdateMappingOperation: (TriggerSide, MappingPointOperation) -> Unit,
    onUpdateRecoilAssist: (TriggerSide, Int) -> Unit,
    onToggleFloatingAdjustment: (TriggerSide, Boolean) -> Unit,
    onUpdateMacroSteps: (TriggerSide, List<RovVirtualButton>) -> Unit,
    onUpdateSlideOffset: (TriggerSide, Float, Float) -> Unit,
    onStartGyro: () -> Unit,
    onStopGyro: () -> Unit,
    onRecenterGyro: () -> Unit,
    onCalibrateHudBitmap: (Bitmap) -> Unit,
    onApplyHudCalibration: (HudCalibrationResult) -> Unit,
    onCycleStrategy: () -> Unit,
    onTestFireStage: (TriggerSide, Boolean) -> Unit,
    onTestFire: (TriggerSide) -> Unit,
    modifier: Modifier = Modifier
) {
    val gtColors = LocalGtColors.current
    val profile = state.activeProfile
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
    var showPracticeSandbox by remember { mutableStateOf(false) }
    var showOverlayEditor by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onStartGyro()
        onDispose { onStopGyro() }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 720.dp

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 1080.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ShoulderBumperTestBar(
                    leftTrigger = profile.leftTrigger,
                    rightTrigger = profile.rightTrigger,
                    selectedSide = selectedSide,
                    onSelectSide = onSelectSide,
                    onTestFire = onTestFire
                )
            }

            if (isWide) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1.15f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            RovHudCoordinateCanvas(
                                leftTrigger = profile.leftTrigger,
                                rightTrigger = profile.rightTrigger,
                                selectedSide = selectedSide,
                                leftPulseEpoch = state.leftPulseEpoch,
                                rightPulseEpoch = state.rightPulseEpoch,
                                leftFollowPulseEpoch = state.leftFollowUpPulseEpoch,
                                rightFollowPulseEpoch = state.rightFollowUpPulseEpoch,
                                onSelectSide = onSelectSide,
                                onUpdateCoordinates = onUpdateCoordinates,
                                onOpenOverlayEditor = { showOverlayEditor = true },
                                onOpenPracticeSandbox = { showPracticeSandbox = true }
                            )
                            AiHudCalibratorCard(
                                hudState = hudCalibrationState,
                                onCalibrateBitmap = onCalibrateHudBitmap,
                                onApplyCalibration = onApplyHudCalibration
                            )
                            ComboChainBuilderCard(
                                trigger = activeTrigger,
                                accentColor = activeAccent,
                                onSelectFollowUp = { onSelectComboFollowUp(selectedSide, it) },
                                onUpdateComboDelay = { onUpdateComboDelay(selectedSide, it) },
                                onApplyQuickBuySwap = { onApplyQuickBuySwap(selectedSide) }
                            )
                            MultiStepMacroAndSlideCard(
                                trigger = activeTrigger,
                                accentColor = activeAccent,
                                onUpdateMacroSteps = { onUpdateMacroSteps(selectedSide, it) },
                                onUpdateSlideOffset = { dx, dy -> onUpdateSlideOffset(selectedSide, dx, dy) }
                            )
                            Gt50HardwareChassisCard(
                                leftTrigger = profile.leftTrigger,
                                rightTrigger = profile.rightTrigger,
                                selectedSide = selectedSide,
                                leftPulseActive = state.leftPulseEpoch > 0L,
                                rightPulseActive = state.rightPulseEpoch > 0L,
                                onSelectWaveform = onUpdateHapticWaveform
                            )
                            TriggerTelemetryLogCard(state = state)
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            TriggerTuningPanel(
                                trigger = activeTrigger,
                                accentColor = activeAccent,
                                onSelectSide = onSelectSide,
                                onToggleEnabled = { onToggleEnabled(selectedSide, it) },
                                onSnapToButton = { onSnapToButton(selectedSide, it) },
                                onUpdateCoordinates = { x, y ->
                                    onUpdateCoordinates(selectedSide, x, y, false)
                                },
                                onUpdateZoneRadius = { onUpdateZoneRadius(selectedSide, it) },
                                onUpdateActionMode = { onUpdateActionMode(selectedSide, it) },
                                onUpdateSensitivity = { onUpdateSensitivity(selectedSide, it) },
                                onUpdateResponseTime = { onUpdateResponseTime(selectedSide, it) },
                                onUpdateRapidCps = { onUpdateRapidCps(selectedSide, it) },
                                onUpdateHaptic = { onUpdateHaptic(selectedSide, it) },
                                onTestFire = { onTestFire(selectedSide) }
                            )
                            TriggerCurveAndGyroCard(
                                trigger = activeTrigger,
                                accentColor = activeAccent,
                                onSelectCurve = { onUpdateCurve(selectedSide, it) },
                                onUpdateDeadzone = { onUpdateDeadzone(selectedSide, it) },
                                onUpdateGyroAssist = { onUpdateGyroAssist(selectedSide, it) }
                            )
                            LiveGyroAimCard(
                                gyroState = gyroState,
                                gyroAssistPct = activeTrigger.gyroAimAssist,
                                onRecenterGyro = onRecenterGyro
                            )
                            DualStageAndAimControlCard(
                                trigger = activeTrigger,
                                accentColor = activeAccent,
                                onUpdatePressType = { onUpdatePressType(selectedSide, it) },
                                onUpdateMappingOperation = { onUpdateMappingOperation(selectedSide, it) },
                                onSnapHeavyToButton = { onSnapHeavyToButton(selectedSide, it) },
                                onUpdateRecoilAssist = { onUpdateRecoilAssist(selectedSide, it) },
                                onToggleFloatingAdjustment = { onToggleFloatingAdjustment(selectedSide, it) },
                                onTestHeavyFire = { onTestFireStage(selectedSide, true) }
                            )
                        }
                    }
                }
            } else {
                item {
                    RovHudCoordinateCanvas(
                        leftTrigger = profile.leftTrigger,
                        rightTrigger = profile.rightTrigger,
                        selectedSide = selectedSide,
                        leftPulseEpoch = state.leftPulseEpoch,
                        rightPulseEpoch = state.rightPulseEpoch,
                        leftFollowPulseEpoch = state.leftFollowUpPulseEpoch,
                        rightFollowPulseEpoch = state.rightFollowUpPulseEpoch,
                        onSelectSide = onSelectSide,
                        onUpdateCoordinates = onUpdateCoordinates,
                        onOpenOverlayEditor = { showOverlayEditor = true },
                        onOpenPracticeSandbox = { showPracticeSandbox = true }
                    )
                }

                item {
                    TriggerTuningPanel(
                        trigger = activeTrigger,
                        accentColor = activeAccent,
                        onSelectSide = onSelectSide,
                        onToggleEnabled = { onToggleEnabled(selectedSide, it) },
                        onSnapToButton = { onSnapToButton(selectedSide, it) },
                        onUpdateCoordinates = { x, y ->
                            onUpdateCoordinates(selectedSide, x, y, false)
                        },
                        onUpdateZoneRadius = { onUpdateZoneRadius(selectedSide, it) },
                        onUpdateActionMode = { onUpdateActionMode(selectedSide, it) },
                        onUpdateSensitivity = { onUpdateSensitivity(selectedSide, it) },
                        onUpdateResponseTime = { onUpdateResponseTime(selectedSide, it) },
                        onUpdateRapidCps = { onUpdateRapidCps(selectedSide, it) },
                        onUpdateHaptic = { onUpdateHaptic(selectedSide, it) },
                        onTestFire = { onTestFire(selectedSide) }
                    )
                }

                item {
                    AiHudCalibratorCard(
                        hudState = hudCalibrationState,
                        onCalibrateBitmap = onCalibrateHudBitmap,
                        onApplyCalibration = onApplyHudCalibration
                    )
                }

                item {
                    DualStageAndAimControlCard(
                        trigger = activeTrigger,
                        accentColor = activeAccent,
                        onUpdatePressType = { onUpdatePressType(selectedSide, it) },
                        onUpdateMappingOperation = { onUpdateMappingOperation(selectedSide, it) },
                        onSnapHeavyToButton = { onSnapHeavyToButton(selectedSide, it) },
                        onUpdateRecoilAssist = { onUpdateRecoilAssist(selectedSide, it) },
                        onToggleFloatingAdjustment = { onToggleFloatingAdjustment(selectedSide, it) },
                        onTestHeavyFire = { onTestFireStage(selectedSide, true) }
                    )
                }

                item {
                    MultiStepMacroAndSlideCard(
                        trigger = activeTrigger,
                        accentColor = activeAccent,
                        onUpdateMacroSteps = { onUpdateMacroSteps(selectedSide, it) },
                        onUpdateSlideOffset = { dx, dy -> onUpdateSlideOffset(selectedSide, dx, dy) }
                    )
                }

                item {
                    ComboChainBuilderCard(
                        trigger = activeTrigger,
                        accentColor = activeAccent,
                        onSelectFollowUp = { onSelectComboFollowUp(selectedSide, it) },
                        onUpdateComboDelay = { onUpdateComboDelay(selectedSide, it) },
                        onApplyQuickBuySwap = { onApplyQuickBuySwap(selectedSide) }
                    )
                }

                item {
                    TriggerCurveAndGyroCard(
                        trigger = activeTrigger,
                        accentColor = activeAccent,
                        onSelectCurve = { onUpdateCurve(selectedSide, it) },
                        onUpdateDeadzone = { onUpdateDeadzone(selectedSide, it) },
                        onUpdateGyroAssist = { onUpdateGyroAssist(selectedSide, it) }
                    )
                }

                item {
                    LiveGyroAimCard(
                        gyroState = gyroState,
                        gyroAssistPct = activeTrigger.gyroAimAssist,
                        onRecenterGyro = onRecenterGyro
                    )
                }

                item {
                    Gt50HardwareChassisCard(
                        leftTrigger = profile.leftTrigger,
                        rightTrigger = profile.rightTrigger,
                        selectedSide = selectedSide,
                        leftPulseActive = state.leftPulseEpoch > 0L,
                        rightPulseActive = state.rightPulseEpoch > 0L,
                        onSelectWaveform = onUpdateHapticWaveform
                    )
                }

                item {
                    TriggerTelemetryLogCard(state = state)
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showPracticeSandbox) {
        ArenaPracticeDialog(
            state = state,
            gyroState = gyroState,
            onFireTriggerStage = onTestFireStage,
            onDismiss = { showPracticeSandbox = false }
        )
    }

    if (showOverlayEditor) {
        OverlayEditorDialog(
            state = state,
            onSelectSide = onSelectSide,
            onUpdateCoordinates = onUpdateCoordinates,
            onUpdateHeavyCoordinates = onUpdateHeavyCoordinates,
            onUpdateZoneRadius = onUpdateZoneRadius,
            onUpdatePressType = onUpdatePressType,
            onUpdateMappingOperation = onUpdateMappingOperation,
            onUpdateRecoilAssist = onUpdateRecoilAssist,
            onToggleFloatingAdjustment = onToggleFloatingAdjustment,
            onUpdateOverlayOpacity = onUpdateOverlayOpacity,
            onToggleOverlayGridSnap = onToggleOverlayGridSnap,
            onCycleStrategy = onCycleStrategy,
            onTestFireStage = onTestFireStage,
            onDismiss = { showOverlayEditor = false }
        )
    }
}

@Composable
private fun ShoulderBumperTestBar(
    leftTrigger: TriggerConfig,
    rightTrigger: TriggerConfig,
    selectedSide: TriggerSide,
    onSelectSide: (TriggerSide) -> Unit,
    onTestFire: (TriggerSide) -> Unit
) {
    val gtColors = LocalGtColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ShoulderBumperButton(
            side = TriggerSide.LEFT,
            trigger = leftTrigger,
            isSelected = selectedSide == TriggerSide.LEFT,
            accentColor = gtColors.leftTriggerAccent,
            containerColor = gtColors.leftTriggerContainer,
            onTapSelect = { onSelectSide(TriggerSide.LEFT) },
            onFire = { onTestFire(TriggerSide.LEFT) },
            modifier = Modifier.weight(1f)
        )
        ShoulderBumperButton(
            side = TriggerSide.RIGHT,
            trigger = rightTrigger,
            isSelected = selectedSide == TriggerSide.RIGHT,
            accentColor = gtColors.rightTriggerAccent,
            containerColor = gtColors.rightTriggerContainer,
            onTapSelect = { onSelectSide(TriggerSide.RIGHT) },
            onFire = { onTestFire(TriggerSide.RIGHT) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ShoulderBumperButton(
    side: TriggerSide,
    trigger: TriggerConfig,
    isSelected: Boolean,
    accentColor: Color,
    containerColor: Color,
    onTapSelect: () -> Unit,
    onFire: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 12.dp, bottomEnd = 12.dp))
            .clickable { onTapSelect() }
            .testTag("shoulder_card_${side.name.lowercase()}"),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 12.dp, bottomEnd = 12.dp),
        color = if (isSelected) containerColor else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) accentColor else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = side.fullLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${"%.1f".format(trigger.responseTimeMs)}ms",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = if (trigger.enabled) {
                    if (trigger.actionMode == TriggerActionMode.DUAL_COMBO) {
                        "${trigger.mappedButton.shortBadge} → ${trigger.comboFollowUpButton.shortBadge} [CHAIN]"
                    } else {
                        "${trigger.mappedButton.displayName} • ${trigger.actionMode.shortCode}"
                    }
                } else {
                    "Trigger Disabled"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Button(
                onClick = {
                    onTapSelect()
                    onFire()
                },
                enabled = trigger.enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("fire_${side.name.lowercase()}_button"),
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = MaterialTheme.colorScheme.background
                )
            ) {
                Text(
                    text = if (side == TriggerSide.LEFT) {
                        stringResource(R.string.test_left_trigger)
                    } else {
                        stringResource(R.string.test_right_trigger)
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun RovHudCoordinateCanvas(
    leftTrigger: TriggerConfig,
    rightTrigger: TriggerConfig,
    selectedSide: TriggerSide,
    leftPulseEpoch: Long,
    rightPulseEpoch: Long,
    leftFollowPulseEpoch: Long,
    rightFollowPulseEpoch: Long,
    onSelectSide: (TriggerSide) -> Unit,
    onUpdateCoordinates: (TriggerSide, Float, Float, Boolean) -> Unit,
    onOpenOverlayEditor: () -> Unit,
    onOpenPracticeSandbox: () -> Unit
) {
    val gtColors = LocalGtColors.current
    val density = LocalDensity.current
    val latestLeft by rememberUpdatedState(leftTrigger)
    val latestRight by rememberUpdatedState(rightTrigger)
    val latestSelected by rememberUpdatedState(selectedSide)

    val leftRipple = remember { Animatable(0f) }
    val rightRipple = remember { Animatable(0f) }
    val leftFollowRipple = remember { Animatable(0f) }
    val rightFollowRipple = remember { Animatable(0f) }

    LaunchedEffect(leftPulseEpoch) {
        if (leftPulseEpoch > 0L) {
            leftRipple.snapTo(0.05f)
            leftRipple.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
            leftRipple.snapTo(0f)
        }
    }
    LaunchedEffect(rightPulseEpoch) {
        if (rightPulseEpoch > 0L) {
            rightRipple.snapTo(0.05f)
            rightRipple.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
            rightRipple.snapTo(0f)
        }
    }
    LaunchedEffect(leftFollowPulseEpoch) {
        if (leftFollowPulseEpoch > 0L) {
            leftFollowRipple.snapTo(0.05f)
            leftFollowRipple.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
            leftFollowRipple.snapTo(0f)
        }
    }
    LaunchedEffect(rightFollowPulseEpoch) {
        if (rightFollowPulseEpoch > 0L) {
            rightFollowRipple.snapTo(0.05f)
            rightFollowRipple.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
            rightFollowRipple.snapTo(0f)
        }
    }

    GtPanelCard(
        accentColor = if (selectedSide == TriggerSide.LEFT) gtColors.leftTriggerAccent else gtColors.rightTriggerAccent,
        highlighted = true
    ) {
        GtSectionHeader(
            icon = Icons.Filled.Gamepad,
            title = stringResource(R.string.triggers_title),
            subtitle = stringResource(R.string.triggers_subtitle),
            accentColor = if (selectedSide == TriggerSide.LEFT) gtColors.leftTriggerAccent else gtColors.rightTriggerAccent
        )

        Spacer(modifier = Modifier.height(12.dp))

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.background)
                .testTag("rov_hud_canvas")
        ) {
            val canvasWidthPx = with(density) { maxWidth.toPx() }
            val canvasHeightPx = with(density) { maxHeight.toPx() }
            var draggingSide by remember { mutableStateOf<TriggerSide?>(null) }

            Image(
                painter = painterResource(id = R.drawable.img_rov_hud_backdrop),
                contentDescription = stringResource(R.string.rov_arena_desc),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.42f))
                    .pointerInput(canvasWidthPx, canvasHeightPx) {
                        detectTapGestures { offset ->
                            val normX = (offset.x / canvasWidthPx).coerceIn(0.05f, 0.95f)
                            val normY = (offset.y / canvasHeightPx).coerceIn(0.08f, 0.92f)
                            onUpdateCoordinates(latestSelected, normX, normY, true)
                        }
                    }
                    .pointerInput(canvasWidthPx, canvasHeightPx) {
                        detectDragGestures(
                            onDragStart = { startOffset ->
                                val lPos = Offset(
                                    latestLeft.normX * canvasWidthPx,
                                    latestLeft.normY * canvasHeightPx
                                )
                                val rPos = Offset(
                                    latestRight.normX * canvasWidthPx,
                                    latestRight.normY * canvasHeightPx
                                )
                                val dLeft = hypot(startOffset.x - lPos.x, startOffset.y - lPos.y)
                                val dRight = hypot(startOffset.x - rPos.x, startOffset.y - rPos.y)
                                val threshold = with(density) { 46.dp.toPx() }
                                val target = when {
                                    dLeft <= threshold && dLeft <= dRight -> TriggerSide.LEFT
                                    dRight <= threshold -> TriggerSide.RIGHT
                                    else -> latestSelected
                                }
                                draggingSide = target
                                onSelectSide(target)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val target = draggingSide ?: latestSelected
                                val normX = (change.position.x / canvasWidthPx).coerceIn(0.05f, 0.95f)
                                val normY = (change.position.y / canvasHeightPx).coerceIn(0.08f, 0.92f)
                                onUpdateCoordinates(target, normX, normY, false)
                            },
                            onDragEnd = {
                                val target = draggingSide ?: latestSelected
                                val current = if (target == TriggerSide.LEFT) latestLeft else latestRight
                                onUpdateCoordinates(target, current.normX, current.normY, true)
                                draggingSide = null
                            }
                        )
                    }
            ) {
                val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                val hudRingColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                val leftAccent = gtColors.leftTriggerAccent
                val rightAccent = gtColors.rightTriggerAccent
                val chainColor = gtColors.telemetrySuccess

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cols = 8
                    val rows = 4
                    for (c in 1 until cols) {
                        val x = size.width * c / cols
                        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    }
                    for (r in 1 until rows) {
                        val y = size.height * r / rows
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    }

                    val joyCenter = Offset(size.width * 0.16f, size.height * 0.72f)
                    drawCircle(
                        color = hudRingColor,
                        radius = size.height * 0.17f,
                        center = joyCenter,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(
                        color = hudRingColor.copy(alpha = 0.25f),
                        radius = size.height * 0.08f,
                        center = joyCenter
                    )

                    drawRect(
                        color = hudRingColor,
                        topLeft = Offset(size.width * 0.03f, size.height * 0.06f),
                        size = androidx.compose.ui.geometry.Size(size.width * 0.19f, size.height * 0.31f),
                        style = Stroke(width = 1.5.dp.toPx())
                    )

                    if (leftTrigger.enabled) {
                        val lx = leftTrigger.normX * size.width
                        val ly = leftTrigger.normY * size.height
                        val radiusPx = leftTrigger.zoneRadiusDp.dp.toPx()
                        drawLine(
                            color = leftAccent.copy(alpha = 0.3f),
                            start = Offset(lx, 0f),
                            end = Offset(lx, size.height),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                        )
                        drawLine(
                            color = leftAccent.copy(alpha = 0.3f),
                            start = Offset(0f, ly),
                            end = Offset(size.width, ly),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                        )
                        drawCircle(color = leftAccent.copy(alpha = 0.22f), radius = radiusPx, center = Offset(lx, ly))
                        drawCircle(color = leftAccent, radius = radiusPx, center = Offset(lx, ly), style = Stroke(width = 2.dp.toPx()))

                        if (leftTrigger.parsedMacroSteps().isNotEmpty()) {
                            var prev = Offset(lx, ly)
                            leftTrigger.parsedMacroSteps().forEach { stepBtn ->
                                val next = Offset(stepBtn.defaultX * size.width, stepBtn.defaultY * size.height)
                                drawLine(
                                    color = chainColor.copy(alpha = 0.85f),
                                    start = prev,
                                    end = next,
                                    strokeWidth = 2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                                )
                                drawCircle(color = chainColor, radius = 10.dp.toPx(), center = next, style = Stroke(width = 2.dp.toPx()))
                                prev = next
                            }
                        } else if (leftTrigger.actionMode == TriggerActionMode.DUAL_COMBO) {
                            val fx = leftTrigger.comboFollowUpButton.defaultX * size.width
                            val fy = leftTrigger.comboFollowUpButton.defaultY * size.height
                            drawLine(
                                color = chainColor.copy(alpha = 0.85f),
                                start = Offset(lx, ly),
                                end = Offset(fx, fy),
                                strokeWidth = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                            )
                            drawCircle(color = chainColor, radius = 14.dp.toPx(), center = Offset(fx, fy), style = Stroke(width = 2.dp.toPx()))
                            if (leftFollowRipple.value > 0f) {
                                drawCircle(
                                    color = chainColor.copy(alpha = 1f - leftFollowRipple.value),
                                    radius = (14 + leftFollowRipple.value * 36).dp.toPx(),
                                    center = Offset(fx, fy),
                                    style = Stroke(width = 3.dp.toPx())
                                )
                            }
                        }

                        if (abs(leftTrigger.slideOffsetX) > 0.01f || abs(leftTrigger.slideOffsetY) > 0.01f) {
                            val end = Offset(
                                (leftTrigger.normX + leftTrigger.slideOffsetX).coerceIn(0.05f, 0.95f) * size.width,
                                (leftTrigger.normY + leftTrigger.slideOffsetY).coerceIn(0.08f, 0.92f) * size.height
                            )
                            drawLine(color = gtColors.telemetryWarning, start = Offset(lx, ly), end = end, strokeWidth = 3.dp.toPx())
                            drawCircle(color = gtColors.telemetryWarning, radius = 6.dp.toPx(), center = end)
                        }

                        if (leftRipple.value > 0f) {
                            drawCircle(
                                color = leftAccent.copy(alpha = (1f - leftRipple.value) * 0.85f),
                                radius = radiusPx + (leftRipple.value * 44.dp.toPx()),
                                center = Offset(lx, ly),
                                style = Stroke(width = 3.dp.toPx())
                            )
                        }
                    }

                    if (rightTrigger.enabled) {
                        val rx = rightTrigger.normX * size.width
                        val ry = rightTrigger.normY * size.height
                        val radiusPx = rightTrigger.zoneRadiusDp.dp.toPx()
                        drawLine(
                            color = rightAccent.copy(alpha = 0.3f),
                            start = Offset(rx, 0f),
                            end = Offset(rx, size.height),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                        )
                        drawLine(
                            color = rightAccent.copy(alpha = 0.3f),
                            start = Offset(0f, ry),
                            end = Offset(size.width, ry),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                        )
                        drawCircle(color = rightAccent.copy(alpha = 0.22f), radius = radiusPx, center = Offset(rx, ry))
                        drawCircle(color = rightAccent, radius = radiusPx, center = Offset(rx, ry), style = Stroke(width = 2.dp.toPx()))

                        if (rightTrigger.parsedMacroSteps().isNotEmpty()) {
                            var prev = Offset(rx, ry)
                            rightTrigger.parsedMacroSteps().forEach { stepBtn ->
                                val next = Offset(stepBtn.defaultX * size.width, stepBtn.defaultY * size.height)
                                drawLine(
                                    color = chainColor.copy(alpha = 0.85f),
                                    start = prev,
                                    end = next,
                                    strokeWidth = 2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                                )
                                drawCircle(color = chainColor, radius = 10.dp.toPx(), center = next, style = Stroke(width = 2.dp.toPx()))
                                prev = next
                            }
                        } else if (rightTrigger.actionMode == TriggerActionMode.DUAL_COMBO) {
                            val fx = rightTrigger.comboFollowUpButton.defaultX * size.width
                            val fy = rightTrigger.comboFollowUpButton.defaultY * size.height
                            drawLine(
                                color = chainColor.copy(alpha = 0.85f),
                                start = Offset(rx, ry),
                                end = Offset(fx, fy),
                                strokeWidth = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                            )
                            drawCircle(color = chainColor, radius = 14.dp.toPx(), center = Offset(fx, fy), style = Stroke(width = 2.dp.toPx()))
                            if (rightFollowRipple.value > 0f) {
                                drawCircle(
                                    color = chainColor.copy(alpha = 1f - rightFollowRipple.value),
                                    radius = (14 + rightFollowRipple.value * 36).dp.toPx(),
                                    center = Offset(fx, fy),
                                    style = Stroke(width = 3.dp.toPx())
                                )
                            }
                        }

                        if (abs(rightTrigger.slideOffsetX) > 0.01f || abs(rightTrigger.slideOffsetY) > 0.01f) {
                            val end = Offset(
                                (rightTrigger.normX + rightTrigger.slideOffsetX).coerceIn(0.05f, 0.95f) * size.width,
                                (rightTrigger.normY + rightTrigger.slideOffsetY).coerceIn(0.08f, 0.92f) * size.height
                            )
                            drawLine(color = gtColors.telemetryWarning, start = Offset(rx, ry), end = end, strokeWidth = 3.dp.toPx())
                            drawCircle(color = gtColors.telemetryWarning, radius = 6.dp.toPx(), center = end)
                        }

                        if (rightRipple.value > 0f) {
                            drawCircle(
                                color = rightAccent.copy(alpha = (1f - rightRipple.value) * 0.85f),
                                radius = radiusPx + (rightRipple.value * 44.dp.toPx()),
                                center = Offset(rx, ry),
                                style = Stroke(width = 3.dp.toPx())
                            )
                        }
                    }
                }

                RovVirtualButton.entries
                    .filter { it != RovVirtualButton.CUSTOM_COORD }
                    .forEach { button ->
                        val bx = (button.defaultX * canvasWidthPx).roundToInt()
                        val by = (button.defaultY * canvasHeightPx).roundToInt()
                        val markerSizePx = with(density) { 28.dp.toPx() }.roundToInt()
                        Surface(
                            modifier = Modifier
                                .offset {
                                    IntOffset(bx - markerSizePx / 2, by - markerSizePx / 2)
                                }
                                .size(28.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = button.shortBadge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                val heavyAccent = gtColors.telemetryWarning
                if (leftTrigger.enabled && leftTrigger.pressType == TriggerPressType.LIGHT_HEAVY_PRESS) {
                    TriggerReticleBadge(
                        label = "l1",
                        normX = leftTrigger.heavyNormX,
                        normY = leftTrigger.heavyNormY,
                        canvasWidthPx = canvasWidthPx,
                        canvasHeightPx = canvasHeightPx,
                        accentColor = heavyAccent,
                        isSelected = selectedSide == TriggerSide.LEFT
                    )
                }
                if (rightTrigger.enabled && rightTrigger.pressType == TriggerPressType.LIGHT_HEAVY_PRESS) {
                    TriggerReticleBadge(
                        label = "r1",
                        normX = rightTrigger.heavyNormX,
                        normY = rightTrigger.heavyNormY,
                        canvasWidthPx = canvasWidthPx,
                        canvasHeightPx = canvasHeightPx,
                        accentColor = heavyAccent,
                        isSelected = selectedSide == TriggerSide.RIGHT
                    )
                }
                if (leftTrigger.enabled) {
                    TriggerReticleBadge(
                        label = "L1",
                        normX = leftTrigger.normX,
                        normY = leftTrigger.normY,
                        canvasWidthPx = canvasWidthPx,
                        canvasHeightPx = canvasHeightPx,
                        accentColor = gtColors.leftTriggerAccent,
                        isSelected = selectedSide == TriggerSide.LEFT
                    )
                }
                if (rightTrigger.enabled) {
                    TriggerReticleBadge(
                        label = "R1",
                        normX = rightTrigger.normX,
                        normY = rightTrigger.normY,
                        canvasWidthPx = canvasWidthPx,
                        canvasHeightPx = canvasHeightPx,
                        accentColor = gtColors.rightTriggerAccent,
                        isSelected = selectedSide == TriggerSide.RIGHT
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "L1: (${"%.2f".format(leftTrigger.normX)}, ${"%.2f".format(leftTrigger.normY)}) • ${leftTrigger.zoneRadiusDp}dp",
                style = MaterialTheme.typography.labelSmall,
                color = gtColors.leftTriggerAccent
            )
            Text(
                text = "R1: (${"%.2f".format(rightTrigger.normX)}, ${"%.2f".format(rightTrigger.normY)}) • ${rightTrigger.zoneRadiusDp}dp",
                style = MaterialTheme.typography.labelSmall,
                color = gtColors.rightTriggerAccent
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onOpenOverlayEditor,
                modifier = Modifier
                    .weight(1.25f)
                    .height(48.dp)
                    .testTag("open_overlay_editor_button"),
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.background
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.Layers,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Overlay Editor",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = onOpenPracticeSandbox,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("open_practice_sandbox_button"),
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, gtColors.telemetrySuccess.copy(alpha = 0.65f))
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = gtColors.telemetrySuccess,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Practice",
                    style = MaterialTheme.typography.labelLarge,
                    color = gtColors.telemetrySuccess,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TriggerReticleBadge(
    label: String,
    normX: Float,
    normY: Float,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    accentColor: Color,
    isSelected: Boolean
) {
    val density = LocalDensity.current
    val badgeSize = if (isSelected) 30.dp else 26.dp
    val halfPx = with(density) { (badgeSize / 2).toPx() }.roundToInt()
    val xPx = (normX * canvasWidthPx).roundToInt()
    val yPx = (normY * canvasHeightPx).roundToInt()

    Surface(
        modifier = Modifier
            .offset { IntOffset(xPx - halfPx, yPx - halfPx) }
            .size(badgeSize),
        shape = CircleShape,
        color = accentColor,
        border = BorderStroke(
            width = if (isSelected) 2.5.dp else 1.5.dp,
            color = MaterialTheme.colorScheme.background
        ),
        shadowElevation = if (isSelected) 8.dp else 3.dp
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

@Composable
private fun TriggerTuningPanel(
    trigger: TriggerConfig,
    accentColor: Color,
    onSelectSide: (TriggerSide) -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSnapToButton: (RovVirtualButton) -> Unit,
    onUpdateCoordinates: (Float, Float) -> Unit,
    onUpdateZoneRadius: (Int) -> Unit,
    onUpdateActionMode: (TriggerActionMode) -> Unit,
    onUpdateSensitivity: (Int) -> Unit,
    onUpdateResponseTime: (Float) -> Unit,
    onUpdateRapidCps: (Int) -> Unit,
    onUpdateHaptic: (Int) -> Unit,
    onTestFire: () -> Unit
) {
    val gtColors = LocalGtColors.current

    GtPanelCard(accentColor = accentColor, highlighted = trigger.enabled) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SegmentedChoicePill(
                label = "Left Trigger (L1)",
                selected = trigger.side == TriggerSide.LEFT,
                accentColor = gtColors.leftTriggerAccent,
                onClick = { onSelectSide(TriggerSide.LEFT) },
                testTag = "select_left_trigger_tab",
                modifier = Modifier.weight(1f)
            )
            SegmentedChoicePill(
                label = "Right Trigger (R1)",
                selected = trigger.side == TriggerSide.RIGHT,
                accentColor = gtColors.rightTriggerAccent,
                onClick = { onSelectSide(TriggerSide.RIGHT) },
                testTag = "select_right_trigger_tab",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        GtToggleRow(
            title = "${trigger.side.fullLabel} Active",
            subtitle = "Mapped to ${trigger.mappedButton.displayName} (${"%.2f".format(trigger.normX)}, ${"%.2f".format(trigger.normY)})",
            checked = trigger.enabled,
            onCheckedChange = onToggleEnabled,
            testTag = "toggle_trigger_enabled",
            icon = Icons.Filled.RadioButtonChecked,
            accentColor = accentColor
        )

        AnimatedVisibility(visible = trigger.enabled) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Snap to ROV Virtual Button",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(RovVirtualButton.entries) { btn ->
                        val selected = trigger.mappedButton == btn
                        SegmentedChoicePill(
                            label = btn.displayName,
                            sublabel = btn.shortBadge,
                            selected = selected,
                            accentColor = accentColor,
                            onClick = { onSnapToButton(btn) },
                            testTag = "snap_btn_${btn.name.lowercase()}"
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Coordinate Zone (X / Y / Radius)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "X:${"%.2f".format(trigger.normX)} Y:${"%.2f".format(trigger.normY)} R:${trigger.zoneRadiusDp}dp",
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("X", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Slider(
                            value = trigger.normX,
                            onValueChange = { onUpdateCoordinates(it, trigger.normY) },
                            valueRange = 0.05f..0.95f,
                            modifier = Modifier.weight(1f).testTag("slider_coord_x"),
                            colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor)
                        )
                        Text("Y", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Slider(
                            value = trigger.normY,
                            onValueChange = { onUpdateCoordinates(trigger.normX, it) },
                            valueRange = 0.08f..0.92f,
                            modifier = Modifier.weight(1f).testTag("slider_coord_y"),
                            colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AdsClick,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Zone Size",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Slider(
                            value = trigger.zoneRadiusDp.toFloat(),
                            onValueChange = { onUpdateZoneRadius(it.roundToInt()) },
                            valueRange = 18f..46f,
                            modifier = Modifier.weight(1f).testTag("slider_zone_radius"),
                            colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Trigger Action Mode",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TriggerActionMode.entries.take(2).forEach { mode ->
                            SegmentedChoicePill(
                                label = mode.label,
                                selected = trigger.actionMode == mode,
                                accentColor = accentColor,
                                onClick = { onUpdateActionMode(mode) },
                                testTag = "action_mode_${mode.name.lowercase()}",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TriggerActionMode.entries.drop(2).forEach { mode ->
                            SegmentedChoicePill(
                                label = mode.label,
                                selected = trigger.actionMode == mode,
                                accentColor = accentColor,
                                onClick = { onUpdateActionMode(mode) },
                                testTag = "action_mode_${mode.name.lowercase()}",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Text(
                        text = trigger.actionMode.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AnimatedVisibility(visible = trigger.actionMode == TriggerActionMode.RAPID_BURST) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Rapid Burst Rate",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${trigger.rapidCps} taps/sec",
                                style = MaterialTheme.typography.labelMedium,
                                color = accentColor
                            )
                        }
                        Slider(
                            value = trigger.rapidCps.toFloat(),
                            onValueChange = { onUpdateRapidCps(it.roundToInt()) },
                            valueRange = 4f..20f,
                            steps = 15,
                            modifier = Modifier.testTag("slider_rapid_cps"),
                            colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Speed,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Trigger Response Time",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "${"%.1f".format(trigger.responseTimeMs)} ms",
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor
                        )
                    }
                    Slider(
                        value = trigger.responseTimeMs,
                        onValueChange = { onUpdateResponseTime((it * 10f).roundToInt() / 10f) },
                        valueRange = 0.8f..15.0f,
                        modifier = Modifier.testTag("slider_response_time"),
                        colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(1.0f to "1ms Pro", 2.0f to "2ms", 5.0f to "5ms", 10.0f to "10ms").forEach { (ms, label) ->
                            SegmentedChoicePill(
                                label = label,
                                selected = kotlin.math.abs(trigger.responseTimeMs - ms) < 0.15f,
                                accentColor = accentColor,
                                onClick = { onUpdateResponseTime(ms) },
                                testTag = "response_preset_${ms.toInt()}",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.TouchApp,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Actuation Sensitivity",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "Level ${trigger.sensitivity}/10",
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor
                        )
                    }
                    Slider(
                        value = trigger.sensitivity.toFloat(),
                        onValueChange = { onUpdateSensitivity(it.roundToInt()) },
                        valueRange = 1f..10f,
                        steps = 8,
                        modifier = Modifier.testTag("slider_trigger_sensitivity"),
                        colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor)
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Vibration,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Haptic Feedback Sensitivity",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "${trigger.hapticStrength}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor
                        )
                    }
                    Slider(
                        value = trigger.hapticStrength.toFloat(),
                        onValueChange = { onUpdateHaptic(it.roundToInt()) },
                        valueRange = 0f..100f,
                        modifier = Modifier.testTag("slider_haptic_strength"),
                        colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor)
                    )
                    OutlinedButton(
                        onClick = onTestFire,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("pulse_test_haptic_button"),
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Vibration,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Test ${trigger.side.shortLabel}1 Haptic & Coordinate Pulse",
                            style = MaterialTheme.typography.labelLarge,
                            color = accentColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TriggerTelemetryLogCard(state: UiState.Ready) {
    val gtColors = LocalGtColors.current
    GtPanelCard(accentColor = MaterialTheme.colorScheme.primary) {
        GtSectionHeader(
            icon = Icons.Filled.AdsClick,
            title = "Controller Input Telemetry",
            subtitle = "Real-time virtual touch & combo chain injection log",
            accentColor = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(10.dp))
        if (state.fireEvents.isEmpty()) {
            Text(
                text = "Tap FIRE L / FIRE R above (or press Volume Down/Up) to verify coordinate injection & combo chains.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                state.fireEvents.forEach { event ->
                    val color = if (event.side == TriggerSide.LEFT) {
                        gtColors.leftTriggerAccent
                    } else {
                        gtColors.rightTriggerAccent
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${event.side.shortLabel}1 → ${event.targetLabel} [${event.actionMode.shortCode}]",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = color
                                )
                                Text(
                                    text = "(${"%.2f".format(event.normX)}, ${"%.2f".format(event.normY)}) • ${"%.1f".format(event.latencyMs)}ms",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (event.comboSummary != null) {
                                Text(
                                    text = "Combo Chain: ${event.comboSummary}",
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
