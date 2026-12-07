package com.example.model

enum class GtAccentTheme(
    val label: String,
    val tag: String
) {
    CYBER_NITRO("Cyber Nitro", "Cyan / Orange"),
    IMPERIAL_GOLD("Imperial Gold", "Gold / Obsidian"),
    PHANTOM_CRIMSON("Phantom Red", "Crimson / Ice"),
    VENOM_EMERALD("Venom Pulse", "Emerald / Volt")
}

enum class GtShapeStyle(
    val label: String,
    val cardRadiusDp: Int
) {
    SHARP_TACTICAL("Tactical Sharp", 10),
    CYBER_ROUNDED("Cyber Rounded", 20),
    SOFT_ARENA("Arena Pill", 28)
}

enum class HapticWaveform(
    val label: String,
    val summary: String,
    val timingsMs: LongArray,
    val amplitudes: IntArray
) {
    CRISP_MECH(
        label = "Mech Click",
        summary = "Sharp single mechanical switch snap",
        timingsMs = longArrayOf(0, 18),
        amplitudes = intArrayOf(0, 230)
    ),
    DOUBLE_TAP(
        label = "Double Pulse",
        summary = "Dual-impulse confirmation for combo chains",
        timingsMs = longArrayOf(0, 14, 28, 18),
        amplitudes = intArrayOf(0, 190, 0, 255)
    ),
    HEAVY_THUMP(
        label = "Heavy Impact",
        summary = "Deep low-end kick for Ultimates & Flicker",
        timingsMs = longArrayOf(0, 32),
        amplitudes = intArrayOf(0, 255)
    ),
    MICRO_TAP(
        label = "Zero Micro",
        summary = "Ultra-light 10ms pulse for high-CPS burst",
        timingsMs = longArrayOf(0, 10),
        amplitudes = intArrayOf(0, 160)
    )
}

enum class PerformanceMode(
    val label: String,
    val fpsCap: Int,
    val touchSamplingHz: Int,
    val powerTag: String,
    val description: String
) {
    ECO(
        label = "Eco Saver",
        fpsCap = 60,
        touchSamplingHz = 240,
        powerTag = "60 FPS • Cool",
        description = "Extends match endurance with conservative thermal limits."
    ),
    BALANCED(
        label = "Balanced",
        fpsCap = 90,
        touchSamplingHz = 480,
        powerTag = "90 FPS • Adaptive",
        description = "Smart frame pacing for casual ROV matches."
    ),
    GT_TURBO(
        label = "GT Turbo",
        fpsCap = 120,
        touchSamplingHz = 720,
        powerTag = "120 FPS • Overdrive",
        description = "Locks high GPU clocks and 720Hz touch response."
    ),
    ESPORTS_PRO(
        label = "Esports Max",
        fpsCap = 144,
        touchSamplingHz = 1000,
        powerTag = "144 FPS • 1000Hz",
        description = "Peak GT 50 Pro competitive pipeline with zero frame throttle."
    )
}

enum class NetworkMode(
    val label: String,
    val summary: String
) {
    STANDARD("Standard", "Default OS packet routing"),
    LOW_LATENCY("Low Latency", "Prioritizes UDP game traffic & QoS"),
    DUAL_CHANNEL_PRO("Dual-Channel Boost", "Wi-Fi + 5G packet redundancy for 0% spike")
}

enum class RovServerRegion(
    val label: String,
    val host: String,
    val port: Int
) {
    SEA_TH("SEA / TH", "1.1.1.1", 443),
    SG_HUB("SG Direct", "8.8.8.8", 443),
    TW_ARENA("TW / HK", "1.0.0.1", 443),
    JP_CORE("JP Low-Hop", "9.9.9.9", 443)
}

enum class DndLevel(
    val label: String,
    val summary: String
) {
    OFF("Off", "All notifications & banners allowed"),
    CALLS_SILENCED("Match Focus", "Silences banners; lets starred contacts ring"),
    TOTAL_LOCKDOWN("Ranked Lockdown", "Blocks all heads-up alerts, calls & gestures")
}

enum class SuspensionLevel(
    val label: String,
    val summary: String
) {
    SMART_TRIM("Smart Cache Trim", "Suspends idle social & sync tasks"),
    STRICT_ESPORTS("Strict Esports Freeze", "Freezes all non-essential background apps for max RAM")
}

enum class VoicePreset(val label: String) {
    ORIGINAL("Studio Clear"),
    ESPORTS_COMMS("Esports Mic"),
    CYBER_MECH("Cyber Mech"),
    COMMANDER("Deep Titan")
}

enum class TriggerSide(val shortLabel: String, val fullLabel: String) {
    LEFT("L", "Left Shoulder (L1)"),
    RIGHT("R", "Right Shoulder (R1)")
}

enum class TriggerActionMode(
    val label: String,
    val shortCode: String,
    val description: String
) {
    SINGLE_TAP("Single Tap", "TAP", "Instant 1:1 press on mapped ROV coordinate zone"),
    RAPID_BURST("Rapid Burst", "BURST", "Multi-tap auto-fire while shoulder trigger is held"),
    HOLD_AIM("Hold & Aim", "AIM", "Presses & holds skill pad so thumb/gyro can aim direction"),
    DUAL_COMBO("Combo Chain", "CHAIN", "Executes mapped Skill 1 -> timed Delay -> Follow-up Skill")
}

enum class TriggerCurve(
    val label: String,
    val summary: String
) {
    LINEAR("Linear", "Uniform 1:1 actuation across press travel"),
    HAIR_TRIGGER("Hair Trigger", "Ultra-early digital snap at minimal finger force"),
    EXPONENTIAL("Pro Curve", "Controlled initial travel with sharp peak actuation")
}

enum class TriggerPressType(
    val label: String,
    val summary: String
) {
    PRESS("Press", "Single-stage instant press actuation"),
    LIGHT_HEAVY_PRESS("Light/Heavy Press", "Dual-stage: Light tap fires primary L/R, deep press fires secondary l/r")
}

enum class MappingPointOperation(
    val label: String,
    val shortBadge: String,
    val summary: String
) {
    TAP_CAST("Single Tap", "TAP", "Direct coordinate tap on target RoV skill"),
    RAPID_FIRE("Auto Click Burst", "AUTO", "Sustained rapid multi-tap while shoulder key is held"),
    SLIDE_AIM_OFFSET("Slide & Aim", "AIM", "Directional skill-shot drag vector on release"),
    RECOIL_AIM_ASSIST("Recoil Control Assist", "ASSIST", "Stabilizes micro camera/aim drift (0-10 strength)"),
    TAP_AND_AIM_ASSIST("Tap + Recoil Assist", "TAP+AIM", "Fires mapped skill while applying active aim stabilization")
}

enum class RovVirtualButton(
    val displayName: String,
    val shortBadge: String,
    val defaultX: Float,
    val defaultY: Float
) {
    NORMAL_ATTACK("Normal Attack", "ATK", 0.90f, 0.80f),
    SKILL_1("Skill 1", "S1", 0.76f, 0.77f),
    SKILL_2("Skill 2", "S2", 0.82f, 0.56f),
    ULTIMATE("Ultimate", "ULT", 0.91f, 0.40f),
    TALENT("Flicker / Talent", "TAL", 0.67f, 0.84f),
    EQUIP_ACTIVE("Active Item", "ACT", 0.62f, 0.64f),
    RECALL("Recall", "REC", 0.53f, 0.86f),
    QUICK_BUY("Quick Buy", "BUY", 0.11f, 0.44f),
    MINIMAP_PING("Map Ping", "PING", 0.14f, 0.22f),
    CUSTOM_COORD("Custom Zone", "XY", 0.50f, 0.50f)
}

enum class RovHeroRole(val label: String) {
    MARKSMAN("Marksman"),
    ASSASSIN("Assassin"),
    MAGE("Mage"),
    FIGHTER("Fighter"),
    ROAM("Roam")
}

data class TriggerCoordinatePoint(
    val normX: Float,
    val normY: Float,
    val radiusDp: Int,
    val targetButton: RovVirtualButton
) {
    fun toScreenPixels(widthPx: Int, heightPx: Int): Pair<Float, Float> {
        val safeW = widthPx.coerceAtLeast(1)
        val safeH = heightPx.coerceAtLeast(1)
        return (normX.coerceIn(0.05f, 0.95f) * safeW) to (normY.coerceIn(0.08f, 0.92f) * safeH)
    }
}

data class TriggerConfig(
    val side: TriggerSide,
    val enabled: Boolean = true,
    val mappedButton: RovVirtualButton,
    val normX: Float,
    val normY: Float,
    val zoneRadiusDp: Int = 28,
    val actionMode: TriggerActionMode = TriggerActionMode.SINGLE_TAP,
    val sensitivity: Int = 8,
    val responseTimeMs: Float = 1.5f,
    val rapidCps: Int = 10,
    val hapticStrength: Int = 85,
    val hapticWaveform: HapticWaveform = HapticWaveform.CRISP_MECH,
    val triggerCurve: TriggerCurve = TriggerCurve.HAIR_TRIGGER,
    val deadzonePct: Int = 6,
    val comboFollowUpButton: RovVirtualButton = RovVirtualButton.ULTIMATE,
    val comboDelayMs: Int = 90,
    val gyroAimAssist: Int = 55,
    val pressType: TriggerPressType = TriggerPressType.PRESS,
    val mappingOperation: MappingPointOperation = MappingPointOperation.TAP_CAST,
    val heavyMappedButton: RovVirtualButton = RovVirtualButton.SKILL_2,
    val heavyNormX: Float = RovVirtualButton.SKILL_2.defaultX,
    val heavyNormY: Float = RovVirtualButton.SKILL_2.defaultY,
    val recoilAssistStrength: Int = 5,
    val floatingAdjustment: Boolean = true,
    val macroStepsCsv: String = "",
    val slideOffsetX: Float = 0f,
    val slideOffsetY: Float = 0f
) {
    fun primaryCoordinatePoint(): TriggerCoordinatePoint = TriggerCoordinatePoint(
        normX = normX.coerceIn(0.05f, 0.95f),
        normY = normY.coerceIn(0.08f, 0.92f),
        radiusDp = zoneRadiusDp.coerceIn(18, 46),
        targetButton = mappedButton
    )

    fun heavyCoordinatePoint(): TriggerCoordinatePoint = TriggerCoordinatePoint(
        normX = heavyNormX.coerceIn(0.05f, 0.95f),
        normY = heavyNormY.coerceIn(0.08f, 0.92f),
        radiusDp = zoneRadiusDp.coerceIn(18, 46),
        targetButton = heavyMappedButton
    )

    fun parsedMacroSteps(): List<RovVirtualButton> {
        if (macroStepsCsv.isBlank()) return emptyList()
        return macroStepsCsv.split(",")
            .mapNotNull { token ->
                val clean = token.trim()
                RovVirtualButton.entries.firstOrNull { it.name == clean && it != RovVirtualButton.CUSTOM_COORD }
            }
            .take(4)
    }
}

data class BoosterSettings(
    val performanceMode: PerformanceMode = PerformanceMode.GT_TURBO,
    val frameStabilization: Boolean = true,
    val thermalManagementEnabled: Boolean = true,
    val thermalCeilingC: Int = 42,
    val backgroundSuspensionEnabled: Boolean = true,
    val autoClearRam: Boolean = true,
    val suspensionLevel: SuspensionLevel = SuspensionLevel.STRICT_ESPORTS,
    val networkPriorityEnabled: Boolean = true,
    val networkMode: NetworkMode = NetworkMode.DUAL_CHANNEL_PRO,
    val serverRegion: RovServerRegion = RovServerRegion.SEA_TH,
    val dnsOptimizerEnabled: Boolean = true,
    val dndEnabled: Boolean = true,
    val dndLevel: DndLevel = DndLevel.TOTAL_LOCKDOWN,
    val bypassCharging: Boolean = true,
    val mistouchGuard: Boolean = true,
    val spatialGameAudio: Boolean = true,
    val volumeKeysTestTriggers: Boolean = true,
    val brightnessLockEnabled: Boolean = true,
    val voicePreset: VoicePreset = VoicePreset.ESPORTS_COMMS,
    val accentTheme: GtAccentTheme = GtAccentTheme.CYBER_NITRO,
    val commanderIgn: String = "Commander",
    val thaiMode: Boolean = false,
    val overlayOpacity: Float = 0.85f,
    val overlayGridSnap: Boolean = true,
    val liquidCoolingEnabled: Boolean = true,
    val eyeCareGaming: Boolean = false,
    val imageStabilization: Boolean = true,
    val graphicOptimization: Boolean = true,
    val swipeToSwitchStrategy: Boolean = true,
    val shapeStyle: GtShapeStyle = GtShapeStyle.CYBER_ROUNDED
)

data class RovProfile(
    val id: Long = 0L,
    val name: String,
    val heroName: String,
    val role: RovHeroRole,
    val isActive: Boolean,
    val booster: BoosterSettings,
    val leftTrigger: TriggerConfig,
    val rightTrigger: TriggerConfig,
    val updatedAt: Long = System.currentTimeMillis()
)

data class TriggerFireEvent(
    val id: Long,
    val side: TriggerSide,
    val targetLabel: String,
    val actionMode: TriggerActionMode,
    val normX: Float,
    val normY: Float,
    val latencyMs: Float,
    val timestampMs: Long,
    val comboSummary: String? = null
)

data class DeviceTelemetry(
    val batteryPercent: Int = 86,
    val batteryTempC: Float = 33.4f,
    val cpuTempC: Float = 41.2f,
    val gpuTempC: Float = 39.6f,
    val cpuTempHistory: List<Float> = listOf(40.1f, 40.8f, 41.2f, 40.9f, 41.4f, 41.2f),
    val gpuTempHistory: List<Float> = listOf(38.5f, 39.1f, 39.4f, 39.2f, 39.8f, 39.6f),
    val isCharging: Boolean = false,
    val availableRamMb: Long = 6420L,
    val totalRamMb: Long = 12288L,
    val lastRamClearedMb: Long = 0L,
    val refreshRateHz: Int = 120,
    val liveFps: Int = 120,
    val fpsHistory: List<Int> = listOf(119, 120, 120, 118, 120, 120),
    val networkTransport: String = "Wi-Fi 6",
    val linkDownMbps: Int = 420,
    val measuredPingMs: Int = 18,
    val jitterMs: Int = 2,
    val pingHistory: List<Int> = listOf(19, 18, 21, 17, 18, 16, 19, 18),
    val dndPolicyGranted: Boolean = false,
    val systemDndActive: Boolean = false,
    val lastBoostSweepTimeMs: Long = 0L,
    val suspendedProcessCount: Int = 0,
    val rovInstalled: Boolean = false,
    val readinessScore: Int = 92,
    val sessionTriggerPresses: Int = 0
)
