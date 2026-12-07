package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.model.PerformanceMode
import com.example.model.RovHeroRole
import com.example.model.RovVirtualButton
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiStrategyRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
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

data class HudCalibrationResult(
    val normalAttackX: Float,
    val normalAttackY: Float,
    val skill1X: Float,
    val skill1Y: Float,
    val skill2X: Float,
    val skill2Y: Float,
    val ultimateX: Float,
    val ultimateY: Float,
    val talentX: Float,
    val talentY: Float,
    val activeItemX: Float,
    val activeItemY: Float,
    val quickBuyX: Float,
    val quickBuyY: Float,
    val analysisNotes: String
)

data class CounterStrategyRecommendation(
    val recommendedHero: String,
    val counterTips: String,
    val recommendedItems: List<String>,
    val leftButton: RovVirtualButton,
    val rightButton: RovVirtualButton,
    val heavyRightButton: RovVirtualButton,
    val enableDualStage: Boolean,
    val recoilAssistStrength: Int,
    val recommendedPerfMode: PerformanceMode,
    val strategySummary: String
)

class AiStrategyRepository {

    private val hudCalibrationSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "normalAttackX" to Schema.double("Normalized X (0.05..0.95) for Normal Attack button"),
                "normalAttackY" to Schema.double("Normalized Y (0.08..0.92) for Normal Attack button"),
                "skill1X" to Schema.double("Normalized X for Skill 1 button"),
                "skill1Y" to Schema.double("Normalized Y for Skill 1 button"),
                "skill2X" to Schema.double("Normalized X for Skill 2 button"),
                "skill2Y" to Schema.double("Normalized Y for Skill 2 button"),
                "ultimateX" to Schema.double("Normalized X for Ultimate/Skill 3 button"),
                "ultimateY" to Schema.double("Normalized Y for Ultimate/Skill 3 button"),
                "talentX" to Schema.double("Normalized X for Flicker/Talent button"),
                "talentY" to Schema.double("Normalized Y for Flicker/Talent button"),
                "activeItemX" to Schema.double("Normalized X for Active Equipment button"),
                "activeItemY" to Schema.double("Normalized Y for Active Equipment button"),
                "quickBuyX" to Schema.double("Normalized X for Quick Buy gold slot"),
                "quickBuyY" to Schema.double("Normalized Y for Quick Buy gold slot"),
                "analysisNotes" to Schema.string("Short summary of detected ROV HUD layout and GT 50 Pro trigger alignment")
            )
        )
    }

    private val counterStrategySchema by lazy {
        Schema.obj(
            properties = mapOf(
                "recommendedHero" to Schema.string("Best ROV counter-pick hero name"),
                "counterTips" to Schema.string("Tactical laning and teamfight counter strategy against the enemy heroes"),
                "recommendedItems" to Schema.array(
                    items = Schema.string(),
                    description = "3 to 4 key counter-build items for ROV"
                ),
                "leftButton" to Schema.enumeration(
                    values = listOf("TALENT", "SKILL_1", "SKILL_2", "ULTIMATE", "QUICK_BUY", "EQUIP_ACTIVE", "MINIMAP_PING"),
                    description = "Best ROV button for Left Shoulder Trigger L1"
                ),
                "rightButton" to Schema.enumeration(
                    values = listOf("NORMAL_ATTACK", "SKILL_1", "SKILL_2", "ULTIMATE", "TALENT", "EQUIP_ACTIVE"),
                    description = "Best ROV button for Right Shoulder Trigger R1 (Light Press)"
                ),
                "heavyRightButton" to Schema.enumeration(
                    values = listOf("ULTIMATE", "SKILL_1", "SKILL_2", "EQUIP_ACTIVE", "TALENT"),
                    description = "Best ROV button for Right Heavy Press r1"
                ),
                "enableDualStage" to Schema.boolean("Whether Light/Heavy dual-stage trigger mode is recommended"),
                "recoilAssistStrength" to Schema.integer("Recommended aim/recoil stabilization strength 0 to 10"),
                "recommendedPerfMode" to Schema.enumeration(
                    values = PerformanceMode.entries.map { it.name },
                    description = "Recommended GT 50 Pro performance mode"
                ),
                "strategySummary" to Schema.string("Short loadout name for this counter strategy")
            )
        )
    }

    private fun hudConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = hudCalibrationSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun strategyConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = counterStrategySchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryHudModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = hudConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackHudModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = hudConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryStrategyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = strategyConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackStrategyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = strategyConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Gemini model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary Gemini model hit transient failure; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun calibrateHudFromScreenshot(bitmap: Bitmap): HudCalibrationResult {
        val scaledBitmap = scaleBitmapForInference(bitmap, maxWidth = 1280)
        val prompt = content {
            image(scaledBitmap)
            text(
                """
                Analyze this Arena of Valor (ROV / RoV) gameplay or HUD layout screenshot.
                Locate the normalized screen coordinates (0.0 to 1.0, clamped to 0.05..0.95 X and 0.08..0.92 Y)
                for Normal Attack, Skill 1, Skill 2, Ultimate (Skill 3), Flicker/Talent, Active Item, and Quick Buy.
                Return accurate normalized coordinates matching the on-screen HUD buttons, and give brief alignment notes.
                """.trimIndent()
            )
        }

        val jsonText = runWithFallback(primaryHudModel, fallbackHudModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI HUD Calibrator returned an empty response.")
        }

        val json = JSONObject(jsonText)
        fun coordX(key: String, default: Float) =
            json.optDouble(key, default.toDouble()).toFloat().coerceIn(0.05f, 0.95f)
        fun coordY(key: String, default: Float) =
            json.optDouble(key, default.toDouble()).toFloat().coerceIn(0.08f, 0.92f)

        return HudCalibrationResult(
            normalAttackX = coordX("normalAttackX", RovVirtualButton.NORMAL_ATTACK.defaultX),
            normalAttackY = coordY("normalAttackY", RovVirtualButton.NORMAL_ATTACK.defaultY),
            skill1X = coordX("skill1X", RovVirtualButton.SKILL_1.defaultX),
            skill1Y = coordY("skill1Y", RovVirtualButton.SKILL_1.defaultY),
            skill2X = coordX("skill2X", RovVirtualButton.SKILL_2.defaultX),
            skill2Y = coordY("skill2Y", RovVirtualButton.SKILL_2.defaultY),
            ultimateX = coordX("ultimateX", RovVirtualButton.ULTIMATE.defaultX),
            ultimateY = coordY("ultimateY", RovVirtualButton.ULTIMATE.defaultY),
            talentX = coordX("talentX", RovVirtualButton.TALENT.defaultX),
            talentY = coordY("talentY", RovVirtualButton.TALENT.defaultY),
            activeItemX = coordX("activeItemX", RovVirtualButton.EQUIP_ACTIVE.defaultX),
            activeItemY = coordY("activeItemY", RovVirtualButton.EQUIP_ACTIVE.defaultY),
            quickBuyX = coordX("quickBuyX", RovVirtualButton.QUICK_BUY.defaultX),
            quickBuyY = coordY("quickBuyY", RovVirtualButton.QUICK_BUY.defaultY),
            analysisNotes = json.optString("analysisNotes", "Detected ROV HUD skill arcs and aligned L/R zones.")
        )
    }

    suspend fun generateCounterStrategy(
        enemyHeroes: String,
        preferredRole: RovHeroRole
    ): CounterStrategyRecommendation {
        val cleanEnemies = enemyHeroes.trim().ifBlank { "Violet, Nakroth, Krixi" }
        val prompt = """
            You are an Arena of Valor (ROV) Esports Coach & GT 50 Pro Hardware Tuner.
            The player prefers role: ${preferredRole.label}.
            Enemy draft lineup: $cleanEnemies.
            Recommend the strongest counter-pick ROV hero, counter-build items, tactical tips,
            and the best GT 50 Pro L1 / R1 / r1 (Heavy) shoulder trigger mapping & Recoil Aim Assist strength (0-10).
        """.trimIndent()

        val jsonText = runWithFallback(primaryStrategyModel, fallbackStrategyModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI Counter-Pick Coach returned an empty response.")
        }

        val json = JSONObject(jsonText)
        val itemsArray = json.optJSONArray("recommendedItems")
        val items = buildList {
            if (itemsArray != null) {
                for (i in 0 until itemsArray.length()) {
                    val v = itemsArray.optString(i).trim()
                    if (v.isNotEmpty()) add(v)
                }
            }
        }
        val leftBtn = enumOrFallback(json.optString("leftButton"), RovVirtualButton.TALENT)
        val rightBtn = enumOrFallback(json.optString("rightButton"), RovVirtualButton.NORMAL_ATTACK)
        val heavyBtn = enumOrFallback(json.optString("heavyRightButton"), RovVirtualButton.ULTIMATE)
        val perfMode = enumOrFallback(json.optString("recommendedPerfMode"), PerformanceMode.ESPORTS_PRO)

        return CounterStrategyRecommendation(
            recommendedHero = json.optString("recommendedHero", "Hayate").ifBlank { "Hayate" },
            counterTips = json.optString("counterTips", "Kite outside enemy engage range and save shoulder trigger escape."),
            recommendedItems = items,
            leftButton = leftBtn,
            rightButton = rightBtn,
            heavyRightButton = heavyBtn,
            enableDualStage = json.optBoolean("enableDualStage", true),
            recoilAssistStrength = json.optInt("recoilAssistStrength", 6).coerceIn(0, 10),
            recommendedPerfMode = perfMode,
            strategySummary = json.optString("strategySummary", "${preferredRole.label} Counter Setup")
        )
    }

    private fun scaleBitmapForInference(source: Bitmap, maxWidth: Int): Bitmap {
        if (source.width <= maxWidth) return source
        val ratio = maxWidth.toFloat() / source.width.toFloat()
        val targetHeight = (source.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, maxWidth, targetHeight, true)
    }

    private inline fun <reified T : Enum<T>> enumOrFallback(raw: String, fallback: T): T {
        return enumValues<T>().firstOrNull { it.name == raw } ?: fallback
    }
}
