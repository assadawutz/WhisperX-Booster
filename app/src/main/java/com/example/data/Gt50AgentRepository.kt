package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.FunctionDeclaration
import com.google.firebase.ai.type.FunctionResponsePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put

private const val TAG = "Gt50AgentRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_TOOL_ROUNDS = 5

private val AGENT_TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val AGENT_NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val AGENT_TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

enum class AgentSkillId(
    val toolName: String,
    val title: String,
    val badge: String
) {
    TELEMETRY("get_device_telemetry_skill", "Telemetry Scan", "SCAN"),
    BOOST_OPTIMIZE("run_booster_optimize_skill", "Boost & Cache Sweep", "BOOST"),
    MAP_TRIGGER("configure_trigger_mapping_skill", "L/R Trigger Mapper", "L/R MAP"),
    PROGRAM_MACRO("program_macro_chain_skill", "Macro & Slide Vector", "MACRO"),
    SWITCH_PROFILE("switch_or_create_loadout_skill", "Loadout Manager", "LOADOUT"),
    CUSTOMIZE_HUD("customize_hud_appearance_skill", "Theme & HUD Designer", "THEME"),
    PROBE_NETWORK("probe_network_region_skill", "Network QoS Probe", "PING"),
    TEST_HAPTIC("test_fire_trigger_skill", "Haptic Pulse Fire", "FIRE")
}

data class AgentSkillExecution(
    val skillName: String,
    val summary: String,
    val success: Boolean
)

data class AgentChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val executedSkills: List<AgentSkillExecution> = emptyList(),
    val timestampMs: Long = System.currentTimeMillis()
)

fun interface AgentSkillExecutor {
    suspend fun execute(skillName: String, args: Map<String, Any?>): AgentSkillResult
}

data class AgentSkillResult(
    val success: Boolean,
    val summary: String,
    val payload: JsonObject
)

class Gt50AgentRepository {

    private val agentTools: List<Tool> by lazy {
        listOf(
            Tool.functionDeclarations(
                listOf(
                    FunctionDeclaration(
                        name = AgentSkillId.TELEMETRY.toolName,
                        description = "Inspect real-time GT 50 Pro hardware telemetry: FPS, CPU/GPU/battery temperatures, available RAM, live ping/jitter, readiness score, DND state, and active L/R trigger configuration.",
                        parameters = emptyMap()
                    ),
                    FunctionDeclaration(
                        name = AgentSkillId.BOOST_OPTIMIZE.toolName,
                        description = "Prioritize gaming resources, set GT 50 Pro performance mode, clear background RAM and cache, and configure Do Not Disturb notification lockdown.",
                        parameters = mapOf(
                            "performanceMode" to Schema.enumeration(
                                values = listOf("ECO", "BALANCED", "GT_TURBO", "ESPORTS_PRO"),
                                description = "Target CPU/GPU & touch sampling tier (ECO=60FPS, BALANCED=90FPS, GT_TURBO=120FPS, ESPORTS_PRO=144FPS/1000Hz)"
                            ),
                            "clearCacheAndRam" to Schema.boolean("Run immediate background process and cache cleanup"),
                            "dndLevel" to Schema.enumeration(
                                values = listOf("OFF", "CALLS_SILENCED", "TOTAL_LOCKDOWN"),
                                description = "Notification suppression mode"
                            ),
                            "liquidCooling" to Schema.boolean("Enable vapor chamber cooling fan curve"),
                            "bypassCharging" to Schema.boolean("Power SoC directly while plugged in")
                        ),
                        optionalParameters = listOf("clearCacheAndRam", "dndLevel", "liquidCooling", "bypassCharging")
                    ),
                    FunctionDeclaration(
                        name = AgentSkillId.MAP_TRIGGER.toolName,
                        description = "Map Left (L1) or Right (R1) shoulder trigger to a screen coordinate or ROV virtual button, with optional Light/Heavy dual-stage mapping, action mode, rapid CPS, and Recoil Aim Assist.",
                        parameters = mapOf(
                            "side" to Schema.enumeration(listOf("LEFT", "RIGHT"), "Shoulder trigger side"),
                            "button" to Schema.enumeration(
                                listOf("NORMAL_ATTACK", "SKILL_1", "SKILL_2", "ULTIMATE", "TALENT", "EQUIP_ACTIVE", "RECALL", "QUICK_BUY", "MINIMAP_PING", "CUSTOM_COORD"),
                                "Target ROV virtual button"
                            ),
                            "actionMode" to Schema.enumeration(
                                listOf("SINGLE_TAP", "RAPID_BURST", "HOLD_AIM", "DUAL_COMBO"),
                                "Trigger actuation mode"
                            ),
                            "pressType" to Schema.enumeration(
                                listOf("PRESS", "LIGHT_HEAVY_PRESS"),
                                "Single press or Light/Heavy dual-stage"
                            ),
                            "heavyButton" to Schema.enumeration(
                                listOf("NORMAL_ATTACK", "SKILL_1", "SKILL_2", "ULTIMATE", "TALENT", "EQUIP_ACTIVE", "QUICK_BUY"),
                                "Secondary button for Heavy stage (when LIGHT_HEAVY_PRESS)"
                            ),
                            "recoilAssistStrength" to Schema.integer("Recoil/Aim assist strength 0..10"),
                            "rapidCps" to Schema.integer("Burst taps per second 4..20"),
                            "normX" to Schema.double("Optional custom normalized X coordinate 0.05..0.95"),
                            "normY" to Schema.double("Optional custom normalized Y coordinate 0.08..0.92")
                        ),
                        optionalParameters = listOf(
                            "actionMode",
                            "pressType",
                            "heavyButton",
                            "recoilAssistStrength",
                            "rapidCps",
                            "normX",
                            "normY"
                        )
                    ),
                    FunctionDeclaration(
                        name = AgentSkillId.PROGRAM_MACRO.toolName,
                        description = "Program a multi-step ROV combo macro chain (up to 4 sequential skill steps) and optional Slide & Aim directional vector on L1 or R1.",
                        parameters = mapOf(
                            "side" to Schema.enumeration(listOf("LEFT", "RIGHT"), "Shoulder trigger side"),
                            "macroStepsCsv" to Schema.string("Comma-separated steps from: NORMAL_ATTACK, SKILL_1, SKILL_2, ULTIMATE, TALENT, EQUIP_ACTIVE, QUICK_BUY (max 4). Pass empty string to clear."),
                            "comboDelayMs" to Schema.integer("Delay between macro steps in milliseconds (30..250)"),
                            "slideOffsetX" to Schema.double("Horizontal skill-shot drag offset (-0.18..0.18)"),
                            "slideOffsetY" to Schema.double("Vertical skill-shot drag offset (-0.18..0.18)")
                        ),
                        optionalParameters = listOf("comboDelayMs", "slideOffsetX", "slideOffsetY")
                    ),
                    FunctionDeclaration(
                        name = AgentSkillId.SWITCH_PROFILE.toolName,
                        description = "Switch to an existing ROV loadout profile or create and activate a new hero loadout.",
                        parameters = mapOf(
                            "action" to Schema.enumeration(listOf("ACTIVATE_EXISTING", "CREATE_NEW"), "Whether to switch existing profile or create a new one"),
                            "profileName" to Schema.string("Existing profile name fragment to match, or name for the new profile"),
                            "heroName" to Schema.string("ROV hero name (e.g., Hayate, Violet, Nakroth, Liliana)"),
                            "role" to Schema.enumeration(
                                listOf("MARKSMAN", "ASSASSIN", "MAGE", "FIGHTER", "ROAM"),
                                "ROV hero role"
                            )
                        ),
                        optionalParameters = listOf("heroName", "role")
                    ),
                    FunctionDeclaration(
                        name = AgentSkillId.CUSTOMIZE_HUD.toolName,
                        description = "Customize GT 50 Pro app appearance and HUD preferences: LED accent theme, card corner shape style, overlay opacity, commander IGN, and Thai/English labels.",
                        parameters = mapOf(
                            "accentTheme" to Schema.enumeration(
                                listOf("CYBER_NITRO", "IMPERIAL_GOLD", "PHANTOM_CRIMSON", "VENOM_EMERALD"),
                                "GT 50 Pro RGB accent theme"
                            ),
                            "shapeStyle" to Schema.enumeration(
                                listOf("SHARP_TACTICAL", "CYBER_ROUNDED", "SOFT_ARENA"),
                                "Card and HUD corner geometry"
                            ),
                            "overlayOpacity" to Schema.double("Overlay opacity from 0.35 to 1.0"),
                            "commanderIgn" to Schema.string("Player IGN badge in top bar"),
                            "thaiMode" to Schema.boolean("Enable Thai tactical labels")
                        ),
                        optionalParameters = listOf("accentTheme", "shapeStyle", "overlayOpacity", "commanderIgn", "thaiMode")
                    ),
                    FunctionDeclaration(
                        name = AgentSkillId.PROBE_NETWORK.toolName,
                        description = "Set ROV server region and QoS network mode, then run a live TCP ping and jitter probe.",
                        parameters = mapOf(
                            "serverRegion" to Schema.enumeration(
                                listOf("SEA_TH", "SG_HUB", "TW_ARENA", "JP_CORE"),
                                "ROV server region"
                            ),
                            "networkMode" to Schema.enumeration(
                                listOf("STANDARD", "LOW_LATENCY", "DUAL_CHANNEL_PRO"),
                                "Packet routing priority mode"
                            ),
                            "dnsOptimizer" to Schema.boolean("Enable Esports DNS route lock")
                        ),
                        optionalParameters = listOf("networkMode", "dnsOptimizer")
                    ),
                    FunctionDeclaration(
                        name = AgentSkillId.TEST_HAPTIC.toolName,
                        description = "Fire a test trigger pulse (with haptic motor feedback and arena visual ripple) for L1 or R1 Light/Heavy stage.",
                        parameters = mapOf(
                            "side" to Schema.enumeration(listOf("LEFT", "RIGHT"), "Shoulder trigger side"),
                            "heavyStage" to Schema.boolean("True to fire Heavy stage (l1/r1), false for Light stage (L1/R1)")
                        ),
                        optionalParameters = listOf("heavyStage")
                    )
                )
            )
        )
    }

    private val systemPrompt = content {
        text(
            """
            You are WhisperX AI Neural Commander, the autonomous hardware & esports optimization agent inside the WhisperX-Booster app (ROV / Arena of Valor Edition).
            You have real executable skills via function calling to inspect telemetry, optimize CPU/FPS/RAM/cache/DND, map L1/R1 & dual-stage l1/r1 triggers, program multi-step macro chains & slide vectors, switch/create hero loadouts, customize RGB theme & HUD shape, probe network latency, and test haptic triggers.
            Guidelines:
            - When the user asks to inspect status, boost, tune, map buttons, create combos, or customize appearance, ALWAYS call the appropriate skill function(s) rather than guessing or refusing.
            - You may chain multiple skills in sequence when a user gives a compound request (e.g., scan telemetry -> optimize boost -> configure L/R triggers).
            - Reply concisely and clearly in the user's language (Thai if user writes Thai, English if English), reporting exact observed results from your tool outputs.
            """.trimIndent()
        )
    }

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            tools = agentTools,
            systemInstruction = systemPrompt
        )
    }

    private val primaryAgentModel by lazy { buildModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackAgentModel by lazy { buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || AGENT_NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return AGENT_TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                AGENT_TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryAgentModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary agent model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary agent model hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackAgentModel) }
    }

    suspend fun runAgentTurn(
        userPrompt: String,
        historyMessages: List<AgentChatMessage>,
        skillExecutor: AgentSkillExecutor
    ): Pair<String, List<AgentSkillExecution>> {
        val chatHistory: List<Content> = historyMessages.takeLast(8).map { msg ->
            content(role = if (msg.isUser) "user" else "model") {
                text(msg.text)
            }
        }
        val executedSkills = mutableListOf<AgentSkillExecution>()

        val replyText = runWithFallback { model ->
            val chat = model.startChat(history = chatHistory)
            var response = chat.sendMessage(userPrompt)
            var round = 0

            while (response.functionCalls.isNotEmpty() && round < MAX_TOOL_ROUNDS) {
                round++
                val responseParts = mutableListOf<FunctionResponsePart>()
                for (call in response.functionCalls) {
                    val rawArgs = call.args.mapValues { (_, elem) -> decodeJsonElement(elem) }
                    val skillResult = runCatching {
                        skillExecutor.execute(call.name, rawArgs)
                    }.getOrElse { err ->
                        AgentSkillResult(
                            success = false,
                            summary = err.localizedMessage ?: "Skill failed",
                            payload = buildJsonObject {
                                put("success", false)
                                put("error", err.localizedMessage ?: "Execution error")
                            }
                        )
                    }
                    executedSkills += AgentSkillExecution(
                        skillName = call.name,
                        summary = skillResult.summary,
                        success = skillResult.success
                    )
                    responseParts += FunctionResponsePart(call.name, skillResult.payload)
                }

                response = chat.sendMessage(
                    content(role = "function") {
                        responseParts.forEach { part(it) }
                    }
                )
            }

            response.text?.trim().orEmpty()
        }

        val finalReply = replyText.ifBlank {
            if (executedSkills.isNotEmpty()) {
                executedSkills.joinToString("\n") { "• ${it.skillName}: ${it.summary}" }
            } else {
                throw IllegalStateException("XBOOST AI Agent returned an empty response.")
            }
        }
        return finalReply to executedSkills.toList()
    }

    private fun decodeJsonElement(element: Any?): Any? {
        if (element !is JsonPrimitive) return element?.toString()
        if (element.isString) return element.content
        element.booleanOrNull?.let { return it }
        element.intOrNull?.let { return it }
        element.doubleOrNull?.let { return it }
        return element.content
    }
}
