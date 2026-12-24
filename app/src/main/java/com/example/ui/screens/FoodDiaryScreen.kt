package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ConfidenceLevel
import com.example.data.DateUtils
import com.example.data.FoodDiaryEntry
import com.example.data.FoodSource
import com.example.data.MealCategory
import com.example.data.QuantityUnit
import com.example.data.sumTotals
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.SectionCard
import com.example.ui.components.TagPill
import com.example.ui.theme.BrandGreenBright
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.MacroCarbs
import com.example.ui.theme.MacroCarbsSoft
import com.example.ui.theme.MacroFat
import com.example.ui.theme.MacroFatSoft
import com.example.ui.theme.MacroFiber
import com.example.ui.theme.MacroProtein
import com.example.ui.theme.MacroProteinSoft
import com.example.ui.theme.RoseHero
import com.example.ui.theme.TealSoft
import kotlin.math.roundToInt

@Composable
fun FoodDiaryScreen(
    allEntries: List<FoodDiaryEntry>,
    ramadanMode: Boolean,
    onAddManual: (FoodDiaryEntry) -> Unit,
    onUpdateEntry: (FoodDiaryEntry) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    val isDark = LocalAppDarkTheme.current
    var selectedDate by remember { mutableStateOf(DateUtils.todayKey()) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<FoodDiaryEntry?>(null) }
    var deleteConfirmId by remember { mutableStateOf<String?>(null) }

    val filteredEntries = allEntries.filter { entry ->
        val matchesDate = searchQuery.isNotBlank() || entry.dateKey == selectedDate
        val matchesQuery = searchQuery.isBlank() ||
            entry.foodName.contains(searchQuery, ignoreCase = true) ||
            entry.category.contains(searchQuery, ignoreCase = true) ||
            entry.ingredients.contains(searchQuery, ignoreCase = true)
        matchesDate && matchesQuery
    }
    val totals = filteredEntries.sumTotals()

    val categories = if (ramadanMode) {
        listOf(MealCategory.SEHRI, MealCategory.IFTAR, MealCategory.BREAKFAST, MealCategory.LUNCH, MealCategory.DINNER, MealCategory.SNACKS)
    } else {
        listOf(MealCategory.BREAKFAST, MealCategory.LUNCH, MealCategory.DINNER, MealCategory.SNACKS, MealCategory.SEHRI, MealCategory.IFTAR)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = EmeraldPrimary,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.testTag("diary_add_manual_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add food manually")
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle ambient top green wave glow matching reference design
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .align(Alignment.TopCenter)
            ) {
                val wave = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width, size.height * 0.48f)
                    cubicTo(
                        size.width * 0.65f, size.height * 0.92f,
                        size.width * 0.35f, size.height * 0.16f,
                        0f, size.height * 0.62f
                    )
                    close()
                }
                drawPath(
                    wave,
                    brush = Brush.verticalGradient(
                        if (isDark) listOf(Color(0xFF143C24), Color(0xFF0B120E).copy(alpha = 0f))
                        else listOf(Color(0xFFD5F5DF), Color(0xFFF3FAF5).copy(alpha = 0f))
                    )
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Curved Lush Emerald Hero Card with Date Switcher, Calories & "+ Log Meal" Pill
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                elevation = 10.dp,
                                shape = RoundedCornerShape(30.dp),
                                ambientColor = EmeraldPrimary.copy(alpha = 0.28f),
                                spotColor = EmeraldPrimary.copy(alpha = 0.28f)
                            )
                            .clip(RoundedCornerShape(30.dp))
                            .background(
                                Brush.linearGradient(
                                    if (isDark) listOf(Color(0xFF063C1A), Color(0xFF0B662B), Color(0xFF168A3C))
                                    else listOf(Color(0xFF0A6629), Color(0xFF009B34), BrandGreenBright)
                                )
                            )
                            .padding(horizontal = 18.dp, vertical = 18.dp)
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val overlay = Path().apply {
                                moveTo(size.width * 0.2f, size.height)
                                cubicTo(
                                    size.width * 0.5f, size.height * 0.55f,
                                    size.width * 0.75f, size.height * 0.85f,
                                    size.width, size.height * 0.2f
                                )
                                lineTo(size.width, size.height)
                                close()
                            }
                            drawPath(overlay, Color.White.copy(alpha = 0.10f))
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Food Diary",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${filteredEntries.size} meal(s) • ${totals.calories.roundToInt()} kcal",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                                Surface(
                                    onClick = { showAddDialog = true },
                                    shape = RoundedCornerShape(100.dp),
                                    color = Color.White,
                                    shadowElevation = 2.dp,
                                    modifier = Modifier.height(42.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                                        Text(
                                            "Log Meal",
                                            color = EmeraldDeep,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }

                            // Date Switcher Pill
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = Color.White.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = { selectedDate = DateUtils.offsetDateKey(selectedDate, -1) }) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                            contentDescription = "Previous day",
                                            tint = Color.White
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            DateUtils.displayDate(selectedDate),
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            selectedDate,
                                            color = Color.White.copy(alpha = 0.8f),
                                            fontSize = 11.sp
                                        )
                                    }
                                    IconButton(
                                        onClick = { selectedDate = DateUtils.offsetDateKey(selectedDate, 1) },
                                        enabled = selectedDate < DateUtils.todayKey()
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = "Next day",
                                            tint = if (selectedDate < DateUtils.todayKey()) Color.White else Color.White.copy(alpha = 0.35f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Colorful Pastel Macro Pills Row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DiaryPastelPill("${totals.proteinG.roundToInt()}g", "Protein", MacroProtein, if (isDark) MacroProtein.copy(alpha = 0.18f) else MacroProteinSoft, Modifier.weight(1f))
                        DiaryPastelPill("${totals.carbsG.roundToInt()}g", "Carbs", MacroCarbs, if (isDark) MacroCarbs.copy(alpha = 0.18f) else MacroCarbsSoft, Modifier.weight(1f))
                        DiaryPastelPill("${totals.fatG.roundToInt()}g", "Fat", MacroFat, if (isDark) MacroFat.copy(alpha = 0.18f) else MacroFatSoft, Modifier.weight(1f))
                        DiaryPastelPill("${totals.fiberG.roundToInt()}g", "Fiber", MacroFiber, if (isDark) MacroFiber.copy(alpha = 0.18f) else TealSoft, Modifier.weight(1f))
                    }
                }

                // 3. Soft Rounded Pill Search Bar
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = EmeraldPrimary) },
                        placeholder = { Text("Search biryani, roti, karahi...") },
                        singleLine = true,
                        shape = RoundedCornerShape(100.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("diary_search_input")
                    )
                }

                if (filteredEntries.isEmpty()) {
                    item {
                        SectionCard {
                            EmptyStateBox(
                                icon = Icons.Filled.Restaurant,
                                title = if (searchQuery.isBlank()) "No meals logged for ${DateUtils.displayDate(selectedDate)}" else "No matching meals",
                                subtitle = "Tap + Log Meal to add manually or scan your plate with AI."
                            )
                        }
                    }
                } else {
                    categories.forEach { cat ->
                        val itemsForCat = filteredEntries.filter { it.mealCategory == cat.name }
                        if (itemsForCat.isNotEmpty()) {
                            val photoRes = when (cat) {
                                MealCategory.BREAKFAST, MealCategory.SEHRI -> R.drawable.img_meal_breakfast_1798107856131
                                MealCategory.LUNCH, MealCategory.IFTAR -> R.drawable.img_meal_lunch_1798107858250
                                MealCategory.SNACKS -> R.drawable.img_meal_snacks_1798107857952
                                MealCategory.DINNER -> R.drawable.img_meal_dinner_1798107857078
                            }
                            val catKcal = itemsForCat.sumOf { it.calories }.roundToInt()

                            item(key = "cat_${cat.name}") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp, start = 4.dp, end = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(id = photoRes),
                                            contentDescription = cat.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .border(1.5.dp, EmeraldPrimary.copy(alpha = 0.5f), CircleShape)
                                        )
                                        Text(
                                            text = cat.displayName,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (isDark) Color(0xFFECFDF5) else EmeraldDeep
                                        )
                                    }
                                    TagPill(
                                        text = "$catKcal kcal",
                                        containerColor = if (isDark) Color(0xFF1A3A27) else EmeraldLight,
                                        contentColor = if (isDark) Color(0xFF86EFAC) else EmeraldDark,
                                        icon = Icons.Filled.LocalFireDepartment
                                    )
                                }
                            }

                            items(itemsForCat, key = { it.id }) { entry ->
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                Brush.horizontalGradient(
                                                    if (isDark) listOf(Color(0xFF142119), Color(0xFF182A20))
                                                    else listOf(Color.White, Color(0xFFF3FAF5))
                                                )
                                            )
                                            .padding(horizontal = 14.dp, vertical = 12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    entry.foodName,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(Modifier.height(2.dp))
                                                Text(
                                                    text = "${entry.estimatedGrams.roundToInt()}g • ${entry.calories.roundToInt()} kcal • ${DateUtils.formatTimestamp(entry.createdAt)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(Modifier.height(6.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    TagPill(
                                                        text = if (entry.source == FoodSource.AI_SCAN.name) "AI Scan" else "Manual",
                                                        containerColor = if (entry.source == FoodSource.AI_SCAN.name) {
                                                            if (isDark) Color(0xFF163D24) else EmeraldLight
                                                        } else MaterialTheme.colorScheme.surfaceVariant,
                                                        contentColor = if (entry.source == FoodSource.AI_SCAN.name) {
                                                            if (isDark) Color(0xFF86EFAC) else EmeraldDark
                                                        } else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    TagPill(
                                                        text = "P ${entry.proteinG.roundToInt()}g • C ${entry.carbsG.roundToInt()}g • F ${entry.fatG.roundToInt()}g",
                                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Row {
                                                IconButton(onClick = { editingEntry = entry }) {
                                                    Icon(Icons.Filled.Edit, contentDescription = "Edit meal", tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                                                }
                                                IconButton(onClick = { deleteConfirmId = entry.id }) {
                                                    Icon(Icons.Filled.Delete, contentDescription = "Delete meal", tint = RoseHero, modifier = Modifier.size(20.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingEntry != null) {
        FoodEntryDialog(
            initial = editingEntry,
            defaultDateKey = selectedDate,
            onDismiss = {
                showAddDialog = false
                editingEntry = null
            },
            onSave = { entry ->
                if (editingEntry != null) onUpdateEntry(entry) else onAddManual(entry)
                showAddDialog = false
                editingEntry = null
            }
        )
    }

    deleteConfirmId?.let { id ->
        AlertDialog(
            onDismissRequest = { deleteConfirmId = null },
            title = { Text("Delete Meal Entry?") },
            text = { Text("This will remove the meal and recalculate your daily nutrition totals.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEntry(id)
                        deleteConfirmId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseHero, contentColor = Color.White)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmId = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DiaryPastelPill(
    value: String,
    label: String,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = accent, maxLines = 1)
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun FoodEntryDialog(
    initial: FoodDiaryEntry?,
    defaultDateKey: String,
    onDismiss: () -> Unit,
    onSave: (FoodDiaryEntry) -> Unit
) {
    var foodName by remember { mutableStateOf(initial?.foodName ?: "") }
    var mealCat by remember { mutableStateOf(MealCategory.fromRaw(initial?.mealCategory)) }
    var grams by remember { mutableStateOf(initial?.estimatedGrams?.roundToInt()?.toString() ?: "250") }
    var calories by remember { mutableStateOf(initial?.calories?.roundToInt()?.toString() ?: "") }
    var protein by remember { mutableStateOf(initial?.proteinG?.roundToInt()?.toString() ?: "0") }
    var carbs by remember { mutableStateOf(initial?.carbsG?.roundToInt()?.toString() ?: "0") }
    var fat by remember { mutableStateOf(initial?.fatG?.roundToInt()?.toString() ?: "0") }
    var fiber by remember { mutableStateOf(initial?.fiberG?.roundToInt()?.toString() ?: "0") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Log Meal Manually" else "Edit Meal", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = foodName,
                    onValueChange = { foodName = it; errorText = null },
                    label = { Text("Dish name (e.g. Daal Chawal)") },
                    singleLine = true
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MealCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = mealCat == cat,
                            onClick = { mealCat = cat },
                            label = { Text(cat.displayName) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = grams,
                        onValueChange = { grams = it.filter { c -> c.isDigit() } },
                        label = { Text("Grams") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = calories,
                        onValueChange = { calories = it.filter { c -> c.isDigit() }; errorText = null },
                        label = { Text("kcal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = protein,
                        onValueChange = { protein = it.filter { c -> c.isDigit() } },
                        label = { Text("Protein (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = carbs,
                        onValueChange = { carbs = it.filter { c -> c.isDigit() } },
                        label = { Text("Carbs (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fat,
                        onValueChange = { fat = it.filter { c -> c.isDigit() } },
                        label = { Text("Fat (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fiber,
                        onValueChange = { fiber = it.filter { c -> c.isDigit() } },
                        label = { Text("Fiber (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (errorText != null) {
                    Text(errorText.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val calVal = calories.toDoubleOrNull()
                    if (foodName.isBlank()) {
                        errorText = "Enter a dish name."
                    } else if (calVal == null) {
                        errorText = "Enter estimated calories."
                    } else {
                        val g = grams.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 200.0
                        onSave(
                            (initial ?: FoodDiaryEntry()).copy(
                                foodName = foodName.trim(),
                                mealCategory = mealCat.name,
                                dateKey = initial?.dateKey ?: defaultDateKey,
                                quantityAmount = g,
                                quantityUnit = QuantityUnit.GRAMS.name,
                                estimatedGrams = g,
                                calories = calVal,
                                proteinG = protein.toDoubleOrNull() ?: 0.0,
                                carbsG = carbs.toDoubleOrNull() ?: 0.0,
                                fatG = fat.toDoubleOrNull() ?: 0.0,
                                fiberG = fiber.toDoubleOrNull() ?: 0.0,
                                source = initial?.source ?: FoodSource.MANUAL.name,
                                confidence = initial?.confidence ?: ConfidenceLevel.HIGH.name
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
