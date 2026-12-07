package com.example

import com.example.data.AgentSkillId
import com.example.data.CloudProfile
import com.example.data.MatchSession
import com.example.data.toDomain
import com.example.data.toEntity
import com.example.model.BoosterSettings
import com.example.model.DeviceTelemetry
import com.example.model.GtShapeStyle
import com.example.model.MappingPointOperation
import com.example.model.PerformanceMode
import com.example.model.RovHeroRole
import com.example.model.RovProfile
import com.example.model.RovVirtualButton
import com.example.model.TriggerConfig
import com.example.model.TriggerPressType
import com.example.model.TriggerSide
import com.example.system.ApkPackageExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun rovVirtualButtonsStayWithinHudBounds() {
        RovVirtualButton.entries.forEach { btn ->
            assertTrue("X out of bounds for ${btn.name}", btn.defaultX in 0.05f..0.95f)
            assertTrue("Y out of bounds for ${btn.name}", btn.defaultY in 0.08f..0.92f)
        }
    }

    @Test
    fun performanceModesScaleMonotonically() {
        val fpsCaps = PerformanceMode.entries.map { it.fpsCap }
        val touchRates = PerformanceMode.entries.map { it.touchSamplingHz }
        assertEquals(listOf(60, 90, 120, 144), fpsCaps)
        assertEquals(listOf(240, 480, 720, 1000), touchRates)
    }

    @Test
    fun profileEntityRoundTripPreservesOverlayDualStageMacroAndSlideSettings() {
        val profile = RovProfile(
            id = 7L,
            name = "Tournament Marksman",
            heroName = "Violet",
            role = RovHeroRole.MARKSMAN,
            isActive = true,
            booster = BoosterSettings(
                performanceMode = PerformanceMode.ESPORTS_PRO,
                autoClearRam = false,
                overlayOpacity = 0.68f,
                overlayGridSnap = false,
                liquidCoolingEnabled = true,
                eyeCareGaming = true,
                imageStabilization = false,
                graphicOptimization = true,
                swipeToSwitchStrategy = false,
                shapeStyle = GtShapeStyle.SHARP_TACTICAL
            ),
            leftTrigger = TriggerConfig(
                side = TriggerSide.LEFT,
                mappedButton = RovVirtualButton.SKILL_1,
                normX = 0.76f,
                normY = 0.77f,
                pressType = TriggerPressType.PRESS,
                mappingOperation = MappingPointOperation.RECOIL_AIM_ASSIST,
                recoilAssistStrength = 7,
                floatingAdjustment = false,
                macroStepsCsv = "SKILL_2,ULTIMATE",
                slideOffsetX = -0.08f,
                slideOffsetY = 0.11f
            ),
            rightTrigger = TriggerConfig(
                side = TriggerSide.RIGHT,
                mappedButton = RovVirtualButton.NORMAL_ATTACK,
                normX = 0.90f,
                normY = 0.80f,
                pressType = TriggerPressType.LIGHT_HEAVY_PRESS,
                mappingOperation = MappingPointOperation.TAP_AND_AIM_ASSIST,
                heavyMappedButton = RovVirtualButton.ULTIMATE,
                heavyNormX = 0.88f,
                heavyNormY = 0.34f,
                recoilAssistStrength = 9,
                floatingAdjustment = true,
                macroStepsCsv = "QUICK_BUY,EQUIP_ACTIVE",
                slideOffsetX = 0.14f,
                slideOffsetY = -0.06f
            )
        )

        val roundTripped = profile.toEntity().toDomain()
        assertEquals(profile.booster.autoClearRam, roundTripped.booster.autoClearRam)
        assertEquals(profile.booster.overlayOpacity, roundTripped.booster.overlayOpacity, 0.001f)
        assertEquals(profile.booster.overlayGridSnap, roundTripped.booster.overlayGridSnap)
        assertEquals(profile.booster.liquidCoolingEnabled, roundTripped.booster.liquidCoolingEnabled)
        assertEquals(profile.booster.eyeCareGaming, roundTripped.booster.eyeCareGaming)
        assertEquals(profile.booster.imageStabilization, roundTripped.booster.imageStabilization)
        assertEquals(profile.booster.graphicOptimization, roundTripped.booster.graphicOptimization)
        assertEquals(profile.booster.swipeToSwitchStrategy, roundTripped.booster.swipeToSwitchStrategy)
        assertEquals(profile.booster.shapeStyle, roundTripped.booster.shapeStyle)
        assertEquals(profile.leftTrigger.mappedButton, roundTripped.leftTrigger.mappedButton)
        assertEquals(profile.leftTrigger.mappingOperation, roundTripped.leftTrigger.mappingOperation)
        assertEquals(profile.leftTrigger.recoilAssistStrength, roundTripped.leftTrigger.recoilAssistStrength)
        assertEquals(profile.leftTrigger.floatingAdjustment, roundTripped.leftTrigger.floatingAdjustment)
        assertEquals(profile.leftTrigger.macroStepsCsv, roundTripped.leftTrigger.macroStepsCsv)
        assertEquals(profile.leftTrigger.slideOffsetX, roundTripped.leftTrigger.slideOffsetX, 0.001f)
        assertEquals(profile.leftTrigger.slideOffsetY, roundTripped.leftTrigger.slideOffsetY, 0.001f)
        assertEquals(profile.rightTrigger.mappedButton, roundTripped.rightTrigger.mappedButton)
        assertEquals(profile.rightTrigger.pressType, roundTripped.rightTrigger.pressType)
        assertEquals(profile.rightTrigger.heavyMappedButton, roundTripped.rightTrigger.heavyMappedButton)
        assertEquals(profile.rightTrigger.heavyNormX, roundTripped.rightTrigger.heavyNormX, 0.001f)
        assertEquals(profile.rightTrigger.recoilAssistStrength, roundTripped.rightTrigger.recoilAssistStrength)
        assertEquals(profile.rightTrigger.macroStepsCsv, roundTripped.rightTrigger.macroStepsCsv)
        assertEquals(profile.rightTrigger.slideOffsetX, roundTripped.rightTrigger.slideOffsetX, 0.001f)
    }

    @Test
    fun parsedMacroStepsCapsAtFourAndFiltersCustomCoord() {
        val trigger = TriggerConfig(
            side = TriggerSide.RIGHT,
            mappedButton = RovVirtualButton.SKILL_1,
            normX = 0.76f,
            normY = 0.77f,
            macroStepsCsv = "CUSTOM_COORD, SKILL_2, ULTIMATE, TALENT, EQUIP_ACTIVE, RECALL"
        )
        val parsed = trigger.parsedMacroSteps()
        assertEquals(
            listOf(
                RovVirtualButton.SKILL_2,
                RovVirtualButton.ULTIMATE,
                RovVirtualButton.TALENT,
                RovVirtualButton.EQUIP_ACTIVE
            ),
            parsed
        )
    }

    @Test
    fun cloudModelsHaveFirestoreSafeDefaults() {
        val cloud = CloudProfile()
        assertFalse(cloud.activeProfile)
        assertEquals("", cloud.id)
        val session = MatchSession()
        assertEquals(120, session.avgFps)
        assertEquals(90, session.readinessScore)
    }

    @Test
    fun telemetryDefaultsHaveValidThermalAndFpsHistories() {
        val telemetry = DeviceTelemetry()
        assertTrue(telemetry.cpuTempHistory.isNotEmpty())
        assertTrue(telemetry.gpuTempHistory.isNotEmpty())
        assertTrue(telemetry.fpsHistory.isNotEmpty())
        assertTrue(telemetry.cpuTempC > 20f)
        assertTrue(telemetry.gpuTempC > 20f)
    }

    @Test
    fun triggerCoordinatePointsProjectToScreenPixelsWithinBounds() {
        val trigger = TriggerConfig(
            side = TriggerSide.RIGHT,
            mappedButton = RovVirtualButton.CUSTOM_COORD,
            normX = 1.25f, // out of bounds should clamp to 0.95f
            normY = -0.10f, // out of bounds should clamp to 0.08f
            zoneRadiusDp = 64, // clamps to 46
            pressType = TriggerPressType.LIGHT_HEAVY_PRESS,
            heavyMappedButton = RovVirtualButton.ULTIMATE,
            heavyNormX = 0.91f,
            heavyNormY = 0.40f
        )
        val primary = trigger.primaryCoordinatePoint()
        val (px, py) = primary.toScreenPixels(2400, 1080)
        assertEquals(0.95f * 2400f, px, 0.5f)
        assertEquals(0.08f * 1080f, py, 0.5f)
        assertEquals(46, primary.radiusDp)

        val heavy = trigger.heavyCoordinatePoint()
        val (hx, hy) = heavy.toScreenPixels(2400, 1080)
        assertEquals(0.91f * 2400f, hx, 0.5f)
        assertEquals(0.40f * 1080f, hy, 0.5f)
    }

    @Test
    fun xapkManifestIncludesBaseApkAndSplits() {
        val manifest = ApkPackageExporter.buildXapkManifestJson(
            packageName = "com.aistudio.gt50booster.krvtxq",
            appName = "WhisperX-Booster",
            versionCode = 1L,
            versionName = "1.0",
            splitApkFileNames = listOf("config.arm64_v8a.apk")
        )
        assertTrue(manifest.contains("\"xapk_version\": 2"))
        assertTrue(manifest.contains("base.apk"))
        assertTrue(manifest.contains("config.arm64_v8a.apk"))
    }

    @Test
    fun agentSkillRegistryHasEightUniqueToolNames() {
        val names = AgentSkillId.entries.map { it.toolName }
        assertEquals(8, names.size)
        assertEquals(8, names.toSet().size)
    }
}
