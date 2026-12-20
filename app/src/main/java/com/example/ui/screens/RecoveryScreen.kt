package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.FitnessCalculator
import com.example.data.HydrationLog
import com.example.data.RecoveryLog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PillBadge
import com.example.ui.components.RobaCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.DangerRed
import com.example.ui.theme.HydrationCyan
import com.example.ui.theme.RecoveryViolet
import com.example.ui.theme.SuccessGreen
import kotlin.math.roundToInt

@Composable
fun RecoveryScreen(
    recoveryLogs: List<RecoveryLog>,
    hydrationLogs: List<HydrationLog>,
    onSaveRecovery: (Double, Int, Int, Int, String) -> Unit
) {
    var sleepHours by remember { mutableFloatStateOf(7.5f) }
    var sleepQuality by remember { mutableIntStateOf(4) }
    var soreness by remember { mutableIntStateOf(2) }
    var fatigue by remember { mutableIntStateOf(2) }
    var note by remember { mutableStateOf("") }

    val todayWater = hydrationLogs.filter { it.dateKey == FitnessCalculator.todayKey() }.sumOf { it.amountMl }.toInt()
    val needsRestDay = sleepHours < 6f || soreness >= 4 || fatigue >= 4
    val readinessLabel = if (needsRestDay) "Light / Active Recovery" else "Ready to Train"
    val readinessColor = if (needsRestDay) DangerRed else SuccessGreen

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            RobaCard(borderColor = readinessColor.copy(alpha = 0.55f)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Today's Recovery Check", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    PillBadge(readinessLabel, readinessColor)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (needsRestDay) "Your inputs suggest reducing intensity, prioritizing sleep, mobility, and gentle walking today."
                    else "Solid readiness! Stay hydrated ($todayWater ml logged today) and keep proper form.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            RobaCard {
                Text("Log Sleep, Soreness & Fatigue", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Text("Sleep duration: ${String.format("%.1f", sleepHours)} hours", style = MaterialTheme.typography.bodyMedium)
                Slider(value = sleepHours, onValueChange = { sleepHours = (it * 2).roundToInt() / 2f }, valueRange = 3f..12f)

                Text("Sleep quality: $sleepQuality / 5", style = MaterialTheme.typography.bodyMedium)
                Slider(value = sleepQuality.toFloat(), onValueChange = { sleepQuality = it.roundToInt() }, valueRange = 1f..5f, steps = 3)

                Text("Muscle soreness: $soreness / 5", style = MaterialTheme.typography.bodyMedium)
                Slider(value = soreness.toFloat(), onValueChange = { soreness = it.roundToInt() }, valueRange = 1f..5f, steps = 3)

                Text("Fatigue level: $fatigue / 5", style = MaterialTheme.typography.bodyMedium)
                Slider(value = fatigue.toFloat(), onValueChange = { fatigue = it.roundToInt() }, valueRange = 1f..5f, steps = 3)

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Recovery note (rest day, stretching, energy...)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        onSaveRecovery(sleepHours.toDouble(), sleepQuality, soreness, fatigue, note)
                        note = ""
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_recovery_btn")
                ) {
                    Text("Save Recovery Check-In")
                }
            }
        }

        item {
            RobaCard {
                SectionHeader(title = "Mobility & Stretching Routine", subtitle = "8-minute active recovery flow")
                Spacer(Modifier.height(8.dp))
                listOf(
                    "Cat-Cow spinal flow — 10 slow breaths",
                    "Half-kneeling hip flexor stretch — 45s per side",
                    "Thoracic open-book rotation — 8 reps per side",
                    "Supine hamstring stretch — 45s per leg",
                    "Easy 15–20 min outdoor walk + 500ml water"
                ).forEach { item ->
                    Text("• $item", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
                }
            }
        }

        item { SectionHeader(title = "Recovery History", subtitle = "${recoveryLogs.size} logs") }
        if (recoveryLogs.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.Bedtime,
                    title = "No recovery logs yet",
                    message = "Track sleep, soreness, and fatigue to spot overtraining early."
                )
            }
        } else {
            items(recoveryLogs.sortedByDescending { it.dateKey }, key = { it.id }) { log ->
                RobaCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${log.sleepHours}h Sleep (Q${log.sleepQuality}/5)", style = MaterialTheme.typography.titleMedium, color = RecoveryViolet)
                        Text(log.dateKey, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("Soreness ${log.sorenessLevel}/5 • Fatigue ${log.fatigueLevel}/5", style = MaterialTheme.typography.bodySmall)
                    if (log.note.isNotBlank()) {
                        Text(log.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
