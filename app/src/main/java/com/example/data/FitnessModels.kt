package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class FitnessGoal(val label: String, val subtitle: String) {
    RUNNING_ENDURANCE("Running Endurance", "Build aerobic mileage and faster mile splits"),
    STRENGTH_POWER("Strength & Power", "Lean muscle, compound lifts, and athletic force"),
    HIIT_MOBILITY("HIIT & Mobility", "Metabolic conditioning, agility, and recovery"),
    HYBRID_ATHLETE("Hybrid Athlete", "Balanced running miles and strength workouts");

    companion object {
        fun fromRaw(raw: String): FitnessGoal =
            entries.firstOrNull { it.name == raw } ?: HYBRID_ATHLETE
    }
}

enum class ExperienceLevel(val label: String) {
    BEGINNER("Beginner"),
    INTERMEDIATE("Intermediate"),
    ADVANCED("Advanced");

    companion object {
        fun fromRaw(raw: String): ExperienceLevel =
            entries.firstOrNull { it.name == raw } ?: INTERMEDIATE
    }
}

enum class MembershipStatus(val label: String) {
    FREE("Free Athlete"),
    PRO_ACTIVE("Pro Pass • $5.99/mo"),
    PRO_CANCELLED("Pro Cancelled");

    companion object {
        fun fromRaw(raw: String): MembershipStatus =
            entries.firstOrNull { it.name == raw } ?: FREE
    }
}

enum class WorkoutCategory(val label: String) {
    STRENGTH("Strength"),
    HIIT("HIIT"),
    CORE_MOBILITY("Core & Mobility"),
    RUNNING_PREP("Run Prep"),
    AI_CUSTOM("AI Coach Plan");

    companion object {
        fun fromRaw(raw: String): WorkoutCategory =
            entries.firstOrNull { it.name == raw } ?: STRENGTH
    }
}

enum class WorkoutStatus {
    IN_PROGRESS,
    COMPLETED;

    companion object {
        fun fromRaw(raw: String): WorkoutStatus =
            entries.firstOrNull { it.name == raw } ?: IN_PROGRESS
    }
}

enum class TrackingSource(val label: String) {
    GPS("GPS Live"),
    MANUAL("Manual Log");

    companion object {
        fun fromRaw(raw: String): TrackingSource =
            entries.firstOrNull { it.name == raw } ?: GPS
    }
}

@Keep
@IgnoreExtraProperties
data class AthleteProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val ageConfirmed16Plus: Boolean = false,
    val fitnessGoal: String = FitnessGoal.HYBRID_ATHLETE.name,
    val experienceLevel: String = ExperienceLevel.INTERMEDIATE.name,
    val weeklyMileGoal: Double = 12.0,
    val membershipStatus: String = MembershipStatus.FREE.name,
    val membershipPlanPriceUsd: Double = 0.0,
    val membershipPassCode: String = "",
    val membershipUpdatedAt: Timestamp? = null,
    val aiPlansUsedToday: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val goalEnum: FitnessGoal get() = FitnessGoal.fromRaw(fitnessGoal)
    val levelEnum: ExperienceLevel get() = ExperienceLevel.fromRaw(experienceLevel)
    val membershipEnum: MembershipStatus get() = MembershipStatus.fromRaw(membershipStatus)
    val hasProAccess: Boolean get() = membershipEnum == MembershipStatus.PRO_ACTIVE
}

@Keep
@IgnoreExtraProperties
data class WorkoutLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = WorkoutCategory.STRENGTH.name,
    val durationMinutes: Long = 30L,
    val caloriesBurned: Long = 220L,
    val completedExercises: Long = 0L,
    val totalExercises: Long = 1L,
    val exerciseSummary: String? = null,
    val aiGenerated: Boolean = false,
    val status: String = WorkoutStatus.IN_PROGRESS.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: WorkoutCategory get() = WorkoutCategory.fromRaw(category)
    val statusEnum: WorkoutStatus get() = WorkoutStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class RunSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val distanceMiles: Double = 0.0,
    val durationSeconds: Long = 0L,
    val avgPaceSecPerMile: Long = 0L,
    val caloriesBurned: Long = 0L,
    val trackingSource: String = TrackingSource.GPS.name,
    val notes: String? = null,
    val aiFeedback: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val sourceEnum: TrackingSource get() = TrackingSource.fromRaw(trackingSource)
}

data class ExerciseItem(
    val name: String,
    val setsReps: String,
    val focusTip: String
)

data class WorkoutTemplate(
    val id: String,
    val title: String,
    val category: WorkoutCategory,
    val durationMinutes: Int,
    val estimatedCalories: Int,
    val intensityLabel: String,
    val exercises: List<ExerciseItem>,
    val aiGenerated: Boolean = false
)

data class ChatMessage(
    val id: String,
    val isFromUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

object CuratedWorkouts {
    val templates: List<WorkoutTemplate> = listOf(
        WorkoutTemplate(
            id = "tpl_runner_power",
            title = "Runner's Lower Body & Stability",
            category = WorkoutCategory.RUNNING_PREP,
            durationMinutes = 28,
            estimatedCalories = 240,
            intensityLabel = "16+ Athletic",
            exercises = listOf(
                ExerciseItem("Walking Lunges", "3 x 12 / leg", "Keep torso tall and drive through front heel"),
                ExerciseItem("Single-Leg Glute Bridge", "3 x 15 / side", "Pause 1s at top to activate posterior chain"),
                ExerciseItem("Eccentric Calf Raises", "3 x 15", "3-second slow lower for Achilles resilience"),
                ExerciseItem("Lateral Band Steps", "3 x 20 steps", "Stay low in athletic quarter-squat"),
                ExerciseItem("Dead Bug Core Control", "3 x 12 / side", "Press lower back firmly into mat")
            )
        ),
        WorkoutTemplate(
            id = "tpl_upper_push_pull",
            title = "Upper Body Strength Circuit",
            category = WorkoutCategory.STRENGTH,
            durationMinutes = 35,
            estimatedCalories = 310,
            intensityLabel = "Moderate-High",
            exercises = listOf(
                ExerciseItem("Tempo Push-Ups", "4 x 12", "2 seconds down, explosive press up"),
                ExerciseItem("Inverted or Dumbbell Rows", "4 x 10", "Squeeze shoulder blades cleanly at peak"),
                ExerciseItem("Pike or Overhead Press", "3 x 10", "Brace ribs down and keep neck neutral"),
                ExerciseItem("Tricep Bench Dips", "3 x 12", "Keep shoulders packed down away from ears"),
                ExerciseItem("Forearm Plank Shoulder Taps", "3 x 30s", "Minimize hip sway with wide stance")
            )
        ),
        WorkoutTemplate(
            id = "tpl_hiit_engine",
            title = "Track Conditioning HIIT 20",
            category = WorkoutCategory.HIIT,
            durationMinutes = 20,
            estimatedCalories = 290,
            intensityLabel = "High Output",
            exercises = listOf(
                ExerciseItem("High-Knee Sprint March", "4 x 40s / 20s rest", "Fast arm drive at 90-degree elbows"),
                ExerciseItem("Squat Jumps (Soft Landing)", "4 x 12", "Absorb landing quietly through hips"),
                ExerciseItem("Mountain Climbers", "4 x 35s", "Keep wrists stacked directly under shoulders"),
                ExerciseItem("Skater Bounds", "4 x 14", "Stick single-leg balance on each side"),
                ExerciseItem("90/90 Hip & Hamstring Stretch", "3 min cool-down", "Slow nasal breathing to lower heart rate")
            )
        ),
        WorkoutTemplate(
            id = "tpl_core_mobility",
            title = "Runner Core & Mobility Reset",
            category = WorkoutCategory.CORE_MOBILITY,
            durationMinutes = 18,
            estimatedCalories = 120,
            intensityLabel = "Recovery",
            exercises = listOf(
                ExerciseItem("World's Greatest Stretch", "2 x 6 / side", "Open thoracic spine toward front knee"),
                ExerciseItem("Hollow Body Hold", "3 x 30s", "Tuck pelvis and breathe steadily"),
                ExerciseItem("Bird-Dog Reach", "3 x 10 / side", "Extend heel and thumb in straight line"),
                ExerciseItem("Pigeon & Hip Flexor Flow", "2 x 45s / side", "Release tight stride hip flexors")
            )
        )
    )
}
