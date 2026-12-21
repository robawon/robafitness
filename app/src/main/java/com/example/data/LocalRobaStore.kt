package com.example.data

import android.content.Context
import android.util.Log
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Fully persistent on-device store used when the user chooses to enter RobaFitness
 * locally without Google Sign-In. Never queries Firestore or stores credentials.
 */
class LocalRobaStore(
    context: Context,
    private val localUserId: String
) : RobaDataSource {

    private val file = File(context.applicationContext.filesDir, "robafitness_local_$localUserId.json")
    private val mutex = Mutex()

    private val _profile = MutableStateFlow<UserProfile?>(null)
    private val _workouts = MutableStateFlow<List<WorkoutSession>>(emptyList())
    private val _prs = MutableStateFlow<List<PersonalRecord>>(emptyList())
    private val _foods = MutableStateFlow<List<FoodLog>>(emptyList())
    private val _hydration = MutableStateFlow<List<HydrationLog>>(emptyList())
    private val _mealPlans = MutableStateFlow<List<MealPlan>>(emptyList())
    private val _groceries = MutableStateFlow<List<GroceryItem>>(emptyList())
    private val _measurements = MutableStateFlow<List<BodyMeasurement>>(emptyList())
    private val _recovery = MutableStateFlow<List<RecoveryLog>>(emptyList())
    private val _aiMessages = MutableStateFlow<List<AiMessage>>(emptyList())
    private val _customFoods = MutableStateFlow<List<CustomLocalFood>>(emptyList())
    private val _reminders = MutableStateFlow<List<ReminderSetting>>(emptyList())
    private val _challengeProgress = MutableStateFlow<List<ChallengeProgress>>(emptyList())

    init {
        loadFromDisk()
    }

    private fun newId(): String = UUID.randomUUID().toString()
    private fun nowTs(): Timestamp = Timestamp.now()

    override fun observeProfile(uid: String): Flow<UserProfile?> = _profile.asStateFlow()
    override fun observeWorkouts(uid: String): Flow<List<WorkoutSession>> = _workouts.asStateFlow()
    override fun observePersonalRecords(uid: String): Flow<List<PersonalRecord>> = _prs.asStateFlow()
    override fun observeFoodLogs(uid: String): Flow<List<FoodLog>> = _foods.asStateFlow()
    override fun observeHydrationLogs(uid: String): Flow<List<HydrationLog>> = _hydration.asStateFlow()
    override fun observeMealPlans(uid: String): Flow<List<MealPlan>> = _mealPlans.asStateFlow()
    override fun observeGroceryItems(uid: String): Flow<List<GroceryItem>> = _groceries.asStateFlow()
    override fun observeMeasurements(uid: String): Flow<List<BodyMeasurement>> = _measurements.asStateFlow()
    override fun observeRecoveryLogs(uid: String): Flow<List<RecoveryLog>> = _recovery.asStateFlow()
    override fun observeAiMessages(uid: String): Flow<List<AiMessage>> = _aiMessages.asStateFlow()
    override fun observeCustomFoods(uid: String): Flow<List<CustomLocalFood>> = _customFoods.asStateFlow()
    override fun observeReminders(uid: String): Flow<List<ReminderSetting>> = _reminders.asStateFlow()
    override fun observeChallengeProgress(uid: String): Flow<List<ChallengeProgress>> = _challengeProgress.asStateFlow()
    override fun observePublicChallenges(uid: String): Flow<List<CommunityChallenge>> = flowOf(emptyList())
    override fun observePublicPosts(uid: String): Flow<List<CommunityPost>> = flowOf(emptyList())

    private suspend fun persist(): Result<Unit> = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                val root = JSONObject().apply {
                    _profile.value?.let { put("profile", profileToJson(it)) }
                    put("workouts", JSONArray().apply { _workouts.value.forEach { put(workoutToJson(it)) } })
                    put("prs", JSONArray().apply { _prs.value.forEach { put(prToJson(it)) } })
                    put("foods", JSONArray().apply { _foods.value.forEach { put(foodToJson(it)) } })
                    put("hydration", JSONArray().apply { _hydration.value.forEach { put(hydrationToJson(it)) } })
                    put("mealPlans", JSONArray().apply { _mealPlans.value.forEach { put(mealPlanToJson(it)) } })
                    put("groceries", JSONArray().apply { _groceries.value.forEach { put(groceryToJson(it)) } })
                    put("measurements", JSONArray().apply { _measurements.value.forEach { put(measurementToJson(it)) } })
                    put("recovery", JSONArray().apply { _recovery.value.forEach { put(recoveryToJson(it)) } })
                    put("aiMessages", JSONArray().apply { _aiMessages.value.forEach { put(aiMsgToJson(it)) } })
                    put("customFoods", JSONArray().apply { _customFoods.value.forEach { put(customFoodToJson(it)) } })
                    put("reminders", JSONArray().apply { _reminders.value.forEach { put(reminderToJson(it)) } })
                }
                val tmp = File(file.parentFile, "${file.name}.tmp")
                tmp.writeText(root.toString())
                if (!tmp.renameTo(file)) {
                    file.writeText(root.toString())
                    tmp.delete()
                }
            }.onFailure {
                Log.e("LocalRobaStore", "Failed to persist local fitness data", it)
            }
        }
    }

    private fun loadFromDisk() {
        if (!file.exists()) return
        try {
            val root = JSONObject(file.readText())
            root.optJSONObject("profile")?.let { _profile.value = jsonToProfile(it) }
            _workouts.value = root.optJSONArray("workouts").toList(::jsonToWorkout)
            _prs.value = root.optJSONArray("prs").toList(::jsonToPr)
            _foods.value = root.optJSONArray("foods").toList(::jsonToFood)
            _hydration.value = root.optJSONArray("hydration").toList(::jsonToHydration)
            _mealPlans.value = root.optJSONArray("mealPlans").toList(::jsonToMealPlan)
            _groceries.value = root.optJSONArray("groceries").toList(::jsonToGrocery)
            _measurements.value = root.optJSONArray("measurements").toList(::jsonToMeasurement)
            _recovery.value = root.optJSONArray("recovery").toList(::jsonToRecovery)
            _aiMessages.value = root.optJSONArray("aiMessages").toList(::jsonToAiMsg)
            _customFoods.value = root.optJSONArray("customFoods").toList(::jsonToCustomFood)
            _reminders.value = root.optJSONArray("reminders").toList(::jsonToReminder)
        } catch (e: Exception) {
            Log.w("LocalRobaStore", "Failed to read local store, starting fresh", e)
        }
    }

    override suspend fun saveProfile(profile: UserProfile, isNew: Boolean): Result<Unit> {
        val now = nowTs()
        val existing = _profile.value
        _profile.value = profile.copy(
            id = localUserId,
            userId = localUserId,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        return persist()
    }

    override suspend fun saveCompletedWorkout(session: WorkoutSession): Result<Unit> {
        val now = nowTs()
        val saved = session.copy(id = newId(), userId = localUserId, createdAt = now, updatedAt = now)
        _workouts.value = _workouts.value + saved
        return persist()
    }

    override suspend fun upsertPersonalRecord(
        exerciseName: String,
        maxWeightKg: Double,
        reps: Long,
        dateKey: String,
        existingId: String?
    ): Result<Unit> {
        val now = nowTs()
        val list = _prs.value.toMutableList()
        val idx = if (!existingId.isNullOrBlank()) list.indexOfFirst { it.id == existingId } else -1
        if (idx >= 0) {
            list[idx] = list[idx].copy(maxWeightKg = maxWeightKg, reps = reps, dateKey = dateKey, updatedAt = now)
        } else {
            list.add(
                PersonalRecord(
                    id = newId(),
                    userId = localUserId,
                    exerciseName = exerciseName.trim(),
                    maxWeightKg = maxWeightKg,
                    reps = reps,
                    dateKey = dateKey,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
        _prs.value = list
        return persist()
    }

    override suspend fun addFoodLog(log: FoodLog): Result<Unit> {
        val now = nowTs()
        val saved = log.copy(id = newId(), userId = localUserId, createdAt = now, updatedAt = now)
        _foods.value = _foods.value + saved
        return persist()
    }

    override suspend fun deleteFoodLog(logId: String): Result<Unit> {
        _foods.value = _foods.value.filterNot { it.id == logId }
        return persist()
    }

    override suspend fun addHydration(amountMl: Long, dateKey: String): Result<Unit> {
        val now = nowTs()
        val saved = HydrationLog(id = newId(), userId = localUserId, amountMl = amountMl, dateKey = dateKey, createdAt = now, updatedAt = now)
        _hydration.value = _hydration.value + saved
        return persist()
    }

    override suspend fun saveMealPlan(plan: MealPlan): Result<Unit> {
        val now = nowTs()
        val saved = plan.copy(id = newId(), userId = localUserId, createdAt = now, updatedAt = now)
        _mealPlans.value = _mealPlans.value + saved
        return persist()
    }

    override suspend fun addGroceryItem(item: GroceryItem): Result<Unit> {
        val now = nowTs()
        val saved = item.copy(id = newId(), userId = localUserId, createdAt = now, updatedAt = now)
        _groceries.value = _groceries.value + saved
        return persist()
    }

    override suspend fun toggleGroceryPurchased(itemId: String, purchased: Boolean): Result<Unit> {
        val now = nowTs()
        _groceries.value = _groceries.value.map {
            if (it.id == itemId) it.copy(purchased = purchased, updatedAt = now) else it
        }
        return persist()
    }

    override suspend fun deleteGroceryItem(itemId: String): Result<Unit> {
        _groceries.value = _groceries.value.filterNot { it.id == itemId }
        return persist()
    }

    override suspend fun addMeasurement(m: BodyMeasurement): Result<Unit> {
        val now = nowTs()
        val saved = m.copy(id = newId(), userId = localUserId, createdAt = now, updatedAt = now)
        _measurements.value = _measurements.value + saved
        return persist()
    }

    override suspend fun addRecoveryLog(r: RecoveryLog): Result<Unit> {
        val now = nowTs()
        val saved = r.copy(id = newId(), userId = localUserId, createdAt = now, updatedAt = now)
        _recovery.value = _recovery.value + saved
        return persist()
    }

    override suspend fun addAiMessage(role: String, content: String, sessionId: String): Result<Unit> {
        val now = nowTs()
        val saved = AiMessage(
            id = newId(),
            userId = localUserId,
            sessionId = sessionId.trim().take(80),
            role = role,
            content = content,
            createdAt = now,
            updatedAt = now
        )
        _aiMessages.value = _aiMessages.value + saved
        return persist()
    }

    override suspend fun deleteAiSession(uid: String, sessionId: String): Result<Unit> {
        _aiMessages.value = _aiMessages.value.filterNot {
            it.sessionId.ifBlank { "legacy" } == sessionId
        }
        return persist()
    }

    override suspend fun clearAiMessages(uid: String): Result<Unit> {
        _aiMessages.value = emptyList()
        return persist()
    }

    override suspend fun addCustomLocalFood(food: CustomLocalFood): Result<Unit> {
        val now = nowTs()
        val saved = food.copy(id = newId(), userId = localUserId, createdAt = now, updatedAt = now)
        _customFoods.value = _customFoods.value + saved
        return persist()
    }

    override suspend fun saveReminder(reminder: ReminderSetting, idOverride: String?): Result<Unit> {
        val now = nowTs()
        val list = _reminders.value.toMutableList()
        val idx = if (!idOverride.isNullOrBlank()) list.indexOfFirst { it.id == idOverride } else -1
        if (idx >= 0) {
            list[idx] = list[idx].copy(enabled = reminder.enabled, timeLabel = reminder.timeLabel, updatedAt = now)
        } else {
            list.add(reminder.copy(id = newId(), userId = localUserId, createdAt = now, updatedAt = now))
        }
        _reminders.value = list
        return persist()
    }

    override suspend fun createPublicChallenge(
        creatorName: String,
        title: String,
        description: String,
        category: String,
        targetDays: Long
    ): Result<Unit> = Result.failure(IllegalStateException("Connect Google in Settings to publish public challenges."))

    override suspend fun joinOrCheckInChallenge(
        challengeId: String,
        title: String,
        targetDays: Long,
        currentCompleted: Long,
        alreadyJoined: Boolean
    ): Result<Unit> = Result.failure(IllegalStateException("Connect Google in Settings to sync community challenges."))

    override suspend fun createCommunityPost(
        creatorName: String,
        message: String,
        achievementTag: String
    ): Result<Unit> = Result.failure(IllegalStateException("Connect Google in Settings to share publicly."))

    // --- JSON Serialization Helpers ---
    private fun <T> JSONArray?.toList(mapper: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        val out = ArrayList<T>(length())
        for (i in 0 until length()) {
            optJSONObject(i)?.let { out.add(mapper(it)) }
        }
        return out
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).map { optString(it) }
    }

    private fun tsFromSec(sec: Long): Timestamp? = if (sec > 0L) Timestamp(sec, 0) else null

    private fun profileToJson(p: UserProfile) = JSONObject().apply {
        put("id", p.id); put("userId", p.userId); put("fullName", p.fullName)
        put("age", p.age); put("gender", p.gender); put("heightCm", p.heightCm)
        put("currentWeightKg", p.currentWeightKg); put("targetWeightKg", p.targetWeightKg)
        put("experience", p.experience); put("goal", p.goal); put("workoutLocation", p.workoutLocation)
        put("equipment", p.equipment); put("daysPerWeek", p.daysPerWeek); put("workoutDurationMin", p.workoutDurationMin)
        put("dietaryPreferences", p.dietaryPreferences); put("allergies", p.allergies); put("foodBudget", p.foodBudget)
        put("country", p.country); put("city", p.city); put("activityLevel", p.activityLevel)
        put("calorieTarget", p.calorieTarget); put("proteinTargetG", p.proteinTargetG); put("carbsTargetG", p.carbsTargetG)
        put("fatTargetG", p.fatTargetG); put("waterTargetMl", p.waterTargetMl); put("onboardingComplete", p.onboardingComplete)
        put("createdAtSec", p.createdAt?.seconds ?: 0L); put("updatedAtSec", p.updatedAt?.seconds ?: 0L)
    }

    private fun jsonToProfile(j: JSONObject) = UserProfile(
        id = j.optString("id"), userId = j.optString("userId"), fullName = j.optString("fullName"),
        age = j.optLong("age", 25L), gender = j.optString("gender", "Prefer not to say"),
        heightCm = j.optDouble("heightCm", 172.0), currentWeightKg = j.optDouble("currentWeightKg", 70.0),
        targetWeightKg = j.optDouble("targetWeightKg", 72.0), experience = j.optString("experience", "Intermediate"),
        goal = j.optString("goal", "General fitness"), workoutLocation = j.optString("workoutLocation", "Gym"),
        equipment = j.optString("equipment"), daysPerWeek = j.optLong("daysPerWeek", 4L),
        workoutDurationMin = j.optLong("workoutDurationMin", 45L), dietaryPreferences = j.optString("dietaryPreferences"),
        allergies = j.optString("allergies", "None"), foodBudget = j.optString("foodBudget", "Budget-friendly"),
        country = j.optString("country", "Ethiopia"), city = j.optString("city", "Addis Ababa"),
        activityLevel = j.optString("activityLevel", "Moderately Active"),
        calorieTarget = j.optLong("calorieTarget", 2200L), proteinTargetG = j.optLong("proteinTargetG", 130L),
        carbsTargetG = j.optLong("carbsTargetG", 250L), fatTargetG = j.optLong("fatTargetG", 65L),
        waterTargetMl = j.optLong("waterTargetMl", 2500L), onboardingComplete = j.optBoolean("onboardingComplete", false),
        createdAt = tsFromSec(j.optLong("createdAtSec")), updatedAt = tsFromSec(j.optLong("updatedAtSec"))
    )

    private fun workoutToJson(w: WorkoutSession) = JSONObject().apply {
        put("id", w.id); put("userId", w.userId); put("title", w.title); put("focusArea", w.focusArea)
        put("status", w.status); put("durationMinutes", w.durationMinutes); put("totalSets", w.totalSets)
        put("totalReps", w.totalReps); put("totalVolumeKg", w.totalVolumeKg); put("estimatedCalories", w.estimatedCalories)
        put("energyLevel", w.energyLevel); put("notes", w.notes); put("dateKey", w.dateKey)
        put("exerciseSummaries", JSONArray(w.exerciseSummaries))
        put("createdAtSec", w.createdAt?.seconds ?: 0L); put("updatedAtSec", w.updatedAt?.seconds ?: 0L)
    }

    private fun jsonToWorkout(j: JSONObject) = WorkoutSession(
        id = j.optString("id"), userId = j.optString("userId"), title = j.optString("title"),
        focusArea = j.optString("focusArea"), status = j.optString("status", "COMPLETED"),
        durationMinutes = j.optLong("durationMinutes"), totalSets = j.optLong("totalSets"),
        totalReps = j.optLong("totalReps"), totalVolumeKg = j.optDouble("totalVolumeKg"),
        estimatedCalories = j.optLong("estimatedCalories"), energyLevel = j.optLong("energyLevel", 3L),
        notes = j.optString("notes"), dateKey = j.optString("dateKey"),
        exerciseSummaries = j.optJSONArray("exerciseSummaries").toStringList(),
        createdAt = tsFromSec(j.optLong("createdAtSec")), updatedAt = tsFromSec(j.optLong("updatedAtSec"))
    )

    private fun prToJson(p: PersonalRecord) = JSONObject().apply {
        put("id", p.id); put("userId", p.userId); put("exerciseName", p.exerciseName)
        put("maxWeightKg", p.maxWeightKg); put("reps", p.reps); put("dateKey", p.dateKey)
        put("createdAtSec", p.createdAt?.seconds ?: 0L); put("updatedAtSec", p.updatedAt?.seconds ?: 0L)
    }

    private fun jsonToPr(j: JSONObject) = PersonalRecord(
        id = j.optString("id"), userId = j.optString("userId"), exerciseName = j.optString("exerciseName"),
        maxWeightKg = j.optDouble("maxWeightKg"), reps = j.optLong("reps", 1L), dateKey = j.optString("dateKey"),
        createdAt = tsFromSec(j.optLong("createdAtSec")), updatedAt = tsFromSec(j.optLong("updatedAtSec"))
    )

    private fun foodToJson(f: FoodLog) = JSONObject().apply {
        put("id", f.id); put("userId", f.userId); put("name", f.name); put("mealType", f.mealType)
        put("servingSize", f.servingSize); put("calories", f.calories); put("proteinG", f.proteinG)
        put("carbsG", f.carbsG); put("fatG", f.fatG); put("fiberG", f.fiberG)
        put("source", f.source); put("dateKey", f.dateKey); put("notes", f.notes)
        put("createdAtSec", f.createdAt?.seconds ?: 0L); put("updatedAtSec", f.updatedAt?.seconds ?: 0L)
    }

    private fun jsonToFood(j: JSONObject) = FoodLog(
        id = j.optString("id"), userId = j.optString("userId"), name = j.optString("name"),
        mealType = j.optString("mealType", "SNACK"), servingSize = j.optString("servingSize", "1 serving"),
        calories = j.optLong("calories"), proteinG = j.optDouble("proteinG"), carbsG = j.optDouble("carbsG"),
        fatG = j.optDouble("fatG"), fiberG = j.optDouble("fiberG"), source = j.optString("source", "MANUAL"),
        dateKey = j.optString("dateKey"), notes = j.optString("notes"),
        createdAt = tsFromSec(j.optLong("createdAtSec")), updatedAt = tsFromSec(j.optLong("updatedAtSec"))
    )

    private fun hydrationToJson(h: HydrationLog) = JSONObject().apply {
        put("id", h.id); put("userId", h.userId); put("amountMl", h.amountMl); put("dateKey", h.dateKey)
        put("createdAtSec", h.createdAt?.seconds ?: 0L); put("updatedAtSec", h.updatedAt?.seconds ?: 0L)
    }

    private fun jsonToHydration(j: JSONObject) = HydrationLog(
        id = j.optString("id"), userId = j.optString("userId"), amountMl = j.optLong("amountMl"),
        dateKey = j.optString("dateKey"), createdAt = tsFromSec(j.optLong("createdAtSec")),
        updatedAt = tsFromSec(j.optLong("updatedAtSec"))
    )

    private fun mealPlanToJson(m: MealPlan) = JSONObject().apply {
        put("id", m.id); put("userId", m.userId); put("title", m.title); put("dateKey", m.dateKey)
        put("totalCalories", m.totalCalories); put("totalProteinG", m.totalProteinG)
        put("totalCarbsG", m.totalCarbsG); put("totalFatG", m.totalFatG)
        put("budgetLabel", m.budgetLabel); put("meals", JSONArray(m.meals))
        put("createdAtSec", m.createdAt?.seconds ?: 0L); put("updatedAtSec", m.updatedAt?.seconds ?: 0L)
    }

    private fun jsonToMealPlan(j: JSONObject) = MealPlan(
        id = j.optString("id"), userId = j.optString("userId"), title = j.optString("title"),
        dateKey = j.optString("dateKey"), totalCalories = j.optLong("totalCalories"),
        totalProteinG = j.optLong("totalProteinG"), totalCarbsG = j.optLong("totalCarbsG"),
        totalFatG = j.optLong("totalFatG"), budgetLabel = j.optString("budgetLabel"),
        meals = j.optJSONArray("meals").toStringList(),
        createdAt = tsFromSec(j.optLong("createdAtSec")), updatedAt = tsFromSec(j.optLong("updatedAtSec"))
    )

    private fun groceryToJson(g: GroceryItem) = JSONObject().apply {
        put("id", g.id); put("userId", g.userId); put("name", g.name); put("category", g.category)
        put("quantityLabel", g.quantityLabel); put("estimatedPriceEtb", g.estimatedPriceEtb)
        put("purchased", g.purchased); put("localSourceHint", g.localSourceHint)
        put("createdAtSec", g.createdAt?.seconds ?: 0L); put("updatedAtSec", g.updatedAt?.seconds ?: 0L)
    }

    private fun jsonToGrocery(j: JSONObject) = GroceryItem(
        id = j.optString("id"), userId = j.optString("userId"), name = j.optString("name"),
        category = j.optString("category", "PANTRY"), quantityLabel = j.optString("quantityLabel"),
        estimatedPriceEtb = j.optDouble("estimatedPriceEtb"), purchased = j.optBoolean("purchased"),
        localSourceHint = j.optString("localSourceHint"),
        createdAt = tsFromSec(j.optLong("createdAtSec")), updatedAt = tsFromSec(j.optLong("updatedAtSec"))
    )

    private fun measurementToJson(m: BodyMeasurement) = JSONObject().apply {
        put("id", m.id); put("userId", m.userId); put("weightKg", m.weightKg)
        put("waistCm", m.waistCm); put("chestCm", m.chestCm); put("armCm", m.armCm)
        put("thighCm", m.thighCm); put("dateKey", m.dateKey); put("note", m.note)
        put("createdAtSec", m.createdAt?.seconds ?: 0L); put("updatedAtSec", m.updatedAt?.seconds ?: 0L)
    }

    private fun jsonToMeasurement(j: JSONObject) = BodyMeasurement(
        id = j.optString("id"), userId = j.optString("userId"), weightKg = j.optDouble("weightKg", 70.0),
        waistCm = j.optDouble("waistCm"), chestCm = j.optDouble("chestCm"), armCm = j.optDouble("armCm"),
        thighCm = j.optDouble("thighCm"), dateKey = j.optString("dateKey"), note = j.optString("note"),
        createdAt = tsFromSec(j.optLong("createdAtSec")), updatedAt = tsFromSec(j.optLong("updatedAtSec"))
    )

    private fun recoveryToJson(r: RecoveryLog) = JSONObject().apply {
        put("id", r.id); put("userId", r.userId); put("sleepHours", r.sleepHours)
        put("sleepQuality", r.sleepQuality); put("sorenessLevel", r.sorenessLevel)
        put("fatigueLevel", r.fatigueLevel); put("note", r.note); put("dateKey", r.dateKey)
        put("createdAtSec", r.createdAt?.seconds ?: 0L); put("updatedAtSec", r.updatedAt?.seconds ?: 0L)
    }

    private fun jsonToRecovery(j: JSONObject) = RecoveryLog(
        id = j.optString("id"), userId = j.optString("userId"), sleepHours = j.optDouble("sleepHours", 7.0),
        sleepQuality = j.optLong("sleepQuality", 3L), sorenessLevel = j.optLong("sorenessLevel", 2L),
        fatigueLevel = j.optLong("fatigueLevel", 2L), note = j.optString("note"), dateKey = j.optString("dateKey"),
        createdAt = tsFromSec(j.optLong("createdAtSec")), updatedAt = tsFromSec(j.optLong("updatedAtSec"))
    )

    private fun aiMsgToJson(m: AiMessage) = JSONObject().apply {
        put("id", m.id); put("userId", m.userId); put("sessionId", m.sessionId)
        put("role", m.role); put("content", m.content)
        put("createdAtSec", m.createdAt?.seconds ?: 0L)
        put("createdAtNano", m.createdAt?.nanoseconds ?: 0)
        put("updatedAtSec", m.updatedAt?.seconds ?: 0L)
    }

    private fun jsonToAiMsg(j: JSONObject) = AiMessage(
        id = j.optString("id"), userId = j.optString("userId"),
        sessionId = j.optString("sessionId", ""),
        role = j.optString("role", "USER"),
        content = j.optString("content"),
        createdAt = j.optLong("createdAtSec").let { sec ->
            if (sec > 0L) Timestamp(sec, j.optInt("createdAtNano", 0)) else null
        },
        updatedAt = tsFromSec(j.optLong("updatedAtSec"))
    )

    private fun customFoodToJson(f: CustomLocalFood) = JSONObject().apply {
        put("id", f.id); put("userId", f.userId); put("name", f.name); put("category", f.category)
        put("servingSize", f.servingSize); put("calories", f.calories); put("proteinG", f.proteinG)
        put("carbsG", f.carbsG); put("fatG", f.fatG); put("estimatedPriceEtb", f.estimatedPriceEtb)
        put("country", f.country); put("city", f.city); put("benefits", f.benefits); put("prepMethod", f.prepMethod)
        put("createdAtSec", f.createdAt?.seconds ?: 0L); put("updatedAtSec", f.updatedAt?.seconds ?: 0L)
    }

    private fun jsonToCustomFood(j: JSONObject) = CustomLocalFood(
        id = j.optString("id"), userId = j.optString("userId"), name = j.optString("name"),
        category = j.optString("category"), servingSize = j.optString("servingSize"),
        calories = j.optLong("calories"), proteinG = j.optDouble("proteinG"),
        carbsG = j.optDouble("carbsG"), fatG = j.optDouble("fatG"),
        estimatedPriceEtb = j.optDouble("estimatedPriceEtb"), country = j.optString("country", "Ethiopia"),
        city = j.optString("city", "Addis Ababa"), benefits = j.optString("benefits"), prepMethod = j.optString("prepMethod"),
        createdAt = tsFromSec(j.optLong("createdAtSec")), updatedAt = tsFromSec(j.optLong("updatedAtSec"))
    )

    private fun reminderToJson(r: ReminderSetting) = JSONObject().apply {
        put("id", r.id); put("userId", r.userId); put("title", r.title); put("type", r.type)
        put("timeLabel", r.timeLabel); put("enabled", r.enabled)
        put("createdAtSec", r.createdAt?.seconds ?: 0L); put("updatedAtSec", r.updatedAt?.seconds ?: 0L)
    }

    private fun jsonToReminder(j: JSONObject) = ReminderSetting(
        id = j.optString("id"), userId = j.optString("userId"), title = j.optString("title"),
        type = j.optString("type", "WORKOUT"), timeLabel = j.optString("timeLabel", "07:00"),
        enabled = j.optBoolean("enabled", true),
        createdAt = tsFromSec(j.optLong("createdAtSec")), updatedAt = tsFromSec(j.optLong("updatedAtSec"))
    )
}
