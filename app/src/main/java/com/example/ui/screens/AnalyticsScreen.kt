package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DateUtils
import com.example.data.FoodDiaryEntry
import com.example.data.WaterLog
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.SectionCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.BrandGreenBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.MacroCarbs
import com.example.ui.theme.MacroCarbsSoft
import com.example.ui.theme.MacroFat
import com.example.ui.theme.MacroFatSoft
import com.example.ui.theme.MacroFiber
import com.example.ui.theme.MacroProtein
import com.example.ui.theme.MacroProteinSoft
import com.example.ui.theme.TealDeep
import com.example.ui.theme.TealHero
import com.example.ui.theme.TealSoft
import com.example.ui.theme.WaterBlue
import com.example.ui.theme.WaterBlueSoft
import kotlin.math.roundToInt

@Composable
fun AnalyticsScreen(
    allEntries: List<FoodDiaryEntry>,
    allWaterLogs: List<WaterLog>,
    calorieTarget: Int,
    onBack: () -> Unit
) {
    val isDark = LocalAppDarkTheme.current
    val context = LocalContext.current
    var rangeDays by remember { mutableIntStateOf(7) }
    val dateKeys = remember(rangeDays) { DateUtils.lastNDates(rangeDays) }

    val caloriesByDay = dateKeys.map { key ->
        key to allEntries.filter { it.dateKey == key }.sumOf { it.calories }
    }
    val waterByDay = dateKeys.map { key ->
        key to allWaterLogs.filter { it.dateKey == key }.sumOf { it.amountMl }.toDouble()
    }
    val entriesInRange = allEntries.filter { it.dateKey in dateKeys }
    val waterDaysActive = waterByDay.count { it.second > 0.0 }.coerceAtLeast(1)
    val avgWaterMl = (waterByDay.sumOf { it.second } / waterDaysActive).roundToInt()

    val activeDays = caloriesByDay.count { it.second > 0.0 }.coerceAtLeast(1)
    val avgCalories = if (entriesInRange.isEmpty()) 0 else (entriesInRange.sumOf { it.calories } / activeDays).roundToInt()
    val avgProtein = if (entriesInRange.isEmpty()) 0 else (entriesInRange.sumOf { it.proteinG } / activeDays).roundToInt()
    val avgCarbs = if (entriesInRange.isEmpty()) 0 else (entriesInRange.sumOf { it.carbsG } / activeDays).roundToInt()
    val avgFat = if (entriesInRange.isEmpty()) 0 else (entriesInRange.sumOf { it.fatG } / activeDays).roundToInt()
    val avgFiber = if (entriesInRange.isEmpty()) 0 else (entriesInRange.sumOf { it.fiberG } / activeDays).roundToInt()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(title = "Analytics & Insights", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Curved Teal-Emerald Hero Banner with Highlight Summary Pills
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 10.dp,
                            shape = RoundedCornerShape(30.dp),
                            ambientColor = TealHero.copy(alpha = 0.25f),
                            spotColor = TealHero.copy(alpha = 0.25f)
                        )
                        .clip(RoundedCornerShape(30.dp))
                        .background(
                            Brush.linearGradient(
                                if (isDark) listOf(Color(0xFF063834), Color(0xFF0D5952), Color(0xFF15803D))
                                else listOf(TealDeep, TealHero, BrandGreenBright)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val curve = Path().apply {
                            moveTo(size.width * 0.25f, size.height)
                            quadraticTo(size.width * 0.6f, size.height * 0.4f, size.width, size.height * 0.7f)
                            lineTo(size.width, size.height)
                            close()
                        }
                        drawPath(curve, Color.White.copy(alpha = 0.10f))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.ShowChart, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                            }
                            Column {
                                Text(
                                    "Nutrition Insights",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White
                                )
                                Text(
                                    "Calories, macros & hydration over $rangeDays days",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color.White.copy(alpha = 0.20f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = Color(0xFFFDE047), modifier = Modifier.size(20.dp))
                                    Column {
                                        Text("$avgCalories kcal", fontWeight = FontWeight.ExtraBold, color = Color.White, fontSize = 14.sp)
                                        Text("Daily avg", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp)
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color.White.copy(alpha = 0.20f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = Color(0xFF7DD3FC), modifier = Modifier.size(20.dp))
                                    Column {
                                        Text("$avgWaterMl mL", fontWeight = FontWeight.ExtraBold, color = Color.White, fontSize = 14.sp)
                                        Text("Avg water", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Segmented Range Pills
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(7 to "7 Days", 14 to "14 Days", 30 to "30 Days").forEach { (days, label) ->
                        val selected = rangeDays == days
                        Surface(
                            onClick = { rangeDays = days },
                            shape = RoundedCornerShape(100.dp),
                            color = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (selected) EmeraldPrimary else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    label,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            if (entriesInRange.isEmpty() && waterByDay.all { it.second == 0.0 }) {
                item {
                    SectionCard {
                        EmptyStateBox(
                            icon = Icons.Filled.ShowChart,
                            title = "No trend data yet",
                            subtitle = "Charts are generated strictly from your real food diary and water logs."
                        )
                    }
                }
            } else {
                // 3. Pastel KPI Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AnalyticsPastelKpi("Meals", "${entriesInRange.size}", EmeraldPrimary, if (isDark) EmeraldPrimary.copy(alpha = 0.18f) else Color(0xFFE4F9EA), Modifier.weight(1f))
                            AnalyticsPastelKpi("Protein", "${avgProtein}g", MacroProtein, if (isDark) MacroProtein.copy(alpha = 0.18f) else MacroProteinSoft, Modifier.weight(1f))
                            AnalyticsPastelKpi("Carbs", "${avgCarbs}g", MacroCarbs, if (isDark) MacroCarbs.copy(alpha = 0.18f) else MacroCarbsSoft, Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AnalyticsPastelKpi("Fat", "${avgFat}g", MacroFat, if (isDark) MacroFat.copy(alpha = 0.18f) else MacroFatSoft, Modifier.weight(1f))
                            AnalyticsPastelKpi("Fiber", "${avgFiber}g", MacroFiber, if (isDark) MacroFiber.copy(alpha = 0.18f) else TealSoft, Modifier.weight(1f))
                            AnalyticsPastelKpi("Goal", "$calorieTarget", WaterBlue, if (isDark) WaterBlue.copy(alpha = 0.18f) else WaterBlueSoft, Modifier.weight(1f))
                        }
                    }
                }

                item {
                    SectionCard {
                        Text("Calorie Trend (kcal)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                        Spacer(Modifier.height(2.dp))
                        Text("Daily goal: $calorieTarget kcal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        GradientBarChart(
                            values = caloriesByDay.map { it.second },
                            barColors = listOf(BrandGreenBright, EmeraldPrimary),
                            maxHint = calorieTarget.toDouble()
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(DateUtils.shortDayLabel(dateKeys.first()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(DateUtils.shortDayLabel(dateKeys.last()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                item {
                    SectionCard {
                        Text("Hydration Trend (mL)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                        Spacer(Modifier.height(12.dp))
                        GradientBarChart(
                            values = waterByDay.map { it.second },
                            barColors = listOf(Color(0xFF38BDF8), WaterBlue),
                            maxHint = 2500.0
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(DateUtils.shortDayLabel(dateKeys.first()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(DateUtils.shortDayLabel(dateKeys.last()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        val csv = buildString {
                            appendLine("Date,MealCategory,FoodName,Grams,Calories,ProteinG,CarbsG,FatG,FiberG,Source")
                            entriesInRange.forEach { e ->
                                val safeName = e.foodName.replace(",", " ")
                                appendLine("${e.dateKey},${e.mealCategory},$safeName,${e.estimatedGrams.roundToInt()},${e.calories.roundToInt()},${e.proteinG.roundToInt()},${e.carbsG.roundToInt()},${e.fatG.roundToInt()},${e.fiberG.roundToInt()},${e.source}")
                            }
                        }
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/csv"
                            putExtra(Intent.EXTRA_SUBJECT, "Mera Khana AI Nutrition Export")
                            putExtra(Intent.EXTRA_TEXT, csv)
                        }
                        context.startActivity(Intent.createChooser(share, "Export Nutrition CSV"))
                    },
                    enabled = entriesInRange.isNotEmpty(),
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("export_csv_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Export Diary CSV", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun AnalyticsPastelKpi(
    label: String,
    value: String,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = accent, maxLines = 1)
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun GradientBarChart(
    values: List<Double>,
    barColors: List<Color>,
    maxHint: Double
) {
    val maxVal = (values.maxOrNull() ?: 0.0).coerceAtLeast(maxHint).coerceAtLeast(1.0)
    val trackColor = barColors.last().copy(alpha = 0.14f)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
    ) {
        if (values.isEmpty()) return@Canvas
        val gap = 4.dp.toPx()
        val totalGap = gap * (values.size - 1)
        val barWidth = ((size.width - totalGap) / values.size).coerceAtLeast(3f)

        values.forEachIndexed { idx, value ->
            val left = idx * (barWidth + gap)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(left, 0f),
                size = Size(barWidth, size.height),
                cornerRadius = CornerRadius(10f, 10f)
            )
            val barH = ((value / maxVal).toFloat() * size.height).coerceIn(0f, size.height)
            if (barH > 0f) {
                drawRoundRect(
                    brush = Brush.verticalGradient(barColors, startY = size.height - barH, endY = size.height),
                    topLeft = Offset(left, size.height - barH),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(10f, 10f)
                )
            }
        }
    }
}
