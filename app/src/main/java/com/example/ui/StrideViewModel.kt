package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiCoachRepository
import com.example.data.AthleteProfile
import com.example.data.ChatMessage
import com.example.data.ExperienceLevel
import com.example.data.FitnessDataSource
import com.example.data.FitnessGoal
import com.example.data.RunSession
import com.example.data.TrackingSource
import com.example.data.WorkoutLog
import com.example.data.WorkoutTemplate
import com.example.location.GpsCoordinate
import com.example.location.GpsMileTracker
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface AiPlanUiState {
    data object Idle : AiPlanUiState
    data object Loading : AiPlanUiState
    data class Success(val plan: WorkoutTemplate) : AiPlanUiState
    data class Error(val message: String) : AiPlanUiState
}

data class LiveRunUiState(
    val isTracking: Boolean = false,
    val isPaused: Boolean = false,
    val distanceMiles: Double = 0.0,
    val elapsedSeconds: Long = 0L,
    val routePoints: List<GpsCoordinate> = emptyList(),
    val lastAccuracyMeters: Float? = null,
    val gpsError: String? = null
) {
    val avgPaceSecPerMile: Long
        get() = if (distanceMiles >= 0.02 && elapsedSeconds > 0L) {
            (elapsedSeconds / distanceMiles).toLong().coerceIn(120L, 3600L)
        } else 0L

    val estimatedCalories: Int
        get() = (distanceMiles * 105.0).roundToInt()
}

class StrideViewModel(
    private val fitnessRepository: FitnessDataSource,
    private val aiCoachRepository: AiCoachRepository,
    private val currentUserId: String,
    val defaultDisplayName: String
) : ViewModel() {

    val profileState: StateFlow<DataUiState<AthleteProfile?>> =
        fitnessRepository.observeProfile(currentUserId)
            .map<AthleteProfile?, DataUiState<AthleteProfile?>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing profile", rootError)
                emit(DataUiState.Error(rootError.message ?: "Failed to load athlete profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = DataUiState.Loading
            )

    val workoutsState: StateFlow<DataUiState<List<WorkoutLog>>> =
        fitnessRepository.observeWorkouts(currentUserId)
            .map<List<WorkoutLog>, DataUiState<List<WorkoutLog>>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing workouts", rootError)
                emit(DataUiState.Error(rootError.message ?: "Failed to load workouts"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = DataUiState.Loading
            )

    val runsState: StateFlow<DataUiState<List<RunSession>>> =
        fitnessRepository.observeRuns(currentUserId)
            .map<List<RunSession>, DataUiState<List<RunSession>>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing runs", rootError)
                emit(DataUiState.Error(rootError.message ?: "Failed to load runs"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = DataUiState.Loading
            )

    private val _actionBanner = MutableStateFlow<String?>(null)
    val actionBanner: StateFlow<String?> = _actionBanner.asStateFlow()

    private val _isSavingProfile = MutableStateFlow(false)
    val isSavingProfile: StateFlow<Boolean> = _isSavingProfile.asStateFlow()

    private val _activeTemplate = MutableStateFlow<WorkoutTemplate?>(null)
    val activeTemplate: StateFlow<WorkoutTemplate?> = _activeTemplate.asStateFlow()

    private val _liveRunState = MutableStateFlow(LiveRunUiState())
    val liveRunState: StateFlow<LiveRunUiState> = _liveRunState.asStateFlow()

    private val _analyzingRunId = MutableStateFlow<String?>(null)
    val analyzingRunId: StateFlow<String?> = _analyzingRunId.asStateFlow()

    private val _aiPlanState = MutableStateFlow<AiPlanUiState>(AiPlanUiState.Idle)
    val aiPlanState: StateFlow<AiPlanUiState> = _aiPlanState.asStateFlow()

    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome",
                isFromUser = false,
                text = "Hey! I'm StrideCoach AI. Ask me for custom 16+ workouts, mile pacing strategy, warm-ups, or recovery tips tailored to your logged runs."
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatStreaming = MutableStateFlow(false)
    val isChatStreaming: StateFlow<Boolean> = _isChatStreaming.asStateFlow()

    private val _coachError = MutableStateFlow<String?>(null)
    val coachError: StateFlow<String?> = _coachError.asStateFlow()

    private val conversationHistory = mutableListOf<Content>()
    private var timerJob: Job? = null
    private var gpsJob: Job? = null

    fun clearBanner() {
        _actionBanner.value = null
    }

    fun clearCoachError() {
        _coachError.value = null
    }

    fun createProfile(
        displayName: String,
        goal: FitnessGoal,
        level: ExperienceLevel,
        weeklyMileGoal: Double
    ) {
        viewModelScope.launch {
            _isSavingProfile.value = true
            val result = fitnessRepository.createProfile(displayName, goal, level, weeklyMileGoal)
            _isSavingProfile.value = false
            result.onFailure { err ->
                _actionBanner.value = err.localizedMessage ?: "Could not save profile."
            }
        }
    }

    fun updateGoals(
        displayName: String,
        goal: FitnessGoal,
        level: ExperienceLevel,
        weeklyMileGoal: Double
    ) {
        viewModelScope.launch {
            _isSavingProfile.value = true
            val result = fitnessRepository.updateGoals(displayName, goal, level, weeklyMileGoal)
            _isSavingProfile.value = false
            result.onSuccess {
                _actionBanner.value = "Training goals updated."
            }.onFailure { err ->
                _actionBanner.value = err.localizedMessage ?: "Could not update goals."
            }
        }
    }

    fun activateProPass() {
        viewModelScope.launch {
            val result = fitnessRepository.updateMembershipPass(activatePro = true)
            result.onSuccess {
                _actionBanner.value = "StrideCoach Pro Pass ($5.99/mo) activated!"
            }.onFailure { err ->
                _actionBanner.value = err.localizedMessage ?: "Failed to activate membership pass."
            }
        }
    }

    fun cancelProPass() {
        viewModelScope.launch {
            val result = fitnessRepository.updateMembershipPass(activatePro = false)
            result.onSuccess {
                _actionBanner.value = "Pro Pass cancelled. Free Athlete tier remains active."
            }.onFailure { err ->
                _actionBanner.value = err.localizedMessage ?: "Failed to update membership pass."
            }
        }
    }

    fun openWorkoutSession(template: WorkoutTemplate) {
        _activeTemplate.value = template
    }

    fun closeWorkoutSession() {
        _activeTemplate.value = null
    }

    fun saveWorkoutSession(template: WorkoutTemplate, completedCount: Int) {
        viewModelScope.launch {
            val total = template.exercises.size.coerceAtLeast(1)
            val isDone = completedCount >= total
            val summary = template.exercises.joinToString(", ") { "${it.name} (${it.setsReps})" }
            val result = fitnessRepository.logWorkout(
                title = template.title,
                category = template.category,
                durationMinutes = template.durationMinutes,
                caloriesBurned = template.estimatedCalories,
                completedExercises = completedCount,
                totalExercises = total,
                exerciseSummary = summary,
                aiGenerated = template.aiGenerated,
                completed = isDone
            )
            result.onSuccess {
                _activeTemplate.value = null
                _actionBanner.value = if (isDone) "Workout completed and saved!" else "Workout progress saved."
            }.onFailure { err ->
                _actionBanner.value = err.localizedMessage ?: "Could not save workout."
            }
        }
    }

    fun completeSavedWorkout(workout: WorkoutLog) {
        viewModelScope.launch {
            val result = fitnessRepository.completeWorkout(workout.id, workout.totalExercises)
            result.onSuccess {
                _actionBanner.value = "${workout.title} marked complete!"
            }.onFailure { err ->
                _actionBanner.value = err.localizedMessage ?: "Could not update workout."
            }
        }
    }

    fun deleteWorkout(workoutId: String) {
        viewModelScope.launch {
            fitnessRepository.deleteWorkout(workoutId).onFailure { err ->
                _actionBanner.value = err.localizedMessage ?: "Could not delete workout."
            }
        }
    }

    // --- GPS Mile Tracker ---

    fun startLiveRun(gpsTracker: GpsMileTracker) {
        _liveRunState.value = LiveRunUiState(isTracking = true, isPaused = false)
        startTimerLoop()
        startGpsLoop(gpsTracker)
    }

    fun pauseLiveRun() {
        timerJob?.cancel()
        gpsJob?.cancel()
        _liveRunState.update { it.copy(isPaused = true) }
    }

    fun resumeLiveRun(gpsTracker: GpsMileTracker) {
        _liveRunState.update { it.copy(isPaused = false, gpsError = null) }
        startTimerLoop()
        startGpsLoop(gpsTracker)
    }

    fun discardLiveRun() {
        timerJob?.cancel()
        gpsJob?.cancel()
        _liveRunState.value = LiveRunUiState()
    }

    fun finishAndSaveLiveRun(title: String, notes: String?) {
        val snapshot = _liveRunState.value
        timerJob?.cancel()
        gpsJob?.cancel()
        viewModelScope.launch {
            val safeDistance = snapshot.distanceMiles.coerceAtLeast(0.01)
            val safeSeconds = snapshot.elapsedSeconds.coerceAtLeast(1L)
            val result = fitnessRepository.saveRunSession(
                title = title.ifBlank { "Outdoor GPS Run" },
                distanceMiles = safeDistance,
                durationSeconds = safeSeconds,
                trackingSource = TrackingSource.GPS,
                notes = notes
            )
            result.onSuccess {
                _liveRunState.value = LiveRunUiState()
                _actionBanner.value = "Run saved (${String.format("%.2f", safeDistance)} mi)!"
            }.onFailure { err ->
                _actionBanner.value = err.localizedMessage ?: "Could not save run."
            }
        }
    }

    fun saveManualRun(
        title: String,
        distanceMiles: Double,
        durationMinutes: Int,
        durationSecondsExtra: Int,
        notes: String?
    ) {
        viewModelScope.launch {
            val totalSeconds = ((durationMinutes * 60L) + durationSecondsExtra).coerceAtLeast(1L)
            val result = fitnessRepository.saveRunSession(
                title = title.ifBlank { "Logged Mile Run" },
                distanceMiles = distanceMiles.coerceIn(0.01, 200.0),
                durationSeconds = totalSeconds,
                trackingSource = TrackingSource.MANUAL,
                notes = notes
            )
            result.onSuccess {
                _actionBanner.value = "Run logged (${String.format("%.2f", distanceMiles)} mi)!"
            }.onFailure { err ->
                _actionBanner.value = err.localizedMessage ?: "Failed to log run."
            }
        }
    }

    fun deleteRun(runId: String) {
        viewModelScope.launch {
            fitnessRepository.deleteRun(runId).onFailure { err ->
                _actionBanner.value = err.localizedMessage ?: "Failed to delete run."
            }
        }
    }

    fun analyzeRunWithAi(run: RunSession) {
        viewModelScope.launch {
            _analyzingRunId.value = run.id
            _coachError.value = null
            try {
                val analysis = aiCoachRepository.analyzeRun(run, buildAthleteSummary())
                fitnessRepository.attachRunAiFeedback(run.id, analysis)
                    .onSuccess {
                        _actionBanner.value = "AI Coach analysis saved to your run!"
                    }
                    .onFailure { err ->
                        _actionBanner.value = err.localizedMessage ?: "Could not save AI feedback."
                    }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI run analysis timed out", e)
                _actionBanner.value = "AI Coach timed out after 60s. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI run analysis failed", e)
                _actionBanner.value = e.localizedMessage ?: "AI Coach could not analyze this run."
            } finally {
                _analyzingRunId.value = null
            }
        }
    }

    // --- AI Coach Chat & Structured Workout Generator ---

    fun sendCoachMessage(prompt: String) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty() || _isChatStreaming.value) return

        val userMsg = ChatMessage(
            id = "u_${System.currentTimeMillis()}",
            isFromUser = true,
            text = trimmed
        )
        val assistantMsgId = "a_${System.currentTimeMillis()}"
        val placeholderMsg = ChatMessage(
            id = assistantMsgId,
            isFromUser = false,
            text = "",
            isStreaming = true
        )

        _coachError.value = null
        _isChatStreaming.value = true
        _chatMessages.update { it + userMsg + placeholderMsg }

        viewModelScope.launch {
            var latestReply = ""
            try {
                aiCoachRepository.streamCoachReply(
                    userMessage = trimmed,
                    priorHistory = conversationHistory.toList(),
                    athleteSummary = buildAthleteSummary()
                ).collect { accumulated ->
                    latestReply = accumulated
                    _chatMessages.update { list ->
                        list.map { msg ->
                            if (msg.id == assistantMsgId) {
                                msg.copy(text = accumulated, isStreaming = true)
                            } else msg
                        }
                    }
                }

                _chatMessages.update { list ->
                    list.map { msg ->
                        if (msg.id == assistantMsgId) {
                            msg.copy(text = latestReply, isStreaming = false)
                        } else msg
                    }
                }
                conversationHistory.add(content("user") { text(trimmed) })
                conversationHistory.add(content("model") { text(latestReply) })
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Coach stream timed out", e)
                removeStreamingPlaceholder(assistantMsgId)
                _coachError.value = "AI Coach timed out after 60 seconds. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Coach stream failed", e)
                removeStreamingPlaceholder(assistantMsgId)
                _coachError.value = e.localizedMessage ?: "AI Coach failed to respond."
            } finally {
                _isChatStreaming.value = false
            }
        }
    }

    fun generateAiWorkoutPlan(focusPrompt: String, durationMinutes: Int) {
        val profile = (profileState.value as? DataUiState.Success)?.data
        val isPro = profile?.hasProAccess == true
        val used = profile?.aiPlansUsedToday ?: 0L
        if (!isPro && used >= FREE_AI_PLAN_LIMIT) {
            _aiPlanState.value = AiPlanUiState.Error(
                "Free tier includes $FREE_AI_PLAN_LIMIT custom AI workout plans. Activate StrideCoach Pro ($5.99/mo) for unlimited AI workout generation!"
            )
            return
        }

        viewModelScope.launch {
            _aiPlanState.value = AiPlanUiState.Loading
            try {
                val plan = aiCoachRepository.generateWorkoutPlan(
                    focusPrompt = focusPrompt,
                    durationMinutes = durationMinutes,
                    athleteSummary = buildAthleteSummary()
                )
                fitnessRepository.incrementAiPlansUsed()
                _aiPlanState.value = AiPlanUiState.Success(plan)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI workout plan timed out", e)
                _aiPlanState.value = AiPlanUiState.Error("Workout generation timed out after 60s. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI workout generation failed", e)
                _aiPlanState.value = AiPlanUiState.Error(
                    e.localizedMessage ?: "Failed to generate AI workout plan."
                )
            }
        }
    }

    private fun removeStreamingPlaceholder(id: String) {
        _chatMessages.update { list -> list.filterNot { it.id == id && it.text.isBlank() } }
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                _liveRunState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1L) }
            }
        }
    }

    private fun startGpsLoop(gpsTracker: GpsMileTracker) {
        gpsJob?.cancel()
        gpsJob = viewModelScope.launch {
            try {
                gpsTracker.locationUpdates().collect { point ->
                    _liveRunState.update { current ->
                        val prev = current.routePoints.lastOrNull()
                        val deltaMiles = if (prev != null) {
                            val d = GpsMileTracker.distanceMilesBetween(prev, point)
                            if (d in 0.001..0.25) d else 0.0
                        } else 0.0
                        val shouldAppend = prev == null || deltaMiles > 0.001
                        current.copy(
                            distanceMiles = current.distanceMiles + deltaMiles,
                            routePoints = if (shouldAppend) (current.routePoints + point).takeLast(300) else current.routePoints,
                            lastAccuracyMeters = point.accuracyMeters,
                            gpsError = null
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "GPS updates failed", e)
                _liveRunState.update {
                    it.copy(gpsError = e.localizedMessage ?: "GPS unavailable. You can still log miles manually.")
                }
            }
        }
    }

    private fun buildAthleteSummary(): String {
        val profile = (profileState.value as? DataUiState.Success)?.data
        val runs = (runsState.value as? DataUiState.Success)?.data.orEmpty()
        val workouts = (workoutsState.value as? DataUiState.Success)?.data.orEmpty()
        val totalMiles = runs.sumOf { it.distanceMiles }
        val completedWorkouts = workouts.count { it.status == "COMPLETED" }
        val lastRunText = runs.firstOrNull()?.let {
            "${"%.2f".format(it.distanceMiles)} mi in ${it.durationSeconds / 60}m"
        } ?: "none yet"

        return buildString {
            append("Age: 16+, ")
            append("Goal: ${profile?.goalEnum?.label ?: "Hybrid Athlete"}, ")
            append("Level: ${profile?.levelEnum?.label ?: "Intermediate"}, ")
            append("Weekly Mile Goal: ${profile?.weeklyMileGoal ?: 12.0} mi, ")
            append("Total Logged Miles: ${"%.2f".format(totalMiles)} mi across ${runs.size} runs (latest: $lastRunText), ")
            append("Completed Workouts: $completedWorkouts")
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        gpsJob?.cancel()
    }

    companion object {
        private const val TAG = "StrideVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L
        const val FREE_AI_PLAN_LIMIT = 3L
    }
}
