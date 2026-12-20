package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CatalogData
import com.example.data.CustomLocalFood
import com.example.data.FoodLog
import com.example.data.UserProfile
import com.example.ui.components.EstimateBanner
import com.example.ui.components.PillBadge
import com.example.ui.components.RobaCard
import com.example.ui.components.SectionHeader
import com.google.android.gms.location.LocationServices
import java.util.Locale

@SuppressLint("MissingPermission")
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LocalFoodDiscoveryScreen(
    profile: UserProfile?,
    customFoods: List<CustomLocalFood>,
    onLogFood: (FoodLog) -> Unit,
    onAddToGroceries: (String, String, String, Double, String) -> Unit,
    onAddCustomFood: (CustomLocalFood) -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var highProteinOnly by remember { mutableStateOf(false) }
    var budgetOnly by remember { mutableStateOf(false) }
    var locationLabel by remember { mutableStateOf("${profile?.city ?: "Addis Ababa"}, ${profile?.country ?: "Ethiopia"}") }
    var showAddDialog by remember { mutableStateOf(false) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            try {
                LocationServices.getFusedLocationProviderClient(context).lastLocation
                    .addOnSuccessListener { loc ->
                        if (loc != null) {
                            locationLabel = String.format(Locale.US, "Approx. %.2f, %.2f", loc.latitude, loc.longitude)
                        }
                    }
            } catch (_: Exception) {
                // Keep city label gracefully
            }
        }
    }

    val categories = listOf("All", "Grains", "Legumes", "Protein", "Dairy", "Produce", "Pantry")
    val filteredRef = CatalogData.localFoods.filter { food ->
        (selectedCategory == "All" || food.category == selectedCategory) &&
            (!highProteinOnly || food.proteinG >= 10.0) &&
            (!budgetOnly || food.estimatedPriceEtb <= 50.0) &&
            (query.isBlank() || food.name.contains(query, ignoreCase = true) || food.benefits.contains(query, ignoreCase = true))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
                    .clip(MaterialTheme.shapes.large)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_ethiopian_foods),
                    contentDescription = "Healthy Ethiopian local food platter",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color(0x550C0E11), Color(0xEE0C0E11))))
                )
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text("Local Food Discovery", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text(locationLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        item {
            EstimateBanner(
                text = "Estimated prices (ETB) & nutrition values are reference guides — not live store inventory. You can add local updates anytime."
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Use Approx Location")
                }
                Button(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.weight(1f).testTag("add_custom_local_food_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Local Food")
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search injera, shiro, lentils, eggs...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                categories.forEach { cat ->
                    FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat) })
                }
                FilterChip(selected = highProteinOnly, onClick = { highProteinOnly = !highProteinOnly }, label = { Text("High Protein") })
                FilterChip(selected = budgetOnly, onClick = { budgetOnly = !budgetOnly }, label = { Text("≤50 ETB est.") })
            }
        }

        if (customFoods.isNotEmpty()) {
            item { SectionHeader(title = "Your Contributed Local Foods") }
            items(customFoods, key = { it.id }) { cf ->
                RobaCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(cf.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        PillBadge("~${cf.estimatedPriceEtb.toInt()} ETB", MaterialTheme.colorScheme.primary)
                    }
                    Text("${cf.city}, ${cf.country} • ${cf.servingSize} • User Estimate", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${cf.calories} kcal • P ${cf.proteinG}g • C ${cf.carbsG}g • F ${cf.fatG}g", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        item { SectionHeader(title = "Everyday Local Staples", subtitle = "${filteredRef.size} affordable options") }
        items(filteredRef) { food ->
            RobaCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(food.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    PillBadge("~${food.estimatedPriceEtb.toInt()} ETB est.", MaterialTheme.colorScheme.primary)
                }
                Text("${food.category} • ${food.servingSize} • ${food.marketHint}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${food.calories} kcal • P ${food.proteinG}g • C ${food.carbsG}g • F ${food.fatG}g • Fiber ${food.fiberG}g",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(6.dp))
                Text("Benefits: ${food.benefits}", style = MaterialTheme.typography.bodySmall)
                Text("Prep: ${food.prepMethod}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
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
                        modifier = Modifier.weight(1f)
                    ) { Text("Log Meal") }
                    OutlinedButton(
                        onClick = {
                            val mappedCat = when (food.category) {
                                "Grains" -> "GRAINS"
                                "Protein" -> "PROTEIN"
                                "Produce" -> "PRODUCE"
                                "Dairy" -> "DAIRY"
                                "Legumes" -> "LEGUMES"
                                else -> "PANTRY"
                            }
                            onAddToGroceries(food.name, mappedCat, food.servingSize, food.estimatedPriceEtb, food.marketHint)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Groceries")
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddCustomLocalFoodDialog(
            defaultCountry = profile?.country ?: "Ethiopia",
            defaultCity = profile?.city ?: "Addis Ababa",
            onDismiss = { showAddDialog = false },
            onSave = {
                showAddDialog = false
                onAddCustomFood(it)
            }
        )
    }
}

@Composable
private fun AddCustomLocalFoodDialog(
    defaultCountry: String,
    defaultCity: String,
    onDismiss: () -> Unit,
    onSave: (CustomLocalFood) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Legumes") }
    var serving by remember { mutableStateOf("100g") }
    var cal by remember { mutableStateOf("") }
    var prot by remember { mutableStateOf("") }
    var carbs by remember { mutableStateOf("") }
    var fat by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Local Food Estimate") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Food name") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = serving, onValueChange = { serving = it }, label = { Text("Serving") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cal, onValueChange = { cal = it.filter { c -> c.isDigit() } }, label = { Text("kcal") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = price, onValueChange = { price = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Est. ETB") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = prot, onValueChange = { prot = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("P") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = carbs, onValueChange = { carbs = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("C") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = fat, onValueChange = { fat = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("F") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            CustomLocalFood(
                                name = name.trim(),
                                category = category.ifBlank { "Pantry" },
                                servingSize = serving.ifBlank { "100g" },
                                calories = cal.toLongOrNull() ?: 0L,
                                proteinG = prot.toDoubleOrNull() ?: 0.0,
                                carbsG = carbs.toDoubleOrNull() ?: 0.0,
                                fatG = fat.toDoubleOrNull() ?: 0.0,
                                estimatedPriceEtb = price.toDoubleOrNull() ?: 0.0,
                                country = defaultCountry,
                                city = defaultCity
                            )
                        )
                    }
                }
            ) { Text("Save Estimate") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
