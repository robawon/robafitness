package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.FitnessCalculator
import com.example.data.CatalogData
import com.example.data.ExerciseDefinition
import com.example.data.PersonalRecord
import com.example.data.WorkoutSession
import com.example.data.WorkoutTemplate
import com.example.ui.ActiveWorkoutState
import com.example.ui.PostWorkoutSummary
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ExerciseSimulationModal
import com.example.ui.components.ExerciseSimulationPlayer
import com.example.ui.components.PillBadge
import com.example.ui.components.RobaCard
import com.example.ui.components.SectionHeader
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutsScreen(
    workouts: List<WorkoutSession>,
    prs: List<PersonalRecord>,
    activeWorkout: ActiveWorkoutState?,
    lastSummary: PostWorkoutSummary?,
    onStartTemplate: (WorkoutTemplate, Int) -> Unit,
    onStartCustom: (String, String, List<String>) -> Unit,
    onUpdateSet: (Int, Int, String, String, Boolean) -> Unit,
    onAddSet: (Int) -> Unit,
    onSubstituteExercise: (Int, String, String) -> Unit,
    onUpdateNotes: (String) -> Unit,
    onClearRest: () -> Unit,
    onCancelWorkout: () -> Unit,
    onFinishWorkout: () -> Unit,
    onDismissSummary: () -> Unit
) {
    if (activeWorkout != null) {
        ActiveWorkoutView(
            state = activeWorkout,
            onUpdateSet = onUpdateSet,
            onAddSet = onAddSet,
            onSubstituteExercise = onSubstituteExercise,
            onUpdateNotes = onUpdateNotes,
            onClearRest = onClearRest,
            onCancel = onCancelWorkout,
            onFinish = onFinishWorkout
        )
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var prepTemplate by remember { mutableStateOf<WorkoutTemplate?>(null) }
    var showCustomDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Train") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Exercises") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("History") })
        }

        when (selectedTab) {
            0 -> TrainTab(
                onSelectTemplate = { prepTemplate = it },
                onOpenCustom = { showCustomDialog = true },
                lastSummary = lastSummary,
                onDismissSummary = onDismissSummary
            )
            1 -> ExerciseLibraryTab()
            2 -> HistoryAndPrsTab(workouts = workouts, prs = prs)
        }
    }

    prepTemplate?.let { template ->
        PreWorkoutDialog(
            template = template,
            onDismiss = { prepTemplate = null },
            onStart = { energy ->
                prepTemplate = null
                onStartTemplate(template, energy)
            }
        )
    }

    if (showCustomDialog) {
        CustomWorkoutDialog(
            onDismiss = { showCustomDialog = false },
            onStart = { title, focus, names ->
                showCustomDialog = false
                onStartCustom(title, focus, names)
            }
        )
    }
}

@Composable
private fun TrainTab(
    onSelectTemplate: (WorkoutTemplate) -> Unit,
    onOpenCustom: () -> Unit,
    lastSummary: PostWorkoutSummary?,
    onDismissSummary: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (lastSummary != null) {
            item {
                RobaCard(borderColor = MaterialTheme.colorScheme.primary) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Session Complete!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = onDismissSummary) {
                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss summary")
                        }
                    }
                    Text(
                        "${lastSummary.title} • ${lastSummary.durationMinutes} min • ~${lastSummary.estimatedCalories} est. kcal",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "${lastSummary.totalSets} sets • ${lastSummary.totalReps} reps • ${lastSummary.totalVolumeKg.toInt()} kg volume",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (lastSummary.newPrs.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text("New Personal Records: ${lastSummary.newPrs.joinToString()}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Cooldown & Recovery:", style = MaterialTheme.typography.labelMedium)
                    lastSummary.cooldown.forEach { step ->
                        Text("• $step", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Post-workout fuel idea: ${CatalogData.postWorkoutMeals.first()}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(MaterialTheme.shapes.large)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_workout_banner),
                    contentDescription = "Barbell training banner",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.horizontalGradient(listOf(Color(0xE60C0E11), Color(0x440C0E11))))
                )
                Column(
                    modifier = Modifier.fillMaxSize().padding(18.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("Start Strong", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text("Warm-up, track sets, beat PRs & recover right.", style = MaterialTheme.typography.bodySmall, color = Color(0xFFC5CDD9))
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onOpenCustom,
                        modifier = Modifier.testTag("custom_workout_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Custom Workout")
                    }
                }
            }
        }

        item { SectionHeader(title = "Guided Workout Plans", subtitle = "Tap any plan for pre-workout preparation") }

        items(CatalogData.workoutTemplates) { template ->
            RobaCard(onClick = { onSelectTemplate(template) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(template.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(template.focusArea, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PillBadge(template.location, MaterialTheme.colorScheme.primary)
                            PillBadge("${template.durationMin} min", MaterialTheme.colorScheme.tertiary)
                            PillBadge("${template.exercises.size} moves", MaterialTheme.colorScheme.secondary)
                        }
                    }
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Prepare workout", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                }
            }
        }
    }
}

@Composable
private fun PreWorkoutDialog(
    template: WorkoutTemplate,
    onDismiss: () -> Unit,
    onStart: (Int) -> Unit
) {
    var energy by remember { mutableIntStateOf(4) }
    val preMeal = remember(template.title) { CatalogData.preWorkoutMeals.random() }
    val leadExercise = template.exercises.firstOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Before Workout: ${template.title}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (leadExercise != null) {
                    ExerciseSimulationPlayer(
                        exerciseName = leadExercise.name,
                        muscleGroup = leadExercise.muscleGroup,
                        height = 128.dp,
                        compact = true,
                        autoPlay = true
                    )
                }
                Text("Recommended Warm-Up:", style = MaterialTheme.typography.titleSmall)
                template.warmUp.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                Text("Pre-Workout Fuel: $preMeal", style = MaterialTheme.typography.bodySmall)
                Text("Hydration: Sip 300–500ml water before starting.", style = MaterialTheme.typography.bodySmall)
                Text("Energy & Readiness: $energy / 5", style = MaterialTheme.typography.titleSmall)
                Slider(value = energy.toFloat(), onValueChange = { energy = it.roundToInt() }, valueRange = 1f..5f, steps = 3)
            }
        },
        confirmButton = {
            Button(onClick = { onStart(energy) }, modifier = Modifier.testTag("start_workout_confirm_btn")) {
                Text("Start Session")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomWorkoutDialog(
    onDismiss: () -> Unit,
    onStart: (String, String, List<String>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var focus by remember { mutableStateOf("Full Body") }
    var selected by remember { mutableStateOf(setOf("Push-Ups", "Goblet Squat", "Plank Hold")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Custom Workout") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Workout title") }, singleLine = true)
                OutlinedTextField(value = focus, onValueChange = { focus = it }, label = { Text("Focus area") }, singleLine = true)
                Text("Pick exercises:", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CatalogData.exercises.take(10).forEach { ex ->
                        FilterChip(
                            selected = ex.name in selected,
                            onClick = { selected = if (ex.name in selected) selected - ex.name else selected + ex.name },
                            label = { Text(ex.name, maxLines = 1) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onStart(title, focus, selected.toList()) }) { Text("Start Now") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ActiveWorkoutView(
    state: ActiveWorkoutState,
    onUpdateSet: (Int, Int, String, String, Boolean) -> Unit,
    onAddSet: (Int) -> Unit,
    onSubstituteExercise: (Int, String, String) -> Unit,
    onUpdateNotes: (String) -> Unit,
    onClearRest: () -> Unit,
    onCancel: () -> Unit,
    onFinish: () -> Unit
) {
    var expandedDemoIdx by remember { mutableIntStateOf(0) }
    var modalExercise by remember { mutableStateOf<ExerciseDefinition?>(null) }

    val totalSets = state.exercises.sumOf { it.sets.size }
    val completedSets = state.exercises.sumOf { ex -> ex.sets.count { it.completed } }
    val completionFraction = if (totalSets > 0) completedSets.toFloat() / totalSets else 0f
    val animatedProgress by animateFloatAsState(targetValue = completionFraction, label = "workout_progress")
    val liveVolumeKg = state.exercises.sumOf { ex ->
        ex.sets.filter { it.completed }.sumOf { s ->
            (s.weightKg.toDoubleOrNull() ?: 0.0) * (s.reps.toIntOrNull() ?: 0)
        }
    }
    val liveCalories = ((state.elapsedSeconds / 60.0) * 6.5 + liveVolumeKg * 0.015).toInt()

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(3.dp))
                                Text(FitnessCalculator.formatDuration(state.elapsedSeconds), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            Text(
                                "$completedSets/$totalSets sets • ${liveVolumeKg.toInt()} kg • ~$liveCalories kcal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = onCancel) { Text("Discard") }
                        Button(onClick = onFinish, modifier = Modifier.testTag("finish_workout_btn")) { Text("Finish") }
                    }
                }
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                )
            }
        }

        AnimatedVisibility(visible = state.restSecondsRemaining > 0) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Rest Timer: ${FitnessCalculator.formatDuration(state.restSecondsRemaining)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    TextButton(onClick = onClearRest) { Text("Skip") }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.exercises.size) { eIdx ->
                val ex = state.exercises[eIdx]
                val isDemoOpen = expandedDemoIdx == eIdx
                RobaCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ex.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(ex.instructions, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (ex.alternative.isNotBlank()) {
                            IconButton(onClick = { onSubstituteExercise(eIdx, ex.alternative, "Swapped alternative movement. Focus on controlled form.") }) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap exercise")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { expandedDemoIdx = if (isDemoOpen) -1 else eIdx },
                            modifier = Modifier.testTag("active_demo_toggle_$eIdx")
                        ) {
                            Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isDemoOpen) "Hide Video Sim" else "Watch Video Sim")
                        }
                        PillBadge(ex.muscleGroup, MaterialTheme.colorScheme.primary)
                    }

                    AnimatedVisibility(visible = isDemoOpen) {
                        ExerciseSimulationPlayer(
                            exerciseName = ex.name,
                            muscleGroup = ex.muscleGroup,
                            height = 158.dp,
                            autoPlay = true,
                            modifier = Modifier.padding(bottom = 10.dp),
                            onExpand = {
                                modalExercise = CatalogData.exercises.firstOrNull {
                                    it.name.equals(ex.name, ignoreCase = true)
                                } ?: ExerciseDefinition(
                                    name = ex.name,
                                    muscleGroup = ex.muscleGroup,
                                    equipment = "Gym / Home",
                                    difficulty = "Active",
                                    instructions = ex.instructions,
                                    alternative = ex.alternative,
                                    defaultSets = ex.sets.size,
                                    defaultReps = ex.sets.firstOrNull()?.reps?.toIntOrNull() ?: 10,
                                    restSeconds = ex.targetRestSec
                                )
                            }
                        )
                    }

                    ex.sets.forEachIndexed { sIdx, set ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("S${set.setNumber}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(28.dp))
                            OutlinedTextField(
                                value = set.weightKg,
                                onValueChange = { onUpdateSet(eIdx, sIdx, it.filter { c -> c.isDigit() || c == '.' }, set.reps, set.completed) },
                                label = { Text("kg") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = set.reps,
                                onValueChange = { onUpdateSet(eIdx, sIdx, set.weightKg, it.filter { c -> c.isDigit() }, set.completed) },
                                label = { Text("reps") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            Checkbox(
                                checked = set.completed,
                                onCheckedChange = { checked -> onUpdateSet(eIdx, sIdx, set.weightKg, set.reps, checked) }
                            )
                        }
                    }
                    TextButton(onClick = { onAddSet(eIdx) }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Set")
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = state.notes,
                    onValueChange = onUpdateNotes,
                    label = { Text("Workout notes") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    modalExercise?.let { ex ->
        ExerciseSimulationModal(
            exercise = ex,
            onDismiss = { modalExercise = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseLibraryTab() {
    var query by remember { mutableStateOf("") }
    var selectedMuscle by remember { mutableStateOf("All") }
    var expandedName by remember { mutableStateOf<String?>(CatalogData.exercises.firstOrNull()?.name) }
    var modalExercise by remember { mutableStateOf<ExerciseDefinition?>(null) }
    val muscles = listOf("All", "Chest", "Back", "Legs", "Shoulders", "Arms", "Core", "Cardio", "Mobility")

    val filtered = CatalogData.exercises.filter {
        (selectedMuscle == "All" || it.muscleGroup == selectedMuscle) &&
            (query.isBlank() || it.name.contains(query, ignoreCase = true) || it.equipment.contains(query, ignoreCase = true))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search exercises or equipment...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                muscles.forEach { m ->
                    FilterChip(selected = selectedMuscle == m, onClick = { selectedMuscle = m }, label = { Text(m) })
                }
            }
        }
        item {
            Text(
                "${filtered.size} interactive movement simulations available",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        itemsIndexed(filtered, key = { _, ex -> ex.name }) { idx, ex ->
            val isExpanded = expandedName == ex.name
            RobaCard(
                onClick = { expandedName = if (isExpanded) null else ex.name },
                borderColor = if (isExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ex.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${ex.muscleGroup} • ${ex.equipment}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    PillBadge(ex.difficulty, MaterialTheme.colorScheme.primary)
                }

                AnimatedVisibility(visible = isExpanded) {
                    ExerciseSimulationPlayer(
                        exerciseName = ex.name,
                        muscleGroup = ex.muscleGroup,
                        height = 175.dp,
                        autoPlay = true,
                        modifier = Modifier.padding(top = 10.dp, bottom = 6.dp),
                        onExpand = { modalExercise = ex }
                    )
                }

                Spacer(Modifier.height(6.dp))
                Text(ex.instructions, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Alt: ${ex.alternative}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { modalExercise = ex },
                        modifier = Modifier.testTag("exercise_sim_btn_$idx")
                    ) {
                        Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Full Sim")
                    }
                }
            }
        }
    }

    modalExercise?.let { ex ->
        ExerciseSimulationModal(
            exercise = ex,
            onDismiss = { modalExercise = null }
        )
    }
}

@Composable
private fun HistoryAndPrsTab(workouts: List<WorkoutSession>, prs: List<PersonalRecord>) {
    var modalExercise by remember { mutableStateOf<ExerciseDefinition?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (prs.isNotEmpty()) {
            item { SectionHeader(title = "Personal Records", subtitle = "Tap any PR to watch form simulation") }
            items(prs.sortedByDescending { it.maxWeightKg }) { pr ->
                RobaCard(
                    onClick = {
                        modalExercise = CatalogData.exercises.firstOrNull {
                            it.name.equals(pr.exerciseName, ignoreCase = true)
                        } ?: ExerciseDefinition(
                            name = pr.exerciseName,
                            muscleGroup = "Strength",
                            equipment = "Gym",
                            difficulty = "PR",
                            instructions = "Control the eccentric and drive powerfully on every rep.",
                            alternative = "Bodyweight regression"
                        )
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pr.exerciseName, style = MaterialTheme.typography.titleMedium)
                            Text(pr.dateKey, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${pr.maxWeightKg.toInt()} kg × ${pr.reps}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Icon(Icons.Rounded.PlayCircle, contentDescription = "Watch form simulation", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        item { SectionHeader(title = "Completed Sessions", subtitle = "${workouts.size} logged") }
        if (workouts.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.FitnessCenter,
                    title = "No workouts logged yet",
                    message = "Start a guided or custom session in the Train tab to build your history."
                )
            }
        } else {
            items(workouts.sortedByDescending { it.dateKey }) { w ->
                RobaCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(w.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        PillBadge("${w.durationMinutes}m", MaterialTheme.colorScheme.primary)
                    }
                    Text("${w.dateKey} • ${w.focusArea}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${w.totalSets} sets • ${w.totalReps} reps • ${w.totalVolumeKg.toInt()} kg vol • ~${w.estimatedCalories} kcal",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }

    modalExercise?.let { ex ->
        ExerciseSimulationModal(
            exercise = ex,
            onDismiss = { modalExercise = null }
        )
    }
}
