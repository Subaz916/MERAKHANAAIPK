package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DayOfWeekKey
import com.example.data.MealCategory
import com.example.data.PakistaniMealCatalog
import com.example.data.PlannedMeal
import kotlin.math.roundToInt

@Composable
fun GenerateWeeklyPlanDialog(
    defaultCalories: Int,
    ramadanMode: Boolean,
    onDismiss: () -> Unit,
    onGenerate: (calories: Int, goalFocus: String, dietPreference: String, customNotes: String) -> Unit
) {
    var calorieText by remember { mutableStateOf(defaultCalories.toString()) }
    val goalOptions = listOf("Balanced", "Weight Loss", "High Protein", "Family Style")
    val dietOptions = listOf("Home-Style Desi", "Vegetarian", "Low Oil", "Budget Friendly")
    var selectedGoal by remember { mutableStateOf(goalOptions.first()) }
    var selectedDiet by remember { mutableStateOf(dietOptions.first()) }
    var customNotes by remember { mutableStateOf("") }
    val presetCalories = listOf(1500, 1800, 2000, 2200, 2500)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("AI Weekly Plan", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = if (ramadanMode) "7 days of Sehri, Iftar, Dinner & Snacks" else "7 days of Pakistani meals tailored to your goal",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Daily Calorie Goal", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presetCalories.forEach { preset ->
                        FilterChip(
                            selected = calorieText == preset.toString(),
                            onClick = { calorieText = preset.toString() },
                            label = { Text("$preset") }
                        )
                    }
                }
                OutlinedTextField(
                    value = calorieText,
                    onValueChange = { calorieText = it.filter(Char::isDigit).take(4) },
                    label = { Text("Calories per day (kcal)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("planner_calorie_input")
                )

                Text("Goal Focus", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    goalOptions.forEach { option ->
                        FilterChip(
                            selected = selectedGoal == option,
                            onClick = { selectedGoal = option },
                            label = { Text(option) }
                        )
                    }
                }

                Text("Cooking Style", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    dietOptions.forEach { option ->
                        FilterChip(
                            selected = selectedDiet == option,
                            onClick = { selectedDiet = option },
                            label = { Text(option) }
                        )
                    }
                }

                OutlinedTextField(
                    value = customNotes,
                    onValueChange = { customNotes = it.take(160) },
                    label = { Text("Preferences (optional)") },
                    placeholder = { Text("e.g., no beef, love daal & tikka") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("planner_notes_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cal = calorieText.toIntOrNull()?.coerceIn(1000, 6000) ?: defaultCalories
                    onGenerate(cal, selectedGoal, selectedDiet, customNotes)
                },
                modifier = Modifier.testTag("confirm_generate_plan_button")
            ) {
                Text("Generate Plan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AddOrEditPlannedMealDialog(
    day: DayOfWeekKey,
    initialCategory: MealCategory,
    existing: PlannedMeal?,
    onDismiss: () -> Unit,
    onSave: (PlannedMeal) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(if (existing == null) 0 else 1) }
    var selectedCategory by remember { mutableStateOf(existing?.let { MealCategory.fromRaw(it.mealCategory) } ?: initialCategory) }
    var dishName by remember { mutableStateOf(existing?.dishName.orEmpty()) }
    var portionText by remember { mutableStateOf(existing?.portionText ?: "1 serving") }
    var calories by remember { mutableStateOf(existing?.calories?.roundToInt()?.toString().orEmpty()) }
    var protein by remember { mutableStateOf(existing?.proteinG?.roundToInt()?.toString().orEmpty()) }
    var carbs by remember { mutableStateOf(existing?.carbsG?.roundToInt()?.toString().orEmpty()) }
    var fat by remember { mutableStateOf(existing?.fatG?.roundToInt()?.toString().orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var search by remember { mutableStateOf("") }

    val filteredDishes = remember(search, selectedCategory) {
        val q = search.trim().lowercase()
        PakistaniMealCatalog.dishes
            .filter { q.isEmpty() || it.name.lowercase().contains(q) || it.tip.lowercase().contains(q) }
            .sortedByDescending { it.defaultMeal == selectedCategory }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "Add Meal · ${day.shortLabel}" else "Edit Meal · ${day.shortLabel}",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (existing == null) {
                    TabRow(selectedTabIndex = activeTab) {
                        Tab(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            text = { Text("Desi Picks") }
                        )
                        Tab(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            text = { Text("Custom") }
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }

                if (activeTab == 0 && existing == null) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Search Pakistani dishes") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filteredDishes) { dish ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSave(
                                            PlannedMeal(
                                                dayOfWeek = day.name,
                                                mealCategory = selectedCategory.name,
                                                dishName = dish.name,
                                                portionText = dish.portion,
                                                calories = dish.calories,
                                                proteinG = dish.proteinG,
                                                carbsG = dish.carbsG,
                                                fatG = dish.fatG,
                                                notes = dish.tip,
                                                aiGenerated = false
                                            )
                                        )
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            dish.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${dish.portion} · ${dish.tip}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.padding(start = 8.dp))
                                    Text(
                                        "${dish.calories.roundToInt()} kcal",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = dishName,
                            onValueChange = { dishName = it.take(140) },
                            label = { Text("Dish name") },
                            placeholder = { Text("e.g., Chicken Tikka + Roti") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = portionText,
                            onValueChange = { portionText = it.take(80) },
                            label = { Text("Portion") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = calories,
                                onValueChange = { calories = it.filter(Char::isDigit).take(4) },
                                label = { Text("kcal") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = protein,
                                onValueChange = { protein = it.filter(Char::isDigit).take(3) },
                                label = { Text("Prot (g)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = carbs,
                                onValueChange = { carbs = it.filter(Char::isDigit).take(3) },
                                label = { Text("Carbs (g)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = fat,
                                onValueChange = { fat = it.filter(Char::isDigit).take(3) },
                                label = { Text("Fat (g)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it.take(200) },
                            label = { Text("Cooking / oil note (optional)") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (activeTab == 1 || existing != null) {
                Button(
                    onClick = {
                        val trimmed = dishName.trim()
                        if (trimmed.isNotEmpty()) {
                            onSave(
                                PlannedMeal(
                                    id = existing?.id.orEmpty(),
                                    dayOfWeek = day.name,
                                    mealCategory = selectedCategory.name,
                                    dishName = trimmed,
                                    portionText = portionText.trim().ifBlank { "1 serving" },
                                    calories = calories.toDoubleOrNull()?.coerceIn(0.0, 5000.0) ?: 0.0,
                                    proteinG = protein.toDoubleOrNull()?.coerceIn(0.0, 500.0) ?: 0.0,
                                    carbsG = carbs.toDoubleOrNull()?.coerceIn(0.0, 800.0) ?: 0.0,
                                    fatG = fat.toDoubleOrNull()?.coerceIn(0.0, 400.0) ?: 0.0,
                                    notes = notes.trim(),
                                    aiGenerated = false
                                )
                            )
                        }
                    },
                    enabled = dishName.isNotBlank()
                ) {
                    Text(if (existing == null) "Add" else "Save")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun CopyDayDialog(
    sourceDay: DayOfWeekKey,
    onDismiss: () -> Unit,
    onCopyTo: (DayOfWeekKey) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Copy ${sourceDay.fullLabel}'s Plan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "Choose a day to replace with ${sourceDay.shortLabel}'s meals:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                DayOfWeekKey.entries.filter { it != sourceDay }.forEachIndexed { idx, target ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onCopyTo(target) }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(target.fullLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text("Copy here", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    if (idx < 5) HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
