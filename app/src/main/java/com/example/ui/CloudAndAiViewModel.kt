package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AgentChatMessage
import com.example.data.AgentSkillExecutor
import com.example.data.AiStrategyRepository
import com.example.data.CloudProfile
import com.example.data.CloudSyncRepository
import com.example.data.CounterStrategyRecommendation
import com.example.data.Gt50AgentRepository
import com.example.data.HudCalibrationResult
import com.example.data.MatchSession
import com.example.model.RovHeroRole
import com.example.model.RovProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "CloudAndAiViewModel"

sealed interface CloudStreamState<out T> {
    data object Loading : CloudStreamState<Nothing>
    data class Success<T>(val data: T) : CloudStreamState<T>
    data class Error(val message: String) : CloudStreamState<Nothing>
}

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Success<T>(val result: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

class CloudAndAiViewModel(
    private val cloudRepo: CloudSyncRepository,
    private val aiRepo: AiStrategyRepository,
    private val agentRepo: Gt50AgentRepository = Gt50AgentRepository(),
    private val currentUserId: String
) : ViewModel() {

    val cloudProfilesState: StateFlow<CloudStreamState<List<CloudProfile>>> =
        cloudRepo.observeCloudProfiles(currentUserId)
            .map<List<CloudProfile>, CloudStreamState<List<CloudProfile>>> {
                CloudStreamState.Success(it)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                emit(CloudStreamState.Error(root.message ?: "Failed to sync cloud profiles."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = CloudStreamState.Loading
            )

    val matchSessionsState: StateFlow<CloudStreamState<List<MatchSession>>> =
        cloudRepo.observeMatchSessions(currentUserId)
            .map<List<MatchSession>, CloudStreamState<List<MatchSession>>> {
                CloudStreamState.Success(it)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                emit(CloudStreamState.Error(root.message ?: "Failed to load match session history."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = CloudStreamState.Loading
            )

    private val _hudCalibrationState = MutableStateFlow<AiTaskState<HudCalibrationResult>>(AiTaskState.Idle)
    val hudCalibrationState: StateFlow<AiTaskState<HudCalibrationResult>> = _hudCalibrationState.asStateFlow()

    private val _counterStrategyState = MutableStateFlow<AiTaskState<CounterStrategyRecommendation>>(AiTaskState.Idle)
    val counterStrategyState: StateFlow<AiTaskState<CounterStrategyRecommendation>> = _counterStrategyState.asStateFlow()

    private val _cloudActionMessage = MutableStateFlow<String?>(null)
    val cloudActionMessage: StateFlow<String?> = _cloudActionMessage.asStateFlow()

    private val _agentMessages = MutableStateFlow<List<AgentChatMessage>>(emptyList())
    val agentMessages: StateFlow<List<AgentChatMessage>> = _agentMessages.asStateFlow()

    private val _agentBusy = MutableStateFlow(false)
    val agentBusy: StateFlow<Boolean> = _agentBusy.asStateFlow()

    private val _agentError = MutableStateFlow<String?>(null)
    val agentError: StateFlow<String?> = _agentError.asStateFlow()

    fun syncProfile(profile: RovProfile, payloadJson: String) {
        viewModelScope.launch {
            val result = cloudRepo.syncProfileToCloud(profile, payloadJson)
            _cloudActionMessage.value = result.fold(
                onSuccess = { "Synced '${profile.name}' to encrypted cloud backup." },
                onFailure = { err -> "Cloud sync failed: ${err.localizedMessage ?: "Unknown error"}" }
            )
        }
    }

    fun deleteCloudProfile(cloudProfileId: String) {
        viewModelScope.launch {
            val result = cloudRepo.deleteCloudProfile(cloudProfileId)
            _cloudActionMessage.value = result.fold(
                onSuccess = { "Deleted cloud profile backup." },
                onFailure = { err -> "Delete failed: ${err.localizedMessage ?: "Unknown error"}" }
            )
        }
    }

    fun recordMatchSession(
        profileName: String,
        heroName: String,
        avgFps: Int,
        peakCpuTempC: Double,
        peakGpuTempC: Double,
        avgPingMs: Int,
        triggerPressCount: Int,
        durationSec: Int,
        readinessScore: Int
    ) {
        viewModelScope.launch {
            val result = cloudRepo.recordMatchSession(
                profileName = profileName,
                heroName = heroName,
                avgFps = avgFps,
                peakCpuTempC = peakCpuTempC,
                peakGpuTempC = peakGpuTempC,
                avgPingMs = avgPingMs,
                triggerPressCount = triggerPressCount,
                durationSec = durationSec,
                readinessScore = readinessScore
            )
            _cloudActionMessage.value = result.fold(
                onSuccess = { "Match session logged to Firestore telemetry history." },
                onFailure = { err -> "Session save failed: ${err.localizedMessage ?: "Unknown error"}" }
            )
        }
    }

    fun calibrateHudScreenshot(bitmap: Bitmap) {
        viewModelScope.launch {
            _hudCalibrationState.value = AiTaskState.Loading
            try {
                val res = aiRepo.calibrateHudFromScreenshot(bitmap)
                _hudCalibrationState.value = AiTaskState.Success(res)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI HUD calibration timed out", e)
                _hudCalibrationState.value = AiTaskState.Error("AI HUD analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI HUD calibration failed", e)
                _hudCalibrationState.value = AiTaskState.Error(
                    e.localizedMessage ?: "Failed to analyze ROV HUD screenshot."
                )
            }
        }
    }

    fun generateCounterStrategy(enemyHeroes: String, preferredRole: RovHeroRole) {
        viewModelScope.launch {
            _counterStrategyState.value = AiTaskState.Loading
            try {
                val res = aiRepo.generateCounterStrategy(enemyHeroes, preferredRole)
                _counterStrategyState.value = AiTaskState.Success(res)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Counter-Pick generation timed out", e)
                _counterStrategyState.value = AiTaskState.Error("AI strategist timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Counter-Pick generation failed", e)
                _counterStrategyState.value = AiTaskState.Error(
                    e.localizedMessage ?: "Failed to generate counter strategy."
                )
            }
        }
    }

    fun sendAgentCommand(prompt: String, skillExecutor: AgentSkillExecutor) {
        val clean = prompt.trim()
        if (clean.isEmpty() || _agentBusy.value) return
        val userMsg = AgentChatMessage(
            id = System.currentTimeMillis(),
            isUser = true,
            text = clean
        )
        val priorHistory = _agentMessages.value
        _agentMessages.value = priorHistory + userMsg
        _agentError.value = null
        _agentBusy.value = true

        viewModelScope.launch {
            try {
                val (reply, executedSkills) = agentRepo.runAgentTurn(
                    userPrompt = clean,
                    historyMessages = priorHistory,
                    skillExecutor = skillExecutor
                )
                val agentMsg = AgentChatMessage(
                    id = System.currentTimeMillis() + 1L,
                    isUser = false,
                    text = reply,
                    executedSkills = executedSkills
                )
                _agentMessages.value = _agentMessages.value + agentMsg
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "XBOOST Agent timed out", e)
                _agentError.value = "AI Agent request timed out. Please retry."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "XBOOST Agent failed", e)
                _agentError.value = e.localizedMessage ?: "XBOOST AI Agent encountered an error."
            } finally {
                _agentBusy.value = false
            }
        }
    }

    fun clearAgentChat() {
        _agentMessages.value = emptyList()
        _agentError.value = null
    }

    fun clearCloudMessage() {
        _cloudActionMessage.value = null
    }
}
