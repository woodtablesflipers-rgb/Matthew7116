package com.example.data

import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID
import kotlin.math.roundToLong

interface FitnessDataSource {
    fun observeProfile(userId: String): Flow<AthleteProfile?>
    fun observeWorkouts(userId: String): Flow<List<WorkoutLog>>
    fun observeRuns(userId: String): Flow<List<RunSession>>

    suspend fun createProfile(
        displayName: String,
        goal: FitnessGoal,
        level: ExperienceLevel,
        weeklyMileGoal: Double
    ): Result<Unit>

    suspend fun updateGoals(
        displayName: String,
        goal: FitnessGoal,
        level: ExperienceLevel,
        weeklyMileGoal: Double
    ): Result<Unit>

    suspend fun updateMembershipPass(activatePro: Boolean): Result<Unit>
    suspend fun incrementAiPlansUsed(): Result<Unit>

    suspend fun logWorkout(
        title: String,
        category: WorkoutCategory,
        durationMinutes: Int,
        caloriesBurned: Int,
        completedExercises: Int,
        totalExercises: Int,
        exerciseSummary: String?,
        aiGenerated: Boolean,
        completed: Boolean
    ): Result<Unit>

    suspend fun completeWorkout(workoutId: String, totalExercises: Long): Result<Unit>
    suspend fun deleteWorkout(workoutId: String): Result<Unit>

    suspend fun saveRunSession(
        title: String,
        distanceMiles: Double,
        durationSeconds: Long,
        trackingSource: TrackingSource,
        notes: String? = null
    ): Result<String>

    suspend fun attachRunAiFeedback(runId: String, feedback: String): Result<Unit>
    suspend fun deleteRun(runId: String): Result<Unit>
}

class GuestFitnessRepository : FitnessDataSource {
    private val _profile = MutableStateFlow<AthleteProfile?>(
        AthleteProfile(
            id = "guest",
            userId = "guest",
            displayName = "Guest Athlete",
            ageConfirmed16Plus = true,
            fitnessGoal = FitnessGoal.HYBRID_ATHLETE.name,
            experienceLevel = ExperienceLevel.INTERMEDIATE.name,
            weeklyMileGoal = 12.0,
            membershipStatus = MembershipStatus.FREE.name,
            membershipPlanPriceUsd = 0.0,
            membershipPassCode = "SC-FREE-TEST",
            aiPlansUsedToday = 0L,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
    )

    private val _workouts = MutableStateFlow<List<WorkoutLog>>(emptyList())
    private val _runs = MutableStateFlow<List<RunSession>>(emptyList())

    override fun observeProfile(userId: String): Flow<AthleteProfile?> = _profile.asStateFlow()

    override fun observeWorkouts(userId: String): Flow<List<WorkoutLog>> = _workouts.asStateFlow()

    override fun observeRuns(userId: String): Flow<List<RunSession>> = _runs.asStateFlow()

    override suspend fun createProfile(
        displayName: String,
        goal: FitnessGoal,
        level: ExperienceLevel,
        weeklyMileGoal: Double
    ): Result<Unit> {
        _profile.value = AthleteProfile(
            id = "guest",
            userId = "guest",
            displayName = displayName.trim().ifBlank { "Guest Athlete" }.take(60),
            ageConfirmed16Plus = true,
            fitnessGoal = goal.name,
            experienceLevel = level.name,
            weeklyMileGoal = weeklyMileGoal.coerceIn(1.0, 150.0),
            membershipStatus = MembershipStatus.FREE.name,
            membershipPlanPriceUsd = 0.0,
            membershipPassCode = "SC-FREE-TEST",
            aiPlansUsedToday = 0L,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        return Result.success(Unit)
    }

    override suspend fun updateGoals(
        displayName: String,
        goal: FitnessGoal,
        level: ExperienceLevel,
        weeklyMileGoal: Double
    ): Result<Unit> {
        _profile.update { current ->
            current?.copy(
                displayName = displayName.trim().ifBlank { "Guest Athlete" }.take(60),
                fitnessGoal = goal.name,
                experienceLevel = level.name,
                weeklyMileGoal = weeklyMileGoal.coerceIn(1.0, 150.0),
                updatedAt = Timestamp.now()
            )
        }
        return Result.success(Unit)
    }

    override suspend fun updateMembershipPass(activatePro: Boolean): Result<Unit> {
        _profile.update { current ->
            current?.copy(
                membershipStatus = if (activatePro) MembershipStatus.PRO_ACTIVE.name else MembershipStatus.PRO_CANCELLED.name,
                membershipPlanPriceUsd = if (activatePro) 5.99 else 0.0,
                membershipPassCode = if (activatePro) "SC-PRO-TEST" else "SC-FREE-TEST",
                membershipUpdatedAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        }
        return Result.success(Unit)
    }

    override suspend fun incrementAiPlansUsed(): Result<Unit> {
        _profile.update { current ->
            current?.copy(
                aiPlansUsedToday = current.aiPlansUsedToday + 1L,
                updatedAt = Timestamp.now()
            )
        }
        return Result.success(Unit)
    }

    override suspend fun logWorkout(
        title: String,
        category: WorkoutCategory,
        durationMinutes: Int,
        caloriesBurned: Int,
        completedExercises: Int,
        totalExercises: Int,
        exerciseSummary: String?,
        aiGenerated: Boolean,
        completed: Boolean
    ): Result<Unit> {
        val safeTotal = totalExercises.coerceIn(1, 50)
        val newLog = WorkoutLog(
            id = "guest_w_${UUID.randomUUID()}",
            userId = "guest",
            title = title.trim().ifBlank { "Workout Session" }.take(80),
            category = category.name,
            durationMinutes = durationMinutes.coerceIn(1, 300).toLong(),
            caloriesBurned = caloriesBurned.coerceIn(0, 5000).toLong(),
            completedExercises = completedExercises.coerceIn(0, safeTotal).toLong(),
            totalExercises = safeTotal.toLong(),
            exerciseSummary = exerciseSummary?.trim()?.take(1000)?.takeIf { it.isNotEmpty() },
            aiGenerated = aiGenerated,
            status = if (completed) WorkoutStatus.COMPLETED.name else WorkoutStatus.IN_PROGRESS.name,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        _workouts.update { listOf(newLog) + it }
        return Result.success(Unit)
    }

    override suspend fun completeWorkout(workoutId: String, totalExercises: Long): Result<Unit> {
        _workouts.update { list ->
            list.map { item ->
                if (item.id == workoutId) {
                    item.copy(
                        completedExercises = totalExercises.coerceIn(1L, 50L),
                        status = WorkoutStatus.COMPLETED.name,
                        updatedAt = Timestamp.now()
                    )
                } else item
            }
        }
        return Result.success(Unit)
    }

    override suspend fun deleteWorkout(workoutId: String): Result<Unit> {
        _workouts.update { list -> list.filterNot { it.id == workoutId } }
        return Result.success(Unit)
    }

    override suspend fun saveRunSession(
        title: String,
        distanceMiles: Double,
        durationSeconds: Long,
        trackingSource: TrackingSource,
        notes: String?
    ): Result<String> {
        val safeMiles = ((distanceMiles.coerceIn(0.01, 200.0)) * 100.0).roundToLong() / 100.0
        val safeDuration = durationSeconds.coerceIn(1L, 86400L)
        val safePace = (safeDuration / safeMiles).roundToLong().coerceIn(120L, 3600L)
        val safeCalories = (safeMiles * 105.0).roundToLong().coerceIn(0L, 10000L)
        val id = "guest_r_${UUID.randomUUID()}"
        val run = RunSession(
            id = id,
            userId = "guest",
            title = title.trim().ifBlank { "Mile Run" }.take(80),
            distanceMiles = safeMiles,
            durationSeconds = safeDuration,
            avgPaceSecPerMile = safePace,
            caloriesBurned = safeCalories,
            trackingSource = trackingSource.name,
            notes = notes?.trim()?.take(500)?.takeIf { it.isNotEmpty() },
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        _runs.update { listOf(run) + it }
        return Result.success(id)
    }

    override suspend fun attachRunAiFeedback(runId: String, feedback: String): Result<Unit> {
        _runs.update { list ->
            list.map { run ->
                if (run.id == runId) {
                    run.copy(aiFeedback = feedback.trim().take(2500), updatedAt = Timestamp.now())
                } else run
            }
        }
        return Result.success(Unit)
    }

    override suspend fun deleteRun(runId: String): Result<Unit> {
        _runs.update { list -> list.filterNot { it.id == runId } }
        return Result.success(Unit)
    }
}
