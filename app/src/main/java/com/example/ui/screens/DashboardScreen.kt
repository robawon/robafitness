package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.FitnessCalculator
import com.example.data.CatalogData
import com.example.data.ExerciseDefinition
import com.example.data.FoodLog
import com.example.data.HydrationLog
import com.example.data.PersonalRecord
import com.example.data.RecoveryLog
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WorkoutSession
import com.example.ui.components.ExerciseSimulationModal
import com.example.ui.components.MiniBarChart
import com.example.ui.components.PillBadge
import com.example.ui.components.RingGauge
import com.example.ui.components.RobaCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.resolveExerciseSimMeta
import com.example.ui.theme.CalorieOrange
import com.example.ui.theme.HydrationCyan
import com.example.ui.theme.ProteinGreen
import com.example.ui.theme.RecoveryViolet

@Composable
fun DashboardScreen(
    profile: UserProfile?,
    workouts: List<WorkoutSession>,
    prs: List<PersonalRecord>,
    foodLogs: List<FoodLog>,
    hydrationLogs: List<HydrationLog>,
    recoveryLogs: List<RecoveryLog>,
    dashboardTip: UiState<String>?,
    onRequestTip: () -> Unit,
    onQuickWater: (Long) -> Unit,
    onNavigate: (String) -> Unit
) {
    val today = FitnessCalculator.todayKey()
    val todayFoods = foodLogs.filter { it.dateKey == today }
    val todayCal = todayFoods.sumOf { it.calories }.toInt()
    val todayProtein = todayFoods.sumOf { it.proteinG }.toInt()
    val todayWater = hydrationLogs.filter { it.dateKey == today }.sumOf { it.amountMl }.toInt()
    val targetCal = (profile?.calorieTarget ?: 2200L).toInt()
    val targetProt = (profile?.proteinTargetG ?: 130L).toInt()
    val targetWater = (profile?.waterTargetMl ?: 2500L).toInt()

    val weekKeys = FitnessCalculator.recentDateKeys(7)
    val weeklyCounts = weekKeys.map { dk -> workouts.count { it.dateKey == dk }.toFloat() }
    val weeklyLabels = weekKeys.map { FitnessCalculator.shortDayLabel(it) }
    val workoutsThisWeek = workouts.count { it.dateKey in weekKeys }
    val doneToday = workouts.any { it.dateKey == today }
    val workoutDates = remember(workouts) { workouts.map { it.dateKey }.toSet() }
    val streakDays = remember(workoutDates, weekKeys) {
        weekKeys.reversed().takeWhile { it in workoutDates }.size
    }
    val latestRecovery = recoveryLogs.maxByOrNull { it.dateKey }
    val readinessScore = remember(latestRecovery) {
        if (latestRecovery == null) null
        else {
            val sleepPts = ((latestRecovery.sleepHours / 8.0) * 45.0).coerceIn(0.0, 45.0)
            val qualPts = (latestRecovery.sleepQuality / 5.0) * 20.0
            val sorePts = ((6 - latestRecovery.sorenessLevel).coerceIn(1L, 5L) / 5.0) * 20.0
            val fatPts = ((6 - latestRecovery.fatigueLevel).coerceIn(1L, 5L) / 5.0) * 15.0
            (sleepPts + qualPts + sorePts + fatPts).toInt().coerceIn(20, 100)
        }
    }
    val firstName = profile?.fullName?.split(" ")?.firstOrNull()?.ifBlank { "Athlete" } ?: "Athlete"
    var previewExercise by remember { mutableStateOf<ExerciseDefinition?>(null) }
    val demoHighlights = remember {
        listOf(
            "Barbell Back Squat",
            "Push-Ups",
            "Pull-Ups",
            "Romanian Deadlift",
            "Overhead Dumbbell Press",
            "Plank Hold",
            "Mountain Climbers",
            "Cat-Cow Spinal Flow"
        ).mapNotNull { target -> CatalogData.exercises.firstOrNull { it.name == target } }
    }
    val calPct = if (targetCal > 0) ((todayCal * 100) / targetCal).coerceIn(0, 999) else 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Banner Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(MaterialTheme.shapes.large)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_dashboard),
                    contentDescription = "RobaFitness training studio banner",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xEE0C0E11), Color(0xAA0C0E11), Color(0x330C0E11))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PillBadge(
                            text = profile?.goal?.uppercase() ?: "GENERAL FITNESS",
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (streakDays > 0) {
                                Surface(
                                    color = Color(0xBB14191F),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = CalorieOrange, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text("${streakDays}d streak", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                    }
                                }
                            }
                            Text(
                                text = profile?.city ?: "Addis Ababa",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFC5CDD9)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Selam, $firstName",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White
                        )
                        Text(
                            text = when {
                                readinessScore != null && readinessScore >= 80 -> "Readiness $readinessScore% — Prime day to push!"
                                readinessScore != null && readinessScore >= 55 -> "Readiness $readinessScore% — Moderate steady session."
                                readinessScore != null -> "Readiness $readinessScore% — Focus on mobility & recovery."
                                else -> "Train Smarter. Eat Better. Live Stronger."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFBAC3D0)
                        )
                    }
                }
            }
        }

        // Daily Ring Gauges
        item {
            RobaCard {
                SectionHeader(
                    title = "Today's Targets",
                    subtitle = "$calPct% calories • ${(targetCal - todayCal).coerceAtLeast(0)} left"
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    RingGauge(
                        progress = if (targetCal > 0) todayCal.toFloat() / targetCal else 0f,
                        label = "Calories",
                        valueText = "$todayCal",
                        color = CalorieOrange
                    )
                    RingGauge(
                        progress = if (targetProt > 0) todayProtein.toFloat() / targetProt else 0f,
                        label = "Protein (g)",
                        valueText = "${todayProtein}g",
                        color = ProteinGreen
                    )
                    RingGauge(
                        progress = if (targetWater > 0) todayWater.toFloat() / targetWater else 0f,
                        label = "Water (ml)",
                        valueText = "${todayWater}",
                        color = HydrationCyan
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onNavigate("nutrition") },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("dash_log_food_btn")
                    ) {
                        Icon(Icons.Rounded.Restaurant, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Log Food")
                    }
                    OutlinedButton(
                        onClick = { onQuickWater(250L) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("dash_add_water_btn")
                    ) {
                        Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = HydrationCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("+250ml")
                    }
                }
            }
        }

        // Quick Module Shortcuts
        item {
            SectionHeader(title = "Explore Ecosystem")
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item { QuickNavChip("Local Foods", Icons.Rounded.LocationOn) { onNavigate("discovery") } }
                item { QuickNavChip("Groceries", Icons.Rounded.ShoppingCart) { onNavigate("groceries") } }
                item { QuickNavChip("Progress", Icons.Rounded.ShowChart) { onNavigate("progress") } }
                item { QuickNavChip("Recovery", Icons.Rounded.Bedtime) { onNavigate("recovery") } }
                item { QuickNavChip("Community", Icons.Rounded.Groups) { onNavigate("community") } }
            }
        }

        // Today's Workout CTA
        item {
            RobaCard(onClick = { onNavigate("workouts") }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.FitnessCenter,
                                    contentDescription = "Today's workout",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Today's Training", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                PillBadge(
                                    text = if (doneToday) "DONE" else "READY",
                                    color = if (doneToday) ProteinGreen else MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                "${profile?.workoutLocation ?: "Gym"} • ${profile?.workoutDurationMin ?: 45} min • $workoutsThisWeek logged this week",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Open workouts")
                }
            }
        }

        // Form Demo Quick-Play Carousel
        item {
            SectionHeader(
                title = "Exercise Video Simulations",
                subtitle = "Tap any move for live animated form demo"
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(demoHighlights, key = { it.name }) { ex ->
                    val simMeta = remember(ex.name) { resolveExerciseSimMeta(ex.name, ex.muscleGroup) }
                    RobaCard(
                        onClick = { previewExercise = ex },
                        modifier = Modifier.width(164.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PillBadge(ex.muscleGroup, MaterialTheme.colorScheme.primary)
                            Icon(
                                Icons.Rounded.PlayCircle,
                                contentDescription = "Play ${ex.name} simulation",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(ex.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(
                            "${ex.defaultSets}×${ex.defaultReps} • Tempo ${simMeta.tempoLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // AI Coach Daily Recommendation
        item {
            RobaCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = "RobaCoach AI tip",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("RobaCoach Daily Insight", style = MaterialTheme.typography.titleMedium)
                    }
                    TextButton(onClick = onRequestTip, modifier = Modifier.testTag("dash_refresh_tip_btn")) {
                        Text(if (dashboardTip == null) "Generate" else "Refresh")
                    }
                }
                Spacer(Modifier.height(6.dp))
                when (dashboardTip) {
                    null -> Text(
                        "Tap Generate for a personalized Gemini coaching tip based on today's calories, hydration, and recovery.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    is UiState.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Analyzing your training & meals...", style = MaterialTheme.typography.bodySmall)
                    }
                    is UiState.Success -> Text(dashboardTip.data, style = MaterialTheme.typography.bodyMedium)
                    is UiState.Error -> Text(dashboardTip.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = { onNavigate("coach") }) {
                    Text("Open AI Coach Chat")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Weekly Activity Chart + Recovery Status
        item {
            RobaCard {
                SectionHeader(
                    title = "Weekly Consistency",
                    subtitle = "${workouts.count { it.dateKey in weekKeys }} workouts in last 7 days"
                )
                Spacer(Modifier.height(12.dp))
                MiniBarChart(
                    values = weeklyCounts,
                    labels = weeklyLabels,
                    barColor = MaterialTheme.colorScheme.primary
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RobaCard(
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("recovery") }
                ) {
                    Icon(Icons.Rounded.Bedtime, contentDescription = "Recovery", tint = RecoveryViolet, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Recovery", style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (latestRecovery != null) "${latestRecovery.sleepHours}h sleep" else "Log sleep",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        if (latestRecovery != null) "Soreness ${latestRecovery.sorenessLevel}/5" else "Tap to track",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                RobaCard(
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("progress") }
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = "Personal Records", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Personal Best", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${prs.size} PRs",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        prs.firstOrNull()?.let { "${it.exerciseName}: ${it.maxWeightKg.toInt()}kg" } ?: "Complete a lift",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    previewExercise?.let { ex ->
        ExerciseSimulationModal(
            exercise = ex,
            onDismiss = { previewExercise = null },
            onStartExercise = {
                previewExercise = null
                onNavigate("workouts")
            }
        )
    }
}

@Composable
private fun QuickNavChip(label: String, icon: ImageVector, onClick: () -> Unit) {
    FilterChip(
        selected = false,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) }
    )
}
