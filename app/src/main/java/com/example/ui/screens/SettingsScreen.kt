package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.NotificationHelper
import com.example.data.ReminderSetting
import com.example.data.UserProfile
import com.example.ui.components.EstimateBanner
import com.example.ui.components.RobaCard
import com.example.ui.components.SectionHeader

import androidx.compose.foundation.layout.size

@Composable
fun SettingsScreen(
    profile: UserProfile?,
    darkTheme: Boolean,
    affordableMode: Boolean,
    reminders: List<ReminderSetting>,
    isCloudSynced: Boolean = true,
    accountEmail: String = "",
    isConnectingGoogle: Boolean = false,
    googleConnectError: String? = null,
    onConnectGoogle: (() -> Unit)? = null,
    onToggleTheme: (Boolean) -> Unit,
    onToggleAffordable: (Boolean) -> Unit,
    onEditProfile: () -> Unit,
    onToggleReminder: (ReminderSetting) -> Unit,
    onAddDefaultReminders: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            NotificationHelper.showReminderNotification(
                context = context,
                id = 101,
                title = "RobaFitness Reminders Enabled",
                body = "Time to hydrate and stay consistent with your goals!"
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            RobaCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile?.fullName ?: "RobaFitness Athlete", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "${profile?.goal ?: "General fitness"} • ${profile?.city ?: "Addis Ababa"}, ${profile?.country ?: "Ethiopia"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "${profile?.calorieTarget ?: 2200} kcal • ${profile?.proteinTargetG ?: 130}g P • ${profile?.waterTargetMl ?: 2500}ml",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    OutlinedButton(onClick = onEditProfile, modifier = Modifier.testTag("edit_profile_btn")) {
                        Icon(Icons.Rounded.Edit, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Edit")
                    }
                }
            }
        }

        item {
            RobaCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isCloudSynced) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = if (isCloudSynced) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isCloudSynced) "Google Cloud Sync Active" else "On-Device Mode",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isCloudSynced) {
                                accountEmail.ifBlank { "Backed up securely with Google." }
                            } else {
                                "Your workouts & nutrition are saved locally on this device.${if (accountEmail.isNotBlank()) " ($accountEmail)" else ""}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (!isCloudSynced && onConnectGoogle != null) {
                    Spacer(Modifier.height(10.dp))
                    if (googleConnectError != null) {
                        Text(
                            text = googleConnectError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    Button(
                        onClick = onConnectGoogle,
                        enabled = !isConnectingGoogle,
                        modifier = Modifier.fillMaxWidth().testTag("connect_google_settings_btn")
                    ) {
                        if (isConnectingGoogle) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Connect Google for Cloud Sync (Optional)")
                        }
                    }
                }
            }
        }

        item {
            RobaCard {
                SectionHeader(title = "Preferences")
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Dark Mode (Deep Charcoal)", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = darkTheme, onCheckedChange = onToggleTheme)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Affordable Local Nutrition Mode", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = affordableMode, onCheckedChange = onToggleAffordable)
                }
            }
        }

        item {
            RobaCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    SectionHeader(title = "Reminders")
                    TextButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationHelper.hasNotificationPermission(context)) {
                                notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                NotificationHelper.showReminderNotification(
                                    context = context,
                                    id = 102,
                                    title = "RobaFitness Check-In",
                                    body = "Stay consistent: log your next meal or drink a glass of water."
                                )
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Notifications, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Test")
                    }
                }
                if (reminders.isEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Button(onClick = onAddDefaultReminders, modifier = Modifier.fillMaxWidth()) {
                        Text("Enable Default Fitness Reminders")
                    }
                }
            }
        }

        items(reminders, key = { it.id }) { rem ->
            RobaCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(rem.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("${rem.type} • ${rem.timeLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = rem.enabled, onCheckedChange = { onToggleReminder(rem) })
                }
            }
        }

        item {
            EstimateBanner(
                text = "Safety Notice: RobaFitness offers fitness and nutrition estimates for wellness purposes only and does not diagnose medical conditions or replace healthcare professionals."
            )
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().testTag("sign_out_btn")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
            }
        }
    }
}
