package com.example.data

import kotlinx.coroutines.flow.Flow

interface RobaDataSource {
    fun observeProfile(uid: String): Flow<UserProfile?>
    fun observeWorkouts(uid: String): Flow<List<WorkoutSession>>
    fun observePersonalRecords(uid: String): Flow<List<PersonalRecord>>
    fun observeFoodLogs(uid: String): Flow<List<FoodLog>>
    fun observeHydrationLogs(uid: String): Flow<List<HydrationLog>>
    fun observeMealPlans(uid: String): Flow<List<MealPlan>>
    fun observeGroceryItems(uid: String): Flow<List<GroceryItem>>
    fun observeMeasurements(uid: String): Flow<List<BodyMeasurement>>
    fun observeRecoveryLogs(uid: String): Flow<List<RecoveryLog>>
    fun observeAiMessages(uid: String): Flow<List<AiMessage>>
    fun observeCustomFoods(uid: String): Flow<List<CustomLocalFood>>
    fun observeReminders(uid: String): Flow<List<ReminderSetting>>
    fun observeChallengeProgress(uid: String): Flow<List<ChallengeProgress>>
    fun observePublicChallenges(uid: String): Flow<List<CommunityChallenge>>
    fun observePublicPosts(uid: String): Flow<List<CommunityPost>>

    suspend fun saveProfile(profile: UserProfile, isNew: Boolean): Result<Unit>
    suspend fun saveCompletedWorkout(session: WorkoutSession): Result<Unit>
    suspend fun upsertPersonalRecord(
        exerciseName: String,
        maxWeightKg: Double,
        reps: Long,
        dateKey: String,
        existingId: String?
    ): Result<Unit>
    suspend fun addFoodLog(log: FoodLog): Result<Unit>
    suspend fun deleteFoodLog(logId: String): Result<Unit>
    suspend fun addHydration(amountMl: Long, dateKey: String): Result<Unit>
    suspend fun saveMealPlan(plan: MealPlan): Result<Unit>
    suspend fun addGroceryItem(item: GroceryItem): Result<Unit>
    suspend fun toggleGroceryPurchased(itemId: String, purchased: Boolean): Result<Unit>
    suspend fun deleteGroceryItem(itemId: String): Result<Unit>
    suspend fun addMeasurement(m: BodyMeasurement): Result<Unit>
    suspend fun addRecoveryLog(r: RecoveryLog): Result<Unit>
    suspend fun addAiMessage(role: String, content: String, sessionId: String = ""): Result<Unit>
    suspend fun deleteAiSession(uid: String, sessionId: String): Result<Unit>
    suspend fun clearAiMessages(uid: String): Result<Unit>
    suspend fun addCustomLocalFood(food: CustomLocalFood): Result<Unit>
    suspend fun saveReminder(reminder: ReminderSetting, idOverride: String? = null): Result<Unit>
    suspend fun createPublicChallenge(
        creatorName: String,
        title: String,
        description: String,
        category: String,
        targetDays: Long
    ): Result<Unit>
    suspend fun joinOrCheckInChallenge(
        challengeId: String,
        title: String,
        targetDays: Long,
        currentCompleted: Long,
        alreadyJoined: Boolean
    ): Result<Unit>
    suspend fun createCommunityPost(
        creatorName: String,
        message: String,
        achievementTag: String
    ): Result<Unit>
}
