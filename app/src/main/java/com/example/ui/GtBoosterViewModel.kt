package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AgentSkillId
import com.example.data.AgentSkillResult
import com.example.data.AppDatabase
import com.example.data.BoosterRepository
import com.example.data.CounterStrategyRecommendation
import com.example.data.HudCalibrationResult
import com.example.model.BoosterSettings
import com.example.model.DeviceTelemetry
import com.example.model.DndLevel
import com.example.model.GtAccentTheme
import com.example.model.GtShapeStyle
import com.example.model.HapticWaveform
import com.example.model.MappingPointOperation
import com.example.model.NetworkMode
import com.example.model.PerformanceMode
import com.example.model.RovHeroRole
import com.example.model.RovProfile
import com.example.model.RovServerRegion
import com.example.model.RovVirtualButton
import com.example.model.SuspensionLevel
import com.example.model.TriggerActionMode
import com.example.model.TriggerConfig
import com.example.model.TriggerCurve
import com.example.model.TriggerFireEvent
import com.example.model.TriggerPressType
import com.example.model.TriggerSide
import com.example.model.VoicePreset
import com.example.system.DeviceController
import com.example.system.GtFloatingOverlayService
import com.example.system.GyroAimMonitor
import com.example.system.GyroAimState
import com.example.system.SystemOverlayBridge
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.math.roundToInt

sealed interface UiState {
    data object Loading : UiState
    data class Ready(
        val profiles: List<RovProfile>,
        val activeProfile: RovProfile,
        val telemetry: DeviceTelemetry,
        val selectedTriggerSide: TriggerSide,
        val isBoostLaunching: Boolean,
        val boostStatusMessage: String?,
        val fireEvents: List<TriggerFireEvent>,
        val leftPulseEpoch: Long,
        val rightPulseEpoch: Long,
        val leftFollowUpPulseEpoch: Long,
        val rightFollowUpPulseEpoch: Long
    ) : UiState
}

class GtBoosterViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: BoosterRepository = BoosterRepository(
        AppDatabase.getInstance(application).profileDao()
    )
    private val deviceController = DeviceController(application)
    private val gyroMonitor = GyroAimMonitor(application)
    val gyroState: StateFlow<GyroAimState> = gyroMonitor.state
    private var sessionPressCounter = 0

    private val _telemetry = MutableStateFlow(DeviceTelemetry())
    private val _selectedTriggerSide = MutableStateFlow(TriggerSide.LEFT)
    private val _isBoostLaunching = MutableStateFlow(false)
    private val _boostStatusMessage = MutableStateFlow<String?>(null)
    private val _fireEvents = MutableStateFlow<List<TriggerFireEvent>>(emptyList())
    private val _leftPulseEpoch = MutableStateFlow(0L)
    private val _rightPulseEpoch = MutableStateFlow(0L)
    private val _leftFollowUpPulseEpoch = MutableStateFlow(0L)
    private val _rightFollowUpPulseEpoch = MutableStateFlow(0L)

    val uiState: StateFlow<UiState> = combine(
        repository.allProfiles,
        repository.activeProfile,
        _telemetry,
        _selectedTriggerSide,
        _isBoostLaunching,
        _boostStatusMessage,
        _fireEvents,
        _leftPulseEpoch,
        _rightPulseEpoch,
        _leftFollowUpPulseEpoch,
        _rightFollowUpPulseEpoch
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val profiles = values[0] as List<RovProfile>
        val active = (values[1] as RovProfile?) ?: profiles.firstOrNull()
        val telemetry = values[2] as DeviceTelemetry
        val selectedSide = values[3] as TriggerSide
        val boosting = values[4] as Boolean
        val statusMsg = values[5] as String?
        @Suppress("UNCHECKED_CAST")
        val events = values[6] as List<TriggerFireEvent>
        val leftPulse = values[7] as Long
        val rightPulse = values[8] as Long
        val leftFollow = values[9] as Long
        val rightFollow = values[10] as Long

        if (active == null) {
            UiState.Loading
        } else {
            SystemOverlayBridge.publishProfile(active)
            SystemOverlayBridge.publishTelemetry(telemetry)
            UiState.Ready(
                profiles = profiles,
                activeProfile = active,
                telemetry = telemetry,
                selectedTriggerSide = selectedSide,
                isBoostLaunching = boosting,
                boostStatusMessage = statusMsg,
                fireEvents = events,
                leftPulseEpoch = leftPulse,
                rightPulseEpoch = rightPulse,
                leftFollowUpPulseEpoch = leftFollow,
                rightFollowUpPulseEpoch = rightFollow
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UiState.Loading
    )

    @Volatile
    private var latestMeasuredFps: Int? = null

    init {
        SystemOverlayBridge.onCycleStrategyRequested = { cycleNextStrategy() }
        viewModelScope.launch {
            repository.ensureDefaultProfiles()
            refreshTelemetry(probeNetwork = true)
            while (true) {
                delay(2500L)
                refreshTelemetry(probeNetwork = false)
            }
        }
    }

    override fun onCleared() {
        gyroMonitor.stop()
        if (SystemOverlayBridge.onCycleStrategyRequested != null) {
            SystemOverlayBridge.onCycleStrategyRequested = null
        }
        super.onCleared()
    }

    fun startGyroTracking() {
        gyroMonitor.start()
    }

    fun stopGyroTracking() {
        gyroMonitor.stop()
    }

    fun recenterGyro() {
        gyroMonitor.recenter()
    }

    fun startFloatingOverlay(): Boolean {
        return GtFloatingOverlayService.start(getApplication())
    }

    fun stopFloatingOverlay() {
        GtFloatingOverlayService.stop(getApplication())
    }

    fun setExternalTriggerDispatch(enabled: Boolean) {
        SystemOverlayBridge.setExternalTriggerDispatchEnabled(enabled)
    }

    fun updateMeasuredFps(fps: Int) {
        latestMeasuredFps = fps.coerceIn(24, 144)
    }

    fun refreshTelemetry(probeNetwork: Boolean = true) {
        val currentState = uiState.value as? UiState.Ready
        val region = currentState?.activeProfile?.booster?.serverRegion ?: RovServerRegion.SEA_TH
        viewModelScope.launch {
            val current = _telemetry.value
            _telemetry.value = deviceController.readTelemetry(
                region = region,
                previousTelemetry = current,
                measuredFpsOverride = latestMeasuredFps,
                probeNetwork = probeNetwork
            ).copy(sessionTriggerPresses = sessionPressCounter)
        }
    }

    private fun updateActiveBooster(transform: (BoosterSettings) -> BoosterSettings) {
        val current = (uiState.value as? UiState.Ready)?.activeProfile ?: return
        val updated = current.copy(booster = transform(current.booster))
        viewModelScope.launch {
            repository.updateProfile(updated)
        }
    }

    private fun updateActiveTrigger(
        side: TriggerSide,
        transform: (TriggerConfig) -> TriggerConfig
    ) {
        val current = (uiState.value as? UiState.Ready)?.activeProfile ?: return
        val updated = when (side) {
            TriggerSide.LEFT -> current.copy(leftTrigger = transform(current.leftTrigger))
            TriggerSide.RIGHT -> current.copy(rightTrigger = transform(current.rightTrigger))
        }
        viewModelScope.launch {
            repository.updateProfile(updated)
        }
    }

    fun selectPerformanceMode(mode: PerformanceMode) {
        updateActiveBooster { it.copy(performanceMode = mode) }
        deviceController.pulseTriggerHaptic(60, isRightTrigger = false)
    }

    fun toggleFrameStabilization(enabled: Boolean) {
        updateActiveBooster { it.copy(frameStabilization = enabled) }
    }

    fun toggleThermalManagement(enabled: Boolean) {
        updateActiveBooster { it.copy(thermalManagementEnabled = enabled) }
    }

    fun setThermalCeiling(celsius: Int) {
        updateActiveBooster { it.copy(thermalCeilingC = celsius.coerceIn(38, 46)) }
    }

    fun toggleBackgroundSuspension(enabled: Boolean) {
        updateActiveBooster { it.copy(backgroundSuspensionEnabled = enabled) }
    }

    fun toggleAutoClearRam(enabled: Boolean) {
        updateActiveBooster { it.copy(autoClearRam = enabled) }
    }

    fun selectSuspensionLevel(level: SuspensionLevel) {
        updateActiveBooster { it.copy(suspensionLevel = level) }
    }

    fun toggleNetworkPriority(enabled: Boolean) {
        updateActiveBooster { it.copy(networkPriorityEnabled = enabled) }
        refreshTelemetry()
    }

    fun selectNetworkMode(mode: NetworkMode) {
        updateActiveBooster { it.copy(networkMode = mode, networkPriorityEnabled = true) }
        refreshTelemetry()
    }

    fun selectServerRegion(region: RovServerRegion) {
        updateActiveBooster { it.copy(serverRegion = region) }
        viewModelScope.launch {
            val current = _telemetry.value
            _telemetry.value = deviceController.readTelemetry(
                region = region,
                previousTelemetry = current.copy(pingHistory = emptyList()),
                measuredFpsOverride = latestMeasuredFps,
                probeNetwork = true
            )
        }
    }

    fun toggleDnsOptimizer(enabled: Boolean) {
        updateActiveBooster { it.copy(dnsOptimizerEnabled = enabled) }
    }

    fun toggleDnd(enabled: Boolean) {
        val current = (uiState.value as? UiState.Ready)?.activeProfile ?: return
        val level = if (enabled && current.booster.dndLevel == DndLevel.OFF) {
            DndLevel.TOTAL_LOCKDOWN
        } else {
            current.booster.dndLevel
        }
        updateActiveBooster { it.copy(dndEnabled = enabled, dndLevel = level) }
        val applied = deviceController.applySystemDnd(enabled, level)
        if (!applied && enabled) {
            _boostStatusMessage.value = "Match DND armed in profile. Grant system DND access to silence OS alerts."
        }
        refreshTelemetry()
    }

    fun selectDndLevel(level: DndLevel) {
        val enabled = level != DndLevel.OFF
        updateActiveBooster { it.copy(dndEnabled = enabled, dndLevel = level) }
        deviceController.applySystemDnd(enabled, level)
        refreshTelemetry()
    }

    fun openDndSettings() {
        deviceController.openDndPolicySettings()
    }

    fun toggleBypassCharging(enabled: Boolean) {
        updateActiveBooster { it.copy(bypassCharging = enabled) }
    }

    fun toggleMistouchGuard(enabled: Boolean) {
        updateActiveBooster { it.copy(mistouchGuard = enabled) }
    }

    fun toggleSpatialAudio(enabled: Boolean) {
        updateActiveBooster { it.copy(spatialGameAudio = enabled) }
    }

    fun toggleVolumeKeyTest(enabled: Boolean) {
        updateActiveBooster { it.copy(volumeKeysTestTriggers = enabled) }
    }

    fun toggleBrightnessLock(enabled: Boolean) {
        updateActiveBooster { it.copy(brightnessLockEnabled = enabled) }
    }

    fun selectVoicePreset(preset: VoicePreset) {
        updateActiveBooster { it.copy(voicePreset = preset) }
        deviceController.pulseTriggerHaptic(45, isRightTrigger = false)
    }

    fun selectAccentTheme(theme: GtAccentTheme) {
        updateActiveBooster { it.copy(accentTheme = theme) }
        deviceController.pulseTriggerHaptic(65, isRightTrigger = false, HapticWaveform.DOUBLE_TAP)
    }

    fun selectShapeStyle(style: GtShapeStyle) {
        updateActiveBooster { it.copy(shapeStyle = style) }
        deviceController.pulseTriggerHaptic(45, isRightTrigger = false, HapticWaveform.CRISP_MECH)
    }

    fun updateCommanderIgn(ign: String) {
        val clean = ign.take(24)
        updateActiveBooster { it.copy(commanderIgn = clean.ifBlank { "Commander" }) }
    }

    fun toggleThaiMode(thai: Boolean) {
        updateActiveBooster { it.copy(thaiMode = thai) }
    }

    fun updateOverlayOpacity(opacity: Float) {
        updateActiveBooster { it.copy(overlayOpacity = opacity.coerceIn(0.35f, 1.0f)) }
    }

    fun toggleOverlayGridSnap(enabled: Boolean) {
        updateActiveBooster { it.copy(overlayGridSnap = enabled) }
    }

    fun toggleLiquidCooling(enabled: Boolean) {
        updateActiveBooster { it.copy(liquidCoolingEnabled = enabled) }
    }

    fun toggleEyeCareGaming(enabled: Boolean) {
        updateActiveBooster { it.copy(eyeCareGaming = enabled) }
    }

    fun toggleImageStabilization(enabled: Boolean) {
        updateActiveBooster { it.copy(imageStabilization = enabled) }
    }

    fun toggleGraphicOptimization(enabled: Boolean) {
        updateActiveBooster { it.copy(graphicOptimization = enabled) }
    }

    fun toggleSwipeToSwitchStrategy(enabled: Boolean) {
        updateActiveBooster { it.copy(swipeToSwitchStrategy = enabled) }
    }

    fun cycleNextStrategy() {
        val ready = uiState.value as? UiState.Ready ?: return
        val profiles = ready.profiles
        if (profiles.size < 2) return
        val currentIdx = profiles.indexOfFirst { it.id == ready.activeProfile.id }.coerceAtLeast(0)
        val next = profiles[(currentIdx + 1) % profiles.size]
        activateProfile(next.id)
        _boostStatusMessage.value = "Switched GT Strategy → ${next.name} (${next.heroName})"
    }

    fun restoreDefaultBoosterSettings() {
        updateActiveBooster { current ->
            BoosterSettings(
                commanderIgn = current.commanderIgn,
                accentTheme = current.accentTheme,
                thaiMode = current.thaiMode
            )
        }
        deviceController.pulseTriggerHaptic(60, isRightTrigger = false, HapticWaveform.DOUBLE_TAP)
        _boostStatusMessage.value = "Restored GT 50 Pro XBOOST factory competitive defaults."
    }

    fun runEsportsBoostSweep(launchRovAfter: Boolean = false) {
        val current = (uiState.value as? UiState.Ready)?.activeProfile ?: return
        if (_isBoostLaunching.value) return
        viewModelScope.launch {
            _isBoostLaunching.value = true
            _boostStatusMessage.value = "Locking ${current.booster.performanceMode.fpsCap} FPS & clearing background RAM..."
            val (suspendedCount, reclaimedMb) = if (current.booster.backgroundSuspensionEnabled || current.booster.autoClearRam) {
                deviceController.trimBackgroundProcesses()
            } else {
                0 to 0L
            }
            if (current.booster.dndEnabled) {
                deviceController.applySystemDnd(true, current.booster.dndLevel)
            }
            delay(480)
            val prev = _telemetry.value.copy(
                lastBoostSweepTimeMs = System.currentTimeMillis(),
                suspendedProcessCount = suspendedCount,
                lastRamClearedMb = reclaimedMb
            )
            val updatedTelemetry = deviceController.readTelemetry(
                region = current.booster.serverRegion,
                previousTelemetry = prev,
                measuredFpsOverride = latestMeasuredFps,
                probeNetwork = true
            )
            _telemetry.value = updatedTelemetry
            deviceController.pulseTriggerHaptic(85, isRightTrigger = true)
            _isBoostLaunching.value = false

            if (launchRovAfter) {
                val launched = deviceController.launchRovGame()
                _boostStatusMessage.value = if (launched) {
                    "ROV launched with ${current.name} (${current.booster.performanceMode.fpsCap} FPS Lock)"
                } else {
                    "ROV APK not installed on device — ${current.booster.performanceMode.fpsCap} FPS boost armed in Sandbox"
                }
            } else {
                _boostStatusMessage.value = buildString {
                    append("${current.booster.performanceMode.fpsCap} FPS Lock")
                    if (suspendedCount > 0) append(" • $suspendedCount tasks cleared")
                    if (reclaimedMb > 0L) append(" (+${reclaimedMb}MB RAM)")
                    if (updatedTelemetry.measuredPingMs > 0) append(" • ${updatedTelemetry.measuredPingMs}ms (${current.booster.serverRegion.label})")
                }
            }
        }
    }

    fun clearStatusMessage() {
        _boostStatusMessage.value = null
    }

    fun selectTriggerSide(side: TriggerSide) {
        _selectedTriggerSide.value = side
    }

    fun toggleTriggerEnabled(side: TriggerSide, enabled: Boolean) {
        updateActiveTrigger(side) { it.copy(enabled = enabled) }
    }

    fun snapTriggerToButton(side: TriggerSide, button: RovVirtualButton) {
        updateActiveTrigger(side) {
            it.copy(
                mappedButton = button,
                normX = button.defaultX,
                normY = button.defaultY
            )
        }
        deviceController.pulseTriggerHaptic(55, isRightTrigger = side == TriggerSide.RIGHT)
    }

    fun updateTriggerCoordinates(side: TriggerSide, normX: Float, normY: Float, snapCheck: Boolean = true) {
        val clampedX = normX.coerceIn(0.05f, 0.95f)
        val clampedY = normY.coerceIn(0.08f, 0.92f)
        val nearest = if (snapCheck) {
            RovVirtualButton.entries
                .filter { it != RovVirtualButton.CUSTOM_COORD }
                .minByOrNull { btn ->
                    val dx = btn.defaultX - clampedX
                    val dy = btn.defaultY - clampedY
                    dx * dx + dy * dy
                }
                ?.takeIf { btn ->
                    val dx = btn.defaultX - clampedX
                    val dy = btn.defaultY - clampedY
                    (dx * dx + dy * dy) < (0.045f * 0.045f)
                } ?: RovVirtualButton.CUSTOM_COORD
        } else {
            RovVirtualButton.CUSTOM_COORD
        }
        updateActiveTrigger(side) {
            it.copy(
                mappedButton = nearest,
                normX = if (nearest != RovVirtualButton.CUSTOM_COORD && snapCheck) nearest.defaultX else clampedX,
                normY = if (nearest != RovVirtualButton.CUSTOM_COORD && snapCheck) nearest.defaultY else clampedY
            )
        }
    }

    fun updateTriggerZoneRadius(side: TriggerSide, radiusDp: Int) {
        updateActiveTrigger(side) { it.copy(zoneRadiusDp = radiusDp.coerceIn(18, 46)) }
    }

    fun updateTriggerActionMode(side: TriggerSide, mode: TriggerActionMode) {
        updateActiveTrigger(side) { it.copy(actionMode = mode) }
    }

    fun updateTriggerSensitivity(side: TriggerSide, sensitivity: Int) {
        updateActiveTrigger(side) { it.copy(sensitivity = sensitivity.coerceIn(1, 10)) }
    }

    fun updateTriggerResponseTime(side: TriggerSide, responseMs: Float) {
        updateActiveTrigger(side) { it.copy(responseTimeMs = responseMs.coerceIn(0.8f, 15.0f)) }
    }

    fun updateTriggerRapidCps(side: TriggerSide, cps: Int) {
        updateActiveTrigger(side) { it.copy(rapidCps = cps.coerceIn(4, 20)) }
    }

    fun updateTriggerHaptic(side: TriggerSide, strength: Int) {
        updateActiveTrigger(side) { it.copy(hapticStrength = strength.coerceIn(0, 100)) }
    }

    fun updateTriggerHapticWaveform(side: TriggerSide, waveform: HapticWaveform) {
        updateActiveTrigger(side) { it.copy(hapticWaveform = waveform) }
        val current = (uiState.value as? UiState.Ready)?.activeProfile ?: return
        val strength = if (side == TriggerSide.LEFT) {
            current.leftTrigger.hapticStrength
        } else {
            current.rightTrigger.hapticStrength
        }
        deviceController.pulseTriggerHaptic(strength, side == TriggerSide.RIGHT, waveform)
    }

    fun updateTriggerCurve(side: TriggerSide, curve: TriggerCurve) {
        updateActiveTrigger(side) { it.copy(triggerCurve = curve) }
    }

    fun updateTriggerDeadzone(side: TriggerSide, deadzonePct: Int) {
        updateActiveTrigger(side) { it.copy(deadzonePct = deadzonePct.coerceIn(0, 25)) }
    }

    fun updateComboFollowUp(side: TriggerSide, followUpButton: RovVirtualButton) {
        updateActiveTrigger(side) { it.copy(comboFollowUpButton = followUpButton) }
    }

    fun updateComboDelay(side: TriggerSide, delayMs: Int) {
        updateActiveTrigger(side) { it.copy(comboDelayMs = delayMs.coerceIn(30, 250)) }
    }

    fun updateGyroAimAssist(side: TriggerSide, assistPct: Int) {
        updateActiveTrigger(side) { it.copy(gyroAimAssist = assistPct.coerceIn(0, 100)) }
    }

    fun updateTriggerPressType(side: TriggerSide, pressType: TriggerPressType) {
        updateActiveTrigger(side) { it.copy(pressType = pressType) }
        deviceController.pulseTriggerHaptic(60, isRightTrigger = side == TriggerSide.RIGHT)
    }

    fun updateMappingOperation(side: TriggerSide, operation: MappingPointOperation) {
        updateActiveTrigger(side) { it.copy(mappingOperation = operation) }
    }

    fun updateHeavyCoordinates(side: TriggerSide, normX: Float, normY: Float, snapCheck: Boolean = true) {
        val clampedX = normX.coerceIn(0.05f, 0.95f)
        val clampedY = normY.coerceIn(0.08f, 0.92f)
        val nearest = if (snapCheck) {
            RovVirtualButton.entries
                .filter { it != RovVirtualButton.CUSTOM_COORD }
                .minByOrNull { btn ->
                    val dx = btn.defaultX - clampedX
                    val dy = btn.defaultY - clampedY
                    dx * dx + dy * dy
                }
                ?.takeIf { btn ->
                    val dx = btn.defaultX - clampedX
                    val dy = btn.defaultY - clampedY
                    (dx * dx + dy * dy) < (0.045f * 0.045f)
                } ?: RovVirtualButton.CUSTOM_COORD
        } else {
            RovVirtualButton.CUSTOM_COORD
        }
        updateActiveTrigger(side) {
            it.copy(
                heavyMappedButton = nearest,
                heavyNormX = if (nearest != RovVirtualButton.CUSTOM_COORD && snapCheck) nearest.defaultX else clampedX,
                heavyNormY = if (nearest != RovVirtualButton.CUSTOM_COORD && snapCheck) nearest.defaultY else clampedY
            )
        }
    }

    fun snapHeavyTriggerToButton(side: TriggerSide, button: RovVirtualButton) {
        updateActiveTrigger(side) {
            it.copy(
                heavyMappedButton = button,
                heavyNormX = button.defaultX,
                heavyNormY = button.defaultY
            )
        }
        deviceController.pulseTriggerHaptic(65, isRightTrigger = side == TriggerSide.RIGHT)
    }

    fun updateRecoilAssistStrength(side: TriggerSide, strength: Int) {
        updateActiveTrigger(side) { it.copy(recoilAssistStrength = strength.coerceIn(0, 10)) }
    }

    fun toggleFloatingAdjustment(side: TriggerSide, enabled: Boolean) {
        updateActiveTrigger(side) { it.copy(floatingAdjustment = enabled) }
    }

    fun updateMacroSteps(side: TriggerSide, steps: List<RovVirtualButton>) {
        val csv = steps
            .filter { it != RovVirtualButton.CUSTOM_COORD }
            .take(4)
            .joinToString(",") { it.name }
        updateActiveTrigger(side) { it.copy(macroStepsCsv = csv) }
    }

    fun updateSlideOffset(side: TriggerSide, dx: Float, dy: Float) {
        updateActiveTrigger(side) {
            it.copy(
                slideOffsetX = dx.coerceIn(-0.18f, 0.18f),
                slideOffsetY = dy.coerceIn(-0.18f, 0.18f)
            )
        }
    }

    fun applyHudCalibration(result: HudCalibrationResult) {
        val current = (uiState.value as? UiState.Ready)?.activeProfile ?: return
        fun resolveButtonCoords(btn: RovVirtualButton, fallbackX: Float, fallbackY: Float): Pair<Float, Float> {
            return when (btn) {
                RovVirtualButton.NORMAL_ATTACK -> result.normalAttackX to result.normalAttackY
                RovVirtualButton.SKILL_1 -> result.skill1X to result.skill1Y
                RovVirtualButton.SKILL_2 -> result.skill2X to result.skill2Y
                RovVirtualButton.ULTIMATE -> result.ultimateX to result.ultimateY
                RovVirtualButton.TALENT -> result.talentX to result.talentY
                RovVirtualButton.EQUIP_ACTIVE -> result.activeItemX to result.activeItemY
                RovVirtualButton.QUICK_BUY -> result.quickBuyX to result.quickBuyY
                else -> fallbackX to fallbackY
            }
        }
        val (lx, ly) = resolveButtonCoords(current.leftTrigger.mappedButton, current.leftTrigger.normX, current.leftTrigger.normY)
        val (lhx, lhy) = resolveButtonCoords(current.leftTrigger.heavyMappedButton, current.leftTrigger.heavyNormX, current.leftTrigger.heavyNormY)
        val (rx, ry) = resolveButtonCoords(current.rightTrigger.mappedButton, current.rightTrigger.normX, current.rightTrigger.normY)
        val (rhx, rhy) = resolveButtonCoords(current.rightTrigger.heavyMappedButton, current.rightTrigger.heavyNormX, current.rightTrigger.heavyNormY)

        val updated = current.copy(
            leftTrigger = current.leftTrigger.copy(normX = lx, normY = ly, heavyNormX = lhx, heavyNormY = lhy),
            rightTrigger = current.rightTrigger.copy(normX = rx, normY = ry, heavyNormX = rhx, heavyNormY = rhy)
        )
        viewModelScope.launch {
            repository.updateProfile(updated)
            deviceController.pulseTriggerHaptic(85, isRightTrigger = true, HapticWaveform.DOUBLE_TAP)
            _boostStatusMessage.value = "AI HUD Auto-Calibrated L1/R1 & Heavy zones from screenshot."
        }
    }

    fun applyCounterStrategy(rec: CounterStrategyRecommendation, role: RovHeroRole) {
        val current = (uiState.value as? UiState.Ready)?.activeProfile ?: return
        viewModelScope.launch {
            val newId = repository.createProfile(
                name = rec.strategySummary.ifBlank { "${rec.recommendedHero} Counter" },
                heroName = rec.recommendedHero,
                role = role,
                template = current.copy(
                    booster = current.booster.copy(performanceMode = rec.recommendedPerfMode),
                    leftTrigger = current.leftTrigger.copy(
                        mappedButton = rec.leftButton,
                        normX = rec.leftButton.defaultX,
                        normY = rec.leftButton.defaultY,
                        recoilAssistStrength = rec.recoilAssistStrength
                    ),
                    rightTrigger = current.rightTrigger.copy(
                        mappedButton = rec.rightButton,
                        normX = rec.rightButton.defaultX,
                        normY = rec.rightButton.defaultY,
                        pressType = if (rec.enableDualStage) TriggerPressType.LIGHT_HEAVY_PRESS else TriggerPressType.PRESS,
                        heavyMappedButton = rec.heavyRightButton,
                        heavyNormX = rec.heavyRightButton.defaultX,
                        heavyNormY = rec.heavyRightButton.defaultY,
                        recoilAssistStrength = rec.recoilAssistStrength
                    )
                )
            )
            repository.activateProfile(newId)
            deviceController.pulseTriggerHaptic(90, isRightTrigger = true, HapticWaveform.DOUBLE_TAP)
            _boostStatusMessage.value = "Created & activated AI Counter Loadout for ${rec.recommendedHero}."
        }
    }

    fun applyQuickBuySwapPreset(side: TriggerSide) {
        updateActiveTrigger(side) {
            it.copy(
                enabled = true,
                mappedButton = RovVirtualButton.QUICK_BUY,
                normX = RovVirtualButton.QUICK_BUY.defaultX,
                normY = RovVirtualButton.QUICK_BUY.defaultY,
                actionMode = TriggerActionMode.DUAL_COMBO,
                pressType = TriggerPressType.LIGHT_HEAVY_PRESS,
                heavyMappedButton = RovVirtualButton.EQUIP_ACTIVE,
                heavyNormX = RovVirtualButton.EQUIP_ACTIVE.defaultX,
                heavyNormY = RovVirtualButton.EQUIP_ACTIVE.defaultY,
                comboFollowUpButton = RovVirtualButton.EQUIP_ACTIVE,
                macroStepsCsv = "${RovVirtualButton.QUICK_BUY.name},${RovVirtualButton.EQUIP_ACTIVE.name}",
                comboDelayMs = 95,
                responseTimeMs = 1.0f
            )
        }
        deviceController.pulseTriggerHaptic(80, isRightTrigger = side == TriggerSide.RIGHT)
    }

    fun testFireTrigger(side: TriggerSide, isHeavyPress: Boolean = false) {
        val ready = uiState.value as? UiState.Ready ?: return
        val trigger = if (side == TriggerSide.LEFT) {
            ready.activeProfile.leftTrigger
        } else {
            ready.activeProfile.rightTrigger
        }
        if (!trigger.enabled) return

        val useHeavy = isHeavyPress && trigger.pressType == TriggerPressType.LIGHT_HEAVY_PRESS
        val targetBtn = if (useHeavy) trigger.heavyMappedButton else trigger.mappedButton
        val targetX = if (useHeavy) trigger.heavyNormX else trigger.normX
        val targetY = if (useHeavy) trigger.heavyNormY else trigger.normY

        val now = System.currentTimeMillis()
        deviceController.pulseTriggerHaptic(
            strengthPercent = if (useHeavy) (trigger.hapticStrength + 15).coerceAtMost(100) else trigger.hapticStrength,
            isRightTrigger = side == TriggerSide.RIGHT,
            waveform = if (useHeavy) HapticWaveform.HEAVY_THUMP else trigger.hapticWaveform
        )
        if (side == TriggerSide.LEFT) {
            if (useHeavy) _leftFollowUpPulseEpoch.value = now else _leftPulseEpoch.value = now
        } else {
            if (useHeavy) _rightFollowUpPulseEpoch.value = now else _rightPulseEpoch.value = now
        }

        sessionPressCounter++
        _telemetry.update { it.copy(sessionTriggerPresses = sessionPressCounter) }

        val macroSteps = trigger.parsedMacroSteps()
        val macroChainText = if (macroSteps.isNotEmpty()) {
            "${trigger.mappedButton.shortBadge} → " + macroSteps.joinToString(" → ") { it.shortBadge }
        } else {
            null
        }
        val slideText = if (trigger.mappingOperation == MappingPointOperation.SLIDE_AIM_OFFSET &&
            (kotlin.math.abs(trigger.slideOffsetX) > 0.01f || kotlin.math.abs(trigger.slideOffsetY) > 0.01f)
        ) {
            " • Slide(${"%.2f".format(trigger.slideOffsetX)},${"%.2f".format(trigger.slideOffsetY)})"
        } else {
            ""
        }

        val stageLabel = if (useHeavy) "HEAVY (${side.shortLabel.lowercase()}1)" else "LIGHT (${side.shortLabel}1)"
        val assistSuffix = if (trigger.mappingOperation == MappingPointOperation.RECOIL_AIM_ASSIST ||
            trigger.mappingOperation == MappingPointOperation.TAP_AND_AIM_ASSIST
        ) {
            " • AimAssist Lv.${trigger.recoilAssistStrength}"
        } else {
            ""
        }
        val comboText = when {
            useHeavy -> "$stageLabel Deep-Stage → ${targetBtn.shortBadge}$assistSuffix$slideText"
            macroChainText != null -> "Macro ${macroSteps.size + 1}-Step: $macroChainText$assistSuffix$slideText"
            trigger.actionMode == TriggerActionMode.DUAL_COMBO ->
                "${trigger.mappedButton.shortBadge} → (${trigger.comboDelayMs}ms) → ${trigger.comboFollowUpButton.shortBadge}$assistSuffix$slideText"
            assistSuffix.isNotEmpty() || slideText.isNotEmpty() -> "${trigger.mappingOperation.label}$assistSuffix$slideText"
            else -> null
        }

        val event = TriggerFireEvent(
            id = now + side.ordinal + if (useHeavy) 100L else 0L,
            side = side,
            targetLabel = "${targetBtn.displayName}${if (useHeavy) " [Heavy]" else ""}",
            actionMode = trigger.actionMode,
            normX = targetX,
            normY = targetY,
            latencyMs = trigger.responseTimeMs,
            timestampMs = now,
            comboSummary = comboText
        )
        _fireEvents.update { existing -> (listOf(event) + existing).take(6) }

        if (!useHeavy && macroSteps.isNotEmpty()) {
            viewModelScope.launch {
                macroSteps.forEach { _ ->
                    delay(trigger.comboDelayMs.toLong().coerceIn(30L, 260L))
                    deviceController.pulseTriggerHaptic(
                        strengthPercent = (trigger.hapticStrength * 0.78f).toInt(),
                        isRightTrigger = side == TriggerSide.RIGHT,
                        waveform = trigger.hapticWaveform
                    )
                    val followTime = System.currentTimeMillis()
                    if (side == TriggerSide.LEFT) {
                        _leftFollowUpPulseEpoch.value = followTime
                    } else {
                        _rightFollowUpPulseEpoch.value = followTime
                    }
                }
            }
        } else if (!useHeavy && trigger.actionMode == TriggerActionMode.DUAL_COMBO) {
            viewModelScope.launch {
                delay(trigger.comboDelayMs.toLong().coerceIn(30L, 260L))
                deviceController.pulseTriggerHaptic(
                    strengthPercent = (trigger.hapticStrength * 0.8f).toInt(),
                    isRightTrigger = side == TriggerSide.RIGHT,
                    waveform = trigger.hapticWaveform
                )
                val followTime = System.currentTimeMillis()
                if (side == TriggerSide.LEFT) {
                    _leftFollowUpPulseEpoch.value = followTime
                } else {
                    _rightFollowUpPulseEpoch.value = followTime
                }
            }
        }
    }

    fun handleHardwareVolumeKey(isVolumeUp: Boolean): Boolean {
        val ready = uiState.value as? UiState.Ready ?: return false
        if (!ready.activeProfile.booster.volumeKeysTestTriggers) return false
        testFireTrigger(if (isVolumeUp) TriggerSide.RIGHT else TriggerSide.LEFT)
        return true
    }

    fun activateProfile(profileId: Long) {
        viewModelScope.launch {
            repository.activateProfile(profileId)
            deviceController.pulseTriggerHaptic(70, isRightTrigger = false)
        }
    }

    fun createNewProfile(name: String, heroName: String, role: RovHeroRole) {
        val current = (uiState.value as? UiState.Ready)?.activeProfile
        viewModelScope.launch {
            repository.createProfile(
                name = name,
                heroName = heroName,
                role = role,
                template = current
            )
            deviceController.pulseTriggerHaptic(80, isRightTrigger = true)
        }
    }

    fun duplicateProfile(profile: RovProfile) {
        viewModelScope.launch {
            repository.duplicateProfile(profile)
            deviceController.pulseTriggerHaptic(65, isRightTrigger = true)
        }
    }

    fun exportProfileJsonText(profile: RovProfile): String = repository.exportProfileJson(profile)

    fun exportAllLoadoutsJson(): String {
        val profiles = (uiState.value as? UiState.Ready)?.profiles ?: emptyList()
        return repository.exportAllProfilesBundleJson(profiles)
    }

    fun exportProfileToClipboard(profile: RovProfile) {
        val json = repository.exportProfileJson(profile)
        deviceController.copyTextToClipboard("GT50 ROV Loadout", json)
        _boostStatusMessage.value = "Copied '${profile.name}' loadout code to clipboard."
    }

    fun importProfileFromCode(rawJson: String, onResult: (Boolean) -> Unit) {
        val fallback = (uiState.value as? UiState.Ready)?.activeProfile
        viewModelScope.launch {
            val res = repository.importProfileJson(rawJson, fallback)
            onResult(res.isSuccess)
            if (res.isSuccess) {
                deviceController.pulseTriggerHaptic(80, isRightTrigger = true)
            }
        }
    }

    fun deleteProfile(profileId: Long) {
        val profiles = (uiState.value as? UiState.Ready)?.profiles ?: return
        if (profiles.size <= 1) return
        val deletingActive = profiles.firstOrNull { it.id == profileId }?.isActive == true
        viewModelScope.launch {
            repository.deleteProfile(profileId)
            if (deletingActive) {
                profiles.firstOrNull { it.id != profileId }?.let { fallback ->
                    repository.activateProfile(fallback.id)
                }
            }
        }
    }

    suspend fun executeAgentSkill(skillName: String, args: Map<String, Any?>): AgentSkillResult {
        val ready = uiState.value as? UiState.Ready
            ?: return AgentSkillResult(
                success = false,
                summary = "Profile state still loading",
                payload = buildJsonObject {
                    put("success", false)
                    put("error", "App state is still initializing")
                }
            )

        val profile = ready.activeProfile

        return when (skillName) {
            AgentSkillId.TELEMETRY.toolName -> {
                val fresh = deviceController.readTelemetry(
                    region = profile.booster.serverRegion,
                    previousTelemetry = _telemetry.value,
                    measuredFpsOverride = latestMeasuredFps,
                    probeNetwork = true
                ).copy(sessionTriggerPresses = sessionPressCounter)
                _telemetry.value = fresh

                val summary = "${fresh.liveFps}/${profile.booster.performanceMode.fpsCap} FPS • CPU ${fresh.cpuTempC.roundToInt()}°C • RAM ${fresh.availableRamMb}MB free • Ping ${fresh.measuredPingMs}ms"
                AgentSkillResult(
                    success = true,
                    summary = summary,
                    payload = buildJsonObject {
                        put("success", true)
                        put("liveFps", fresh.liveFps)
                        put("targetFpsCap", profile.booster.performanceMode.fpsCap)
                        put("performanceMode", profile.booster.performanceMode.name)
                        put("cpuTempC", fresh.cpuTempC.toDouble())
                        put("gpuTempC", fresh.gpuTempC.toDouble())
                        put("batteryTempC", fresh.batteryTempC.toDouble())
                        put("batteryPercent", fresh.batteryPercent)
                        put("availableRamMb", fresh.availableRamMb)
                        put("totalRamMb", fresh.totalRamMb)
                        put("pingMs", fresh.measuredPingMs)
                        put("jitterMs", fresh.jitterMs)
                        put("readinessScore", fresh.readinessScore)
                        put("dndActive", fresh.systemDndActive)
                        put("dndPolicyGranted", fresh.dndPolicyGranted)
                        put("activeProfile", profile.name)
                        put("heroName", profile.heroName)
                        put("leftButton", profile.leftTrigger.mappedButton.name)
                        put("rightButton", profile.rightTrigger.mappedButton.name)
                    }
                )
            }

            AgentSkillId.BOOST_OPTIMIZE.toolName -> {
                val mode = parseEnumArg(args["performanceMode"], profile.booster.performanceMode)
                val dnd = parseEnumArg(args["dndLevel"], profile.booster.dndLevel)
                val clearCache = (args["clearCacheAndRam"] as? Boolean) ?: true
                val liquidCool = (args["liquidCooling"] as? Boolean) ?: profile.booster.liquidCoolingEnabled
                val bypassCharge = (args["bypassCharging"] as? Boolean) ?: profile.booster.bypassCharging

                val updatedProfile = profile.copy(
                    booster = profile.booster.copy(
                        performanceMode = mode,
                        dndEnabled = dnd != DndLevel.OFF,
                        dndLevel = dnd,
                        liquidCoolingEnabled = liquidCool,
                        bypassCharging = bypassCharge,
                        autoClearRam = clearCache
                    )
                )
                repository.updateProfile(updatedProfile)

                val (suspendedCount, reclaimedMb) = if (clearCache) {
                    deviceController.trimBackgroundProcesses()
                } else {
                    0 to 0L
                }
                val dndApplied = if (dnd != DndLevel.OFF) {
                    deviceController.applySystemDnd(true, dnd)
                } else {
                    deviceController.applySystemDnd(false, DndLevel.OFF)
                }
                val fresh = deviceController.readTelemetry(
                    region = updatedProfile.booster.serverRegion,
                    previousTelemetry = _telemetry.value.copy(
                        lastBoostSweepTimeMs = System.currentTimeMillis(),
                        suspendedProcessCount = suspendedCount,
                        lastRamClearedMb = reclaimedMb
                    ),
                    measuredFpsOverride = latestMeasuredFps,
                    probeNetwork = true
                )
                _telemetry.value = fresh
                deviceController.pulseTriggerHaptic(85, isRightTrigger = true, HapticWaveform.DOUBLE_TAP)
                val summary = "${mode.label} (${mode.fpsCap}FPS) • Cleared $suspendedCount tasks (+${reclaimedMb}MB) • DND ${dnd.label}"
                _boostStatusMessage.value = "AI Agent Boost: $summary"

                AgentSkillResult(
                    success = true,
                    summary = summary,
                    payload = buildJsonObject {
                        put("success", true)
                        put("performanceMode", mode.name)
                        put("fpsCap", mode.fpsCap)
                        put("touchHz", mode.touchSamplingHz)
                        put("tasksCleared", suspendedCount)
                        put("reclaimedMb", reclaimedMb)
                        put("systemDndApplied", dndApplied)
                        put("pingMs", fresh.measuredPingMs)
                        put("readinessScore", fresh.readinessScore)
                    }
                )
            }

            AgentSkillId.MAP_TRIGGER.toolName -> {
                val side = parseEnumArg(args["side"], TriggerSide.RIGHT)
                val btn = parseEnumArg(args["button"], RovVirtualButton.NORMAL_ATTACK)
                val currentTrigger = if (side == TriggerSide.LEFT) profile.leftTrigger else profile.rightTrigger
                val mode = parseEnumArg(args["actionMode"], currentTrigger.actionMode)
                val pressType = parseEnumArg(args["pressType"], currentTrigger.pressType)
                val heavyBtn = parseEnumArg(args["heavyButton"], currentTrigger.heavyMappedButton)
                val recoil = ((args["recoilAssistStrength"] as? Number)?.toInt() ?: currentTrigger.recoilAssistStrength).coerceIn(0, 10)
                val rapidCps = ((args["rapidCps"] as? Number)?.toInt() ?: currentTrigger.rapidCps).coerceIn(4, 20)
                val nx = ((args["normX"] as? Number)?.toFloat() ?: btn.defaultX).coerceIn(0.05f, 0.95f)
                val ny = ((args["normY"] as? Number)?.toFloat() ?: btn.defaultY).coerceIn(0.08f, 0.92f)

                val mapped = currentTrigger.copy(
                    enabled = true,
                    mappedButton = btn,
                    normX = nx,
                    normY = ny,
                    actionMode = mode,
                    pressType = pressType,
                    heavyMappedButton = heavyBtn,
                    heavyNormX = heavyBtn.defaultX,
                    heavyNormY = heavyBtn.defaultY,
                    recoilAssistStrength = recoil,
                    rapidCps = rapidCps,
                    mappingOperation = if (recoil > 0 && currentTrigger.mappingOperation == MappingPointOperation.TAP_CAST) {
                        MappingPointOperation.TAP_AND_AIM_ASSIST
                    } else {
                        currentTrigger.mappingOperation
                    }
                )
                val updated = if (side == TriggerSide.LEFT) {
                    profile.copy(leftTrigger = mapped)
                } else {
                    profile.copy(rightTrigger = mapped)
                }
                repository.updateProfile(updated)
                deviceController.pulseTriggerHaptic(70, isRightTrigger = side == TriggerSide.RIGHT)
                val summary = "${side.shortLabel}1 → ${btn.shortBadge} (${mode.shortCode}, ${pressType.label}, Assist $recoil)"
                _boostStatusMessage.value = "AI Agent Mapped: $summary"

                AgentSkillResult(
                    success = true,
                    summary = summary,
                    payload = buildJsonObject {
                        put("success", true)
                        put("side", side.name)
                        put("mappedButton", btn.name)
                        put("normX", nx.toDouble())
                        put("normY", ny.toDouble())
                        put("actionMode", mode.name)
                        put("pressType", pressType.name)
                        put("heavyButton", heavyBtn.name)
                        put("recoilAssistStrength", recoil)
                    }
                )
            }

            AgentSkillId.PROGRAM_MACRO.toolName -> {
                val side = parseEnumArg(args["side"], TriggerSide.RIGHT)
                val rawCsv = (args["macroStepsCsv"] as? String).orEmpty()
                val validSteps = rawCsv.split(",")
                    .mapNotNull { tok ->
                        RovVirtualButton.entries.firstOrNull {
                            it.name == tok.trim().uppercase() && it != RovVirtualButton.CUSTOM_COORD
                        }
                    }
                    .take(4)
                val delayMs = ((args["comboDelayMs"] as? Number)?.toInt() ?: 85).coerceIn(30, 250)
                val slideX = ((args["slideOffsetX"] as? Number)?.toFloat() ?: 0f).coerceIn(-0.18f, 0.18f)
                val slideY = ((args["slideOffsetY"] as? Number)?.toFloat() ?: 0f).coerceIn(-0.18f, 0.18f)

                val currentTrigger = if (side == TriggerSide.LEFT) profile.leftTrigger else profile.rightTrigger
                val updatedTrigger = currentTrigger.copy(
                    macroStepsCsv = validSteps.joinToString(",") { it.name },
                    comboDelayMs = delayMs,
                    slideOffsetX = slideX,
                    slideOffsetY = slideY,
                    actionMode = if (validSteps.isNotEmpty()) TriggerActionMode.DUAL_COMBO else currentTrigger.actionMode
                )
                val updated = if (side == TriggerSide.LEFT) {
                    profile.copy(leftTrigger = updatedTrigger)
                } else {
                    profile.copy(rightTrigger = updatedTrigger)
                }
                repository.updateProfile(updated)
                val summary = if (validSteps.isNotEmpty()) {
                    "${side.shortLabel}1 Macro: ${validSteps.joinToString("→") { it.shortBadge }} (${delayMs}ms)"
                } else {
                    "${side.shortLabel}1 Macro cleared • Slide(${"%.2f".format(slideX)},${"%.2f".format(slideY)})"
                }

                AgentSkillResult(
                    success = true,
                    summary = summary,
                    payload = buildJsonObject {
                        put("success", true)
                        put("side", side.name)
                        put("macroSteps", updatedTrigger.macroStepsCsv)
                        put("comboDelayMs", delayMs)
                        put("slideOffsetX", slideX.toDouble())
                        put("slideOffsetY", slideY.toDouble())
                    }
                )
            }

            AgentSkillId.SWITCH_PROFILE.toolName -> {
                val action = (args["action"] as? String)?.uppercase() ?: "ACTIVATE_EXISTING"
                val nameQuery = (args["profileName"] as? String).orEmpty().trim()
                val heroQuery = (args["heroName"] as? String).orEmpty().trim()
                val role = parseEnumArg(args["role"], profile.role)

                if (action == "CREATE_NEW") {
                    val createdName = nameQuery.ifBlank {
                        if (heroQuery.isNotBlank()) "$heroQuery Pro Setup" else "AI Tactical Loadout"
                    }
                    val createdHero = heroQuery.ifBlank { profile.heroName }
                    val newId = repository.createProfile(
                        name = createdName,
                        heroName = createdHero,
                        role = role,
                        template = profile
                    )
                    repository.activateProfile(newId)
                    val summary = "Created & activated '$createdName' ($createdHero)"
                    AgentSkillResult(
                        success = true,
                        summary = summary,
                        payload = buildJsonObject {
                            put("success", true)
                            put("action", "CREATE_NEW")
                            put("profileId", newId)
                            put("profileName", createdName)
                            put("heroName", createdHero)
                            put("role", role.name)
                        }
                    )
                } else {
                    val match = ready.profiles.firstOrNull { candidate ->
                        (nameQuery.isNotBlank() && candidate.name.contains(nameQuery, ignoreCase = true)) ||
                            (heroQuery.isNotBlank() && candidate.heroName.contains(heroQuery, ignoreCase = true))
                    }
                    if (match != null) {
                        repository.activateProfile(match.id)
                        val summary = "Switched to '${match.name}' (${match.heroName})"
                        AgentSkillResult(
                            success = true,
                            summary = summary,
                            payload = buildJsonObject {
                                put("success", true)
                                put("action", "ACTIVATE_EXISTING")
                                put("profileId", match.id)
                                put("profileName", match.name)
                                put("heroName", match.heroName)
                            }
                        )
                    } else {
                        AgentSkillResult(
                            success = false,
                            summary = "No existing loadout matched '$nameQuery $heroQuery'",
                            payload = buildJsonObject {
                                put("success", false)
                                put("availableProfiles", ready.profiles.joinToString(", ") { "${it.name} (${it.heroName})" })
                            }
                        )
                    }
                }
            }

            AgentSkillId.CUSTOMIZE_HUD.toolName -> {
                val accent = parseEnumArg(args["accentTheme"], profile.booster.accentTheme)
                val shape = parseEnumArg(args["shapeStyle"], profile.booster.shapeStyle)
                val opacity = ((args["overlayOpacity"] as? Number)?.toFloat() ?: profile.booster.overlayOpacity).coerceIn(0.35f, 1.0f)
                val ign = (args["commanderIgn"] as? String)?.trim()?.take(24)?.takeIf { it.isNotEmpty() } ?: profile.booster.commanderIgn
                val thai = (args["thaiMode"] as? Boolean) ?: profile.booster.thaiMode

                val updated = profile.copy(
                    booster = profile.booster.copy(
                        accentTheme = accent,
                        shapeStyle = shape,
                        overlayOpacity = opacity,
                        commanderIgn = ign,
                        thaiMode = thai
                    )
                )
                repository.updateProfile(updated)
                deviceController.pulseTriggerHaptic(60, isRightTrigger = false, HapticWaveform.DOUBLE_TAP)
                val summary = "Theme ${accent.label} • ${shape.label} • Opacity ${(opacity * 100).roundToInt()}%"
                AgentSkillResult(
                    success = true,
                    summary = summary,
                    payload = buildJsonObject {
                        put("success", true)
                        put("accentTheme", accent.name)
                        put("shapeStyle", shape.name)
                        put("overlayOpacity", opacity.toDouble())
                        put("commanderIgn", ign)
                        put("thaiMode", thai)
                    }
                )
            }

            AgentSkillId.PROBE_NETWORK.toolName -> {
                val region = parseEnumArg(args["serverRegion"], profile.booster.serverRegion)
                val netMode = parseEnumArg(args["networkMode"], profile.booster.networkMode)
                val dns = (args["dnsOptimizer"] as? Boolean) ?: profile.booster.dnsOptimizerEnabled

                repository.updateProfile(
                    profile.copy(
                        booster = profile.booster.copy(
                            networkPriorityEnabled = true,
                            serverRegion = region,
                            networkMode = netMode,
                            dnsOptimizerEnabled = dns
                        )
                    )
                )
                val fresh = deviceController.readTelemetry(
                    region = region,
                    previousTelemetry = _telemetry.value.copy(pingHistory = emptyList()),
                    measuredFpsOverride = latestMeasuredFps,
                    probeNetwork = true
                )
                _telemetry.value = fresh
                val summary = "${region.label} • ${netMode.label} • Ping ${fresh.measuredPingMs}ms (Jitter ${fresh.jitterMs}ms)"
                AgentSkillResult(
                    success = true,
                    summary = summary,
                    payload = buildJsonObject {
                        put("success", true)
                        put("region", region.name)
                        put("networkMode", netMode.name)
                        put("dnsOptimizer", dns)
                        put("pingMs", fresh.measuredPingMs)
                        put("jitterMs", fresh.jitterMs)
                        put("transport", fresh.networkTransport)
                    }
                )
            }

            AgentSkillId.TEST_HAPTIC.toolName -> {
                val side = parseEnumArg(args["side"], TriggerSide.RIGHT)
                val heavy = (args["heavyStage"] as? Boolean) ?: false
                testFireTrigger(side, heavy)
                val summary = "Fired ${side.shortLabel}1 ${if (heavy) "Heavy" else "Light"} haptic + coordinate pulse"
                AgentSkillResult(
                    success = true,
                    summary = summary,
                    payload = buildJsonObject {
                        put("success", true)
                        put("side", side.name)
                        put("heavyStage", heavy)
                    }
                )
            }

            else -> AgentSkillResult(
                success = false,
                summary = "Unknown skill: $skillName",
                payload = buildJsonObject {
                    put("success", false)
                    put("error", "Unknown skill name '$skillName'")
                }
            )
        }
    }

    private inline fun <reified T : Enum<T>> parseEnumArg(raw: Any?, fallback: T): T {
        val text = (raw as? String)?.trim()?.uppercase() ?: return fallback
        return enumValues<T>().firstOrNull { it.name == text } ?: fallback
    }
}
