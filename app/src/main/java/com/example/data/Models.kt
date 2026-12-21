package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val age: Long = 25L,
    val gender: String = "Prefer not to say",
    val heightCm: Double = 172.0,
    val currentWeightKg: Double = 70.0,
    val targetWeightKg: Double = 72.0,
    val experience: String = "Intermediate",
    val goal: String = "General fitness",
    val workoutLocation: String = "Gym",
    val equipment: String = "Dumbbells, Barbell, Pull-up bar",
    val daysPerWeek: Long = 4L,
    val workoutDurationMin: Long = 45L,
    val dietaryPreferences: String = "Balanced / Local foods",
    val allergies: String = "None",
    val foodBudget: String = "Budget-friendly",
    val country: String = "Ethiopia",
    val city: String = "Addis Ababa",
    val activityLevel: String = "Moderately Active",
    val calorieTarget: Long = 2200L,
    val proteinTargetG: Long = 130L,
    val carbsTargetG: Long = 250L,
    val fatTargetG: Long = 65L,
    val waterTargetMl: Long = 2500L,
    val onboardingComplete: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkoutSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val focusArea: String = "",
    val status: String = "PLANNED",
    val durationMinutes: Long = 0L,
    val totalSets: Long = 0L,
    val totalReps: Long = 0L,
    val totalVolumeKg: Double = 0.0,
    val estimatedCalories: Long = 0L,
    val energyLevel: Long = 3L,
    val notes: String = "",
    val exerciseSummaries: List<String> = emptyList(),
    val dateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PersonalRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val exerciseName: String = "",
    val maxWeightKg: Double = 0.0,
    val reps: Long = 1L,
    val dateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FoodLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val mealType: String = "BREAKFAST",
    val servingSize: String = "1 serving",
    val calories: Long = 0L,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val source: String = "MANUAL",
    val dateKey: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HydrationLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val amountMl: Long = 250L,
    val dateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MealPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val dateKey: String = "",
    val totalCalories: Long = 0L,
    val totalProteinG: Long = 0L,
    val totalCarbsG: Long = 0L,
    val totalFatG: Long = 0L,
    val budgetLabel: String = "",
    val meals: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroceryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "PANTRY",
    val quantityLabel: String = "1 unit",
    val estimatedPriceEtb: Double = 0.0,
    val purchased: Boolean = false,
    val localSourceHint: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BodyMeasurement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val weightKg: Double = 70.0,
    val waistCm: Double = 0.0,
    val chestCm: Double = 0.0,
    val armCm: Double = 0.0,
    val thighCm: Double = 0.0,
    val dateKey: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RecoveryLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sleepHours: Double = 7.0,
    val sleepQuality: Long = 3L,
    val sorenessLevel: Long = 2L,
    val fatigueLevel: Long = 2L,
    val note: String = "",
    val dateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sessionId: String = "",
    val role: String = "USER",
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AiChatSession(
    val sessionId: String,
    val title: String,
    val preview: String,
    val messageCount: Int,
    val lastUpdatedSeconds: Long,
    val lastUpdatedNanos: Int
)

@Keep
@IgnoreExtraProperties
data class CustomLocalFood(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "Grains",
    val servingSize: String = "100g",
    val calories: Long = 0L,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val estimatedPriceEtb: Double = 0.0,
    val country: String = "Ethiopia",
    val city: String = "Addis Ababa",
    val benefits: String = "",
    val prepMethod: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReminderSetting(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val type: String = "WORKOUT",
    val timeLabel: String = "07:00",
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityChallenge(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "CONSISTENCY",
    val targetDays: Long = 14L,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChallengeProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val challengeTitle: String = "",
    val targetDays: Long = 14L,
    val completedDays: Long = 0L,
    val joined: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityPost(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val message: String = "",
    val achievementTag: String = "Milestone",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// In-memory active workout tracking structures
data class ActiveSet(
    val setNumber: Int,
    val weightKg: String,
    val reps: String,
    val completed: Boolean = false
)

data class ActiveExercise(
    val name: String,
    val muscleGroup: String,
    val targetRestSec: Int = 60,
    val instructions: String = "",
    val alternative: String = "",
    val sets: List<ActiveSet>
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
