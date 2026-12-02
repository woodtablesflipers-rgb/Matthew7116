package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

class AiCoachRepository {

    private val coachSystemInstruction = content {
        text(
            """
            You are StrideCoach AI, an encouraging, knowledgeable fitness and running coach for athletes aged 16 and older.
            Guidelines:
            - Keep guidance safe, age-appropriate (16+), evidence-based, and strictly PG-13.
            - Emphasize proper warm-ups, progressive overload, hydration, rest days, and injury prevention.
            - Never diagnose medical conditions or prescribe supplements/drugs; advise seeing a doctor or athletic trainer for sharp pain or injury.
            - Keep chat responses crisp, structured, and actionable (2 to 4 short paragraphs or bullet points).
            """.trimIndent()
        )
    }

    private val chatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            systemInstruction = coachSystemInstruction
        )
    }

    private val workoutPlanSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short workout title under 60 characters"),
            "category" to Schema.enumeration(
                values = listOf("STRENGTH", "HIIT", "CORE_MOBILITY", "RUNNING_PREP", "AI_CUSTOM"),
                description = "Workout category"
            ),
            "durationMinutes" to Schema.integer(description = "Total workout duration in minutes (15 to 60)"),
            "estimatedCalories" to Schema.integer(description = "Estimated calories burned"),
            "intensityLabel" to Schema.string(description = "Short intensity label like Moderate or High Output"),
            "exercises" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Exercise name"),
                        "setsReps" to Schema.string(description = "Sets, reps, or time e.g. 3 x 12"),
                        "focusTip" to Schema.string(description = "One-sentence coaching form cue")
                    )
                ),
                description = "4 to 6 exercises including warm-up or cool-down"
            )
        )
    )

    private val structuredWorkoutModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = workoutPlanSchema
            },
            systemInstruction = coachSystemInstruction
        )
    }

    fun streamCoachReply(
        userMessage: String,
        priorHistory: List<Content>,
        athleteSummary: String
    ): Flow<String> = flow {
        val chat = chatModel.startChat(history = priorHistory)
        val enrichedPrompt = buildString {
            appendLine("[Athlete Context: $athleteSummary]")
            appendLine()
            append(userMessage.trim())
        }
        val accumulated = StringBuilder()
        withTimeout(60_000L) {
            chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                val chunkText = chunk.text.orEmpty()
                if (chunkText.isNotEmpty()) {
                    accumulated.append(chunkText)
                    emit(accumulated.toString())
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("AI Coach returned an empty response.")
        }
    }

    suspend fun generateWorkoutPlan(
        focusPrompt: String,
        durationMinutes: Int,
        athleteSummary: String
    ): WorkoutTemplate {
        val prompt = """
            Create a safe, energizing 16+ fitness workout plan.
            Athlete context: $athleteSummary
            Requested focus: $focusPrompt
            Target duration: $durationMinutes minutes
        """.trimIndent()

        val response = withTimeout(60_000L) {
            structuredWorkoutModel.generateContent(prompt)
        }
        val jsonText = response.text ?: throw IllegalStateException("AI Coach returned an empty workout plan.")
        val json = JSONObject(jsonText)

        val title = json.optString("title", "AI Custom Session").take(80)
        val categoryRaw = json.optString("category", "AI_CUSTOM")
        val category = WorkoutCategory.fromRaw(categoryRaw)
        val duration = json.optInt("durationMinutes", durationMinutes).coerceIn(10, 90)
        val calories = json.optInt("estimatedCalories", duration * 8).coerceIn(50, 1500)
        val intensity = json.optString("intensityLabel", "AI Tailored")

        val exercisesArray = json.getJSONArray("exercises")
        val exercises = (0 until exercisesArray.length()).map { idx ->
            val obj = exercisesArray.getJSONObject(idx)
            ExerciseItem(
                name = obj.optString("name", "Exercise ${idx + 1}"),
                setsReps = obj.optString("setsReps", "3 x 10"),
                focusTip = obj.optString("focusTip", "Move with controlled tempo and steady breathing.")
            )
        }

        return WorkoutTemplate(
            id = "ai_${System.currentTimeMillis()}",
            title = title,
            category = category,
            durationMinutes = duration,
            estimatedCalories = calories,
            intensityLabel = intensity,
            exercises = exercises,
            aiGenerated = true
        )
    }

    suspend fun analyzeRun(
        run: RunSession,
        athleteSummary: String
    ): String {
        val paceMin = run.avgPaceSecPerMile / 60
        val paceSec = run.avgPaceSecPerMile % 60
        val prompt = """
            Analyze this running session for a 16+ athlete and give 3 concise coaching takeaways (pacing, recovery/hydration, and next run suggestion):
            - Athlete context: $athleteSummary
            - Run Title: ${run.title}
            - Distance: ${"%.2f".format(run.distanceMiles)} miles
            - Duration: ${run.durationSeconds / 60}m ${run.durationSeconds % 60}s
            - Average Pace: $paceMin:${"%02d".format(paceSec)} /mi
            - Tracking Source: ${run.sourceEnum.label}
            - Runner Notes: ${run.notes ?: "None"}
        """.trimIndent()

        val response = withTimeout(60_000L) {
            chatModel.generateContent(prompt)
        }
        return response.text?.trim()?.takeIf { it.isNotEmpty() }
            ?: throw IllegalStateException("AI Coach returned an empty run analysis.")
    }
}
