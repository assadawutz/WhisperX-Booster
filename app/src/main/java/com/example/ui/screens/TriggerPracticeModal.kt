package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.RovVirtualButton
import com.example.model.TriggerActionMode
import com.example.model.TriggerPressType
import com.example.model.TriggerSide
import com.example.system.GyroAimState
import com.example.ui.UiState
import com.example.ui.components.TelemetryPill
import com.example.ui.theme.LocalGtColors
import kotlin.math.abs

@Composable
fun ArenaPracticeDialog(
    state: UiState.Ready,
    gyroState: GyroAimState,
    onFireTriggerStage: (TriggerSide, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val gtColors = LocalGtColors.current
    val profile = state.activeProfile
    var hitsCount by remember { mutableIntStateOf(0) }
    var lastReactionMs by remember { mutableLongStateOf(0L) }
    var lastInputTime by remember { mutableLongStateOf(0L) }
    var joystickOffset by remember { mutableStateOf(Offset.Zero) }

    val leftRipple = remember { Animatable(0f) }
    val rightRipple = remember { Animatable(0f) }
    val leftHeavyRipple = remember { Animatable(0f) }
    val rightHeavyRipple = remember { Animatable(0f) }

    LaunchedEffect(state.leftPulseEpoch) {
        if (state.leftPulseEpoch > 0L) {
            leftRipple.snapTo(0.05f)
            leftRipple.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
            leftRipple.snapTo(0f)
        }
    }
    LaunchedEffect(state.rightPulseEpoch) {
        if (state.rightPulseEpoch > 0L) {
            rightRipple.snapTo(0.05f)
            rightRipple.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
            rightRipple.snapTo(0f)
        }
    }
    LaunchedEffect(state.leftFollowUpPulseEpoch) {
        if (state.leftFollowUpPulseEpoch > 0L) {
            leftHeavyRipple.snapTo(0.05f)
            leftHeavyRipple.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
            leftHeavyRipple.snapTo(0f)
        }
    }
    LaunchedEffect(state.rightFollowUpPulseEpoch) {
        if (state.rightFollowUpPulseEpoch > 0L) {
            rightHeavyRipple.snapTo(0.05f)
            rightHeavyRipple.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
            rightHeavyRipple.snapTo(0f)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.SportsEsports,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "ROV Practice Sandbox",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${profile.name} • Drag stick, tilt gyro & fire L/R",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("close_practice_dialog")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close practice mode")
                    }
                }

                // Live dual shoulder bumper triggers (Light + optional Heavy stage)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val now = System.currentTimeMillis()
                                if (lastInputTime > 0L) lastReactionMs = (now - lastInputTime).coerceAtMost(999L)
                                lastInputTime = now
                                hitsCount++
                                onFireTriggerStage(TriggerSide.LEFT, false)
                            },
                            enabled = profile.leftTrigger.enabled,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("practice_fire_left"),
                            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 10.dp, bottomStart = 10.dp, bottomEnd = 10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = gtColors.leftTriggerAccent,
                                contentColor = MaterialTheme.colorScheme.background
                            )
                        ) {
                            Text(
                                text = "L1 • ${profile.leftTrigger.mappedButton.shortBadge}",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        Button(
                            onClick = {
                                val now = System.currentTimeMillis()
                                if (lastInputTime > 0L) lastReactionMs = (now - lastInputTime).coerceAtMost(999L)
                                lastInputTime = now
                                hitsCount++
                                onFireTriggerStage(TriggerSide.RIGHT, false)
                            },
                            enabled = profile.rightTrigger.enabled,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("practice_fire_right"),
                            shape = RoundedCornerShape(topStart = 10.dp, topEnd = 18.dp, bottomStart = 10.dp, bottomEnd = 10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = gtColors.rightTriggerAccent,
                                contentColor = MaterialTheme.colorScheme.background
                            )
                        ) {
                            Text(
                                text = "R1 • ${profile.rightTrigger.mappedButton.shortBadge}",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    if (profile.leftTrigger.pressType == TriggerPressType.LIGHT_HEAVY_PRESS ||
                        profile.rightTrigger.pressType == TriggerPressType.LIGHT_HEAVY_PRESS
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (profile.leftTrigger.enabled && profile.leftTrigger.pressType == TriggerPressType.LIGHT_HEAVY_PRESS) {
                                Button(
                                    onClick = {
                                        val now = System.currentTimeMillis()
                                        if (lastInputTime > 0L) lastReactionMs = (now - lastInputTime).coerceAtMost(999L)
                                        lastInputTime = now
                                        hitsCount++
                                        onFireTriggerStage(TriggerSide.LEFT, true)
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("practice_fire_left_heavy"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = gtColors.telemetryWarning,
                                        contentColor = MaterialTheme.colorScheme.background
                                    )
                                ) {
                                    Text(
                                        text = "l1 Heavy • ${profile.leftTrigger.heavyMappedButton.shortBadge}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                            if (profile.rightTrigger.enabled && profile.rightTrigger.pressType == TriggerPressType.LIGHT_HEAVY_PRESS) {
                                Button(
                                    onClick = {
                                        val now = System.currentTimeMillis()
                                        if (lastInputTime > 0L) lastReactionMs = (now - lastInputTime).coerceAtMost(999L)
                                        lastInputTime = now
                                        hitsCount++
                                        onFireTriggerStage(TriggerSide.RIGHT, true)
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("practice_fire_right_heavy"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = gtColors.telemetryWarning,
                                        contentColor = MaterialTheme.colorScheme.background
                                    )
                                ) {
                                    Text(
                                        text = "r1 Heavy • ${profile.rightTrigger.heavyMappedButton.shortBadge}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Interactive ROV arena simulation canvas
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_rov_hud_backdrop),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    val leftColor = gtColors.leftTriggerAccent
                    val rightColor = gtColors.rightTriggerAccent
                    val heavyColor = gtColors.telemetryWarning
                    val stickColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                    val followColor = gtColors.telemetrySuccess

                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val next = joystickOffset + dragAmount
                                        val maxR = 48f
                                        val dist = next.getDistance()
                                        joystickOffset = if (dist > maxR) {
                                            Offset(next.x / dist * maxR, next.y / dist * maxR)
                                        } else {
                                            next
                                        }
                                    },
                                    onDragEnd = { joystickOffset = Offset.Zero }
                                )
                            }
                    ) {
                        // Virtual joystick
                        val joyBase = Offset(size.width * 0.16f, size.height * 0.72f)
                        drawCircle(
                            color = stickColor.copy(alpha = 0.35f),
                            radius = size.height * 0.17f,
                            center = joyBase,
                            style = Stroke(width = 2.dp.toPx())
                        )
                        drawCircle(
                            color = stickColor,
                            radius = size.height * 0.08f,
                            center = joyBase + joystickOffset
                        )

                        // Live 6-Axis Gyroscope Aim Crosshair in center-top arena view
                        if (gyroState.sensorAvailable) {
                            val gyroCenter = Offset(
                                x = size.width * (0.50f + gyroState.smoothedAimOffsetX),
                                y = size.height * (0.45f + gyroState.smoothedAimOffsetY)
                            )
                            drawCircle(
                                color = followColor.copy(alpha = 0.25f),
                                radius = 14.dp.toPx(),
                                center = gyroCenter
                            )
                            drawCircle(
                                color = followColor,
                                radius = 4.dp.toPx(),
                                center = gyroCenter
                            )
                        }

                        // ROV skill anchors
                        RovVirtualButton.entries
                            .filter { it != RovVirtualButton.CUSTOM_COORD }
                            .forEach { btn ->
                                drawCircle(
                                    color = stickColor.copy(alpha = 0.25f),
                                    radius = 12.dp.toPx(),
                                    center = Offset(btn.defaultX * size.width, btn.defaultY * size.height)
                                )
                            }

                        fun drawTriggerPaths(
                            trigger: com.example.model.TriggerConfig,
                            color: Color,
                            lightVal: Float,
                            heavyVal: Float
                        ) {
                            if (!trigger.enabled) return
                            val origin = Offset(trigger.normX * size.width, trigger.normY * size.height)
                            val steps = trigger.parsedMacroSteps()
                            if (steps.isNotEmpty()) {
                                var prev = origin
                                steps.forEach { btn ->
                                    val next = Offset(btn.defaultX * size.width, btn.defaultY * size.height)
                                    drawLine(followColor.copy(alpha = 0.8f), prev, next, strokeWidth = 2.dp.toPx())
                                    drawCircle(followColor, radius = 9.dp.toPx(), center = next, style = Stroke(2.dp.toPx()))
                                    prev = next
                                }
                            } else if (trigger.actionMode == TriggerActionMode.DUAL_COMBO) {
                                val end = Offset(
                                    trigger.comboFollowUpButton.defaultX * size.width,
                                    trigger.comboFollowUpButton.defaultY * size.height
                                )
                                drawLine(followColor.copy(alpha = 0.7f), origin, end, strokeWidth = 2.dp.toPx())
                            }

                            if (abs(trigger.slideOffsetX) > 0.01f || abs(trigger.slideOffsetY) > 0.01f) {
                                val slideEnd = Offset(
                                    (trigger.normX + trigger.slideOffsetX).coerceIn(0.05f, 0.95f) * size.width,
                                    (trigger.normY + trigger.slideOffsetY).coerceIn(0.08f, 0.92f) * size.height
                                )
                                drawLine(heavyColor, origin, slideEnd, strokeWidth = 3.dp.toPx())
                                drawCircle(heavyColor, radius = 5.dp.toPx(), center = slideEnd)
                            }

                            drawCircle(color, radius = 14.dp.toPx(), center = origin, style = Stroke(2.dp.toPx()))
                            if (lightVal > 0f) {
                                drawCircle(
                                    color = color.copy(alpha = 1f - lightVal),
                                    radius = (16 + lightVal * 36).dp.toPx(),
                                    center = origin,
                                    style = Stroke(3.dp.toPx())
                                )
                            }

                            if (trigger.pressType == TriggerPressType.LIGHT_HEAVY_PRESS) {
                                val heavyPt = Offset(trigger.heavyNormX * size.width, trigger.heavyNormY * size.height)
                                drawLine(heavyColor.copy(alpha = 0.7f), origin, heavyPt, strokeWidth = 1.5.dp.toPx())
                                drawCircle(heavyColor, radius = 11.dp.toPx(), center = heavyPt, style = Stroke(2.dp.toPx()))
                                if (heavyVal > 0f) {
                                    drawCircle(
                                        color = heavyColor.copy(alpha = 1f - heavyVal),
                                        radius = (12 + heavyVal * 34).dp.toPx(),
                                        center = heavyPt,
                                        style = Stroke(3.dp.toPx())
                                    )
                                }
                            }
                        }

                        drawTriggerPaths(profile.leftTrigger, leftColor, leftRipple.value, leftHeavyRipple.value)
                        drawTriggerPaths(profile.rightTrigger, rightColor, rightRipple.value, rightHeavyRipple.value)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelemetryPill(
                        label = "INPUTS FIRED",
                        value = "$hitsCount",
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryPill(
                        label = "COMBO CADENCE",
                        value = if (lastReactionMs > 0) "${lastReactionMs} ms" else "Ready",
                        accentColor = gtColors.telemetrySuccess,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryPill(
                        label = "RESPONSE",
                        value = "${"%.1f".format(profile.rightTrigger.responseTimeMs)} ms",
                        accentColor = gtColors.rightTriggerAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
