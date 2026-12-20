package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.FitnessCalculator
import com.example.data.CatalogData
import com.example.data.UserProfile
import com.example.ui.components.RobaCard
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    existingProfile: UserProfile?,
    defaultName: String,
    isEditing: Boolean,
    isSaving: Boolean = false,
    errorMessage: String? = null,
    onDismissError: () -> Unit = {},
    onSave: (UserProfile, Boolean) -> Unit,
    onCancel: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null
) {
    var step by remember { mutableIntStateOf(0) }

    BackHandler(enabled = step > 0 || (isEditing && onCancel != null)) {
        if (step > 0) step-- else onCancel?.invoke()
    }

    var fullName by remember { mutableStateOf(existingProfile?.fullName?.ifBlank { defaultName } ?: defaultName) }
    var ageText by remember { mutableStateOf((existingProfile?.age ?: 25L).toString()) }
    var gender by remember { mutableStateOf(existingProfile?.gender ?: "Prefer not to say") }
    var heightText by remember { mutableStateOf((existingProfile?.heightCm ?: 172.0).toInt().toString()) }
    var currentWeightText by remember { mutableStateOf((existingProfile?.currentWeightKg ?: 70.0).toString()) }
    var targetWeightText by remember { mutableStateOf((existingProfile?.targetWeightKg ?: 72.0).toString()) }

    var experience by remember { mutableStateOf(existingProfile?.experience ?: "Intermediate") }
    var goal by remember { mutableStateOf(existingProfile?.goal ?: "Muscle gain") }
    var activityLevel by remember { mutableStateOf(existingProfile?.activityLevel ?: "Moderately Active") }
    var workoutLocation by remember { mutableStateOf(existingProfile?.workoutLocation ?: "Gym") }
    var equipment by remember { mutableStateOf(existingProfile?.equipment ?: "Dumbbells, Barbell, Pull-up bar") }
    var daysPerWeek by remember { mutableIntStateOf((existingProfile?.daysPerWeek ?: 4L).toInt()) }
    var durationMin by remember { mutableIntStateOf((existingProfile?.workoutDurationMin ?: 45L).toInt()) }

    var dietary by remember { mutableStateOf(existingProfile?.dietaryPreferences ?: "Balanced / Local foods") }
    var allergies by remember { mutableStateOf(existingProfile?.allergies ?: "None") }
    var budget by remember { mutableStateOf(existingProfile?.foodBudget ?: "Budget-friendly") }
    var country by remember { mutableStateOf(existingProfile?.country ?: "Ethiopia") }
    var city by remember { mutableStateOf(existingProfile?.city ?: "Addis Ababa") }

    val previewTargets = FitnessCalculator.calculateTargets(
        age = ageText.toIntOrNull() ?: 25,
        gender = gender,
        heightCm = heightText.toDoubleOrNull() ?: 172.0,
        weightKg = currentWeightText.toDoubleOrNull() ?: 70.0,
        activityLevel = activityLevel,
        goal = goal
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isEditing) "Update Your Profile" else "Personalize RobaFitness",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            if (!isEditing && onSignOut != null) {
                TextButton(onClick = onSignOut) {
                    Text("Sign out")
                }
            }
        }
        Text(
            text = "Step ${step + 1} of 3 • Tailor workouts, calories & local foods",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { (step + 1) / 3f },
            modifier = Modifier.fillMaxWidth().height(6.dp)
        )
        Spacer(Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (step) {
                0 -> {
                    Text("About You", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Full name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("onboarding_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = ageText,
                            onValueChange = { ageText = it.filter { c -> c.isDigit() } },
                            label = { Text("Age") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = heightText,
                            onValueChange = { heightText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Height (cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = currentWeightText,
                            onValueChange = { currentWeightText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Current kg") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = targetWeightText,
                            onValueChange = { targetWeightText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Target kg") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text("Gender (optional)", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Prefer not to say", "Male", "Female").forEach { option ->
                            FilterChip(
                                selected = gender == option,
                                onClick = { gender = option },
                                label = { Text(option) }
                            )
                        }
                    }
                    Text("Daily Activity Level", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CatalogData.activityLevels.forEach { level ->
                            FilterChip(
                                selected = activityLevel == level,
                                onClick = { activityLevel = level },
                                label = { Text(level) }
                            )
                        }
                    }
                }

                1 -> {
                    Text("Goals & Training", style = MaterialTheme.typography.titleLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CatalogData.fitnessGoals.forEach { g ->
                            FilterChip(
                                selected = goal == g,
                                onClick = { goal = g },
                                label = { Text(g) }
                            )
                        }
                    }
                    Text("Experience", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CatalogData.experienceLevels.forEach { exp ->
                            FilterChip(selected = experience == exp, onClick = { experience = exp }, label = { Text(exp) })
                        }
                    }
                    Text("Workout Location", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CatalogData.workoutLocations.forEach { loc ->
                            FilterChip(selected = workoutLocation == loc, onClick = { workoutLocation = loc }, label = { Text(loc) })
                        }
                    }
                    OutlinedTextField(
                        value = equipment,
                        onValueChange = { equipment = it },
                        label = { Text("Available equipment") },
                        placeholder = { Text("Bodyweight, dumbbells, pull-up bar...") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Workout days per week: $daysPerWeek days", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = daysPerWeek.toFloat(),
                        onValueChange = { daysPerWeek = it.roundToInt().coerceIn(1, 7) },
                        valueRange = 1f..7f,
                        steps = 5
                    )
                    Text("Preferred duration: $durationMin min", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = durationMin.toFloat(),
                        onValueChange = { durationMin = (it.roundToInt() / 5) * 5 },
                        valueRange = 20f..90f
                    )
                }

                2 -> {
                    Text("Local Foods & Budget", style = MaterialTheme.typography.titleLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = country,
                            onValueChange = { country = it },
                            label = { Text("Country") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it },
                            label = { Text("City") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text("Dietary Preference", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CatalogData.dietaryOptions.forEach { d ->
                            FilterChip(selected = dietary == d, onClick = { dietary = d }, label = { Text(d) })
                        }
                    }
                    OutlinedTextField(
                        value = allergies,
                        onValueChange = { allergies = it },
                        label = { Text("Food allergies / avoidances") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Food Budget", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CatalogData.budgetOptions.forEach { b ->
                            FilterChip(selected = budget == b, onClick = { budget = b }, label = { Text(b) })
                        }
                    }

                    RobaCard {
                        Text("Estimated Daily Targets", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${previewTargets.calories} kcal • ${previewTargets.proteinG}g Protein • ${previewTargets.carbsG}g Carbs • ${previewTargets.fatG}g Fat • ${previewTargets.waterMl}ml Water",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Calculated with Mifflin-St Jeor formula as a practical starting estimate. Adjust anytime in Settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        if (errorMessage != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismissError) {
                        Text("Dismiss")
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (step > 0) {
                OutlinedButton(
                    onClick = { step-- },
                    enabled = !isSaving,
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text("Back")
                }
            } else if (onCancel != null) {
                OutlinedButton(
                    onClick = onCancel,
                    enabled = !isSaving,
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text("Cancel")
                }
            } else {
                Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.width(12.dp))
            Button(
                onClick = {
                    if (step < 2) {
                        step++
                    } else {
                        val profile = (existingProfile ?: UserProfile()).copy(
                            fullName = fullName.ifBlank { "Athlete" },
                            age = (ageText.toLongOrNull() ?: 25L).coerceIn(10L, 120L),
                            gender = gender,
                            heightCm = (heightText.toDoubleOrNull() ?: 172.0).coerceIn(50.0, 260.0),
                            currentWeightKg = (currentWeightText.toDoubleOrNull() ?: 70.0).coerceIn(20.0, 350.0),
                            targetWeightKg = (targetWeightText.toDoubleOrNull() ?: 72.0).coerceIn(20.0, 350.0),
                            experience = experience,
                            goal = goal,
                            workoutLocation = workoutLocation,
                            equipment = equipment,
                            daysPerWeek = daysPerWeek.toLong(),
                            workoutDurationMin = durationMin.toLong(),
                            dietaryPreferences = dietary,
                            allergies = allergies.ifBlank { "None" },
                            foodBudget = budget,
                            country = country.ifBlank { "Ethiopia" },
                            city = city.ifBlank { "Addis Ababa" },
                            activityLevel = activityLevel,
                            onboardingComplete = true
                        )
                        onSave(profile, existingProfile == null)
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.weight(1f).height(50.dp).testTag("onboarding_next_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(if (step < 2) "Next" else "Save Plan")
                }
            }
        }
    }
}
