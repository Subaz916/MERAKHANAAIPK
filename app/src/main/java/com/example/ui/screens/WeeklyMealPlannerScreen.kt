package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DayOfWeekKey
import com.example.data.MealCategory
import com.example.data.PlannedMeal
import com.example.ui.components.BrandHeroBanner
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.MacroBentoBlock
import com.example.ui.components.SectionCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.TagPill
import com.example.ui.theme.CoralEnd
import com.example.ui.theme.MacroCarbs
import com.example.ui.theme.MacroCarbsSoft
import com.example.ui.theme.MacroFat
import com.example.ui.theme.MacroFatSoft
import com.example.ui.theme.MacroProtein
import com.example.ui.theme.MacroProteinSoft
import com.example.ui.theme.RoseHero
import kotlin.math.roundToInt

@Composable
fun WeeklyMealPlannerScreen(
    allPlannedMeals: List<PlannedMeal>,
    dailyCalorieTarget: Int,
    dailyProteinTargetG: Int,
    dailyCarbsTargetG: Int,
    dailyFatTargetG: Int,
    ramadanMode: Boolean,
    isGenerating: Boolean,
    aiSummary: String?,
    aiError: String?,
    onDismissError: () -> Unit,
    onGeneratePlan: (calories: Int, goalFocus: String, dietPreference: String, customNotes: String) -> Unit,
    onSaveMeal: (PlannedMeal) -> Unit,
    onDeleteMeal: (String) -> Unit,
    onCopyDay: (List<PlannedMeal>, DayOfWeekKey) -> Unit,
    onClearDay: (DayOfWeekKey) -> Unit,
    onLogToDiary: (PlannedMeal) -> Unit,
    onBack: () -> Unit
) {
    val todayKey = remember { DayOfWeekKey.today() }
    var selectedDay by remember { mutableStateOf(todayKey) }

    var showGenerateDialog by remember { mutableStateOf(false) }
    var showCopyDialog by remember { mutableStateOf(false) }
    var editorTargetCategory by remember { mutableStateOf<MealCategory?>(null) }
    var editingMeal by remember { mutableStateOf<PlannedMeal?>(null) }

    val mealSlots = remember(ramadanMode) {
        if (ramadanMode) {
            listOf(MealCategory.SEHRI, MealCategory.IFTAR, MealCategory.DINNER, MealCategory.SNACKS)
        } else {
            listOf(MealCategory.BREAKFAST, MealCategory.LUNCH, MealCategory.DINNER, MealCategory.SNACKS)
        }
    }

    val mealsByDay = remember(allPlannedMeals) {
        allPlannedMeals.groupBy { DayOfWeekKey.fromRaw(it.dayOfWeek) }
    }
    val selectedDayMeals = mealsByDay[selectedDay].orEmpty()
    val dayCalories = selectedDayMeals.sumOf { it.calories }
    val dayProtein = selectedDayMeals.sumOf { it.proteinG }
    val dayCarbs = selectedDayMeals.sumOf { it.carbsG }
    val dayFat = selectedDayMeals.sumOf { it.fatG }
    val dayProgress = (dayCalories / dailyCalorieTarget.coerceAtLeast(1)).toFloat().coerceIn(0f, 1f)
    val dayRemaining = (dailyCalorieTarget - dayCalories.roundToInt())

    val plannedDaysCount = mealsByDay.count { it.value.isNotEmpty() }
    val weeklyAvgCalories = if (plannedDaysCount > 0) {
        (allPlannedMeals.sumOf { it.calories } / plannedDaysCount).roundToInt()
    } else 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(title = "Weekly Meal Plan", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 0. Glossy Coral-Rose Hero Banner matching More Hub
            item {
                BrandHeroBanner(
                    title = "7 Days Meal Creator",
                    subtitle = "Tailored Pakistani meal plans for your daily calories",
                    icon = Icons.Filled.RestaurantMenu,
                    gradientColors = listOf(RoseHero, CoralEnd)
                )
            }

            // 1. Hero Goal & AI Generate Card
            item {
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pakistani Cuisine Planner",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (plannedDaysCount > 0) {
                                    "$plannedDaysCount/7 days planned · Avg $weeklyAvgCalories kcal/day"
                                } else {
                                    "Goal: $dailyCalorieTarget kcal/day"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TagPill(
                            text = if (ramadanMode) "Ramadan" else "$dailyCalorieTarget kcal",
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                            contentColor = MaterialTheme.colorScheme.secondary
                        )
                    }

                    if (!aiSummary.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = aiSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Button(
                        onClick = { showGenerateDialog = true },
                        enabled = !isGenerating,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("generate_weekly_plan_button")
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Planning 7 Pakistani Days...")
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (allPlannedMeals.isEmpty()) "Generate 7-Day AI Plan" else "Regenerate Weekly Plan")
                        }
                    }

                    if (!aiError.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = aiError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onDismissError) {
                                    Text("Dismiss")
                                }
                            }
                        }
                    }
                }
            }

            // 2. 7-Day Selector Strip
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DayOfWeekKey.entries) { day ->
                        val isSelected = day == selectedDay
                        val isToday = day == todayKey
                        val cal = mealsByDay[day].orEmpty().sumOf { it.calories }.roundToInt()

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .width(68.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { selectedDay = day }
                                .testTag("planner_day_${day.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (isToday) "Today" else day.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (cal > 0) "$cal" else "—",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 3. Selected Day Summary Bento Card
            item {
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(selectedDay.fullLabel.uppercase(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${dayCalories.roundToInt()} / $dailyCalorieTarget kcal",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (dayRemaining >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        }
                        TagPill(
                            text = if (dayRemaining >= 0) "$dayRemaining left" else "${-dayRemaining} over",
                            containerColor = if (dayRemaining >= 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                            contentColor = if (dayRemaining >= 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onErrorContainer
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    LinearProgressIndicator(
                        progress = { dayProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        color = if (dayRemaining >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MacroBentoBlock("Protein", dayProtein, dailyProteinTargetG, MacroProtein, MacroProteinSoft, Modifier.weight(1f))
                        MacroBentoBlock("Carbs", dayCarbs, dailyCarbsTargetG, MacroCarbs, MacroCarbsSoft, Modifier.weight(1f))
                        MacroBentoBlock("Fat", dayFat, dailyFatTargetG, MacroFat, MacroFatSoft, Modifier.weight(1f))
                    }

                    if (selectedDayMeals.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showCopyDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("planner_copy_day_button")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy Day")
                            }
                            OutlinedButton(
                                onClick = { onClearDay(selectedDay) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("planner_clear_day_button")
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Clear Day")
                            }
                        }
                    }
                }
            }

            // 4. Empty state when no meals are planned anywhere yet
            if (allPlannedMeals.isEmpty() && !isGenerating) {
                item {
                    SectionCard {
                        EmptyStateBox(
                            icon = Icons.Filled.RestaurantMenu,
                            title = "No weekly plan yet",
                            subtitle = "Tap Generate 7-Day AI Plan above or add your favorite Pakistani meals below."
                        )
                    }
                }
            }

            // 5. Meal Slots for Selected Day
            items(mealSlots) { slot ->
                val slotMeals = selectedDayMeals.filter { it.mealCategory == slot.name }
                val slotCal = slotMeals.sumOf { it.calories }.roundToInt()

                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(slot.displayName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (slotMeals.isEmpty()) "Not planned yet" else "$slotCal kcal planned",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                editingMeal = null
                                editorTargetCategory = slot
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("planner_add_${slot.name.lowercase()}")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add")
                        }
                    }

                    if (slotMeals.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        slotMeals.forEachIndexed { idx, meal ->
                            if (idx > 0) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                            PlannedMealRow(
                                meal = meal,
                                onLog = { onLogToDiary(meal) },
                                onEdit = {
                                    editorTargetCategory = slot
                                    editingMeal = meal
                                },
                                onDelete = { onDeleteMeal(meal.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showGenerateDialog) {
        GenerateWeeklyPlanDialog(
            defaultCalories = dailyCalorieTarget,
            ramadanMode = ramadanMode,
            onDismiss = { showGenerateDialog = false },
            onGenerate = { cal, goal, diet, notes ->
                showGenerateDialog = false
                onGeneratePlan(cal, goal, diet, notes)
            }
        )
    }

    val openCategory = editorTargetCategory
    if (openCategory != null) {
        AddOrEditPlannedMealDialog(
            day = selectedDay,
            initialCategory = openCategory,
            existing = editingMeal,
            onDismiss = {
                editorTargetCategory = null
                editingMeal = null
            },
            onSave = { meal ->
                editorTargetCategory = null
                editingMeal = null
                onSaveMeal(meal)
            }
        )
    }

    if (showCopyDialog) {
        CopyDayDialog(
            sourceDay = selectedDay,
            onDismiss = { showCopyDialog = false },
            onCopyTo = { target ->
                showCopyDialog = false
                onCopyDay(selectedDayMeals, target)
            }
        )
    }
}

@Composable
private fun PlannedMealRow(
    meal: PlannedMeal,
    onLog: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = meal.dishName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (meal.aiGenerated) {
                        TagPill(
                            text = "AI",
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = meal.portionText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${meal.calories.roundToInt()} kcal",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(Modifier.height(6.dp))

        Text(
            text = "P ${meal.proteinG.roundToInt()}g · C ${meal.carbsG.roundToInt()}g · F ${meal.fatG.roundToInt()}g" +
                if (meal.notes.isNotBlank()) "  •  ${meal.notes}" else "",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onLog,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("planner_log_meal_button")
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Log Today")
            }
            Row {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("planner_edit_meal_button")
                ) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = "Edit meal",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("planner_delete_meal_button")
                ) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = "Remove meal",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
