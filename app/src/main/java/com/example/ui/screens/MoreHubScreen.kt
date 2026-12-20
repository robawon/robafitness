package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.RobaCard

private data class HubItem(val route: String, val title: String, val subtitle: String, val icon: ImageVector)

@Composable
fun MoreHubScreen(onNavigate: (String) -> Unit) {
    val items = listOf(
        HubItem("discovery", "Food Discovery", "Local & Ethiopian affordable staples", Icons.Rounded.LocationOn),
        HubItem("groceries", "Grocery Planner", "Budget lists & weekly basket", Icons.Rounded.ShoppingCart),
        HubItem("progress", "Progress Analytics", "Weight, volume, protein & AI report", Icons.Rounded.ShowChart),
        HubItem("recovery", "Recovery & Sleep", "Soreness, fatigue & mobility", Icons.Rounded.Bedtime),
        HubItem("community", "Community", "Challenges, badges & shared wins", Icons.Rounded.Groups),
        HubItem("settings", "Settings & Profile", "Goals, theme, reminders & account", Icons.Rounded.Settings)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("More Tools", style = MaterialTheme.typography.headlineLarge)
            Text("Complete RobaFitness Ecosystem", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
        }

        items.chunked(2).forEach { pair ->
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { hub ->
                        RobaCard(
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(hub.route) }
                        ) {
                            Column {
                                Icon(
                                    imageVector = hub.icon,
                                    contentDescription = hub.title,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(hub.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(2.dp))
                                Text(hub.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
