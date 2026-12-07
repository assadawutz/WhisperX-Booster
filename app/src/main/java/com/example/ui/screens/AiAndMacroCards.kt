package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CounterStrategyRecommendation
import com.example.data.HudCalibrationResult
import com.example.model.MappingPointOperation
import com.example.model.RovHeroRole
import com.example.model.RovVirtualButton
import com.example.model.TriggerConfig
import com.example.system.GyroAimState
import com.example.ui.AiTaskState
import com.example.ui.components.GtPanelCard
import com.example.ui.components.GtSectionHeader
import com.example.ui.components.SegmentedChoicePill
import com.example.ui.components.TelemetryPill
import com.example.ui.theme.LocalGtColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiHudCalibratorCard(
    hudState: AiTaskState<HudCalibrationResult>,
    onCalibrateBitmap: (Bitmap) -> Unit,
    onApplyCalibration: (HudCalibrationResult) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val gtColors = LocalGtColors.current
    var decodeError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            decodeError = null
            scope.launch {
                val bitmap = withContext(Dispatchers.IO) {
                    runCatching {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            val source = ImageDecoder.createSource(context.contentResolver, uri)
                            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                                decoder.isMutableRequired = false
                            }
                        } else {
                            context.contentResolver.openInputStream(uri)?.use { stream ->
                                BitmapFactory.decodeStream(stream)
                            }
                        }
                    }.getOrNull()
                }
                if (bitmap != null) {
                    onCalibrateBitmap(bitmap)
                } else {
                    decodeError = "Could not decode selected screenshot."
                }
            }
        }
    }

    GtPanelCard(
        modifier = modifier,
        accentColor = MaterialTheme.colorScheme.primary,
        highlighted = hudState is AiTaskState.Success
    ) {
        GtSectionHeader(
            icon = Icons.Filled.ImageSearch,
            title = "AI HUD Auto-Calibrator",
            subtitle = "Pick an ROV screenshot via Android Photo Picker to auto-align L1/R1/l1/r1 zones",
            accentColor = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            enabled = hudState !is AiTaskState.Loading,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("ai_pick_hud_screenshot_button"),
            shape = MaterialTheme.shapes.small,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.background
            )
        ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (hudState is AiTaskState.Loading) "Analyzing ROV HUD..." else "Pick ROV Screenshot & Calibrate",
                style = MaterialTheme.typography.labelLarge
            )
        }

        if (!decodeError.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = decodeError.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        when (hudState) {
            AiTaskState.Idle -> Unit
            AiTaskState.Loading -> {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Gemini Vision is detecting Normal Attack, S1/S2/ULT, Flicker, Active Item & Quick Buy...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            is AiTaskState.Error -> {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = hudState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            is AiTaskState.Success -> {
                val res = hudState.result
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = res.analysisNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CoordTag("ATK", res.normalAttackX, res.normalAttackY, gtColors.rightTriggerAccent)
                    CoordTag("S1", res.skill1X, res.skill1Y, MaterialTheme.colorScheme.primary)
                    CoordTag("S2", res.skill2X, res.skill2Y, MaterialTheme.colorScheme.primary)
                    CoordTag("ULT", res.ultimateX, res.ultimateY, gtColors.telemetryWarning)
                    CoordTag("TAL", res.talentX, res.talentY, gtColors.telemetrySuccess)
                    CoordTag("BUY", res.quickBuyX, res.quickBuyY, gtColors.telemetrySuccess)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onApplyCalibration(res) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("apply_ai_hud_calibration_button"),
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = gtColors.telemetrySuccess,
                        contentColor = MaterialTheme.colorScheme.background
                    )
                ) {
                    Text("Apply Detected Zones to Active Profile", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun CoordTag(label: String, x: Float, y: Float, color: Color) {
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = "$label (${"%.2f".format(x)}, ${"%.2f".format(y)})",
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiStepMacroAndSlideCard(
    trigger: TriggerConfig,
    accentColor: Color,
    onUpdateMacroSteps: (List<RovVirtualButton>) -> Unit,
    onUpdateSlideOffset: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val gtColors = LocalGtColors.current
    val steps = remember(trigger.macroStepsCsv) { trigger.parsedMacroSteps() }

    GtPanelCard(
        modifier = modifier,
        accentColor = accentColor,
        highlighted = steps.isNotEmpty() || trigger.mappingOperation == MappingPointOperation.SLIDE_AIM_OFFSET
    ) {
        GtSectionHeader(
            icon = Icons.Filled.Swipe,
            title = "${trigger.side.shortLabel}1 Multi-Step Macro & Slide Vector",
            subtitle = "Chain up to 4 skill inputs or tune directional Slide & Aim drag offset",
            accentColor = accentColor
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Macro Sequence (${steps.size}/4 extra steps)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (steps.isNotEmpty()) {
                TextButton(
                    onClick = { onUpdateMacroSteps(emptyList()) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("clear_macro_steps_button")
                ) {
                    Icon(Icons.Filled.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clear Chain", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, gtColors.hairlineBorder)
        ) {
            Text(
                text = if (steps.isEmpty()) {
                    "Primary: ${trigger.mappedButton.shortBadge} (Tap chips below to append up to 4 macro steps)"
                } else {
                    "${trigger.mappedButton.shortBadge} → " + steps.joinToString(" → ") { it.shortBadge }
                },
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = accentColor,
                modifier = Modifier.padding(10.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(RovVirtualButton.entries.filter { it != RovVirtualButton.CUSTOM_COORD }) { btn ->
                OutlinedButton(
                    onClick = {
                        if (steps.size < 4) {
                            onUpdateMacroSteps(steps + btn)
                        }
                    },
                    enabled = steps.size < 4,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("add_macro_step_${btn.name.lowercase()}"),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f))
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(btn.shortBadge, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Slide & Aim Vector (${"%.2f".format(trigger.slideOffsetX)}, ${"%.2f".format(trigger.slideOffsetY)})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (kotlin.math.abs(trigger.slideOffsetX) > 0.005f || kotlin.math.abs(trigger.slideOffsetY) > 0.005f) {
                TextButton(
                    onClick = { onUpdateSlideOffset(0f, 0f) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("reset_slide_offset_button")
                ) {
                    Text("Reset", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Text(
            text = "Horizontal Slide Offset (dX): ${"%.2f".format(trigger.slideOffsetX)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = trigger.slideOffsetX,
            onValueChange = { onUpdateSlideOffset(it, trigger.slideOffsetY) },
            valueRange = -0.18f..0.18f,
            modifier = Modifier.testTag("slider_slide_offset_x"),
            colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor)
        )

        Text(
            text = "Vertical Slide Offset (dY): ${"%.2f".format(trigger.slideOffsetY)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = trigger.slideOffsetY,
            onValueChange = { onUpdateSlideOffset(trigger.slideOffsetX, it) },
            valueRange = -0.18f..0.18f,
            modifier = Modifier.testTag("slider_slide_offset_y"),
            colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor)
        )
    }
}

@Composable
fun LiveGyroAimCard(
    gyroState: GyroAimState,
    gyroAssistPct: Int,
    onRecenterGyro: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gtColors = LocalGtColors.current
    val reticleAccent = if (gyroState.sensorAvailable) gtColors.telemetrySuccess else gtColors.telemetryWarning

    GtPanelCard(modifier = modifier, accentColor = reticleAccent) {
        GtSectionHeader(
            icon = Icons.Filled.Explore,
            title = "6-Axis Hardware Gyroscope Aim",
            subtitle = if (gyroState.sensorAvailable) {
                "Live SensorManager.TYPE_GYROSCOPE micro-aim telemetry (${gyroAssistPct}% assist)"
            } else {
                "Hardware gyroscope sensor unavailable on this emulator/device"
            },
            accentColor = reticleAccent
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                modifier = Modifier.size(96.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.5.dp, reticleAccent.copy(alpha = 0.65f))
            ) {
                val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawLine(trackColor, Offset(center.x, 0f), Offset(center.x, size.height), strokeWidth = 1.dp.toPx())
                    drawLine(trackColor, Offset(0f, center.y), Offset(size.width, center.y), strokeWidth = 1.dp.toPx())
                    drawCircle(trackColor, radius = size.minDimension * 0.35f, center = center, style = Stroke(1.dp.toPx()))

                    val scale = (gyroAssistPct / 100f).coerceAtLeast(0.25f)
                    val dotOffset = Offset(
                        x = center.x + (gyroState.smoothedAimOffsetX / 0.18f) * (size.width * 0.42f) * scale,
                        y = center.y + (gyroState.smoothedAimOffsetY / 0.18f) * (size.height * 0.42f) * scale
                    )
                    drawCircle(color = reticleAccent.copy(alpha = 0.25f), radius = 12.dp.toPx(), center = dotOffset)
                    drawCircle(color = reticleAccent, radius = 5.dp.toPx(), center = dotOffset)
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelemetryPill(
                        label = "YAW",
                        value = "${"%.2f".format(gyroState.yawRadPerSec)} rad/s",
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryPill(
                        label = "PITCH",
                        value = "${"%.2f".format(gyroState.pitchRadPerSec)} rad/s",
                        accentColor = gtColors.rightTriggerAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedButton(
                    onClick = onRecenterGyro,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("recenter_gyro_button"),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, reticleAccent.copy(alpha = 0.65f))
                ) {
                    Icon(Icons.Filled.CenterFocusStrong, contentDescription = null, tint = reticleAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Recenter Gyro Zero", style = MaterialTheme.typography.labelLarge, color = reticleAccent)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiCounterPickCard(
    counterState: AiTaskState<CounterStrategyRecommendation>,
    onGenerateCounter: (String, RovHeroRole) -> Unit,
    onApplyLoadout: (CounterStrategyRecommendation, RovHeroRole) -> Unit,
    modifier: Modifier = Modifier
) {
    val gtColors = LocalGtColors.current
    var enemyInput by remember { mutableStateOf("Violet, Nakroth, Krixi") }
    var preferredRole by remember { mutableStateOf(RovHeroRole.MARKSMAN) }

    GtPanelCard(
        modifier = modifier,
        accentColor = gtColors.rightTriggerAccent,
        highlighted = counterState is AiTaskState.Success
    ) {
        GtSectionHeader(
            icon = Icons.Filled.Psychology,
            title = "AI Draft & Counter-Pick Coach",
            subtitle = "Get ROV counter-hero, item swaps & GT 50 Pro L1/R1/r1 strategy from Gemini",
            accentColor = gtColors.rightTriggerAccent
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = enemyInput,
            onValueChange = { enemyInput = it },
            label = { Text("Enemy Draft Heroes") },
            placeholder = { Text("e.g., Nakroth, Tulen, Aya") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_enemy_draft_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(RovHeroRole.entries) { role ->
                SegmentedChoicePill(
                    label = role.label,
                    selected = preferredRole == role,
                    accentColor = gtColors.rightTriggerAccent,
                    onClick = { preferredRole = role },
                    testTag = "ai_role_${role.name.lowercase()}"
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = { onGenerateCounter(enemyInput, preferredRole) },
            enabled = counterState !is AiTaskState.Loading,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("ai_generate_counter_button"),
            shape = MaterialTheme.shapes.small,
            colors = ButtonDefaults.buttonColors(
                containerColor = gtColors.rightTriggerAccent,
                contentColor = MaterialTheme.colorScheme.background
            )
        ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (counterState is AiTaskState.Loading) "Drafting Counter Strategy..." else "Generate Counter-Pick & L/R Map",
                style = MaterialTheme.typography.labelLarge
            )
        }

        when (counterState) {
            AiTaskState.Idle -> Unit
            AiTaskState.Loading -> {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Analyzing ROV matchup and GT 50 Pro shoulder trigger profile...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            is AiTaskState.Error -> {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = counterState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            is AiTaskState.Success -> {
                val rec = counterState.result
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, gtColors.rightTriggerAccent.copy(alpha = 0.55f))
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
                                text = "Counter Pick: ${rec.recommendedHero}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = gtColors.rightTriggerAccent
                            )
                            Text(
                                text = rec.recommendedPerfMode.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = rec.counterTips,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (rec.recommendedItems.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rec.recommendedItems.forEach { itemName ->
                                    Surface(
                                        shape = MaterialTheme.shapes.extraSmall,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, gtColors.hairlineBorder)
                                    ) {
                                        Text(
                                            text = itemName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = "L1: ${rec.leftButton.shortBadge} • R1: ${rec.rightButton.shortBadge} • r1: ${rec.heavyRightButton.shortBadge} • AimAssist Lv.${rec.recoilAssistStrength}",
                            style = MaterialTheme.typography.labelMedium,
                            color = gtColors.telemetrySuccess
                        )
                        Button(
                            onClick = { onApplyLoadout(rec, preferredRole) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("apply_ai_counter_loadout_button"),
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = gtColors.telemetrySuccess,
                                contentColor = MaterialTheme.colorScheme.background
                            )
                        ) {
                            Text("Create & Activate Counter Loadout", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}
