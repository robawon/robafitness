package com.example.core

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class MacroTargets(
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val waterMl: Int
)

object FitnessCalculator {
    fun todayKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun recentDateKeys(days: Int = 7): List<String> {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        return (days - 1 downTo 0).map { offset ->
            val copy = cal.clone() as Calendar
            copy.add(Calendar.DAY_OF_YEAR, -offset)
            sdf.format(copy.time)
        }
    }

    fun shortDayLabel(dateKey: String): String {
        return try {
            val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val outFmt = SimpleDateFormat("EEE", Locale.US)
            val d = inFmt.parse(dateKey)
            if (d != null) outFmt.format(d).take(1) else ""
        } catch (_: Exception) {
            ""
        }
    }

    fun calculateTargets(
        age: Int,
        gender: String,
        heightCm: Double,
        weightKg: Double,
        activityLevel: String,
        goal: String
    ): MacroTargets {
        val safeAge = age.coerceIn(14, 100)
        val safeHeight = heightCm.coerceIn(120.0, 240.0)
        val safeWeight = weightKg.coerceIn(35.0, 250.0)

        // Mifflin-St Jeor equation (general adult estimate)
        val baseBmr = (10.0 * safeWeight) + (6.25 * safeHeight) - (5.0 * safeAge)
        val bmr = when (gender.lowercase(Locale.US)) {
            "female" -> baseBmr - 161.0
            "male" -> baseBmr + 5.0
            else -> baseBmr - 78.0
        }

        val multiplier = when (activityLevel) {
            "Sedentary" -> 1.2
            "Lightly Active" -> 1.375
            "Moderately Active" -> 1.55
            "Very Active" -> 1.725
            "Athlete" -> 1.9
            else -> 1.55
        }
        val tdee = bmr * multiplier

        val adjustedCalories = when (goal) {
            "Muscle gain" -> tdee + 300.0
            "Weight loss" -> tdee - 450.0
            "Fat loss" -> tdee - 400.0
            "Strength development" -> tdee + 200.0
            "Muscle definition" -> tdee - 250.0
            "Endurance" -> tdee + 250.0
            else -> tdee
        }.roundToInt().coerceIn(1200, 6000)

        val proteinPerKg = when (goal) {
            "Muscle gain", "Muscle definition", "Fat loss" -> 1.9
            "Strength development" -> 1.8
            "Endurance" -> 1.5
            else -> 1.6
        }
        val proteinG = (safeWeight * proteinPerKg).roundToInt().coerceIn(60, 320)
        val fatG = ((adjustedCalories * 0.26) / 9.0).roundToInt().coerceIn(35, 180)
        val remainingCalories = (adjustedCalories - (proteinG * 4) - (fatG * 9)).coerceAtLeast(160)
        val carbsG = (remainingCalories / 4.0).roundToInt().coerceIn(40, 800)

        val waterMl = (safeWeight * 35.0).roundToInt().coerceIn(1800, 5000)

        return MacroTargets(
            calories = adjustedCalories,
            proteinG = proteinG,
            carbsG = carbsG,
            fatG = fatG,
            waterMl = waterMl
        )
    }

    fun formatDuration(seconds: Int): String {
        val m = (seconds / 60).coerceAtLeast(0)
        val s = (seconds % 60).coerceAtLeast(0)
        return String.format(Locale.US, "%02d:%02d", m, s)
    }
}
