package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.BmiHelper
import com.example.data.BmiRecord
import com.example.data.DateUtils
import com.example.ui.components.BrandHeroBanner
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.SectionCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.BrandGreenBright
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary

@Composable
fun BmiScreen(
    defaultAge: Int?,
    records: List<BmiRecord>,
    onSaveBmi: (heightCm: Double, weightKg: Double, age: Int, sex: String) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onBack: () -> Unit
) {
    var heightText by remember { mutableStateOf("170") }
    var weightText by remember { mutableStateOf("68") }
    var ageText by remember { mutableStateOf(defaultAge?.toString() ?: "25") }
    var sex by remember { mutableStateOf("Prefer not to say") }
    var latestResult by remember { mutableStateOf<Pair<Double, String>?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(title = "BMI Calculator", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                BrandHeroBanner(
                    title = "BMI Calculator",
                    subtitle = "South Asian reference ranges & history tracking",
                    icon = Icons.Filled.MonitorWeight,
                    gradientColors = listOf(EmeraldDark, EmeraldPrimary, BrandGreenBright)
                )
            }
            item {
                SectionCard {
                    Text("Calculate & Save BMI", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = heightText,
                            onValueChange = { heightText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Height (cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = weightText,
                            onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Weight (kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it.filter { c -> c.isDigit() } },
                        label = { Text("Age (years)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Male", "Female", "Prefer not to say").forEach { option ->
                            FilterChip(
                                selected = sex == option,
                                onClick = { sex = option },
                                label = { Text(option, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    if (errorMsg != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val h = heightText.toDoubleOrNull()
                            val w = weightText.toDoubleOrNull()
                            val a = ageText.toIntOrNull()
                            if (h == null || h !in 40.0..280.0 || w == null || w !in 5.0..400.0 || a == null || a !in 1..120) {
                                errorMsg = "Enter valid height (40–280 cm), weight (5–400 kg), and age."
                            } else {
                                errorMsg = null
                                val bmi = BmiHelper.calculate(h, w)
                                val interp = BmiHelper.interpret(bmi, a)
                                latestResult = bmi to interp
                                onSaveBmi(h, w, a, sex)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("calculate_bmi_button")
                    ) {
                        Text("Calculate & Save")
                    }
                }
            }

            latestResult?.let { (bmi, interp) ->
                item {
                    SectionCard {
                        Text("Result: $bmi kg/m²", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Text(interp, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item {
                Text("Saved History", style = MaterialTheme.typography.titleLarge)
            }

            if (records.isEmpty()) {
                item {
                    SectionCard {
                        EmptyStateBox(
                            icon = Icons.Filled.MonitorWeight,
                            title = "No BMI records yet",
                            subtitle = "Save a calculation above to track changes over time."
                        )
                    }
                }
            } else {
                items(records, key = { it.id }) { rec ->
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("BMI ${rec.bmiValue} • ${rec.weightKg} kg / ${rec.heightCm} cm", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Age ${rec.age} • ${DateUtils.formatTimestamp(rec.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(rec.interpretation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteRecord(rec.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete record", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}
