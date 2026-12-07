package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AgentChatMessage
import com.example.model.DndLevel
import com.example.model.NetworkMode
import com.example.model.PerformanceMode
import com.example.model.RovServerRegion
import com.example.model.SuspensionLevel
import com.example.model.VoicePreset
import com.example.ui.UiState
import com.example.ui.components.GtPanelCard
import com.example.ui.components.GtSectionHeader
import com.example.ui.components.GtToggleRow
import com.example.ui.components.SegmentedChoicePill
import com.example.ui.components.TelemetryPill
import com.example.ui.theme.LocalGtColors
import kotlin.math.roundToInt

@Composable
fun BoosterScreen(
    state: UiState.Ready,
    onSelectPerformanceMode: (PerformanceMode) -> Unit,
    onToggleFrameStabilization: (Boolean) -> Unit,
    onToggleThermalManagement: (Boolean) -> Unit,
    onSetThermalCeiling: (Int) -> Unit,
    onToggleBackgroundSuspension: (Boolean) -> Unit,
    onToggleAutoClearRam: (Boolean) -> Unit,
    onSelectSuspensionLevel: (SuspensionLevel) -> Unit,
    onToggleNetworkPriority: (Boolean) -> Unit,
    onSelectNetworkMode: (NetworkMode) -> Unit,
    onSelectServerRegion: (RovServerRegion) -> Unit,
    onToggleDnsOptimizer: (Boolean) -> Unit,
    onToggleDnd: (Boolean) -> Unit,
    onSelectDndLevel: (DndLevel) -> Unit,
    onOpenDndSettings: () -> Unit,
    onToggleBypassCharging: (Boolean) -> Unit,
    onToggleMistouchGuard: (Boolean) -> Unit,
    onToggleSpatialAudio: (Boolean) -> Unit,
    onToggleVolumeKeyTest: (Boolean) -> Unit,
    onToggleBrightnessLock: (Boolean) -> Unit,
    onToggleLiquidCooling: (Boolean) -> Unit,
    onToggleEyeCareGaming: (Boolean) -> Unit,
    onToggleImageStabilization: (Boolean) -> Unit,
    onToggleGraphicOptimization: (Boolean) -> Unit,
    onRestoreDefaults: () -> Unit,
    onSelectVoicePreset: (VoicePreset) -> Unit,
    onRunBoostSweep: (Boolean) -> Unit,
    onRefreshTelemetry: () -> Unit,
    onSelectStrategy: (Long) -> Unit,
    onCreateQuickStrategy: (String) -> Unit,
    onToggleSwipeToSwitch: (Boolean) -> Unit,
    onCycleStrategy: () -> Unit,
    onClearStatusMessage: () -> Unit,
    onOpenTriggerStudio: () -> Unit,
    agentMessages: List<AgentChatMessage>,
    agentBusy: Boolean,
    agentError: String?,
    onSendAgentPrompt: (String) -> Unit,
    onClearAgentChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gtColors = LocalGtColors.current
    val booster = state.activeProfile.booster
    var showXboostDock by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 680.dp

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 1040.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                HeroCockpitCard(
                    state = state,
                    onRunBoostSweep = { onRunBoostSweep(false) },
                    onRefreshTelemetry = onRefreshTelemetry,
                    onOpenTriggerStudio = onOpenTriggerStudio
                )
            }

            item {
                AnimatedVisibility(
                    visible = state.boostStatusMessage != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    state.boostStatusMessage?.let { msg ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("boost_status_banner"),
                            shape = MaterialTheme.shapes.medium,
                            color = gtColors.telemetrySuccessContainer,
                            border = BorderStroke(1.dp, gtColors.telemetrySuccess.copy(alpha = 0.5f)),
                            onClick = onClearStatusMessage
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.RocketLaunch,
                                        contentDescription = null,
                                        tint = gtColors.telemetrySuccess,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                IconButton(
                                    onClick = onClearStatusMessage,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("dismiss_boost_status_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Dismiss boost message",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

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
                            Gt50HardwareMonitorCard(
                                state = state,
                                onClearRamNow = { onRunBoostSweep(false) }
                            )
                            XboostPentagonRadarCard(
                                state = state,
                                onSelectPerformanceMode = onSelectPerformanceMode,
                                onToggleLiquidCooling = onToggleLiquidCooling,
                                onToggleGraphicOptimization = onToggleGraphicOptimization,
                                onOpenTriggerStudio = onOpenTriggerStudio,
                                onOpenXboostDock = { showXboostDock = true },
                                onRestoreDefaults = onRestoreDefaults
                            )
                            PerformancePanel(
                                state = state,
                                onSelectPerformanceMode = onSelectPerformanceMode,
                                onToggleFrameStabilization = onToggleFrameStabilization
                            )
                            LiveTelemetryWaveformCard(
                                state = state,
                                onSelectServerRegion = onSelectServerRegion
                            )
                            ThermalAndSuspensionPanel(
                                state = state,
                                onToggleThermalManagement = onToggleThermalManagement,
                                onSetThermalCeiling = onSetThermalCeiling,
                                onToggleBackgroundSuspension = onToggleBackgroundSuspension,
                                onToggleAutoClearRam = onToggleAutoClearRam,
                                onSelectSuspensionLevel = onSelectSuspensionLevel,
                                onToggleBypassCharging = onToggleBypassCharging,
                                onRunBoostSweep = { onRunBoostSweep(false) }
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            AiAgentConsoleCard(
                                messages = agentMessages,
                                isBusy = agentBusy,
                                errorMessage = agentError,
                                isTh = booster.thaiMode,
                                onSendPrompt = onSendAgentPrompt,
                                onClearChat = onClearAgentChat
                            )
                            NetworkPriorityPanel(
                                state = state,
                                onToggleNetworkPriority = onToggleNetworkPriority,
                                onSelectNetworkMode = onSelectNetworkMode,
                                onToggleDnsOptimizer = onToggleDnsOptimizer,
                                onRefreshTelemetry = onRefreshTelemetry
                            )
                            DoNotDisturbPanel(
                                state = state,
                                onToggleDnd = onToggleDnd,
                                onSelectDndLevel = onSelectDndLevel,
                                onOpenDndSettings = onOpenDndSettings
                            )
                            TacticalSidebarPreviewCard(
                                state = state,
                                onToggleBrightnessLock = onToggleBrightnessLock,
                                onToggleEyeCareGaming = onToggleEyeCareGaming,
                                onToggleImageStabilization = onToggleImageStabilization,
                                onSelectVoicePreset = onSelectVoicePreset,
                                onOpenXboostDock = { showXboostDock = true },
                                onLaunchRov = { onRunBoostSweep(true) }
                            )
                            HardwareExtrasPanel(
                                booster = booster,
                                onToggleMistouchGuard = onToggleMistouchGuard,
                                onToggleSpatialAudio = onToggleSpatialAudio,
                                onToggleVolumeKeyTest = onToggleVolumeKeyTest
                            )
                        }
                    }
                }
            } else {
                item {
                    Gt50HardwareMonitorCard(
                        state = state,
                        onClearRamNow = { onRunBoostSweep(false) }
                    )
                }
                item {
                    AiAgentConsoleCard(
                        messages = agentMessages,
                        isBusy = agentBusy,
                        errorMessage = agentError,
                        isTh = booster.thaiMode,
                        onSendPrompt = onSendAgentPrompt,
                        onClearChat = onClearAgentChat
                    )
                }
                item {
                    XboostPentagonRadarCard(
                        state = state,
                        onSelectPerformanceMode = onSelectPerformanceMode,
                        onToggleLiquidCooling = onToggleLiquidCooling,
                        onToggleGraphicOptimization = onToggleGraphicOptimization,
                        onOpenTriggerStudio = onOpenTriggerStudio,
                        onOpenXboostDock = { showXboostDock = true },
                        onRestoreDefaults = onRestoreDefaults
                    )
                }
                item {
                    PerformancePanel(
                        state = state,
                        onSelectPerformanceMode = onSelectPerformanceMode,
                        onToggleFrameStabilization = onToggleFrameStabilization
                    )
                }
                item {
                    LiveTelemetryWaveformCard(
                        state = state,
                        onSelectServerRegion = onSelectServerRegion
                    )
                }
                item {
                    NetworkPriorityPanel(
                        state = state,
                        onToggleNetworkPriority = onToggleNetworkPriority,
                        onSelectNetworkMode = onSelectNetworkMode,
                        onToggleDnsOptimizer = onToggleDnsOptimizer,
                        onRefreshTelemetry = onRefreshTelemetry
                    )
                }
                item {
                    DoNotDisturbPanel(
                        state = state,
                        onToggleDnd = onToggleDnd,
                        onSelectDndLevel = onSelectDndLevel,
                        onOpenDndSettings = onOpenDndSettings
                    )
                }
                item {
                    ThermalAndSuspensionPanel(
                        state = state,
                        onToggleThermalManagement = onToggleThermalManagement,
                        onSetThermalCeiling = onSetThermalCeiling,
                        onToggleBackgroundSuspension = onToggleBackgroundSuspension,
                        onToggleAutoClearRam = onToggleAutoClearRam,
                        onSelectSuspensionLevel = onSelectSuspensionLevel,
                        onToggleBypassCharging = onToggleBypassCharging,
                        onRunBoostSweep = { onRunBoostSweep(false) }
                    )
                }
                item {
                    TacticalSidebarPreviewCard(
                        state = state,
                        onToggleBrightnessLock = onToggleBrightnessLock,
                        onToggleEyeCareGaming = onToggleEyeCareGaming,
                        onToggleImageStabilization = onToggleImageStabilization,
                        onSelectVoicePreset = onSelectVoicePreset,
                        onOpenXboostDock = { showXboostDock = true },
                        onLaunchRov = { onRunBoostSweep(true) }
                    )
                }
                item {
                    HardwareExtrasPanel(
                        booster = booster,
                        onToggleMistouchGuard = onToggleMistouchGuard,
                        onToggleSpatialAudio = onToggleSpatialAudio,
                        onToggleVolumeKeyTest = onToggleVolumeKeyTest
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showXboostDock) {
        XboostFloatingDockDialog(
            state = state,
            onToggleLiquidCooling = onToggleLiquidCooling,
            onToggleEyeCareGaming = onToggleEyeCareGaming,
            onToggleImageStabilization = onToggleImageStabilization,
            onToggleGraphicOptimization = onToggleGraphicOptimization,
            onToggleDnd = onToggleDnd,
            onToggleMistouchGuard = onToggleMistouchGuard,
            onToggleAutoClearRam = onToggleAutoClearRam,
            onSelectStrategy = onSelectStrategy,
            onAddQuickStrategy = onCreateQuickStrategy,
            onToggleSwipeToSwitch = onToggleSwipeToSwitch,
            onCycleStrategy = onCycleStrategy,
            onClearRamNow = { onRunBoostSweep(false) },
            onOpenTriggerStudio = onOpenTriggerStudio,
            onLaunchRov = { onRunBoostSweep(true) },
            onDismiss = { showXboostDock = false }
        )
    }
}

@Composable
private fun HeroCockpitCard(
    state: UiState.Ready,
    onRunBoostSweep: () -> Unit,
    onRefreshTelemetry: () -> Unit,
    onOpenTriggerStudio: () -> Unit
) {
    val gtColors = LocalGtColors.current
    val profile = state.activeProfile
    val booster = profile.booster
    val telemetry = state.telemetry
    val isMaxPower = booster.performanceMode == PerformanceMode.ESPORTS_PRO ||
        booster.performanceMode == PerformanceMode.GT_TURBO

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isMaxPower) gtColors.rightTriggerAccent.copy(alpha = 0.55f) else gtColors.hairlineBorder
        )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_gt50_hero_banner),
                    contentDescription = stringResource(R.string.hero_banner_desc),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.28f),
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = stringResource(R.string.device_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    IconButton(
                        onClick = onRefreshTelemetry,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("refresh_telemetry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh telemetry",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = profile.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${profile.heroName} • ${profile.role.label} • L:${profile.leftTrigger.mappedButton.shortBadge} / R:${profile.rightTrigger.mappedButton.shortBadge}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelemetryPill(
                        label = "TARGET",
                        value = "${booster.performanceMode.fpsCap} FPS",
                        accentColor = gtColors.rightTriggerAccent,
                        icon = Icons.Filled.Speed,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryPill(
                        label = "PING",
                        value = if (telemetry.measuredPingMs > 0) "${telemetry.measuredPingMs} ms" else "Offline",
                        accentColor = if (telemetry.measuredPingMs in 1..45) gtColors.telemetrySuccess else MaterialTheme.colorScheme.primary,
                        icon = Icons.Filled.NetworkCheck,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryPill(
                        label = "THERMAL",
                        value = "${telemetry.batteryTempC.roundToInt()}°C",
                        accentColor = if (telemetry.batteryTempC <= booster.thermalCeilingC) gtColors.telemetrySuccess else gtColors.telemetryWarning,
                        icon = Icons.Filled.Thermostat,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onRunBoostSweep,
                        enabled = !state.isBoostLaunching,
                        modifier = Modifier
                            .weight(1.35f)
                            .height(50.dp)
                            .testTag("boost_sweep_button"),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = gtColors.rightTriggerAccent,
                            contentColor = MaterialTheme.colorScheme.background
                        )
                    ) {
                        if (state.isBoostLaunching) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.background
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("BOOSTING...", style = MaterialTheme.typography.labelLarge)
                        } else {
                            Icon(
                                imageVector = Icons.Filled.RocketLaunch,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("OPTIMIZE FOR ROV", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenTriggerStudio,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("quick_open_triggers_button"),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("L/R MAP", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun PerformancePanel(
    state: UiState.Ready,
    onSelectPerformanceMode: (PerformanceMode) -> Unit,
    onToggleFrameStabilization: (Boolean) -> Unit
) {
    val gtColors = LocalGtColors.current
    val booster = state.activeProfile.booster
    val mode = booster.performanceMode

    GtPanelCard(
        accentColor = gtColors.rightTriggerAccent,
        highlighted = mode == PerformanceMode.GT_TURBO || mode == PerformanceMode.ESPORTS_PRO
    ) {
        GtSectionHeader(
            icon = Icons.Filled.Bolt,
            title = stringResource(R.string.performance_mode_title),
            subtitle = stringResource(R.string.performance_mode_desc),
            accentColor = gtColors.rightTriggerAccent,
            trailing = {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = gtColors.rightTriggerContainer
                ) {
                    Text(
                        text = "${mode.touchSamplingHz}Hz",
                        style = MaterialTheme.typography.labelMedium,
                        color = gtColors.rightTriggerAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        )

        Spacer(modifier = Modifier.height(14.dp))

        val modes = PerformanceMode.entries
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                modes.take(2).forEach { item ->
                    SegmentedChoicePill(
                        label = item.label,
                        sublabel = item.powerTag,
                        selected = mode == item,
                        accentColor = gtColors.rightTriggerAccent,
                        onClick = { onSelectPerformanceMode(item) },
                        testTag = "perf_mode_${item.name.lowercase()}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                modes.drop(2).forEach { item ->
                    SegmentedChoicePill(
                        label = item.label,
                        sublabel = item.powerTag,
                        selected = mode == item,
                        accentColor = gtColors.rightTriggerAccent,
                        onClick = { onSelectPerformanceMode(item) },
                        testTag = "perf_mode_${item.name.lowercase()}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "${mode.description} • Display panel: ${state.telemetry.refreshRateHz}Hz",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))
        GtToggleRow(
            title = "Frame Rate Stabilization",
            subtitle = "Zero-jitter frame pacing during 5v5 Dark Slayer teamfights",
            checked = booster.frameStabilization,
            onCheckedChange = onToggleFrameStabilization,
            testTag = "toggle_frame_stabilization",
            icon = Icons.Filled.Speed,
            accentColor = gtColors.rightTriggerAccent
        )
    }
}

@Composable
private fun NetworkPriorityPanel(
    state: UiState.Ready,
    onToggleNetworkPriority: (Boolean) -> Unit,
    onSelectNetworkMode: (NetworkMode) -> Unit,
    onToggleDnsOptimizer: (Boolean) -> Unit,
    onRefreshTelemetry: () -> Unit
) {
    val booster = state.activeProfile.booster
    val telemetry = state.telemetry
    val gtColors = LocalGtColors.current

    GtPanelCard(
        accentColor = MaterialTheme.colorScheme.primary,
        highlighted = booster.networkPriorityEnabled
    ) {
        GtSectionHeader(
            icon = Icons.Filled.Wifi,
            title = stringResource(R.string.network_priority_title),
            subtitle = stringResource(R.string.network_priority_desc),
            accentColor = MaterialTheme.colorScheme.primary,
            trailing = {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = telemetry.networkTransport,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        )

        Spacer(modifier = Modifier.height(8.dp))

        GtToggleRow(
            title = "Enable Network Priority",
            subtitle = if (telemetry.linkDownMbps > 0) {
                "Downlink ${telemetry.linkDownMbps} Mbps • Live ping ${if (telemetry.measuredPingMs > 0) "${telemetry.measuredPingMs}ms" else "N/A"}"
            } else {
                "Waiting for active Wi-Fi or 5G link"
            },
            checked = booster.networkPriorityEnabled,
            onCheckedChange = onToggleNetworkPriority,
            testTag = "toggle_network_priority",
            icon = Icons.Filled.NetworkCheck,
            accentColor = MaterialTheme.colorScheme.primary
        )

        AnimatedVisibility(visible = booster.networkPriorityEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NetworkMode.entries.forEach { mode ->
                        SegmentedChoicePill(
                            label = when (mode) {
                                NetworkMode.STANDARD -> "Standard"
                                NetworkMode.LOW_LATENCY -> "Low Ping"
                                NetworkMode.DUAL_CHANNEL_PRO -> "Dual Wi-Fi+5G"
                            },
                            selected = booster.networkMode == mode,
                            accentColor = MaterialTheme.colorScheme.primary,
                            onClick = { onSelectNetworkMode(mode) },
                            testTag = "net_mode_${mode.name.lowercase()}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Text(
                    text = booster.networkMode.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                GtToggleRow(
                    title = "Esports DNS Route Lock",
                    subtitle = "Reduces packet jitter on SEA/TH ROV match servers",
                    checked = booster.dnsOptimizerEnabled,
                    onCheckedChange = onToggleDnsOptimizer,
                    testTag = "toggle_dns_optimizer",
                    accentColor = gtColors.telemetrySuccess
                )
                OutlinedButton(
                    onClick = onRefreshTelemetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("test_ping_button"),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (telemetry.measuredPingMs > 0) {
                            "Re-Probe Latency (${telemetry.measuredPingMs} ms)"
                        } else {
                            "Probe Live Latency"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun DoNotDisturbPanel(
    state: UiState.Ready,
    onToggleDnd: (Boolean) -> Unit,
    onSelectDndLevel: (DndLevel) -> Unit,
    onOpenDndSettings: () -> Unit
) {
    val gtColors = LocalGtColors.current
    val booster = state.activeProfile.booster
    val telemetry = state.telemetry

    GtPanelCard(
        accentColor = gtColors.telemetrySuccess,
        highlighted = booster.dndEnabled
    ) {
        GtSectionHeader(
            icon = Icons.Filled.DoNotDisturbOn,
            title = stringResource(R.string.dnd_mode_title),
            subtitle = stringResource(R.string.dnd_mode_desc),
            accentColor = gtColors.telemetrySuccess
        )

        Spacer(modifier = Modifier.height(8.dp))

        GtToggleRow(
            title = "Disable Notifications During Gameplay",
            subtitle = booster.dndLevel.summary,
            checked = booster.dndEnabled,
            onCheckedChange = onToggleDnd,
            testTag = "toggle_dnd_mode",
            icon = Icons.Filled.NotificationsOff,
            accentColor = gtColors.telemetrySuccess
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DndLevel.entries.forEach { level ->
                SegmentedChoicePill(
                    label = level.label,
                    selected = booster.dndLevel == level,
                    accentColor = gtColors.telemetrySuccess,
                    onClick = { onSelectDndLevel(level) },
                    testTag = "dnd_level_${level.name.lowercase()}",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
            color = if (telemetry.dndPolicyGranted) {
                gtColors.telemetrySuccessContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            border = BorderStroke(
                1.dp,
                if (telemetry.dndPolicyGranted) gtColors.telemetrySuccess.copy(alpha = 0.5f) else gtColors.hairlineBorder
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (telemetry.dndPolicyGranted) {
                            stringResource(R.string.dnd_policy_active)
                        } else {
                            "OS DND Permission Required"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = if (telemetry.dndPolicyGranted) {
                            gtColors.telemetrySuccess
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    Text(
                        text = if (telemetry.dndPolicyGranted) {
                            if (telemetry.systemDndActive) "System interruptions muted" else "Ready to mute on boost"
                        } else {
                            "Allow policy control to mute real OS notifications"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!telemetry.dndPolicyGranted) {
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onOpenDndSettings,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("grant_dnd_access_button"),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = stringResource(R.string.dnd_grant_access),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThermalAndSuspensionPanel(
    state: UiState.Ready,
    onToggleThermalManagement: (Boolean) -> Unit,
    onSetThermalCeiling: (Int) -> Unit,
    onToggleBackgroundSuspension: (Boolean) -> Unit,
    onToggleAutoClearRam: (Boolean) -> Unit,
    onSelectSuspensionLevel: (SuspensionLevel) -> Unit,
    onToggleBypassCharging: (Boolean) -> Unit,
    onRunBoostSweep: () -> Unit
) {
    val gtColors = LocalGtColors.current
    val booster = state.activeProfile.booster
    val telemetry = state.telemetry
    val usedRamMb = (telemetry.totalRamMb - telemetry.availableRamMb).coerceAtLeast(0L)

    GtPanelCard(
        accentColor = gtColors.telemetryWarning,
        highlighted = booster.thermalManagementEnabled || booster.backgroundSuspensionEnabled
    ) {
        GtSectionHeader(
            icon = Icons.Filled.Memory,
            title = "Thermal & Process Suspension",
            subtitle = "Vapor chamber thermal cap and background RAM freeze",
            accentColor = gtColors.telemetryWarning
        )

        Spacer(modifier = Modifier.height(8.dp))

        GtToggleRow(
            title = "Thermal Management",
            subtitle = "Live battery ${"%.1f".format(telemetry.batteryTempC)}°C • Ceiling ${booster.thermalCeilingC}°C",
            checked = booster.thermalManagementEnabled,
            onCheckedChange = onToggleThermalManagement,
            testTag = "toggle_thermal_management",
            icon = Icons.Filled.Thermostat,
            accentColor = gtColors.telemetryWarning
        )

        AnimatedVisibility(visible = booster.thermalManagementEnabled) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Thermal Throttling Ceiling",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${booster.thermalCeilingC}°C",
                        style = MaterialTheme.typography.labelMedium,
                        color = gtColors.telemetryWarning
                    )
                }
                Slider(
                    value = booster.thermalCeilingC.toFloat(),
                    onValueChange = { onSetThermalCeiling(it.roundToInt()) },
                    valueRange = 38f..46f,
                    steps = 7,
                    modifier = Modifier.testTag("slider_thermal_ceiling"),
                    colors = SliderDefaults.colors(
                        thumbColor = gtColors.telemetryWarning,
                        activeTrackColor = gtColors.telemetryWarning
                    )
                )
            }
        }

        GtToggleRow(
            title = "Bypass Charging",
            subtitle = "Powers SoC directly while plugged in (${telemetry.batteryPercent}% ${if (telemetry.isCharging) "Charging" else "Battery"})",
            checked = booster.bypassCharging,
            onCheckedChange = onToggleBypassCharging,
            testTag = "toggle_bypass_charging",
            icon = Icons.Filled.BatteryChargingFull,
            accentColor = gtColors.telemetrySuccess
        )

        GtToggleRow(
            title = "Background Process Suspension",
            subtitle = "RAM Free: ${telemetry.availableRamMb} MB / ${telemetry.totalRamMb} MB (Used $usedRamMb MB)",
            checked = booster.backgroundSuspensionEnabled,
            onCheckedChange = onToggleBackgroundSuspension,
            testTag = "toggle_background_suspension",
            icon = Icons.Filled.Memory,
            accentColor = MaterialTheme.colorScheme.primary
        )

        GtToggleRow(
            title = "Auto-Clear Background RAM",
            subtitle = if (telemetry.lastRamClearedMb > 0L) {
                "Last boost sweep reclaimed ${telemetry.lastRamClearedMb} MB before launch"
            } else {
                "Flushes cached non-game RAM before ROV match start"
            },
            checked = booster.autoClearRam,
            onCheckedChange = onToggleAutoClearRam,
            testTag = "toggle_auto_clear_ram",
            icon = Icons.Filled.CleaningServices,
            accentColor = gtColors.telemetrySuccess
        )

        AnimatedVisibility(visible = booster.backgroundSuspensionEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SuspensionLevel.entries.forEach { level ->
                        SegmentedChoicePill(
                            label = level.label,
                            selected = booster.suspensionLevel == level,
                            accentColor = MaterialTheme.colorScheme.primary,
                            onClick = { onSelectSuspensionLevel(level) },
                            testTag = "suspension_${level.name.lowercase()}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Text(
                    text = booster.suspensionLevel.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        OutlinedButton(
            onClick = onRunBoostSweep,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("suspend_now_button"),
            shape = MaterialTheme.shapes.small
        ) {
            Icon(
                imageVector = Icons.Filled.CleaningServices,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = when {
                    telemetry.suspendedProcessCount > 0 && telemetry.lastRamClearedMb > 0L ->
                        "Clear Background RAM Now (${telemetry.suspendedProcessCount} tasks • +${telemetry.lastRamClearedMb} MB)"
                    telemetry.suspendedProcessCount > 0 ->
                        "Re-Trim Background Tasks (${telemetry.suspendedProcessCount} trimmed)"
                    else -> "Clear Background RAM Now"
                },
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun HardwareExtrasPanel(
    booster: com.example.model.BoosterSettings,
    onToggleMistouchGuard: (Boolean) -> Unit,
    onToggleSpatialAudio: (Boolean) -> Unit,
    onToggleVolumeKeyTest: (Boolean) -> Unit
) {
    GtPanelCard(accentColor = MaterialTheme.colorScheme.primary) {
        GtSectionHeader(
            icon = Icons.Filled.Security,
            title = "Competitive Arena Guards",
            subtitle = "Ergonomic & audio enhancements for ranked play",
            accentColor = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(6.dp))
        GtToggleRow(
            title = "Edge Mistouch Prevention",
            subtitle = "Suppresses accidental palm touches near curved edges",
            checked = booster.mistouchGuard,
            onCheckedChange = onToggleMistouchGuard,
            testTag = "toggle_mistouch_guard",
            icon = Icons.Filled.TouchApp
        )
        GtToggleRow(
            title = "Spatial Skill Audio Cue",
            subtitle = "Boosts directional river & bush ambush cues in ROV",
            checked = booster.spatialGameAudio,
            onCheckedChange = onToggleSpatialAudio,
            testTag = "toggle_spatial_audio",
            icon = Icons.AutoMirrored.Filled.VolumeUp
        )
        GtToggleRow(
            title = "Volume Keys Test L/R Triggers",
            subtitle = "Press Vol- / Vol+ inside Trigger Studio to simulate L1 / R1",
            checked = booster.volumeKeysTestTriggers,
            onCheckedChange = onToggleVolumeKeyTest,
            testTag = "toggle_volume_test_triggers",
            icon = Icons.Filled.Tune
        )
    }
}
