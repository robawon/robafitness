package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.FitnessCalculator
import com.example.data.BodyMeasurement
import com.example.data.FoodLog
import com.example.data.PersonalRecord
import com.example.data.UiState
import com.example.data.WorkoutSession
import com.example.ui.components.EmptyStateView
import com.example.ui.components.EstimateBanner
import com.example.ui.components.MiniBarChart
import com.example.ui.components.MiniLineChart
import com.example.ui.components.RobaCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CalorieOrange
import com.example.ui.theme.ProteinGreen

@Composable
fun ProgressScreen(
    measurements: List<BodyMeasurement>,
    workouts: List<WorkoutSession>,
    foodLogs: List<FoodLog>,
    prs: List<PersonalRecord>,
    progressReport: UiState<String>?,
    onLogMeasurement: (Double, Double, Double, Double, Double, String) -> Unit,
    onGenerateReport: () -> Unit
) {
    var showLogDialog by remember { mutableStateOf(false) }
    var timeframeDays by remember { mutableStateOf(7) }
    var privatePhotoUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) privatePhotoUri = uri }

    val sortedMeas = measurements.sortedBy { it.dateKey }
    val dateKeys = FitnessCalculator.recentDateKeys(timeframeDays)
    val labelKeys = if (timeframeDays == 7) dateKeys.map { FitnessCalculator.shortDayLabel(it) }
    else listOf("W1", "W2", "W3", "W4")

    val volumeBars = if (timeframeDays == 7) {
        dateKeys.map { dk -> workouts.filter { it.dateKey == dk }.sumOf { it.totalVolumeKg }.toFloat() }
    } else {
        dateKeys.chunked(7).take(4).map { chunk ->
            workouts.filter { it.dateKey in chunk }.sumOf { it.totalVolumeKg }.toFloat()
        }
    }

    val proteinBars = if (timeframeDays == 7) {
        dateKeys.map { dk -> foodLogs.filter { it.dateKey == dk }.sumOf { it.proteinG }.toFloat() }
    } else {
        dateKeys.chunked(7).take(4).map { chunk ->
            foodLogs.filter { it.dateKey in chunk }.sumOf { it.proteinG }.toFloat() / chunk.size.coerceAtLeast(1)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = timeframeDays == 7, onClick = { timeframeDays = 7 }, label = { Text("Weekly") })
                FilterChip(selected = timeframeDays == 28, onClick = { timeframeDays = 28 }, label = { Text("Monthly") })
                Spacer(Modifier.weight(1f))
                Button(onClick = { showLogDialog = true }, modifier = Modifier.testTag("log_measurement_btn")) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Log Body")
                }
            }
        }

        // AI Progress Report
        item {
            RobaCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("AI Progress Report", style = MaterialTheme.typography.titleMedium)
                    }
                    TextButton(onClick = onGenerateReport) { Text("Generate") }
                }
                when (progressReport) {
                    null -> Text(
                        "Tap Generate for a personalized Gemini weekly review of your workouts, weight, protein, and recovery.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    is UiState.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Generating progress insights...", style = MaterialTheme.typography.bodySmall)
                    }
                    is UiState.Success -> Text(progressReport.data, style = MaterialTheme.typography.bodyMedium)
                    is UiState.Error -> Text(progressReport.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        }

        // Weight Trend Chart
        item {
            RobaCard {
                SectionHeader(
                    title = "Weight Trend",
                    subtitle = sortedMeas.lastOrNull()?.let { "Latest: ${it.weightKg} kg (${it.dateKey})" } ?: "Log weight to track trends"
                )
                Spacer(Modifier.height(10.dp))
                if (sortedMeas.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Rounded.ShowChart,
                        title = "No body measurements yet",
                        message = "Record your weight and tape measurements to visualize change over time."
                    )
                } else {
                    MiniLineChart(
                        values = sortedMeas.map { it.weightKg.toFloat() },
                        lineColor = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Volume & Protein Charts
        item {
            RobaCard {
                SectionHeader(title = "Training Volume (kg)", subtitle = if (timeframeDays == 7) "Last 7 days" else "Last 4 weeks")
                Spacer(Modifier.height(10.dp))
                MiniBarChart(values = volumeBars, labels = labelKeys, barColor = CalorieOrange)
            }
        }

        item {
            RobaCard {
                SectionHeader(title = "Protein Consistency (g)", subtitle = if (timeframeDays == 7) "Daily grams" else "Weekly avg grams/day")
                Spacer(Modifier.height(10.dp))
                MiniBarChart(values = proteinBars, labels = labelKeys, barColor = ProteinGreen)
            }
        }

        // Private Progress Photo
        item {
            RobaCard {
                SectionHeader(title = "Private Progress Photo", subtitle = "Kept on your device only — never uploaded")
                Spacer(Modifier.height(8.dp))
                EstimateBanner(text = "Progress photos are for visual check-ins only and cannot measure precise body fat percentage.")
                Spacer(Modifier.height(10.dp))
                if (privatePhotoUri != null) {
                    AsyncImage(
                        model = privatePhotoUri,
                        contentDescription = "Private progress photo preview",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.height(8.dp))
                }
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (privatePhotoUri == null) "Select Private Photo" else "Change Private Photo")
                }
            }
        }

        // Recent Measurements List
        if (sortedMeas.isNotEmpty()) {
            item { SectionHeader(title = "Measurement Log") }
            items(sortedMeas.reversed(), key = { it.id }) { m ->
                RobaCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${m.weightKg} kg", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(m.dateKey, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        "Waist ${m.waistCm}cm • Chest ${m.chestCm}cm • Arm ${m.armCm}cm • Thigh ${m.thighCm}cm",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (prs.isNotEmpty()) {
            item { SectionHeader(title = "Strength PRs (${prs.size})") }
        }
    }

    if (showLogDialog) {
        LogMeasurementDialog(
            onDismiss = { showLogDialog = false },
            onSave = { w, wa, ch, arm, th, note ->
                showLogDialog = false
                onLogMeasurement(w, wa, ch, arm, th, note)
            }
        )
    }
}

@Composable
private fun LogMeasurementDialog(
    onDismiss: () -> Unit,
    onSave: (Double, Double, Double, Double, Double, String) -> Unit
) {
    var weight by remember { mutableStateOf("") }
    var waist by remember { mutableStateOf("") }
    var chest by remember { mutableStateOf("") }
    var arm by remember { mutableStateOf("") }
    var thigh by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Measurements") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = weight, onValueChange = { weight = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Weight (kg) *") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = waist, onValueChange = { waist = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Waist cm") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = chest, onValueChange = { chest = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Chest cm") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = arm, onValueChange = { arm = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Arm cm") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = thigh, onValueChange = { thigh = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Thigh cm") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (optional)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val w = weight.toDoubleOrNull()
                    if (w != null && w in 20.0..350.0) {
                        onSave(w, waist.toDoubleOrNull() ?: 0.0, chest.toDoubleOrNull() ?: 0.0, arm.toDoubleOrNull() ?: 0.0, thigh.toDoubleOrNull() ?: 0.0, note)
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
