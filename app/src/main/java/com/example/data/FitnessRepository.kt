package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToLong

class FitnessRepository(
    private val db: FirebaseFirestore
) : FitnessDataSource {
    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    override fun observeProfile(userId: String): Flow<AthleteProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            AthleteProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override fun observeWorkouts(userId: String): Flow<List<WorkoutLog>> = flow {
        val path = "users/$userId/workouts"
        emitAll(
            db.collection("users").document(userId).collection("workouts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WorkoutLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeRuns(userId: String): Flow<List<RunSession>> = flow {
        val path = "users/$userId/runs"
        emitAll(
            db.collection("users").document(userId).collection("runs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RunSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun createProfile(
        displayName: String,
        goal: FitnessGoal,
        level: ExperienceLevel,
        weeklyMileGoal: Double
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().ifBlank { "Athlete" }.take(60)
            val clampedMiles = weeklyMileGoal.coerceIn(1.0, 150.0)
            val passSuffix = uid.takeLast(4).uppercase().padStart(4, '0')
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "displayName" to cleanName,
                "ageConfirmed16Plus" to true,
                "fitnessGoal" to goal.name,
                "experienceLevel" to level.name,
                "weeklyMileGoal" to clampedMiles,
                "membershipStatus" to MembershipStatus.FREE.name,
                "membershipPlanPriceUsd" to 0.0,
                "membershipPassCode" to "SC-FREE-$passSuffix",
                "aiPlansUsedToday" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateGoals(
        displayName: String,
        goal: FitnessGoal,
        level: ExperienceLevel,
        weeklyMileGoal: Double
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().ifBlank { "Athlete" }.take(60)
            val clampedMiles = weeklyMileGoal.coerceIn(1.0, 150.0)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "fitnessGoal" to goal.name,
                    "experienceLevel" to level.name,
                    "weeklyMileGoal" to clampedMiles,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateMembershipPass(activatePro: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val passSuffix = uid.takeLast(4).uppercase().padStart(4, '0')
            val status = if (activatePro) MembershipStatus.PRO_ACTIVE else MembershipStatus.PRO_CANCELLED
            val price = if (activatePro) 5.99 else 0.0
            val code = if (activatePro) "SC-PRO-$passSuffix" else "SC-FREE-$passSuffix"
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "membershipStatus" to status.name,
                    "membershipPlanPriceUsd" to price,
                    "membershipPassCode" to code,
                    "membershipUpdatedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun incrementAiPlansUsed(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "aiPlansUsedToday" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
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
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workouts"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("workouts").document()
            docPath = docRef.path

            val safeTitle = title.trim().ifBlank { "Workout Session" }.take(80)
            val safeTotal = totalExercises.coerceIn(1, 50)
            val safeCompleted = completedExercises.coerceIn(0, safeTotal)
            val safeDuration = durationMinutes.coerceIn(1, 300)
            val safeCalories = caloriesBurned.coerceIn(0, 5000)
            val safeSummary = exerciseSummary?.trim()?.take(1000)?.takeIf { it.isNotEmpty() }

            val payload = mapOf(
                "userId" to uid,
                "title" to safeTitle,
                "category" to category.name,
                "durationMinutes" to safeDuration.toLong(),
                "caloriesBurned" to safeCalories.toLong(),
                "completedExercises" to safeCompleted.toLong(),
                "totalExercises" to safeTotal.toLong(),
                "exerciseSummary" to safeSummary,
                "aiGenerated" to aiGenerated,
                "status" to if (completed) WorkoutStatus.COMPLETED.name else WorkoutStatus.IN_PROGRESS.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun completeWorkout(workoutId: String, totalExercises: Long): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workouts/$workoutId"
        return try {
            val uid = requireUserId()
            require(workoutId.isNotBlank()) { "Workout ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("workouts").document(workoutId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "completedExercises" to totalExercises.coerceIn(1L, 50L),
                    "status" to WorkoutStatus.COMPLETED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteWorkout(workoutId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workouts/$workoutId"
        return try {
            val uid = requireUserId()
            require(workoutId.isNotBlank()) { "Workout ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("workouts").document(workoutId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveRunSession(
        title: String,
        distanceMiles: Double,
        durationSeconds: Long,
        trackingSource: TrackingSource,
        notes: String?
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/runs"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("runs").document()
            docPath = docRef.path

            val safeMiles = ((distanceMiles.coerceIn(0.01, 200.0)) * 100.0).roundToLong() / 100.0
            val safeDuration = durationSeconds.coerceIn(1L, 86400L)
            val rawPace = (safeDuration / safeMiles).roundToLong()
            val safePace = rawPace.coerceIn(120L, 3600L)
            val safeCalories = (safeMiles * 105.0).roundToLong().coerceIn(0L, 10000L)
            val safeTitle = title.trim().ifBlank { "Mile Run" }.take(80)
            val safeNotes = notes?.trim()?.take(500)?.takeIf { it.isNotEmpty() }

            val payload = mapOf(
                "userId" to uid,
                "title" to safeTitle,
                "distanceMiles" to safeMiles,
                "durationSeconds" to safeDuration,
                "avgPaceSecPerMile" to safePace,
                "caloriesBurned" to safeCalories,
                "trackingSource" to trackingSource.name,
                "notes" to safeNotes,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun attachRunAiFeedback(runId: String, feedback: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/runs/$runId"
        return try {
            val uid = requireUserId()
            require(runId.isNotBlank()) { "Run ID must not be blank" }
            val safeFeedback = feedback.trim().take(2500)
            val docRef = db.collection("users").document(uid).collection("runs").document(runId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "aiFeedback" to safeFeedback,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteRun(runId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/runs/$runId"
        return try {
            val uid = requireUserId()
            require(runId.isNotBlank()) { "Run ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("runs").document(runId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
