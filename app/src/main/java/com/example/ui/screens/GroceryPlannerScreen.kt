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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.GroceryItem
import com.example.ui.components.EmptyStateView
import com.example.ui.components.EstimateBanner
import com.example.ui.components.RobaCard
import com.example.ui.components.SectionHeader

@Composable
fun GroceryPlannerScreen(
    items: List<GroceryItem>,
    affordableMode: Boolean,
    onToggleAffordableMode: (Boolean) -> Unit,
    onAddItem: (String, String, String, Double, String) -> Unit,
    onTogglePurchased: (GroceryItem) -> Unit,
    onDeleteItem: (String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

    val totalEst = items.sumOf { it.estimatedPriceEtb }
    val spentEst = items.filter { it.purchased }.sumOf { it.estimatedPriceEtb }
    val grouped = items.groupBy { it.category }.toSortedMap()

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
                    Column {
                        Text("Estimated Weekly Budget", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${totalEst.toInt()} ETB est.", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
                        Text("${spentEst.toInt()} ETB purchased • ${items.count { it.purchased }}/${items.size} items", style = MaterialTheme.typography.bodySmall)
                    }
                    Button(onClick = { showAddDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Affordable Local Nutrition Mode", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = affordableMode, onCheckedChange = onToggleAffordableMode)
                }
            }
        }

        item {
            EstimateBanner(text = "Prices are rough local planning estimates and may vary by market.")
        }

        item {
            OutlinedButton(
                onClick = {
                    val essentials = listOf(
                        Triple("Teff Injera", "GRAINS", "10 pieces") to 250.0,
                        Triple("Red Lentils (Misir)", "LEGUMES", "1 kg") to 180.0,
                        Triple("Chickpea Flour (Shiro)", "LEGUMES", "500g") to 120.0,
                        Triple("Eggs", "PROTEIN", "1 dozen") to 180.0,
                        Triple("Bananas", "PRODUCE", "1 kg") to 90.0,
                        Triple("Gomen / Greens", "PRODUCE", "2 bunches") to 60.0
                    )
                    essentials.forEach { (meta, price) ->
                        onAddItem(meta.first, meta.second, meta.third, price, "Local market estimate")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Quick-Add Affordable Weekly Basket")
            }
        }

        if (items.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.ShoppingCart,
                    title = "Your grocery list is empty",
                    message = "Add items manually, from Local Food Discovery, or straight from an AI Meal Plan."
                )
            }
        } else {
            grouped.forEach { (category, list) ->
                item { SectionHeader(title = category.lowercase().replaceFirstChar { it.uppercase() }) }
                items(list, key = { it.id }) { item ->
                    RobaCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = item.purchased,
                                onCheckedChange = { onTogglePurchased(item) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        textDecoration = if (item.purchased) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "${item.quantityLabel} • ~${item.estimatedPriceEtb.toInt()} ETB est.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteItem(item.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete grocery item")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddGroceryDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { name, cat, qty, price ->
                showAddDialog = false
                onAddItem(name, cat, qty, price, "Added manually (est. price)")
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddGroceryDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String, Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("LEGUMES") }
    var qty by remember { mutableStateOf("1 kg") }
    var price by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Grocery Item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Item name") }, singleLine = true)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("GRAINS", "PROTEIN", "PRODUCE", "DAIRY", "LEGUMES", "PANTRY").forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.lowercase().replaceFirstChar { it.uppercase() }) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Qty") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = price, onValueChange = { price = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("Est. ETB") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(onClick = { if (name.isNotBlank()) onAdd(name.trim(), category, qty.ifBlank { "1 unit" }, price.toDoubleOrNull() ?: 0.0) }) {
                Text("Add Item")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
