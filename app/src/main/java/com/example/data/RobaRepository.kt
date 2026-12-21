package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class RobaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : RobaDataSource {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to sync your fitness data.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private inline fun <reified T> observeSubcollection(
        uid: String,
        subcollection: String
    ): Flow<List<T>> = flow {
        val path = "users/$uid/$subcollection"
        emitAll(
            userDoc(uid).collection(subcollection)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        T::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override fun observeWorkouts(uid: String): Flow<List<WorkoutSession>> =
        observeSubcollection(uid, "workouts")

    override fun observePersonalRecords(uid: String): Flow<List<PersonalRecord>> =
        observeSubcollection(uid, "personal_records")

    override fun observeFoodLogs(uid: String): Flow<List<FoodLog>> =
        observeSubcollection(uid, "food_logs")

    override fun observeHydrationLogs(uid: String): Flow<List<HydrationLog>> =
        observeSubcollection(uid, "hydration_logs")

    override fun observeMealPlans(uid: String): Flow<List<MealPlan>> =
        observeSubcollection(uid, "meal_plans")

    override fun observeGroceryItems(uid: String): Flow<List<GroceryItem>> =
        observeSubcollection(uid, "grocery_items")

    override fun observeMeasurements(uid: String): Flow<List<BodyMeasurement>> =
        observeSubcollection(uid, "measurements")

    override fun observeRecoveryLogs(uid: String): Flow<List<RecoveryLog>> =
        observeSubcollection(uid, "recovery_logs")

    override fun observeAiMessages(uid: String): Flow<List<AiMessage>> =
        observeSubcollection(uid, "ai_messages")

    override fun observeCustomFoods(uid: String): Flow<List<CustomLocalFood>> =
        observeSubcollection(uid, "custom_foods")

    override fun observeReminders(uid: String): Flow<List<ReminderSetting>> =
        observeSubcollection(uid, "reminders")

    override fun observeChallengeProgress(uid: String): Flow<List<ChallengeProgress>> =
        observeSubcollection(uid, "challenge_progress")

    override fun observePublicChallenges(uid: String): Flow<List<CommunityChallenge>> = flow {
        val path = "challenges"
        emitAll(
            db.collection("challenges")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CommunityChallenge::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observePublicPosts(uid: String): Flow<List<CommunityPost>> = flow {
        val path = "community_posts"
        emitAll(
            db.collection("community_posts")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CommunityPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- Writes (Result<T>, server timestamps, null stripping, zero "id" keys) ---

    override suspend fun saveProfile(profile: UserProfile, isNew: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val baseFields = mutableMapOf<String, Any>(
                "fullName" to profile.fullName.trim().take(100).ifEmpty { "Athlete" },
                "age" to profile.age.coerceIn(10L, 120L),
                "gender" to profile.gender.take(40),
                "heightCm" to profile.heightCm.coerceIn(50.0, 260.0),
                "currentWeightKg" to profile.currentWeightKg.coerceIn(20.0, 350.0),
                "targetWeightKg" to profile.targetWeightKg.coerceIn(20.0, 350.0),
                "experience" to profile.experience.take(40),
                "goal" to profile.goal.take(60),
                "workoutLocation" to profile.workoutLocation.take(40),
                "equipment" to profile.equipment.take(250),
                "daysPerWeek" to profile.daysPerWeek.coerceIn(1L, 7L),
                "workoutDurationMin" to profile.workoutDurationMin.coerceIn(10L, 240L),
                "dietaryPreferences" to profile.dietaryPreferences.take(200),
                "allergies" to profile.allergies.take(200),
                "foodBudget" to profile.foodBudget.take(60),
                "country" to profile.country.take(80),
                "city" to profile.city.take(80),
                "activityLevel" to profile.activityLevel.take(60),
                "calorieTarget" to profile.calorieTarget.coerceIn(800L, 10000L),
                "proteinTargetG" to profile.proteinTargetG.coerceIn(20L, 600L),
                "carbsTargetG" to profile.carbsTargetG.coerceIn(0L, 1200L),
                "fatTargetG" to profile.fatTargetG.coerceIn(10L, 400L),
                "waterTargetMl" to profile.waterTargetMl.coerceIn(500L, 10000L),
                "onboardingComplete" to profile.onboardingComplete,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val docExists = try {
                ref.get().await().exists()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                !isNew
            }
            if (!docExists) {
                baseFields["userId"] = uid
                baseFields["createdAt"] = FieldValue.serverTimestamp()
                ref.set(baseFields).await()
            } else {
                ref.update(baseFields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveCompletedWorkout(session: WorkoutSession): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workouts"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("workouts").document()
            path = ref.path
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "title" to session.title.trim().take(120).ifEmpty { "Workout" },
                "focusArea" to session.focusArea.trim().take(80).ifEmpty { "General" },
                "status" to "COMPLETED",
                "durationMinutes" to session.durationMinutes.coerceIn(0L, 600L),
                "totalSets" to session.totalSets.coerceIn(0L, 200L),
                "totalReps" to session.totalReps.coerceIn(0L, 5000L),
                "totalVolumeKg" to session.totalVolumeKg.coerceIn(0.0, 200000.0),
                "estimatedCalories" to session.estimatedCalories.coerceIn(0L, 10000L),
                "energyLevel" to session.energyLevel.coerceIn(1L, 5L),
                "notes" to session.notes.take(1000),
                "exerciseSummaries" to session.exerciseSummaries.take(30),
                "dateKey" to session.dateKey.take(10),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun upsertPersonalRecord(
        exerciseName: String,
        maxWeightKg: Double,
        reps: Long,
        dateKey: String,
        existingId: String?
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/personal_records"
        return try {
            val uid = requireUserId()
            val coll = userDoc(uid).collection("personal_records")
            if (existingId.isNullOrBlank()) {
                val ref = coll.document()
                path = ref.path
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "exerciseName" to exerciseName.trim().take(100),
                        "maxWeightKg" to maxWeightKg.coerceIn(0.0, 1000.0),
                        "reps" to reps.coerceIn(1L, 500L),
                        "dateKey" to dateKey.take(10),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val ref = coll.document(existingId)
                path = ref.path
                ref.update(
                    mapOf(
                        "maxWeightKg" to maxWeightKg.coerceIn(0.0, 1000.0),
                        "reps" to reps.coerceIn(1L, 500L),
                        "dateKey" to dateKey.take(10),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun addFoodLog(log: FoodLog): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/food_logs"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("food_logs").document()
            path = ref.path
            val validMealType = if (log.mealType in listOf("BREAKFAST", "LUNCH", "DINNER", "SNACK")) log.mealType else "SNACK"
            val validSource = if (log.source in listOf("VERIFIED_LOCAL", "MANUAL", "AI_ESTIMATE")) log.source else "MANUAL"
            ref.set(
                mapOf(
                    "userId" to uid,
                    "name" to log.name.trim().take(150).ifEmpty { "Meal" },
                    "mealType" to validMealType,
                    "servingSize" to log.servingSize.trim().take(80).ifEmpty { "1 serving" },
                    "calories" to log.calories.coerceIn(0L, 10000L),
                    "proteinG" to log.proteinG.coerceIn(0.0, 500.0),
                    "carbsG" to log.carbsG.coerceIn(0.0, 1000.0),
                    "fatG" to log.fatG.coerceIn(0.0, 500.0),
                    "fiberG" to log.fiberG.coerceIn(0.0, 200.0),
                    "source" to validSource,
                    "dateKey" to log.dateKey.take(10),
                    "notes" to log.notes.take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteFoodLog(logId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/food_logs/$logId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("food_logs").document(logId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun addHydration(amountMl: Long, dateKey: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/hydration_logs"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("hydration_logs").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "amountMl" to amountMl.coerceIn(50L, 5000L),
                    "dateKey" to dateKey.take(10),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveMealPlan(plan: MealPlan): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/meal_plans"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("meal_plans").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to plan.title.trim().take(120).ifEmpty { "Daily Meal Plan" },
                    "dateKey" to plan.dateKey.take(10),
                    "totalCalories" to plan.totalCalories.coerceIn(0L, 15000L),
                    "totalProteinG" to plan.totalProteinG.coerceIn(0L, 800L),
                    "totalCarbsG" to plan.totalCarbsG.coerceIn(0L, 1500L),
                    "totalFatG" to plan.totalFatG.coerceIn(0L, 600L),
                    "budgetLabel" to plan.budgetLabel.take(80),
                    "meals" to plan.meals.take(12),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun addGroceryItem(item: GroceryItem): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/grocery_items"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("grocery_items").document()
            path = ref.path
            val validCat = if (item.category in listOf("GRAINS", "PROTEIN", "PRODUCE", "DAIRY", "LEGUMES", "PANTRY")) item.category else "PANTRY"
            ref.set(
                mapOf(
                    "userId" to uid,
                    "name" to item.name.trim().take(120).ifEmpty { "Item" },
                    "category" to validCat,
                    "quantityLabel" to item.quantityLabel.trim().take(60).ifEmpty { "1 unit" },
                    "estimatedPriceEtb" to item.estimatedPriceEtb.coerceIn(0.0, 50000.0),
                    "purchased" to item.purchased,
                    "localSourceHint" to item.localSourceHint.take(150),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun toggleGroceryPurchased(itemId: String, purchased: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/grocery_items/$itemId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("grocery_items").document(itemId)
            path = ref.path
            ref.update(
                mapOf(
                    "purchased" to purchased,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteGroceryItem(itemId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/grocery_items/$itemId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("grocery_items").document(itemId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun addMeasurement(m: BodyMeasurement): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/measurements"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("measurements").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "weightKg" to m.weightKg.coerceIn(20.0, 350.0),
                    "waistCm" to m.waistCm.coerceIn(0.0, 250.0),
                    "chestCm" to m.chestCm.coerceIn(0.0, 250.0),
                    "armCm" to m.armCm.coerceIn(0.0, 120.0),
                    "thighCm" to m.thighCm.coerceIn(0.0, 150.0),
                    "dateKey" to m.dateKey.take(10),
                    "note" to m.note.take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun addRecoveryLog(r: RecoveryLog): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/recovery_logs"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("recovery_logs").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "sleepHours" to r.sleepHours.coerceIn(0.0, 24.0),
                    "sleepQuality" to r.sleepQuality.coerceIn(1L, 5L),
                    "sorenessLevel" to r.sorenessLevel.coerceIn(1L, 5L),
                    "fatigueLevel" to r.fatigueLevel.coerceIn(1L, 5L),
                    "note" to r.note.take(500),
                    "dateKey" to r.dateKey.take(10),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun addAiMessage(role: String, content: String, sessionId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/ai_messages"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("ai_messages").document()
            path = ref.path
            val safeRole = if (role == "USER") "USER" else "COACH"
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "role" to safeRole,
                "content" to content.trim().take(8000).ifEmpty { "..." },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val safeSessionId = sessionId.trim().take(80)
            if (safeSessionId.isNotEmpty()) {
                payload["sessionId"] = safeSessionId
            }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteAiSession(uid: String, sessionId: String): Result<Unit> {
        val path = "users/$uid/ai_messages"
        return try {
            val activeUid = requireUserId()
            val docs = userDoc(activeUid).collection("ai_messages").get().await().documents
                .filter { doc ->
                    val raw = doc.getString("sessionId").orEmpty()
                    raw.ifBlank { "legacy" } == sessionId
                }
            docs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun clearAiMessages(uid: String): Result<Unit> {
        val path = "users/$uid/ai_messages"
        return try {
            val activeUid = requireUserId()
            val docs = userDoc(activeUid).collection("ai_messages").get().await().documents
            docs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun addCustomLocalFood(food: CustomLocalFood): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/custom_foods"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("custom_foods").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "name" to food.name.trim().take(120).ifEmpty { "Local Food" },
                    "category" to food.category.trim().take(60).ifEmpty { "Pantry" },
                    "servingSize" to food.servingSize.trim().take(80).ifEmpty { "100g" },
                    "calories" to food.calories.coerceIn(0L, 5000L),
                    "proteinG" to food.proteinG.coerceIn(0.0, 300.0),
                    "carbsG" to food.carbsG.coerceIn(0.0, 500.0),
                    "fatG" to food.fatG.coerceIn(0.0, 300.0),
                    "estimatedPriceEtb" to food.estimatedPriceEtb.coerceIn(0.0, 50000.0),
                    "country" to food.country.trim().take(80).ifEmpty { "Ethiopia" },
                    "city" to food.city.trim().take(80).ifEmpty { "Addis Ababa" },
                    "benefits" to food.benefits.take(400),
                    "prepMethod" to food.prepMethod.take(400),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveReminder(reminder: ReminderSetting, idOverride: String?): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reminders"
        return try {
            val uid = requireUserId()
            val coll = userDoc(uid).collection("reminders")
            if (idOverride.isNullOrBlank()) {
                val ref = coll.document()
                path = ref.path
                val safeType = if (reminder.type in listOf("WORKOUT", "MEAL", "WATER", "SLEEP", "PROGRESS")) reminder.type else "WORKOUT"
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "title" to reminder.title.trim().take(100),
                        "type" to safeType,
                        "timeLabel" to reminder.timeLabel.trim().take(20),
                        "enabled" to reminder.enabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val ref = coll.document(idOverride)
                path = ref.path
                ref.update(
                    mapOf(
                        "enabled" to reminder.enabled,
                        "timeLabel" to reminder.timeLabel.trim().take(20),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun createPublicChallenge(
        creatorName: String,
        title: String,
        description: String,
        category: String,
        targetDays: Long
    ): Result<Unit> {
        var path = "challenges"
        return try {
            val uid = requireUserId()
            val ref = db.collection("challenges").document()
            path = ref.path
            val safeCat = if (category in listOf("STRENGTH", "CONSISTENCY", "NUTRITION", "HYDRATION")) category else "CONSISTENCY"
            ref.set(
                mapOf(
                    "creatorId" to uid,
                    "creatorName" to creatorName.trim().take(80).ifEmpty { "Roba Athlete" },
                    "title" to title.trim().take(120),
                    "description" to description.trim().take(500),
                    "category" to safeCat,
                    "targetDays" to targetDays.coerceIn(1L, 365L),
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun joinOrCheckInChallenge(
        challengeId: String,
        title: String,
        targetDays: Long,
        currentCompleted: Long,
        alreadyJoined: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/challenge_progress/$challengeId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("challenge_progress").document(challengeId)
            path = ref.path
            if (!alreadyJoined) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "challengeTitle" to title.trim().take(120),
                        "targetDays" to targetDays.coerceIn(1L, 365L),
                        "completedDays" to 1L,
                        "joined" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val nextDays = (currentCompleted + 1L).coerceAtMost(targetDays.coerceIn(1L, 365L))
                ref.update(
                    mapOf(
                        "completedDays" to nextDays,
                        "joined" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun createCommunityPost(
        creatorName: String,
        message: String,
        achievementTag: String
    ): Result<Unit> {
        var path = "community_posts"
        return try {
            val uid = requireUserId()
            val ref = db.collection("community_posts").document()
            path = ref.path
            ref.set(
                mapOf(
                    "creatorId" to uid,
                    "creatorName" to creatorName.trim().take(80).ifEmpty { "Roba Athlete" },
                    "message" to message.trim().take(500),
                    "achievementTag" to achievementTag.trim().take(60).ifEmpty { "Milestone" },
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
