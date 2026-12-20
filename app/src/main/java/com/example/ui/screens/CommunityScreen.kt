package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ChallengeProgress
import com.example.data.CommunityChallenge
import com.example.data.CommunityPost
import com.example.data.PersonalRecord
import com.example.data.WorkoutSession
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PillBadge
import com.example.ui.components.RobaCard
import com.example.ui.components.SectionHeader

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommunityScreen(
    workouts: List<WorkoutSession>,
    prs: List<PersonalRecord>,
    challenges: List<CommunityChallenge>,
    progressList: List<ChallengeProgress>,
    posts: List<CommunityPost>,
    isCloudSynced: Boolean = true,
    onCreateChallenge: (String, String, String, Long) -> Unit,
    onJoinOrCheckIn: (CommunityChallenge, ChallengeProgress?) -> Unit,
    onSharePost: (String, String) -> Unit
) {
    var showChallengeDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }

    val badges = buildList {
        if (workouts.isNotEmpty()) add("First Workout Logged")
        if (workouts.size >= 5) add("5-Session Streak")
        if (prs.isNotEmpty()) add("PR Breaker")
        if (progressList.any { it.completedDays >= 1 }) add("Challenger")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Milestones & Badges
        item {
            RobaCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Your Achievement Badges", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                if (badges.isEmpty()) {
                    Text("Complete your first workout or join a challenge to unlock badges.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        badges.forEach { badge ->
                            PillBadge(badge, MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        if (!isCloudSynced) {
            item {
                RobaCard {
                    Text(
                        "On-Device Mode",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Your personal badges work locally! To join or publish shared community challenges, connect Google in Settings for cloud sync.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Actions
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { showChallengeDialog = true },
                    enabled = isCloudSynced,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("New Challenge")
                }
                OutlinedButton(
                    onClick = { showShareDialog = true },
                    enabled = isCloudSynced,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Share Win")
                }
            }
        }

        // Challenges
        item { SectionHeader(title = "Community Challenges", subtitle = "Public challenges you can join voluntarily") }
        if (challenges.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.Groups,
                    title = "No public challenges yet",
                    message = "Create the first daily, weekly, or monthly challenge to motivate others!"
                )
            }
        } else {
            items(challenges, key = { it.id }) { ch ->
                val prog = progressList.firstOrNull { it.id == ch.id }
                val completed = prog?.completedDays ?: 0L
                val frac = (completed.toFloat() / ch.targetDays.coerceAtLeast(1L)).coerceIn(0f, 1f)
                RobaCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(ch.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        PillBadge(ch.category, MaterialTheme.colorScheme.primary)
                    }
                    Text(ch.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("By ${ch.creatorName} • ${ch.targetDays}-day goal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    if (prog != null) {
                        LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth().height(6.dp))
                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("$completed / ${ch.targetDays} days", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Button(onClick = { onJoinOrCheckIn(ch, prog) }, enabled = completed < ch.targetDays) {
                                Text(if (completed >= ch.targetDays) "Completed!" else "Check In Today")
                            }
                        }
                    } else {
                        Button(onClick = { onJoinOrCheckIn(ch, null) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Join Challenge")
                        }
                    }
                }
            }
        }

        // Shared Achievements Feed
        item { SectionHeader(title = "Shared Achievements", subtitle = "Posts shared with explicit user consent") }
        items(posts.sortedByDescending { it.createdAt?.seconds ?: 0L }, key = { it.id }) { post ->
            RobaCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(post.creatorName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    PillBadge(post.achievementTag, MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(4.dp))
                Text(post.message, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }

    if (showChallengeDialog) {
        CreateChallengeDialog(
            onDismiss = { showChallengeDialog = false },
            onCreate = { title, desc, cat, days ->
                showChallengeDialog = false
                onCreateChallenge(title, desc, cat, days)
            }
        )
    }

    if (showShareDialog) {
        ShareAchievementDialog(
            onDismiss = { showShareDialog = false },
            onShare = { msg, tag ->
                showShareDialog = false
                onSharePost(msg, tag)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateChallengeDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("CONSISTENCY") }
    var days by remember { mutableStateOf("14") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Public Challenge") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Challenge title") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Short description") })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("STRENGTH", "CONSISTENCY", "NUTRITION", "HYDRATION").forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.lowercase().replaceFirstChar { it.uppercase() }) })
                    }
                }
                OutlinedTextField(value = days, onValueChange = { days = it.filter { ch -> ch.isDigit() } }, label = { Text("Target days") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.length >= 3 && desc.length >= 3) {
                    onCreate(title.trim(), desc.trim(), category, (days.toLongOrNull() ?: 14L).coerceIn(1L, 365L))
                }
            }) { Text("Publish") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ShareAchievementDialog(
    onDismiss: () -> Unit,
    onShare: (String, String) -> Unit
) {
    var message by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("Milestone") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share Achievement Publicly") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Only your first/display name, tag, and this message will be visible to signed-in community members.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(value = tag, onValueChange = { tag = it }, label = { Text("Badge tag (e.g. New PR)") }, singleLine = true)
                OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Your message") })
            }
        },
        confirmButton = {
            Button(onClick = { if (message.trim().length >= 2) onShare(message.trim(), tag.ifBlank { "Milestone" }) }) {
                Text("Share Publicly")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
