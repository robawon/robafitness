package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.FoodEstimateResult
import com.example.ai.GeneratedMealPlanResult
import com.example.ai.RobaAiService
import com.example.core.FitnessCalculator
import com.example.core.unwrapFirestoreError
import com.example.data.ActiveExercise
import com.example.data.ActiveSet
import com.example.data.AiMessage
import com.example.data.BodyMeasurement
import com.example.data.ChallengeProgress
import com.example.data.CommunityChallenge
import com.example.data.CommunityPost
import com.example.data.CustomLocalFood
import com.example.data.FoodLog
import com.example.data.GroceryItem
import com.example.data.HydrationLog
import com.example.data.MealPlan
import com.example.data.PersonalRecord
import com.example.data.RecoveryLog
import com.example.data.ReminderSetting
import com.example.data.RobaDataSource
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WorkoutSession
import com.example.data.WorkoutTemplate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ActiveWorkoutState(
    val title: String,
    val focusArea: String,
    val energyLevel: Int,
    val exercises: List<ActiveExercise>,
    val warmUp: List<String>,
    val cooldown: List<String>,
    val notes: String = "",
    val elapsedSeconds: Int = 0,
    val restSecondsRemaining: Int = 0
)

data class PostWorkoutSummary(
    val title: String,
    val durationMinutes: Int,
    val totalSets: Int,
    val totalReps: Int,
    val totalVolumeKg: Double,
    val estimatedCalories: Int,
    val newPrs: List<String>,
    val cooldown: List<String>
)

class RobaViewModel(
    private val repository: RobaDataSource,
    private val aiService: RobaAiService,
    val currentUserId: String
) : ViewModel() {

    private val stopTimeout = 5000L

    private fun <T> safeFlow(flow: kotlinx.coroutines.flow.Flow<T>, label: String): StateFlow<UiState<T>> =
        flow.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val unwrapped = unwrapFirestoreError(error)
                if (unwrapped == null && error is CancellationException) throw error
                val root = unwrapped ?: error
                Log.w("RobaVM", "Error observing $label", root)
                emit(UiState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(stopTimeout), UiState.Loading)

    private val _profileRetryTrigger = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val profileState: StateFlow<UiState<UserProfile?>> =
        _profileRetryTrigger.flatMapLatest {
            repository.observeProfile(currentUserId)
                .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (unwrapped == null && error is CancellationException) throw error
                    val root = unwrapped ?: error
                    Log.w("RobaVM", "Error observing profile", root)
                    emit(UiState.Error(root.message ?: "Failed to load profile"))
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(stopTimeout), UiState.Loading)

    fun retryProfileLoad() {
        _profileRetryTrigger.value += 1
    }

    val workoutsState: StateFlow<UiState<List<WorkoutSession>>> =
        safeFlow(repository.observeWorkouts(currentUserId), "workouts")

    val prsState: StateFlow<UiState<List<PersonalRecord>>> =
        safeFlow(repository.observePersonalRecords(currentUserId), "personal records")

    val foodLogsState: StateFlow<UiState<List<FoodLog>>> =
        safeFlow(repository.observeFoodLogs(currentUserId), "food logs")

    val hydrationState: StateFlow<UiState<List<HydrationLog>>> =
        safeFlow(repository.observeHydrationLogs(currentUserId), "hydration")

    val mealPlansState: StateFlow<UiState<List<MealPlan>>> =
        safeFlow(repository.observeMealPlans(currentUserId), "meal plans")

    val groceryState: StateFlow<UiState<List<GroceryItem>>> =
        safeFlow(repository.observeGroceryItems(currentUserId), "groceries")

    val measurementsState: StateFlow<UiState<List<BodyMeasurement>>> =
        safeFlow(repository.observeMeasurements(currentUserId), "measurements")

    val recoveryState: StateFlow<UiState<List<RecoveryLog>>> =
        safeFlow(repository.observeRecoveryLogs(currentUserId), "recovery")

    val aiMessagesState: StateFlow<UiState<List<AiMessage>>> =
        safeFlow(repository.observeAiMessages(currentUserId), "coach messages")

    val customFoodsState: StateFlow<UiState<List<CustomLocalFood>>> =
        safeFlow(repository.observeCustomFoods(currentUserId), "custom foods")

    val remindersState: StateFlow<UiState<List<ReminderSetting>>> =
        safeFlow(repository.observeReminders(currentUserId), "reminders")

    val challengeProgressState: StateFlow<UiState<List<ChallengeProgress>>> =
        safeFlow(repository.observeChallengeProgress(currentUserId), "challenge progress")

    val publicChallengesState: StateFlow<UiState<List<CommunityChallenge>>> =
        safeFlow(repository.observePublicChallenges(currentUserId), "public challenges")

    val publicPostsState: StateFlow<UiState<List<CommunityPost>>> =
        safeFlow(repository.observePublicPosts(currentUserId), "community posts")

    // Transient UI feedback
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun clearToast() {
        _toastMessage.value = null
    }

    private fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    // --- Active Workout State & Timers ---
    private val _activeWorkout = MutableStateFlow<ActiveWorkoutState?>(null)
    val activeWorkout: StateFlow<ActiveWorkoutState?> = _activeWorkout.asStateFlow()

    private val _lastSummary = MutableStateFlow<PostWorkoutSummary?>(null)
    val lastSummary: StateFlow<PostWorkoutSummary?> = _lastSummary.asStateFlow()

    private var timerJob: Job? = null

    fun startWorkoutFromTemplate(template: WorkoutTemplate, energyLevel: Int) {
        _lastSummary.value = null
        val exercises = template.exercises.map { ex ->
            ActiveExercise(
                name = ex.name,
                muscleGroup = ex.muscleGroup,
                targetRestSec = ex.restSeconds,
                instructions = ex.instructions,
                alternative = ex.alternative,
                sets = (1..ex.defaultSets).map { setNum ->
                    ActiveSet(setNumber = setNum, weightKg = "0", reps = ex.defaultReps.toString())
                }
            )
        }
        _activeWorkout.value = ActiveWorkoutState(
            title = template.title,
            focusArea = template.focusArea,
            energyLevel = energyLevel.coerceIn(1, 5),
            exercises = exercises,
            warmUp = template.warmUp,
            cooldown = template.cooldown
        )
        startWorkoutTimer()
    }

    fun startCustomWorkout(title: String, focusArea: String, exerciseNames: List<String>) {
        _lastSummary.value = null
        val activeExercises = exerciseNames.ifEmpty { listOf("Push-Ups", "Walking Lunges", "Plank Hold") }.map { name ->
            ActiveExercise(
                name = name,
                muscleGroup = "Custom",
                targetRestSec = 60,
                instructions = "Control the eccentric, breathe out on effort, maintain solid form.",
                alternative = "Bodyweight regression",
                sets = (1..3).map { ActiveSet(it, "0", "10") }
            )
        }
        _activeWorkout.value = ActiveWorkoutState(
            title = title.ifBlank { "Custom Session" },
            focusArea = focusArea.ifBlank { "Full Body" },
            energyLevel = 3,
            exercises = activeExercises,
            warmUp = listOf("Light dynamic movement (3 min)"),
            cooldown = listOf("Static stretching (3 min)")
        )
        startWorkoutTimer()
    }

    private fun startWorkoutTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val curr = _activeWorkout.value ?: break
                val nextRest = (curr.restSecondsRemaining - 1).coerceAtLeast(0)
                _activeWorkout.value = curr.copy(
                    elapsedSeconds = curr.elapsedSeconds + 1,
                    restSecondsRemaining = nextRest
                )
            }
        }
    }

    fun updateActiveSet(exerciseIdx: Int, setIdx: Int, weight: String, reps: String, completed: Boolean) {
        val curr = _activeWorkout.value ?: return
        val updatedExercises = curr.exercises.mapIndexed { eIdx, ex ->
            if (eIdx != exerciseIdx) ex
            else ex.copy(
                sets = ex.sets.mapIndexed { sIdx, set ->
                    if (sIdx != setIdx) set
                    else set.copy(weightKg = weight, reps = reps, completed = completed)
                }
            )
        }
        val startedRest = if (completed) curr.exercises.getOrNull(exerciseIdx)?.targetRestSec ?: 60 else curr.restSecondsRemaining
        _activeWorkout.value = curr.copy(exercises = updatedExercises, restSecondsRemaining = startedRest)
    }

    fun addSetToExercise(exerciseIdx: Int) {
        val curr = _activeWorkout.value ?: return
        val updated = curr.exercises.mapIndexed { idx, ex ->
            if (idx != exerciseIdx) ex
            else {
                val last = ex.sets.lastOrNull()
                val nextSet = ActiveSet(
                    setNumber = ex.sets.size + 1,
                    weightKg = last?.weightKg ?: "0",
                    reps = last?.reps ?: "10"
                )
                ex.copy(sets = ex.sets + nextSet)
            }
        }
        _activeWorkout.value = curr.copy(exercises = updated)
    }

    fun substituteExercise(exerciseIdx: Int, newName: String, newInstructions: String) {
        val curr = _activeWorkout.value ?: return
        val updated = curr.exercises.mapIndexed { idx, ex ->
            if (idx != exerciseIdx) ex
            else ex.copy(name = newName, instructions = newInstructions)
        }
        _activeWorkout.value = curr.copy(exercises = updated)
    }

    fun updateActiveNotes(notes: String) {
        _activeWorkout.value = _activeWorkout.value?.copy(notes = notes)
    }

    fun clearRestTimer() {
        _activeWorkout.value = _activeWorkout.value?.copy(restSecondsRemaining = 0)
    }

    fun cancelActiveWorkout() {
        timerJob?.cancel()
        _activeWorkout.value = null
    }

    fun finishActiveWorkout() {
        val curr = _activeWorkout.value ?: return
        timerJob?.cancel()
        val existingPrs = (prsState.value as? UiState.Success)?.data.orEmpty()
        val dateKey = FitnessCalculator.todayKey()

        var totalSets = 0
        var totalReps = 0
        var totalVolume = 0.0
        val summaries = mutableListOf<String>()
        val newPrs = mutableListOf<String>()

        viewModelScope.launch {
            curr.exercises.forEach { ex ->
                val doneSets = ex.sets.filter { it.completed }
                val effectiveSets = if (doneSets.isNotEmpty()) doneSets else ex.sets
                var bestWeight = 0.0
                var bestReps = 0L
                effectiveSets.forEach { s ->
                    val w = s.weightKg.toDoubleOrNull() ?: 0.0
                    val r = s.reps.toLongOrNull() ?: 0L
                    if (s.completed || doneSets.isEmpty()) {
                        totalSets++
                        totalReps += r.toInt()
                        totalVolume += w * r
                    }
                    if (w > bestWeight || (w == bestWeight && r > bestReps)) {
                        bestWeight = w
                        bestReps = r
                    }
                }
                summaries.add("${ex.name}: ${effectiveSets.size} sets (best ${bestWeight.toInt()}kg x $bestReps)")
                if (bestReps > 0 && bestWeight > 0) {
                    val prev = existingPrs.firstOrNull { it.exerciseName.equals(ex.name, ignoreCase = true) }
                    if (prev == null || bestWeight > prev.maxWeightKg || (bestWeight == prev.maxWeightKg && bestReps > prev.reps)) {
                        newPrs.add("${ex.name}: ${bestWeight.toInt()}kg x $bestReps")
                        repository.upsertPersonalRecord(ex.name, bestWeight, bestReps, dateKey, prev?.id)
                    }
                }
            }

            val durationMin = (curr.elapsedSeconds / 60).coerceAtLeast(1)
            val estCalories = (durationMin * 6.5 + totalVolume * 0.015).toInt().coerceIn(30, 1500)

            val session = WorkoutSession(
                userId = currentUserId,
                title = curr.title,
                focusArea = curr.focusArea,
                status = "COMPLETED",
                durationMinutes = durationMin.toLong(),
                totalSets = totalSets.toLong(),
                totalReps = totalReps.toLong(),
                totalVolumeKg = totalVolume,
                estimatedCalories = estCalories.toLong(),
                energyLevel = curr.energyLevel.toLong(),
                notes = curr.notes,
                exerciseSummaries = summaries,
                dateKey = dateKey
            )
            repository.saveCompletedWorkout(session)
                .onSuccess { showToast("Workout saved! +$estCalories est. kcal") }
                .onFailure { showToast("Could not save workout: ${it.localizedMessage}") }

            _lastSummary.value = PostWorkoutSummary(
                title = curr.title,
                durationMinutes = durationMin,
                totalSets = totalSets,
                totalReps = totalReps,
                totalVolumeKg = totalVolume,
                estimatedCalories = estCalories,
                newPrs = newPrs,
                cooldown = curr.cooldown
            )
            _activeWorkout.value = null
        }
    }

    fun dismissSummary() {
        _lastSummary.value = null
    }

    // --- Profile & Onboarding ---
    private val _isSavingProfile = MutableStateFlow(false)
    val isSavingProfile: StateFlow<Boolean> = _isSavingProfile.asStateFlow()

    private val _profileSaveError = MutableStateFlow<String?>(null)
    val profileSaveError: StateFlow<String?> = _profileSaveError.asStateFlow()

    fun clearProfileSaveError() {
        _profileSaveError.value = null
    }

    fun saveProfile(profile: UserProfile, isNew: Boolean, onDone: () -> Unit = {}) {
        if (_isSavingProfile.value) return
        _isSavingProfile.value = true
        _profileSaveError.value = null
        viewModelScope.launch {
            val targets = FitnessCalculator.calculateTargets(
                age = profile.age.toInt(),
                gender = profile.gender,
                heightCm = profile.heightCm,
                weightKg = profile.currentWeightKg,
                activityLevel = profile.activityLevel,
                goal = profile.goal
            )
            val updated = profile.copy(
                userId = currentUserId,
                calorieTarget = targets.calories.toLong(),
                proteinTargetG = targets.proteinG.toLong(),
                carbsTargetG = targets.carbsG.toLong(),
                fatTargetG = targets.fatG.toLong(),
                waterTargetMl = targets.waterMl.toLong(),
                onboardingComplete = true
            )
            repository.saveProfile(updated, isNew)
                .onSuccess {
                    _isSavingProfile.value = false
                    showToast("Profile & daily targets saved!")
                    onDone()
                }
                .onFailure {
                    _isSavingProfile.value = false
                    val msg = it.localizedMessage ?: "Failed to save profile. Please try again."
                    _profileSaveError.value = msg
                    showToast(msg)
                }
        }
    }

    // --- Nutrition & Hydration ---
    fun logFood(food: FoodLog) {
        viewModelScope.launch {
            repository.addFoodLog(food.copy(dateKey = food.dateKey.ifBlank { FitnessCalculator.todayKey() }))
                .onSuccess { showToast("Logged ${food.name}") }
                .onFailure { showToast("Could not log food: ${it.localizedMessage}") }
        }
    }

    fun deleteFood(logId: String) {
        viewModelScope.launch {
            repository.deleteFoodLog(logId)
                .onFailure { showToast("Could not remove entry: ${it.localizedMessage}") }
        }
    }

    fun logWater(amountMl: Long) {
        viewModelScope.launch {
            repository.addHydration(amountMl, FitnessCalculator.todayKey())
                .onSuccess { showToast("+${amountMl}ml water logged") }
                .onFailure { showToast("Failed to log water: ${it.localizedMessage}") }
        }
    }

    // --- Groceries ---
    fun addGroceryItem(name: String, category: String, qty: String, priceEtb: Double, hint: String) {
        viewModelScope.launch {
            repository.addGroceryItem(
                GroceryItem(
                    name = name,
                    category = category,
                    quantityLabel = qty,
                    estimatedPriceEtb = priceEtb,
                    purchased = false,
                    localSourceHint = hint
                )
            ).onSuccess { showToast("Added $name to groceries") }
                .onFailure { showToast("Failed to add grocery: ${it.localizedMessage}") }
        }
    }

    fun toggleGrocery(item: GroceryItem) {
        viewModelScope.launch {
            repository.toggleGroceryPurchased(item.id, !item.purchased)
                .onFailure { showToast("Update failed: ${it.localizedMessage}") }
        }
    }

    fun deleteGrocery(itemId: String) {
        viewModelScope.launch {
            repository.deleteGroceryItem(itemId)
                .onFailure { showToast("Delete failed: ${it.localizedMessage}") }
        }
    }

    fun addCustomLocalFood(food: CustomLocalFood) {
        viewModelScope.launch {
            repository.addCustomLocalFood(food)
                .onSuccess { showToast("Saved local food estimate") }
                .onFailure { showToast("Could not save food: ${it.localizedMessage}") }
        }
    }

    // --- Measurements & Recovery ---
    fun logMeasurement(weight: Double, waist: Double, chest: Double, arm: Double, thigh: Double, note: String) {
        viewModelScope.launch {
            repository.addMeasurement(
                BodyMeasurement(
                    weightKg = weight,
                    waistCm = waist,
                    chestCm = chest,
                    armCm = arm,
                    thighCm = thigh,
                    dateKey = FitnessCalculator.todayKey(),
                    note = note
                )
            ).onSuccess { showToast("Measurements recorded!") }
                .onFailure { showToast("Could not save measurements: ${it.localizedMessage}") }
        }
    }

    fun logRecovery(sleepHours: Double, sleepQuality: Int, soreness: Int, fatigue: Int, note: String) {
        viewModelScope.launch {
            repository.addRecoveryLog(
                RecoveryLog(
                    sleepHours = sleepHours,
                    sleepQuality = sleepQuality.toLong(),
                    sorenessLevel = soreness.toLong(),
                    fatigueLevel = fatigue.toLong(),
                    note = note,
                    dateKey = FitnessCalculator.todayKey()
                )
            ).onSuccess { showToast("Recovery log saved!") }
                .onFailure { showToast("Could not save recovery: ${it.localizedMessage}") }
        }
    }

    // --- Reminders ---
    fun toggleReminder(setting: ReminderSetting) {
        viewModelScope.launch {
            repository.saveReminder(setting.copy(enabled = !setting.enabled), idOverride = setting.id.ifBlank { null })
                .onFailure { showToast("Could not update reminder: ${it.localizedMessage}") }
        }
    }

    fun createReminder(title: String, type: String, timeLabel: String) {
        viewModelScope.launch {
            repository.saveReminder(ReminderSetting(title = title, type = type, timeLabel = timeLabel, enabled = true))
                .onSuccess { showToast("Reminder added") }
                .onFailure { showToast("Failed to save reminder: ${it.localizedMessage}") }
        }
    }

    // --- Community & Challenges ---
    fun createChallenge(title: String, description: String, category: String, targetDays: Long) {
        val profile = (profileState.value as? UiState.Success)?.data
        val creatorName = profile?.fullName?.ifBlank { "Roba Athlete" } ?: "Roba Athlete"
        viewModelScope.launch {
            repository.createPublicChallenge(creatorName, title, description, category, targetDays)
                .onSuccess { showToast("Challenge published!") }
                .onFailure { showToast("Could not create challenge: ${it.localizedMessage}") }
        }
    }

    fun joinOrCheckInChallenge(challenge: CommunityChallenge, progress: ChallengeProgress?) {
        viewModelScope.launch {
            repository.joinOrCheckInChallenge(
                challengeId = challenge.id,
                title = challenge.title,
                targetDays = challenge.targetDays,
                currentCompleted = progress?.completedDays ?: 0L,
                alreadyJoined = progress != null
            ).onSuccess {
                showToast(if (progress == null) "Joined ${challenge.title}!" else "Check-in logged!")
            }.onFailure {
                showToast("Could not update challenge: ${it.localizedMessage}")
            }
        }
    }

    fun shareAchievement(message: String, tag: String) {
        val profile = (profileState.value as? UiState.Success)?.data
        val creatorName = profile?.fullName?.ifBlank { "Roba Athlete" } ?: "Roba Athlete"
        viewModelScope.launch {
            repository.createCommunityPost(creatorName, message, tag)
                .onSuccess { showToast("Achievement shared!") }
                .onFailure { showToast("Could not share post: ${it.localizedMessage}") }
        }
    }

    // --- AI Coach & Generative Flows ---
    private val _aiCoachLoading = MutableStateFlow(false)
    val aiCoachLoading: StateFlow<Boolean> = _aiCoachLoading.asStateFlow()

    private val _aiStreamingReply = MutableStateFlow<String?>(null)
    val aiStreamingReply: StateFlow<String?> = _aiStreamingReply.asStateFlow()

    private fun newCoachSessionId(): String = "s_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(8)}"

    private val _activeCoachSessionId = MutableStateFlow(newCoachSessionId())
    val activeCoachSessionId: StateFlow<String> = _activeCoachSessionId.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private val _lastFailedCoachMessage = MutableStateFlow<String?>(null)
    val lastFailedCoachMessage: StateFlow<String?> = _lastFailedCoachMessage.asStateFlow()

    private val _foodAnalysisState = MutableStateFlow<UiState<FoodEstimateResult>?>(null)
    val foodAnalysisState: StateFlow<UiState<FoodEstimateResult>?> = _foodAnalysisState.asStateFlow()

    private val _mealPlanGenState = MutableStateFlow<UiState<GeneratedMealPlanResult>?>(null)
    val mealPlanGenState: StateFlow<UiState<GeneratedMealPlanResult>?> = _mealPlanGenState.asStateFlow()

    private val _progressReportState = MutableStateFlow<UiState<String>?>(null)
    val progressReportState: StateFlow<UiState<String>?> = _progressReportState.asStateFlow()

    private val _dashboardInsightState = MutableStateFlow<UiState<String>?>(null)
    val dashboardInsightState: StateFlow<UiState<String>?> = _dashboardInsightState.asStateFlow()

    fun startNewCoachSession() {
        if (_aiCoachLoading.value) return
        _activeCoachSessionId.value = newCoachSessionId()
        _aiError.value = null
        _lastFailedCoachMessage.value = null
        _aiStreamingReply.value = null
    }

    fun selectCoachSession(sessionId: String) {
        if (_aiCoachLoading.value) return
        _activeCoachSessionId.value = sessionId
        _aiError.value = null
        _lastFailedCoachMessage.value = null
        _aiStreamingReply.value = null
    }

    fun deleteCoachSession(sessionId: String) {
        if (_aiCoachLoading.value) return
        val wasActive = _activeCoachSessionId.value == sessionId
        viewModelScope.launch {
            repository.deleteAiSession(currentUserId, sessionId)
                .onSuccess {
                    if (wasActive) {
                        _activeCoachSessionId.value = newCoachSessionId()
                        _aiError.value = null
                        _lastFailedCoachMessage.value = null
                    }
                    showToast("Conversation deleted")
                }
                .onFailure { showToast("Could not delete conversation: ${it.localizedMessage}") }
        }
    }

    private fun currentProfileContext(): String {
        val today = FitnessCalculator.todayKey()
        val profile = (profileState.value as? UiState.Success)?.data
        val workouts = (workoutsState.value as? UiState.Success)?.data.orEmpty()
        val foods = (foodLogsState.value as? UiState.Success)?.data.orEmpty().filter { it.dateKey == today }
        val water = (hydrationState.value as? UiState.Success)?.data.orEmpty().filter { it.dateKey == today }.sumOf { it.amountMl }
        val latestRec = (recoveryState.value as? UiState.Success)?.data.orEmpty().maxByOrNull { it.dateKey }
        return aiService.buildProfileContext(
            profile = profile,
            workoutsCount = workouts.size,
            todayCalories = foods.sumOf { it.calories }.toInt(),
            todayProtein = foods.sumOf { it.proteinG },
            todayWaterMl = water.toInt(),
            latestSleepHours = latestRec?.sleepHours,
            latestSoreness = latestRec?.sorenessLevel?.toInt()
        )
    }

    private fun sortedAiHistory(sessionId: String): List<AiMessage> =
        (aiMessagesState.value as? UiState.Success)?.data.orEmpty()
            .filter { it.sessionId.ifBlank { "legacy" } == sessionId }
            .sortedWith(compareBy({ it.createdAt?.seconds ?: 0L }, { it.createdAt?.nanoseconds ?: 0 }))

    fun sendCoachMessage(text: String) {
        sendCoachMessageInternal(text = text, saveUserMessage = true, forceRefreshAppCheck = false)
    }

    fun retryLastCoachMessage() {
        val last = _lastFailedCoachMessage.value ?: return
        sendCoachMessageInternal(text = last, saveUserMessage = false, forceRefreshAppCheck = true)
    }

    private fun sendCoachMessageInternal(
        text: String,
        saveUserMessage: Boolean,
        forceRefreshAppCheck: Boolean
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _aiCoachLoading.value) return
        val sessionId = _activeCoachSessionId.value
        val historySnapshot = sortedAiHistory(sessionId)
        _aiError.value = null
        _lastFailedCoachMessage.value = null
        _aiCoachLoading.value = true
        _aiStreamingReply.value = ""

        viewModelScope.launch {
            try {
                if (forceRefreshAppCheck) {
                    val refreshErr = com.example.core.forceRefreshAppCheckToken()
                    if (refreshErr != null) {
                        val diag = com.example.core.appCheckDiagnosticSummary()
                        _aiStreamingReply.value = null
                        _lastFailedCoachMessage.value = trimmed
                        _aiError.value = "App Check token refresh failed: $refreshErr [$diag]"
                        return@launch
                    }
                }
                if (saveUserMessage) {
                    repository.addAiMessage("USER", trimmed, sessionId)
                }
                val result = aiService.streamCoachReply(
                    userMessage = trimmed,
                    history = historySnapshot,
                    profileContext = currentProfileContext(),
                    onPartial = { partial -> _aiStreamingReply.value = partial }
                )
                result.onSuccess { reply ->
                    _aiStreamingReply.value = null
                    _lastFailedCoachMessage.value = null
                    repository.addAiMessage("COACH", reply, sessionId)
                }.onFailure { err ->
                    _aiStreamingReply.value = null
                    _lastFailedCoachMessage.value = trimmed
                    _aiError.value = err.localizedMessage ?: "RobaCoach could not respond right now."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("RobaVM", "Unexpected coach error", e)
                _lastFailedCoachMessage.value = trimmed
                _aiError.value = e.localizedMessage ?: "RobaCoach encountered an unexpected error."
            } finally {
                _aiStreamingReply.value = null
                _aiCoachLoading.value = false
            }
        }
    }

    fun clearAiChat() {
        if (_aiCoachLoading.value) return
        _aiError.value = null
        _lastFailedCoachMessage.value = null
        viewModelScope.launch {
            repository.clearAiMessages(currentUserId)
                .onSuccess {
                    _activeCoachSessionId.value = newCoachSessionId()
                    showToast("All coach history cleared")
                }
                .onFailure { showToast("Could not clear history: ${it.localizedMessage}") }
        }
    }

    fun clearAiError() {
        _aiError.value = null
    }

    fun analyzeFoodPhoto(bitmap: Bitmap, hint: String) {
        _foodAnalysisState.value = UiState.Loading
        viewModelScope.launch {
            val res = aiService.analyzeFoodPhoto(bitmap, hint)
            res.onSuccess { _foodAnalysisState.value = UiState.Success(it) }
                .onFailure { _foodAnalysisState.value = UiState.Error(it.localizedMessage ?: "Photo analysis failed.") }
        }
    }

    fun clearFoodAnalysis() {
        _foodAnalysisState.value = null
    }

    fun generateAiMealPlan(affordableMode: Boolean) {
        val profile = (profileState.value as? UiState.Success)?.data
        _mealPlanGenState.value = UiState.Loading
        viewModelScope.launch {
            val res = aiService.generateMealPlan(profile, affordableMode)
            res.onSuccess { plan ->
                _mealPlanGenState.value = UiState.Success(plan)
                repository.saveMealPlan(
                    MealPlan(
                        title = plan.title,
                        dateKey = FitnessCalculator.todayKey(),
                        totalCalories = plan.totalCalories.toLong(),
                        totalProteinG = plan.totalProteinG.toLong(),
                        totalCarbsG = plan.totalCarbsG.toLong(),
                        totalFatG = plan.totalFatG.toLong(),
                        budgetLabel = plan.budgetLabel,
                        meals = plan.meals
                    )
                )
            }.onFailure {
                _mealPlanGenState.value = UiState.Error(it.localizedMessage ?: "Meal plan generation failed.")
            }
        }
    }

    fun addGeneratedGroceriesToList(plan: GeneratedMealPlanResult) {
        viewModelScope.launch {
            var count = 0
            plan.groceries.forEach { g ->
                repository.addGroceryItem(
                    GroceryItem(
                        name = g.name,
                        category = g.category,
                        quantityLabel = g.quantityLabel,
                        estimatedPriceEtb = g.estimatedPriceEtb,
                        purchased = false,
                        localSourceHint = "From AI meal plan (est. price)"
                    )
                ).onSuccess { count++ }
            }
            showToast("Added $count items to grocery planner!")
        }
    }

    fun generateProgressReport() {
        val ctx = currentProfileContext()
        val workouts = (workoutsState.value as? UiState.Success)?.data.orEmpty()
        val meas = (measurementsState.value as? UiState.Success)?.data.orEmpty().sortedBy { it.dateKey }
        val prompt = """
            Generate a concise, encouraging weekly progress report for this RobaFitness user.
            Context:
            $ctx
            Completed workouts logged: ${workouts.size} (recent volume: ${workouts.takeLast(3).sumOf { it.totalVolumeKg }.toInt()}kg).
            Measurements trend count: ${meas.size}, latest weight: ${meas.lastOrNull()?.weightKg ?: "not logged"}kg.
            Give 3 bullet takeaways: (1) What's going well, (2) One focus for next week, (3) Recovery/nutrition tip using affordable local food.
            Avoid any medical diagnosis or claiming precise body fat % from photos.
        """.trimIndent()
        _progressReportState.value = UiState.Loading
        viewModelScope.launch {
            val res = aiService.generateQuickInsight(prompt) { partial ->
                _progressReportState.value = UiState.Success(partial)
            }
            res.onSuccess { _progressReportState.value = UiState.Success(it) }
                .onFailure { _progressReportState.value = UiState.Error(it.localizedMessage ?: "Report failed.") }
        }
    }

    fun generateDashboardTip() {
        val ctx = currentProfileContext()
        val prompt = "Give ONE crisp 2-sentence actionable coaching tip for today (training + affordable local nutrition/hydration). Context: $ctx"
        _dashboardInsightState.value = UiState.Loading
        viewModelScope.launch {
            val res = aiService.generateQuickInsight(prompt)
            res.onSuccess { _dashboardInsightState.value = UiState.Success(it) }
                .onFailure { _dashboardInsightState.value = UiState.Error(it.localizedMessage ?: "Could not load tip.") }
        }
    }
}
