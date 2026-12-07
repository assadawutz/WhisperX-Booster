package com.example.data

import com.example.model.BoosterSettings
import com.example.model.DndLevel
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
import com.example.model.TriggerPressType
import com.example.model.TriggerSide
import com.example.model.VoicePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class BoosterRepository(private val profileDao: ProfileDao) {

    val allProfiles: Flow<List<RovProfile>> =
        profileDao.observeAllProfiles().map { list -> list.map { it.toDomain() } }

    val activeProfile: Flow<RovProfile?> =
        profileDao.observeActiveProfile().map { it?.toDomain() }

    suspend fun ensureDefaultProfiles() {
        if (profileDao.getProfileCount() == 0) {
            defaultProfiles().forEach { profile ->
                profileDao.insertProfile(profile.toEntity())
            }
        }
    }

    suspend fun updateProfile(profile: RovProfile) {
        profileDao.updateProfile(profile.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    suspend fun createProfile(
        name: String,
        heroName: String,
        role: RovHeroRole,
        template: RovProfile?
    ): Long {
        val base = template ?: defaultProfiles().first()
        val newEntity = base.copy(
            id = 0L,
            name = name.trim().ifEmpty { "Custom ROV Setup" },
            heroName = heroName.trim().ifEmpty { "Custom Hero" },
            role = role,
            isActive = false,
            updatedAt = System.currentTimeMillis()
        ).toEntity()
        val insertedId = profileDao.insertProfile(newEntity)
        profileDao.switchActiveProfile(insertedId)
        return insertedId
    }

    suspend fun duplicateProfile(source: RovProfile): Long {
        val copyEntity = source.copy(
            id = 0L,
            name = "${source.name} Copy",
            isActive = false,
            updatedAt = System.currentTimeMillis()
        ).toEntity()
        val insertedId = profileDao.insertProfile(copyEntity)
        profileDao.switchActiveProfile(insertedId)
        return insertedId
    }

    suspend fun activateProfile(id: Long) {
        profileDao.switchActiveProfile(id)
    }

    suspend fun deleteProfile(id: Long) {
        profileDao.deleteById(id)
    }

    fun exportProfileJson(profile: RovProfile): String {
        val json = JSONObject()
        json.put("name", profile.name)
        json.put("heroName", profile.heroName)
        json.put("role", profile.role.name)
        json.put("perfMode", profile.booster.performanceMode.name)
        json.put("frameStab", profile.booster.frameStabilization)
        json.put("thermalCap", profile.booster.thermalCeilingC)
        json.put("netMode", profile.booster.networkMode.name)
        json.put("dndLevel", profile.booster.dndLevel.name)
        json.put("autoClearRam", profile.booster.autoClearRam)
        json.put("overlayOpacity", profile.booster.overlayOpacity.toDouble())
        json.put("overlayGridSnap", profile.booster.overlayGridSnap)
        json.put("liquidCooling", profile.booster.liquidCoolingEnabled)
        json.put("eyeCare", profile.booster.eyeCareGaming)
        json.put("imgStab", profile.booster.imageStabilization)
        json.put("gfxOpt", profile.booster.graphicOptimization)
        json.put("shapeStyle", profile.booster.shapeStyle.name)
        json.put("lBtn", profile.leftTrigger.mappedButton.name)
        json.put("lX", profile.leftTrigger.normX.toDouble())
        json.put("lY", profile.leftTrigger.normY.toDouble())
        json.put("lMode", profile.leftTrigger.actionMode.name)
        json.put("lResp", profile.leftTrigger.responseTimeMs.toDouble())
        json.put("lFollow", profile.leftTrigger.comboFollowUpButton.name)
        json.put("lPress", profile.leftTrigger.pressType.name)
        json.put("lOp", profile.leftTrigger.mappingOperation.name)
        json.put("lRecoil", profile.leftTrigger.recoilAssistStrength)
        json.put("lMacro", profile.leftTrigger.macroStepsCsv)
        json.put("lSlideX", profile.leftTrigger.slideOffsetX.toDouble())
        json.put("lSlideY", profile.leftTrigger.slideOffsetY.toDouble())
        json.put("lHeavyBtn", profile.leftTrigger.heavyMappedButton.name)
        json.put("lHeavyX", profile.leftTrigger.heavyNormX.toDouble())
        json.put("lHeavyY", profile.leftTrigger.heavyNormY.toDouble())
        json.put("rBtn", profile.rightTrigger.mappedButton.name)
        json.put("rX", profile.rightTrigger.normX.toDouble())
        json.put("rY", profile.rightTrigger.normY.toDouble())
        json.put("rMode", profile.rightTrigger.actionMode.name)
        json.put("rResp", profile.rightTrigger.responseTimeMs.toDouble())
        json.put("rFollow", profile.rightTrigger.comboFollowUpButton.name)
        json.put("rPress", profile.rightTrigger.pressType.name)
        json.put("rOp", profile.rightTrigger.mappingOperation.name)
        json.put("rRecoil", profile.rightTrigger.recoilAssistStrength)
        json.put("rMacro", profile.rightTrigger.macroStepsCsv)
        json.put("rSlideX", profile.rightTrigger.slideOffsetX.toDouble())
        json.put("rSlideY", profile.rightTrigger.slideOffsetY.toDouble())
        json.put("rHeavyBtn", profile.rightTrigger.heavyMappedButton.name)
        json.put("rHeavyX", profile.rightTrigger.heavyNormX.toDouble())
        json.put("rHeavyY", profile.rightTrigger.heavyNormY.toDouble())
        return json.toString()
    }

    fun exportAllProfilesBundleJson(profiles: List<RovProfile>): String {
        val root = JSONObject()
        root.put("device", "GT 50 Pro")
        root.put("schema_version", 2)
        root.put("exported_at", System.currentTimeMillis())
        val arr = JSONArray()
        profiles.forEach { profile ->
            arr.put(JSONObject(exportProfileJson(profile)))
        }
        root.put("loadouts", arr)
        return root.toString(2)
    }

    suspend fun importProfileJson(raw: String, fallbackTemplate: RovProfile?): Result<Long> {
        return runCatching {
            val json = JSONObject(raw.trim())
            val base = fallbackTemplate ?: defaultProfiles().first()
            val role = runCatching {
                RovHeroRole.valueOf(json.optString("role", base.role.name))
            }.getOrDefault(base.role)
            val perfMode = runCatching {
                PerformanceMode.valueOf(json.optString("perfMode", base.booster.performanceMode.name))
            }.getOrDefault(base.booster.performanceMode)
            val netMode = runCatching {
                NetworkMode.valueOf(json.optString("netMode", base.booster.networkMode.name))
            }.getOrDefault(base.booster.networkMode)
            val dndLevel = runCatching {
                DndLevel.valueOf(json.optString("dndLevel", base.booster.dndLevel.name))
            }.getOrDefault(base.booster.dndLevel)
            val lBtn = runCatching {
                RovVirtualButton.valueOf(json.optString("lBtn", base.leftTrigger.mappedButton.name))
            }.getOrDefault(base.leftTrigger.mappedButton)
            val rBtn = runCatching {
                RovVirtualButton.valueOf(json.optString("rBtn", base.rightTrigger.mappedButton.name))
            }.getOrDefault(base.rightTrigger.mappedButton)
            val lMode = runCatching {
                TriggerActionMode.valueOf(json.optString("lMode", base.leftTrigger.actionMode.name))
            }.getOrDefault(base.leftTrigger.actionMode)
            val rMode = runCatching {
                TriggerActionMode.valueOf(json.optString("rMode", base.rightTrigger.actionMode.name))
            }.getOrDefault(base.rightTrigger.actionMode)
            val lFollow = runCatching {
                RovVirtualButton.valueOf(json.optString("lFollow", base.leftTrigger.comboFollowUpButton.name))
            }.getOrDefault(base.leftTrigger.comboFollowUpButton)
            val rFollow = runCatching {
                RovVirtualButton.valueOf(json.optString("rFollow", base.rightTrigger.comboFollowUpButton.name))
            }.getOrDefault(base.rightTrigger.comboFollowUpButton)
            val lPress = runCatching {
                TriggerPressType.valueOf(json.optString("lPress", base.leftTrigger.pressType.name))
            }.getOrDefault(base.leftTrigger.pressType)
            val rPress = runCatching {
                TriggerPressType.valueOf(json.optString("rPress", base.rightTrigger.pressType.name))
            }.getOrDefault(base.rightTrigger.pressType)
            val lOp = runCatching {
                MappingPointOperation.valueOf(json.optString("lOp", base.leftTrigger.mappingOperation.name))
            }.getOrDefault(base.leftTrigger.mappingOperation)
            val rOp = runCatching {
                MappingPointOperation.valueOf(json.optString("rOp", base.rightTrigger.mappingOperation.name))
            }.getOrDefault(base.rightTrigger.mappingOperation)

            val lHeavyBtn = runCatching {
                RovVirtualButton.valueOf(json.optString("lHeavyBtn", base.leftTrigger.heavyMappedButton.name))
            }.getOrDefault(base.leftTrigger.heavyMappedButton)
            val rHeavyBtn = runCatching {
                RovVirtualButton.valueOf(json.optString("rHeavyBtn", base.rightTrigger.heavyMappedButton.name))
            }.getOrDefault(base.rightTrigger.heavyMappedButton)

            val imported = base.copy(
                id = 0L,
                name = json.optString("name", "Imported ROV Setup").ifBlank { "Imported ROV Setup" },
                heroName = json.optString("heroName", "Custom Hero").ifBlank { "Custom Hero" },
                role = role,
                isActive = false,
                booster = base.booster.copy(
                    performanceMode = perfMode,
                    frameStabilization = json.optBoolean("frameStab", base.booster.frameStabilization),
                    thermalCeilingC = json.optInt("thermalCap", base.booster.thermalCeilingC).coerceIn(38, 46),
                    networkMode = netMode,
                    dndLevel = dndLevel,
                    autoClearRam = json.optBoolean("autoClearRam", base.booster.autoClearRam),
                    overlayOpacity = json.optDouble("overlayOpacity", base.booster.overlayOpacity.toDouble()).toFloat().coerceIn(0.35f, 1.0f),
                    overlayGridSnap = json.optBoolean("overlayGridSnap", base.booster.overlayGridSnap),
                    liquidCoolingEnabled = json.optBoolean("liquidCooling", base.booster.liquidCoolingEnabled),
                    eyeCareGaming = json.optBoolean("eyeCare", base.booster.eyeCareGaming),
                    imageStabilization = json.optBoolean("imgStab", base.booster.imageStabilization),
                    graphicOptimization = json.optBoolean("gfxOpt", base.booster.graphicOptimization),
                    shapeStyle = runCatching {
                        GtShapeStyle.valueOf(json.optString("shapeStyle", base.booster.shapeStyle.name))
                    }.getOrDefault(base.booster.shapeStyle)
                ),
                leftTrigger = base.leftTrigger.copy(
                    mappedButton = lBtn,
                    normX = json.optDouble("lX", lBtn.defaultX.toDouble()).toFloat().coerceIn(0.05f, 0.95f),
                    normY = json.optDouble("lY", lBtn.defaultY.toDouble()).toFloat().coerceIn(0.08f, 0.92f),
                    actionMode = lMode,
                    responseTimeMs = json.optDouble("lResp", base.leftTrigger.responseTimeMs.toDouble()).toFloat().coerceIn(0.8f, 15f),
                    comboFollowUpButton = lFollow,
                    pressType = lPress,
                    mappingOperation = lOp,
                    recoilAssistStrength = json.optInt("lRecoil", base.leftTrigger.recoilAssistStrength).coerceIn(0, 10),
                    macroStepsCsv = json.optString("lMacro", base.leftTrigger.macroStepsCsv),
                    slideOffsetX = json.optDouble("lSlideX", base.leftTrigger.slideOffsetX.toDouble()).toFloat().coerceIn(-0.18f, 0.18f),
                    slideOffsetY = json.optDouble("lSlideY", base.leftTrigger.slideOffsetY.toDouble()).toFloat().coerceIn(-0.18f, 0.18f),
                    heavyMappedButton = lHeavyBtn,
                    heavyNormX = json.optDouble("lHeavyX", lHeavyBtn.defaultX.toDouble()).toFloat().coerceIn(0.05f, 0.95f),
                    heavyNormY = json.optDouble("lHeavyY", lHeavyBtn.defaultY.toDouble()).toFloat().coerceIn(0.08f, 0.92f)
                ),
                rightTrigger = base.rightTrigger.copy(
                    mappedButton = rBtn,
                    normX = json.optDouble("rX", rBtn.defaultX.toDouble()).toFloat().coerceIn(0.05f, 0.95f),
                    normY = json.optDouble("rY", rBtn.defaultY.toDouble()).toFloat().coerceIn(0.08f, 0.92f),
                    actionMode = rMode,
                    responseTimeMs = json.optDouble("rResp", base.rightTrigger.responseTimeMs.toDouble()).toFloat().coerceIn(0.8f, 15f),
                    comboFollowUpButton = rFollow,
                    pressType = rPress,
                    mappingOperation = rOp,
                    recoilAssistStrength = json.optInt("rRecoil", base.rightTrigger.recoilAssistStrength).coerceIn(0, 10),
                    macroStepsCsv = json.optString("rMacro", base.rightTrigger.macroStepsCsv),
                    slideOffsetX = json.optDouble("rSlideX", base.rightTrigger.slideOffsetX.toDouble()).toFloat().coerceIn(-0.18f, 0.18f),
                    slideOffsetY = json.optDouble("rSlideY", base.rightTrigger.slideOffsetY.toDouble()).toFloat().coerceIn(-0.18f, 0.18f),
                    heavyMappedButton = rHeavyBtn,
                    heavyNormX = json.optDouble("rHeavyX", rHeavyBtn.defaultX.toDouble()).toFloat().coerceIn(0.05f, 0.95f),
                    heavyNormY = json.optDouble("rHeavyY", rHeavyBtn.defaultY.toDouble()).toFloat().coerceIn(0.08f, 0.92f)
                ),
                updatedAt = System.currentTimeMillis()
            )
            val id = profileDao.insertProfile(imported.toEntity())
            profileDao.switchActiveProfile(id)
            id
        }
    }

    companion object {
        fun defaultProfiles(): List<RovProfile> = listOf(
            RovProfile(
                name = "Carry Rapid Kite",
                heroName = "Violet / Hayate",
                role = RovHeroRole.MARKSMAN,
                isActive = true,
                booster = BoosterSettings(
                    performanceMode = PerformanceMode.ESPORTS_PRO,
                    frameStabilization = true,
                    thermalManagementEnabled = true,
                    thermalCeilingC = 43,
                    backgroundSuspensionEnabled = true,
                    suspensionLevel = SuspensionLevel.STRICT_ESPORTS,
                    networkPriorityEnabled = true,
                    networkMode = NetworkMode.DUAL_CHANNEL_PRO,
                    serverRegion = RovServerRegion.SEA_TH,
                    dnsOptimizerEnabled = true,
                    dndEnabled = true,
                    dndLevel = DndLevel.TOTAL_LOCKDOWN,
                    bypassCharging = true,
                    mistouchGuard = true,
                    spatialGameAudio = true,
                    volumeKeysTestTriggers = true,
                    brightnessLockEnabled = true,
                    voicePreset = VoicePreset.ESPORTS_COMMS
                ),
                leftTrigger = TriggerConfig(
                    side = TriggerSide.LEFT,
                    enabled = true,
                    mappedButton = RovVirtualButton.TALENT,
                    normX = RovVirtualButton.TALENT.defaultX,
                    normY = RovVirtualButton.TALENT.defaultY,
                    zoneRadiusDp = 26,
                    actionMode = TriggerActionMode.SINGLE_TAP,
                    sensitivity = 9,
                    responseTimeMs = 1.0f,
                    rapidCps = 8,
                    hapticStrength = 90,
                    triggerCurve = TriggerCurve.HAIR_TRIGGER,
                    deadzonePct = 4,
                    comboFollowUpButton = RovVirtualButton.SKILL_1,
                    comboDelayMs = 70,
                    gyroAimAssist = 40,
                    pressType = TriggerPressType.PRESS,
                    mappingOperation = MappingPointOperation.RECOIL_AIM_ASSIST,
                    heavyMappedButton = RovVirtualButton.EQUIP_ACTIVE,
                    heavyNormX = RovVirtualButton.EQUIP_ACTIVE.defaultX,
                    heavyNormY = RovVirtualButton.EQUIP_ACTIVE.defaultY,
                    recoilAssistStrength = 5,
                    floatingAdjustment = true
                ),
                rightTrigger = TriggerConfig(
                    side = TriggerSide.RIGHT,
                    enabled = true,
                    mappedButton = RovVirtualButton.NORMAL_ATTACK,
                    normX = RovVirtualButton.NORMAL_ATTACK.defaultX,
                    normY = RovVirtualButton.NORMAL_ATTACK.defaultY,
                    zoneRadiusDp = 32,
                    actionMode = TriggerActionMode.RAPID_BURST,
                    sensitivity = 9,
                    responseTimeMs = 1.2f,
                    rapidCps = 14,
                    hapticStrength = 80,
                    triggerCurve = TriggerCurve.HAIR_TRIGGER,
                    deadzonePct = 5,
                    comboFollowUpButton = RovVirtualButton.SKILL_1,
                    comboDelayMs = 80,
                    gyroAimAssist = 65,
                    pressType = TriggerPressType.LIGHT_HEAVY_PRESS,
                    mappingOperation = MappingPointOperation.TAP_AND_AIM_ASSIST,
                    heavyMappedButton = RovVirtualButton.SKILL_1,
                    heavyNormX = RovVirtualButton.SKILL_1.defaultX,
                    heavyNormY = RovVirtualButton.SKILL_1.defaultY,
                    recoilAssistStrength = 6,
                    floatingAdjustment = true
                )
            ),
            RovProfile(
                name = "Jungle Instant Burst",
                heroName = "Nakroth / Paine",
                role = RovHeroRole.ASSASSIN,
                isActive = false,
                booster = BoosterSettings(
                    performanceMode = PerformanceMode.ESPORTS_PRO,
                    frameStabilization = true,
                    thermalManagementEnabled = true,
                    thermalCeilingC = 42,
                    backgroundSuspensionEnabled = true,
                    suspensionLevel = SuspensionLevel.STRICT_ESPORTS,
                    networkPriorityEnabled = true,
                    networkMode = NetworkMode.DUAL_CHANNEL_PRO,
                    serverRegion = RovServerRegion.SEA_TH,
                    dnsOptimizerEnabled = true,
                    dndEnabled = true,
                    dndLevel = DndLevel.TOTAL_LOCKDOWN,
                    bypassCharging = true,
                    mistouchGuard = true,
                    spatialGameAudio = true,
                    volumeKeysTestTriggers = true,
                    brightnessLockEnabled = true,
                    voicePreset = VoicePreset.CYBER_MECH
                ),
                leftTrigger = TriggerConfig(
                    side = TriggerSide.LEFT,
                    enabled = true,
                    mappedButton = RovVirtualButton.SKILL_2,
                    normX = RovVirtualButton.SKILL_2.defaultX,
                    normY = RovVirtualButton.SKILL_2.defaultY,
                    zoneRadiusDp = 28,
                    actionMode = TriggerActionMode.HOLD_AIM,
                    sensitivity = 10,
                    responseTimeMs = 1.0f,
                    rapidCps = 10,
                    hapticStrength = 85,
                    triggerCurve = TriggerCurve.EXPONENTIAL,
                    deadzonePct = 5,
                    comboFollowUpButton = RovVirtualButton.SKILL_1,
                    comboDelayMs = 65,
                    gyroAimAssist = 75
                ),
                rightTrigger = TriggerConfig(
                    side = TriggerSide.RIGHT,
                    enabled = true,
                    mappedButton = RovVirtualButton.SKILL_1,
                    normX = RovVirtualButton.SKILL_1.defaultX,
                    normY = RovVirtualButton.SKILL_1.defaultY,
                    zoneRadiusDp = 30,
                    actionMode = TriggerActionMode.DUAL_COMBO,
                    sensitivity = 9,
                    responseTimeMs = 1.1f,
                    rapidCps = 12,
                    hapticStrength = 95,
                    triggerCurve = TriggerCurve.HAIR_TRIGGER,
                    deadzonePct = 4,
                    comboFollowUpButton = RovVirtualButton.ULTIMATE,
                    comboDelayMs = 85,
                    gyroAimAssist = 60
                )
            ),
            RovProfile(
                name = "Mid Orb & Poke",
                heroName = "Liliana / Tulen",
                role = RovHeroRole.MAGE,
                isActive = false,
                booster = BoosterSettings(
                    performanceMode = PerformanceMode.GT_TURBO,
                    frameStabilization = true,
                    thermalManagementEnabled = true,
                    thermalCeilingC = 41,
                    backgroundSuspensionEnabled = true,
                    suspensionLevel = SuspensionLevel.SMART_TRIM,
                    networkPriorityEnabled = true,
                    networkMode = NetworkMode.LOW_LATENCY,
                    serverRegion = RovServerRegion.SEA_TH,
                    dnsOptimizerEnabled = true,
                    dndEnabled = true,
                    dndLevel = DndLevel.CALLS_SILENCED,
                    bypassCharging = false,
                    mistouchGuard = true,
                    spatialGameAudio = true,
                    volumeKeysTestTriggers = true,
                    brightnessLockEnabled = true,
                    voicePreset = VoicePreset.ORIGINAL
                ),
                leftTrigger = TriggerConfig(
                    side = TriggerSide.LEFT,
                    enabled = true,
                    mappedButton = RovVirtualButton.QUICK_BUY,
                    normX = RovVirtualButton.QUICK_BUY.defaultX,
                    normY = RovVirtualButton.QUICK_BUY.defaultY,
                    zoneRadiusDp = 26,
                    actionMode = TriggerActionMode.DUAL_COMBO,
                    sensitivity = 8,
                    responseTimeMs = 1.8f,
                    rapidCps = 8,
                    hapticStrength = 75,
                    triggerCurve = TriggerCurve.LINEAR,
                    deadzonePct = 8,
                    comboFollowUpButton = RovVirtualButton.EQUIP_ACTIVE,
                    comboDelayMs = 110,
                    gyroAimAssist = 30
                ),
                rightTrigger = TriggerConfig(
                    side = TriggerSide.RIGHT,
                    enabled = true,
                    mappedButton = RovVirtualButton.SKILL_1,
                    normX = RovVirtualButton.SKILL_1.defaultX,
                    normY = RovVirtualButton.SKILL_1.defaultY,
                    zoneRadiusDp = 28,
                    actionMode = TriggerActionMode.HOLD_AIM,
                    sensitivity = 8,
                    responseTimeMs = 1.5f,
                    rapidCps = 10,
                    hapticStrength = 75,
                    triggerCurve = TriggerCurve.EXPONENTIAL,
                    deadzonePct = 6,
                    comboFollowUpButton = RovVirtualButton.ULTIMATE,
                    comboDelayMs = 95,
                    gyroAimAssist = 70
                )
            ),
            RovProfile(
                name = "Fighter Flicker Slam",
                heroName = "Florentino / Murad",
                role = RovHeroRole.FIGHTER,
                isActive = false,
                booster = BoosterSettings(
                    performanceMode = PerformanceMode.GT_TURBO,
                    frameStabilization = true,
                    thermalManagementEnabled = true,
                    thermalCeilingC = 42,
                    backgroundSuspensionEnabled = true,
                    suspensionLevel = SuspensionLevel.STRICT_ESPORTS,
                    networkPriorityEnabled = true,
                    networkMode = NetworkMode.DUAL_CHANNEL_PRO,
                    serverRegion = RovServerRegion.SEA_TH,
                    dnsOptimizerEnabled = true,
                    dndEnabled = true,
                    dndLevel = DndLevel.TOTAL_LOCKDOWN,
                    bypassCharging = true,
                    mistouchGuard = true,
                    spatialGameAudio = true,
                    volumeKeysTestTriggers = true,
                    brightnessLockEnabled = true,
                    voicePreset = VoicePreset.COMMANDER
                ),
                leftTrigger = TriggerConfig(
                    side = TriggerSide.LEFT,
                    enabled = true,
                    mappedButton = RovVirtualButton.TALENT,
                    normX = RovVirtualButton.TALENT.defaultX,
                    normY = RovVirtualButton.TALENT.defaultY,
                    zoneRadiusDp = 28,
                    actionMode = TriggerActionMode.DUAL_COMBO,
                    sensitivity = 9,
                    responseTimeMs = 1.0f,
                    rapidCps = 10,
                    hapticStrength = 90,
                    triggerCurve = TriggerCurve.HAIR_TRIGGER,
                    deadzonePct = 4,
                    comboFollowUpButton = RovVirtualButton.ULTIMATE,
                    comboDelayMs = 60,
                    gyroAimAssist = 55
                ),
                rightTrigger = TriggerConfig(
                    side = TriggerSide.RIGHT,
                    enabled = true,
                    mappedButton = RovVirtualButton.NORMAL_ATTACK,
                    normX = RovVirtualButton.NORMAL_ATTACK.defaultX,
                    normY = RovVirtualButton.NORMAL_ATTACK.defaultY,
                    zoneRadiusDp = 30,
                    actionMode = TriggerActionMode.SINGLE_TAP,
                    sensitivity = 9,
                    responseTimeMs = 1.3f,
                    rapidCps = 12,
                    hapticStrength = 85,
                    triggerCurve = TriggerCurve.LINEAR,
                    deadzonePct = 6,
                    comboFollowUpButton = RovVirtualButton.SKILL_2,
                    comboDelayMs = 75,
                    gyroAimAssist = 50
                )
            ),
            RovProfile(
                name = "Roam Engage Lock",
                heroName = "Thane / Mina",
                role = RovHeroRole.ROAM,
                isActive = false,
                booster = BoosterSettings(
                    performanceMode = PerformanceMode.BALANCED,
                    frameStabilization = true,
                    thermalManagementEnabled = true,
                    thermalCeilingC = 40,
                    backgroundSuspensionEnabled = true,
                    suspensionLevel = SuspensionLevel.SMART_TRIM,
                    networkPriorityEnabled = true,
                    networkMode = NetworkMode.LOW_LATENCY,
                    serverRegion = RovServerRegion.SEA_TH,
                    dnsOptimizerEnabled = false,
                    dndEnabled = true,
                    dndLevel = DndLevel.CALLS_SILENCED,
                    bypassCharging = true,
                    mistouchGuard = true,
                    spatialGameAudio = false,
                    volumeKeysTestTriggers = true,
                    brightnessLockEnabled = false,
                    voicePreset = VoicePreset.ESPORTS_COMMS
                ),
                leftTrigger = TriggerConfig(
                    side = TriggerSide.LEFT,
                    enabled = true,
                    mappedButton = RovVirtualButton.MINIMAP_PING,
                    normX = RovVirtualButton.MINIMAP_PING.defaultX,
                    normY = RovVirtualButton.MINIMAP_PING.defaultY,
                    zoneRadiusDp = 24,
                    actionMode = TriggerActionMode.SINGLE_TAP,
                    sensitivity = 7,
                    responseTimeMs = 2.5f,
                    rapidCps = 6,
                    hapticStrength = 70,
                    triggerCurve = TriggerCurve.LINEAR,
                    deadzonePct = 8,
                    comboFollowUpButton = RovVirtualButton.EQUIP_ACTIVE,
                    comboDelayMs = 100,
                    gyroAimAssist = 25
                ),
                rightTrigger = TriggerConfig(
                    side = TriggerSide.RIGHT,
                    enabled = true,
                    mappedButton = RovVirtualButton.TALENT,
                    normX = RovVirtualButton.TALENT.defaultX,
                    normY = RovVirtualButton.TALENT.defaultY,
                    zoneRadiusDp = 28,
                    actionMode = TriggerActionMode.DUAL_COMBO,
                    sensitivity = 9,
                    responseTimeMs = 1.2f,
                    rapidCps = 8,
                    hapticStrength = 90,
                    triggerCurve = TriggerCurve.HAIR_TRIGGER,
                    deadzonePct = 5,
                    comboFollowUpButton = RovVirtualButton.SKILL_1,
                    comboDelayMs = 70,
                    gyroAimAssist = 45
                )
            )
        )
    }
}
