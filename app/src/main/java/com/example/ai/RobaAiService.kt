package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.AiMessage
import com.example.data.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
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

private const val TAG = "RobaAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class FoodEstimateResult(
    val name: String,
    val servingSize: String,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double,
    val confidenceNote: String
)

data class GeneratedMealPlanResult(
    val title: String,
    val budgetLabel: String,
    val totalCalories: Int,
    val totalProteinG: Int,
    val totalCarbsG: Int,
    val totalFatG: Int,
    val meals: List<String>,
    val groceries: List<GeneratedGroceryItem>
)

data class GeneratedGroceryItem(
    val name: String,
    val category: String,
    val quantityLabel: String,
    val estimatedPriceEtb: Double
)

class RobaAiService {

    private val coachSystemInstruction = content {
        text(
            """
            You are RobaCoach, the supportive AI personal trainer and practical nutrition assistant inside RobaFitness.
            Core principles:
            - Prioritize locally available, affordable whole foods (for Ethiopia: injera, teff, shiro, misir, kik alicha, eggs, chicken, lentils, chickpeas, beans, peanuts, banana, avocado, potatoes, oats, gomen, milk, ergo yogurt).
            - Give realistic, actionable workout plans tailored to the user's location (gym or home), equipment, experience, and recovery state.
            - Always emphasize proper form, progressive overload, hydration, sleep, and rest days when fatigued or sore.
            - Never invent live store prices or store inventory; label prices/calories as estimates.
            - Safety rule: NEVER provide medical diagnoses or claim to replace healthcare professionals. If a user describes sharp pain, injury, dizziness, or medical conditions, advise consulting a licensed healthcare professional.
            - Keep answers crisp, motivating, well-structured, and easy to scan on mobile.
            """.trimIndent()
        )
    }

    private fun coachModel(name: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = name,
            systemInstruction = coachSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryCoach by lazy { coachModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackCoach by lazy { coachModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private val foodVisionSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Estimated dish or food name"),
            "servingSize" to Schema.string(description = "Estimated portion description"),
            "calories" to Schema.integer(description = "Estimated calories kcal"),
            "proteinG" to Schema.double(description = "Estimated protein in grams"),
            "carbsG" to Schema.double(description = "Estimated carbs in grams"),
            "fatG" to Schema.double(description = "Estimated fat in grams"),
            "fiberG" to Schema.double(description = "Estimated fiber in grams"),
            "confidenceNote" to Schema.string(description = "Brief note explaining this is an AI visual estimate")
        )
    )

    private fun visionModel(name: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = name,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = foodVisionSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryVision by lazy { visionModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackVision by lazy { visionModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private val mealPlanSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(),
            "budgetLabel" to Schema.string(),
            "totalCalories" to Schema.integer(),
            "totalProteinG" to Schema.integer(),
            "totalCarbsG" to Schema.integer(),
            "totalFatG" to Schema.integer(),
            "meals" to Schema.array(items = Schema.string(), description = "4 meal descriptions: Breakfast, Lunch, Snack, Dinner"),
            "groceries" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(),
                        "category" to Schema.enumeration(listOf("GRAINS", "PROTEIN", "PRODUCE", "DAIRY", "LEGUMES", "PANTRY")),
                        "quantityLabel" to Schema.string(),
                        "estimatedPriceEtb" to Schema.double()
                    )
                )
            )
        )
    )

    private fun mealPlanModel(name: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = name,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = mealPlanSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryMealPlan by lazy { mealPlanModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackMealPlan by lazy { mealPlanModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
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
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun sanitizeChatHistory(history: List<AiMessage>): List<Content> {
        val raw = history
            .filter { it.content.isNotBlank() }
            .takeLast(12)
        // Gemini requires: (1) first turn must be "user", (2) strict alternation user <-> model,
        // (3) chat history passed to startChat() before sendMessageStream() must end with "model" (or be empty).
        val merged = mutableListOf<Pair<String, String>>()
        for (msg in raw) {
            val geminiRole = if (msg.role.equals("USER", ignoreCase = true)) "user" else "model"
            val text = msg.content.trim()
            if (merged.isEmpty()) {
                if (geminiRole == "user") merged.add(geminiRole to text)
            } else if (merged.last().first == geminiRole) {
                val prev = merged.removeAt(merged.lastIndex)
                merged.add(geminiRole to "${prev.second}\n\n$text")
            } else {
                merged.add(geminiRole to text)
            }
        }
        while (merged.isNotEmpty() && merged.last().first == "user") {
            merged.removeAt(merged.lastIndex)
        }
        return merged.map { (role, text) ->
            content(role) { text(text) }
        }
    }

    private fun mapAiError(e: Exception): String {
        val msg = e.message.orEmpty()
        val lower = msg.lowercase()
        val shortDetail = msg.replace('\n', ' ').trim().take(180)
        return when {
            "app check" in lower || "attestation" in lower || "403" in lower -> {
                val diag = com.example.core.appCheckDiagnosticSummary()
                val source = com.example.core.appCheckTokenSource()
                val hint = if (source == "auto-generated" || source == "persisted") {
                    "No launch debug token was passed, so the device is using an unregistered local debug UUID. Inside AI Studio, restart/reload the preview emulator; in Android Studio, register the DebugAppCheckProvider token from Logcat under Firebase Console → App Check → Apps → Manage debug tokens."
                } else {
                    "Firebase rejected the App Check token. Try restarting/reloading the preview emulator or verifying the debug token in Firebase Console → App Check."
                }
                "HTTP 403: $hint Detail: $shortDetail [$diag]"
            }
            "429" in lower || "quota" in lower || "resource exhausted" in lower || "resource_exhausted" in lower ->
                "AI coach is temporarily busy (rate limit). Please wait a moment and tap Retry."
            "unable to resolve host" in lower || "network" in lower || "failed to connect" in lower || "unknownhost" in lower ->
                "No internet connection detected. Reconnect and tap Retry."
            "400" in lower || "invalid" in lower ->
                "The conversation state became invalid. Tap New Chat or Retry to start fresh."
            "timeout" in lower || "deadline" in lower ->
                "Coach request timed out. Please tap Retry."
            msg.isNotBlank() -> msg
            else -> "RobaCoach could not respond right now. Please try again."
        }
    }

    suspend fun streamCoachReply(
        userMessage: String,
        history: List<AiMessage>,
        profileContext: String,
        onPartial: (String) -> Unit
    ): Result<String> = try {
        val chatHistory = sanitizeChatHistory(history)
        val contextualPrompt = if (chatHistory.isEmpty()) {
            "Athlete profile context:\n$profileContext\n\nUser question:\n$userMessage"
        } else {
            "[Updated context: $profileContext]\n\n$userMessage"
        }
        val full = runWithFallback(primaryCoach, fallbackCoach) { model ->
            val chat = model.startChat(history = chatHistory)
            val sb = StringBuilder()
            chat.sendMessageStream(contextualPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    onPartial(sb.toString())
                }
            }
            sb.toString()
        }
        if (full.isBlank()) {
            Result.failure(IllegalStateException("RobaCoach returned an empty response. Please tap Retry."))
        } else {
            Result.success(full)
        }
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Coach generation timed out", e)
        Result.failure(IllegalStateException("Coach request timed out. Please tap Retry."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Coach generation failed", e)
        Result.failure(IllegalStateException(mapAiError(e), e))
    }

    suspend fun generateQuickInsight(
        prompt: String,
        onPartial: (String) -> Unit = {}
    ): Result<String> = try {
        val full = runWithFallback(primaryCoach, fallbackCoach) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    onPartial(sb.toString())
                }
            }
            sb.toString()
        }
        if (full.isBlank()) Result.failure(IllegalStateException("Empty insight returned."))
        else Result.success(full)
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Insight timed out", e)
        Result.failure(IllegalStateException("AI request timed out. Please retry."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Insight generation failed", e)
        Result.failure(e)
    }

    suspend fun analyzeFoodPhoto(bitmap: Bitmap, hint: String = ""): Result<FoodEstimateResult> = try {
        val prompt = content {
            image(bitmap)
            text(
                "Identify the food items visible in this photo and estimate the total nutrition for the visible serving. " +
                    "Consider local dishes including Ethiopian meals (injera, shiro, misir, kik alicha, tibs, gomen, eggs, avocado, banana) if applicable. " +
                    (if (hint.isNotBlank()) "User note: $hint. " else "") +
                    "Clearly state this is an AI visual estimate and portions may vary."
            )
        }
        val jsonStr = runWithFallback(primaryVision, fallbackVision) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonStr.isBlank()) {
            Result.failure(IllegalStateException("No nutrition estimate returned."))
        } else {
            val json = JSONObject(jsonStr)
            Result.success(
                FoodEstimateResult(
                    name = json.optString("name", "Detected Meal"),
                    servingSize = json.optString("servingSize", "1 estimated plate"),
                    calories = json.optInt("calories", 350).coerceIn(0, 5000),
                    proteinG = json.optDouble("proteinG", 15.0).coerceIn(0.0, 300.0),
                    carbsG = json.optDouble("carbsG", 40.0).coerceIn(0.0, 600.0),
                    fatG = json.optDouble("fatG", 10.0).coerceIn(0.0, 300.0),
                    fiberG = json.optDouble("fiberG", 4.0).coerceIn(0.0, 100.0),
                    confidenceNote = json.optString("confidenceNote", "AI visual estimate — please verify portion size.")
                )
            )
        }
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Food photo analysis timed out", e)
        Result.failure(IllegalStateException("Food photo analysis timed out. Please retry."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Food photo analysis failed", e)
        Result.failure(e)
    }

    suspend fun generateMealPlan(profile: UserProfile?, affordableMode: Boolean): Result<GeneratedMealPlanResult> = try {
        val cal = profile?.calorieTarget ?: 2200L
        val prot = profile?.proteinTargetG ?: 130L
        val carbs = profile?.carbsTargetG ?: 250L
        val fat = profile?.fatTargetG ?: 65L
        val country = profile?.country ?: "Ethiopia"
        val city = profile?.city ?: "Addis Ababa"
        val diet = profile?.dietaryPreferences ?: "Balanced / Local foods"
        val allergies = profile?.allergies ?: "None"
        val budget = if (affordableMode) "Budget-friendly / Affordable local foods" else (profile?.foodBudget ?: "Moderate")

        val prompt = """
            Generate a practical 1-day fitness meal plan and grocery list with estimated local ETB prices (label as estimates) for:
            Location: $city, $country
            Targets: ~$cal kcal, ${prot}g protein, ${carbs}g carbs, ${fat}g fat
            Dietary preference: $diet
            Allergies: $allergies
            Budget mode: $budget
            Prioritize affordable locally available foods (for Ethiopia: injera, teff, shiro, misir, kik alicha, eggs, chicken, fish, milk, ergo, lentils, chickpeas, beans, peanuts, banana, avocado, potato, sweet potato, rice, oats, gomen).
            Format each meal string cleanly like "Breakfast: Oats + banana + 2 boiled eggs (~480 kcal, 24g P)".
            Include 6-8 practical grocery items with rough ETB estimates.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryMealPlan, fallbackMealPlan) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonStr.isBlank()) {
            Result.failure(IllegalStateException("Meal planner returned empty output."))
        } else {
            val json = JSONObject(jsonStr)
            val mealsArr = json.optJSONArray("meals")
            val meals = buildList {
                if (mealsArr != null) {
                    for (i in 0 until mealsArr.length()) {
                        add(mealsArr.optString(i))
                    }
                }
            }
            val grocArr = json.optJSONArray("groceries")
            val groceries = buildList {
                if (grocArr != null) {
                    for (i in 0 until grocArr.length()) {
                        val obj = grocArr.optJSONObject(i) ?: continue
                        add(
                            GeneratedGroceryItem(
                                name = obj.optString("name", "Grocery item"),
                                category = obj.optString("category", "PANTRY"),
                                quantityLabel = obj.optString("quantityLabel", "1 unit"),
                                estimatedPriceEtb = obj.optDouble("estimatedPriceEtb", 50.0).coerceIn(0.0, 50000.0)
                            )
                        )
                    }
                }
            }
            Result.success(
                GeneratedMealPlanResult(
                    title = json.optString("title", "Daily Local Meal Plan"),
                    budgetLabel = json.optString("budgetLabel", budget),
                    totalCalories = json.optInt("totalCalories", cal.toInt()),
                    totalProteinG = json.optInt("totalProteinG", prot.toInt()),
                    totalCarbsG = json.optInt("totalCarbsG", carbs.toInt()),
                    totalFatG = json.optInt("totalFatG", fat.toInt()),
                    meals = meals,
                    groceries = groceries
                )
            )
        }
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Meal plan generation timed out", e)
        Result.failure(IllegalStateException("Meal plan generation timed out. Please retry."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Meal plan generation failed", e)
        Result.failure(e)
    }

    fun buildProfileContext(
        profile: UserProfile?,
        workoutsCount: Int,
        todayCalories: Int,
        todayProtein: Double,
        todayWaterMl: Int,
        latestSleepHours: Double?,
        latestSoreness: Int?
    ): String {
        if (profile == null) return "New user, profile setup pending."
        return """
            Name: ${profile.fullName}, Age: ${profile.age}, Height: ${profile.heightCm}cm, Weight: ${profile.currentWeightKg}kg (Target: ${profile.targetWeightKg}kg)
            Goal: ${profile.goal}, Experience: ${profile.experience}, Location: ${profile.workoutLocation}, Equipment: ${profile.equipment}
            Schedule: ${profile.daysPerWeek} days/wk, ${profile.workoutDurationMin} min/session
            Diet: ${profile.dietaryPreferences}, Allergies: ${profile.allergies}, Budget: ${profile.foodBudget}, City: ${profile.city}, ${profile.country}
            Daily Targets: ${profile.calorieTarget} kcal, ${profile.proteinTargetG}g P, ${profile.carbsTargetG}g C, ${profile.fatTargetG}g F, ${profile.waterTargetMl}ml water
            Today so far: $todayCalories kcal, ${todayProtein.toInt()}g protein, ${todayWaterMl}ml water, $workoutsCount total logged workouts.
            Latest recovery: sleep=${latestSleepHours ?: "unknown"}h, soreness=${latestSoreness ?: "unknown"}/5.
        """.trimIndent()
    }
}
