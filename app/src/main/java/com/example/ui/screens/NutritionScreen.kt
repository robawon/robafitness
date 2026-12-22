package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ai.FoodEstimateResult
import com.example.ai.GeneratedMealPlanResult
import com.example.core.FitnessCalculator
import com.example.data.CatalogData
import com.example.data.FoodLog
import com.example.data.HydrationLog
import com.example.data.MealPlan
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.EstimateBanner
import com.example.ui.components.MacroProgressBar
import com.example.ui.components.PillBadge
import com.example.ui.components.RobaCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CalorieOrange
import com.example.ui.theme.CarbsBlue
import com.example.ui.theme.FatAmber
import com.example.ui.theme.HydrationCyan
import com.example.ui.theme.ProteinGreen

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NutritionScreen(
    profile: UserProfile?,
    foodLogs: List<FoodLog>,
    hydrationLogs: List<HydrationLog>,
    savedPlans: List<MealPlan>,
    affordableMode: Boolean,
    foodAnalysisState: UiState<FoodEstimateResult>?,
    mealPlanGenState: UiState<GeneratedMealPlanResult>?,
    onLogFood: (FoodLog) -> Unit,
    onDeleteFood: (String) -> Unit,
    onLogWater: (Long) -> Unit,
    onAnalyzePhoto: (Bitmap, String) -> Unit,
    onClearPhotoAnalysis: () -> Unit,
    onGenerateMealPlan: (Boolean) -> Unit,
    onSendGroceries: (GeneratedMealPlanResult) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showManualDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val bitmap = decodeScaledBitmap(context, uri, 1024)
            if (bitmap != null) {
                onAnalyzePhoto(bitmap, "")
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            onAnalyzePhoto(bitmap, "")
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraLauncher.launch(null)
        }
    }

    val today = FitnessCalculator.todayKey()
    val todayFoods = foodLogs.filter { it.dateKey == today }
    val todayWater = hydrationLogs.filter { it.dateKey == today }.sumOf { it.amountMl }.toInt()

    val totalCal = todayFoods.sumOf { it.calories }.toInt()
    val totalProt = todayFoods.sumOf { it.proteinG }.toInt()
    val totalCarb = todayFoods.sumOf { it.carbsG }.toInt()
    val totalFat = todayFoods.sumOf { it.fatG }.toInt()
    val totalFiber = todayFoods.sumOf { it.fiberG }.toInt()

    val targetCal = (profile?.calorieTarget ?: 2200L).toInt()
    val targetProt = (profile?.proteinTargetG ?: 130L).toInt()
    val targetCarb = (profile?.carbsTargetG ?: 250L).toInt()
    val targetFat = (profile?.fatTargetG ?: 65L).toInt()
    val targetWater = (profile?.waterTargetMl ?: 2500L).toInt()

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Daily Log") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("AI Planner") })
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Daily Macros Card
                item {
                    RobaCard {
                        SectionHeader(title = "Today's Nutrition", subtitle = "$totalFiber g fiber logged")
                        Spacer(Modifier.height(10.dp))
                        MacroProgressBar("Calories", totalCal, targetCal, "kcal", CalorieOrange)
                        Spacer(Modifier.height(8.dp))
                        MacroProgressBar("Protein", totalProt, targetProt, "g", ProteinGreen)
                        Spacer(Modifier.height(8.dp))
                        MacroProgressBar("Carbs", totalCarb, targetCarb, "g", CarbsBlue)
                        Spacer(Modifier.height(8.dp))
                        MacroProgressBar("Fat", totalFat, targetFat, "g", FatAmber)
                        Spacer(Modifier.height(8.dp))
                        MacroProgressBar("Water", todayWater, targetWater, "ml", HydrationCyan)
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { showManualDialog = true },
                            modifier = Modifier.fillMaxWidth().testTag("add_food_manual_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Food")
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                                        PackageManager.PERMISSION_GRANTED
                                    ) {
                                        cameraLauncher.launch(null)
                                    } else {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("capture_food_camera_btn")
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Camera AI", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.weight(1f).testTag("scan_food_photo_btn")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Gallery AI", maxLines = 1)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onLogWater(250L) }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = HydrationCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("+250ml")
                            }
                            OutlinedButton(onClick = { onLogWater(500L) }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = HydrationCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("+500ml")
                            }
                        }
                    }
                }

                // AI Photo Result Card
                if (foodAnalysisState != null) {
                    item {
                        RobaCard(borderColor = MaterialTheme.colorScheme.primary) {
                            when (foodAnalysisState) {
                                is UiState.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text("Analyzing meal photo with Gemini Vision...")
                                }
                                is UiState.Error -> Column {
                                    Text(foodAnalysisState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                    TextButton(onClick = onClearPhotoAnalysis) { Text("Dismiss") }
                                }
                                is UiState.Success -> {
                                    val est = foodAnalysisState.data
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(est.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        PillBadge("AI ESTIMATE", FatAmber)
                                    }
                                    Text("${est.servingSize} • ${est.calories} kcal", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "P: ${est.proteinG.toInt()}g • C: ${est.carbsG.toInt()}g • F: ${est.fatG.toInt()}g • Fiber: ${est.fiberG.toInt()}g",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(est.confidenceNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                onLogFood(
                                                    FoodLog(
                                                        name = est.name,
                                                        mealType = "LUNCH",
                                                        servingSize = est.servingSize,
                                                        calories = est.calories.toLong(),
                                                        proteinG = est.proteinG,
                                                        carbsG = est.carbsG,
                                                        fatG = est.fatG,
                                                        fiberG = est.fiberG,
                                                        source = "AI_ESTIMATE",
                                                        notes = est.confidenceNote
                                                    )
                                                )
                                                onClearPhotoAnalysis()
                                            }
                                        ) { Text("Log Estimate") }
                                        TextButton(onClick = onClearPhotoAnalysis) { Text("Discard") }
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Local Staples Bar
                item {
                    SectionHeader(title = "Quick Log Local Staples", subtitle = "Tap to log 1 serving estimate")
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CatalogData.localFoods.take(6).forEach { food ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    onLogFood(
                                        FoodLog(
                                            name = food.name,
                                            mealType = "LUNCH",
                                            servingSize = food.servingSize,
                                            calories = food.calories.toLong(),
                                            proteinG = food.proteinG,
                                            carbsG = food.carbsG,
                                            fatG = food.fatG,
                                            fiberG = food.fiberG,
                                            source = "VERIFIED_LOCAL"
                                        )
                                    )
                                },
                                label = { Text("+ ${food.name.substringBefore(" ")} (${food.calories})") }
                            )
                        }
                    }
                }

                // Today's Meals
                item { SectionHeader(title = "Today's Meals", subtitle = "${todayFoods.size} entries") }
                if (todayFoods.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.Restaurant,
                            title = "No meals logged today",
                            message = "Add manually, pick a local staple, or analyze a meal photo with AI."
                        )
                    }
                } else {
                    items(todayFoods, key = { it.id }) { log ->
                        RobaCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(log.name, style = MaterialTheme.typography.titleMedium)
                                        PillBadge(
                                            text = if (log.source == "AI_ESTIMATE") "AI EST." else if (log.source == "VERIFIED_LOCAL") "LOCAL EST." else "MANUAL",
                                            color = if (log.source == "AI_ESTIMATE") FatAmber else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text("${log.mealType} • ${log.servingSize}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        "${log.calories} kcal • P ${log.proteinG.toInt()}g • C ${log.carbsG.toInt()}g • F ${log.fatG.toInt()}g",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = { onDeleteFood(log.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete meal entry")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // AI Meal Planner Tab
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    EstimateBanner(
                        text = if (affordableMode)
                            "Affordable Nutrition Mode ON: Meal plans prioritize budget-friendly local staples. Prices & calories are estimates."
                        else
                            "AI generates practical daily plans tailored to your goals, city, and dietary preferences."
                    )
                }
                item {
                    Button(
                        onClick = { onGenerateMealPlan(affordableMode) },
                        enabled = mealPlanGenState !is UiState.Loading,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("generate_meal_plan_btn")
                    ) {
                        if (mealPlanGenState is UiState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Crafting Local Plan...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Generate AI Daily Meal Plan")
                        }
                    }
                }

                when (mealPlanGenState) {
                    is UiState.Error -> item {
                        Text(mealPlanGenState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    is UiState.Success -> item {
                        val plan = mealPlanGenState.data
                        RobaCard(borderColor = MaterialTheme.colorScheme.primary) {
                            Text(plan.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(
                                "${plan.totalCalories} kcal • P ${plan.totalProteinG}g • C ${plan.totalCarbsG}g • F ${plan.totalFatG}g",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text("Budget: ${plan.budgetLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(10.dp))
                            plan.meals.forEach { m ->
                                Text("• $m", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 3.dp))
                            }
                            if (plan.groceries.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = { onSendGroceries(plan) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Send ${plan.groceries.size} Items to Grocery List")
                                }
                            }
                        }
                    }
                    else -> {}
                }

                if (savedPlans.isNotEmpty()) {
                    item { SectionHeader(title = "Saved Meal Plans") }
                    items(savedPlans.sortedByDescending { it.dateKey }) { p ->
                        RobaCard {
                            Text(p.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${p.dateKey} • ${p.totalCalories} kcal • P ${p.totalProteinG}g", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(4.dp))
                            p.meals.forEach { m ->
                                Text("• $m", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showManualDialog) {
        ManualFoodDialog(
            onDismiss = { showManualDialog = false },
            onSave = { log ->
                showManualDialog = false
                onLogFood(log)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManualFoodDialog(
    onDismiss: () -> Unit,
    onSave: (FoodLog) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var serving by remember { mutableStateOf("1 bowl") }
    var mealType by remember { mutableStateOf("LUNCH") }
    var cal by remember { mutableStateOf("") }
    var prot by remember { mutableStateOf("") }
    var carbs by remember { mutableStateOf("") }
    var fat by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Food Manually") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Food name") }, singleLine = true)
                OutlinedTextField(value = serving, onValueChange = { serving = it }, label = { Text("Serving size") }, singleLine = true)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("BREAKFAST", "LUNCH", "DINNER", "SNACK").forEach { mt ->
                        FilterChip(selected = mealType == mt, onClick = { mealType = mt }, label = { Text(mt.lowercase().replaceFirstChar { it.uppercase() }) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cal, onValueChange = { cal = it.filter { c -> c.isDigit() } }, label = { Text("kcal") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = prot, onValueChange = { prot = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Prot g") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = carbs, onValueChange = { carbs = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Carbs g") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = fat, onValueChange = { fat = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Fat g") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            FoodLog(
                                name = name.trim(),
                                mealType = mealType,
                                servingSize = serving.ifBlank { "1 serving" },
                                calories = cal.toLongOrNull() ?: 0L,
                                proteinG = prot.toDoubleOrNull() ?: 0.0,
                                carbsG = carbs.toDoubleOrNull() ?: 0.0,
                                fatG = fat.toDoubleOrNull() ?: 0.0,
                                source = "MANUAL"
                            )
                        )
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun decodeScaledBitmap(context: android.content.Context, uri: Uri, maxDim: Int): Bitmap? {
    return try {
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
        val scale = (maxDim.toFloat() / maxOf(raw.width, raw.height)).coerceAtMost(1f)
        if (scale < 1f) {
            Bitmap.createScaledBitmap(raw, (raw.width * scale).toInt(), (raw.height * scale).toInt(), true)
        } else raw
    } catch (_: Exception) {
        null
    }
}
