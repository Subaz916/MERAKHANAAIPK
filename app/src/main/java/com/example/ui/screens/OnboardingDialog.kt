package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DinnerDining
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.FreeBreakfast
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LunchDining
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.CalculatedTargets
import com.example.data.NutritionGoal
import com.example.data.OccupationType
import com.example.data.OnboardingCalculator
import com.example.data.UserProfile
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
import com.example.ui.theme.MacroProtein
import com.example.ui.theme.MacroProteinSoft
import com.example.ui.theme.WaterBlue
import com.example.ui.theme.WaterBlueSoft

@Composable
fun OnboardingDialog(
    initialProfile: UserProfile,
    isEditing: Boolean = false,
    onDismiss: () -> Unit,
    onComplete: (
        heightCm: Double,
        weightKg: Double,
        age: Int,
        gender: String,
        goal: NutritionGoal,
        occupation: OccupationType,
        wakeHour: Int,
        wakeMinute: Int,
        sleepHour: Int,
        sleepMinute: Int,
        breakfastHour: Int,
        breakfastMinute: Int,
        lunchHour: Int,
        lunchMinute: Int,
        dinnerHour: Int,
        dinnerMinute: Int,
        targets: CalculatedTargets,
        addToClockApp: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalAppDarkTheme.current

    var step by remember { mutableIntStateOf(0) } // 0: Body, 1: Goal & Work, 2: Routine & Alarms

    var heightText by remember { mutableStateOf((initialProfile.heightCm ?: 170.0).let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }) }
    var weightText by remember { mutableStateOf((initialProfile.weightKg ?: 70.0).let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }) }
    var ageText by remember { mutableStateOf((initialProfile.age ?: 24).toString()) }
    var gender by remember { mutableStateOf(initialProfile.gender.ifBlank { "Male" }) }

    var goal by remember { mutableStateOf(NutritionGoal.fromRaw(initialProfile.goal)) }
    var occupation by remember { mutableStateOf(OccupationType.fromDisplay(initialProfile.occupation)) }

    var wakeHour by remember { mutableIntStateOf(initialProfile.wakeHour) }
    var wakeMinute by remember { mutableIntStateOf(initialProfile.wakeMinute) }
    var sleepHour by remember { mutableIntStateOf(initialProfile.sleepHour) }
    var sleepMinute by remember { mutableIntStateOf(initialProfile.sleepMinute) }
    var breakfastHour by remember { mutableIntStateOf(initialProfile.breakfastHour) }
    var breakfastMinute by remember { mutableIntStateOf(initialProfile.breakfastMinute) }
    var lunchHour by remember { mutableIntStateOf(initialProfile.lunchHour) }
    var lunchMinute by remember { mutableIntStateOf(initialProfile.lunchMinute) }
    var dinnerHour by remember { mutableIntStateOf(initialProfile.dinnerHour) }
    var dinnerMinute by remember { mutableIntStateOf(initialProfile.dinnerMinute) }
    var addToClockApp by remember { mutableStateOf(true) }

    val parsedHeight = heightText.toDoubleOrNull()?.coerceIn(100.0, 250.0) ?: 170.0
    val parsedWeight = weightText.toDoubleOrNull()?.coerceIn(25.0, 250.0) ?: 70.0
    val parsedAge = ageText.toIntOrNull()?.coerceIn(10, 100) ?: 24

    val liveTargets = remember(parsedHeight, parsedWeight, parsedAge, gender, goal, occupation, wakeHour, sleepHour) {
        OnboardingCalculator.calculateTargets(
            heightCm = parsedHeight,
            weightKg = parsedWeight,
            age = parsedAge,
            gender = gender,
            goal = goal,
            occupation = occupation,
            wakeHour = wakeHour,
            sleepHour = sleepHour
        )
    }

    val finishAction = {
        onComplete(
            parsedHeight,
            parsedWeight,
            parsedAge,
            gender,
            goal,
            occupation,
            wakeHour,
            wakeMinute,
            sleepHour,
            sleepMinute,
            breakfastHour,
            breakfastMinute,
            lunchHour,
            lunchMinute,
            dinnerHour,
            dinnerMinute,
            liveTargets,
            addToClockApp
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        finishAction()
    }

    fun submitWithPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            finishAction()
        }
    }

    fun openTimePicker(hour: Int, minute: Int, onPicked: (Int, Int) -> Unit) {
        TimePickerDialog(context, { _, h, m -> onPicked(h, m) }, hour, minute, false).show()
    }

    val firstName = initialProfile.fullName.trim().split(" ").firstOrNull()?.ifBlank { "Friend" } ?: "Friend"

    Dialog(
        onDismissRequest = { if (isEditing) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = isEditing,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Lush Curved Emerald Hero Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                        .background(
                            Brush.linearGradient(
                                if (isDark) listOf(Color(0xFF0A4A22), Color(0xFF062E16), Color(0xFF0F5E32))
                                else listOf(EmeraldDeep, EmeraldPrimary, BrandGreenBright)
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    Column {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(100.dp)
                                ) {
                                    Text(
                                        text = "Step ${step + 1} of 3",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                                Text(
                                    text = if (isEditing) "Update Setup" else "Welcome, $firstName!",
                                    color = Color.White.copy(alpha = 0.92f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (isEditing) {
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.testTag("onboarding_close_button")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Close setup", tint = Color.White)
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = when (step) {
                                0 -> "Tell us about your body"
                                1 -> "Your goal & lifestyle"
                                else -> "Your daily routine"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = when (step) {
                                0 -> "We personalize your daily calories, protein & water goals automatically."
                                1 -> "Choose why you joined Mera Khana AI and what your day looks like."
                                else -> "Set your wake, sleep & meal times for automatic smart alarms."
                            },
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                        Spacer(Modifier.height(14.dp))
                        // Step Progress Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            repeat(3) { idx ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(if (idx <= step) Color.White else Color.White.copy(alpha = 0.28f))
                                )
                            }
                        }
                    }
                }

                // Step Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            if (targetState > initialState) {
                                (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut())
                            } else {
                                (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { it / 3 } + fadeOut())
                            }
                        },
                        label = "onboarding_step"
                    ) { currentStep ->
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            when (currentStep) {
                                0 -> BodyStepContent(
                                    heightText = heightText,
                                    onHeightChange = { heightText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                                    weightText = weightText,
                                    onWeightChange = { weightText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                                    ageText = ageText,
                                    onAgeChange = { ageText = it.filter { ch -> ch.isDigit() }.take(3) },
                                    gender = gender,
                                    onGenderChange = { gender = it }
                                )

                                1 -> GoalOccupationStepContent(
                                    selectedGoal = goal,
                                    onGoalSelected = { goal = it },
                                    selectedOccupation = occupation,
                                    onOccupationSelected = { occupation = it }
                                )

                                else -> RoutineStepContent(
                                    wakeHour = wakeHour, wakeMinute = wakeMinute,
                                    onPickWake = { openTimePicker(wakeHour, wakeMinute) { h, m -> wakeHour = h; wakeMinute = m } },
                                    sleepHour = sleepHour, sleepMinute = sleepMinute,
                                    onPickSleep = { openTimePicker(sleepHour, sleepMinute) { h, m -> sleepHour = h; sleepMinute = m } },
                                    breakfastHour = breakfastHour, breakfastMinute = breakfastMinute,
                                    onPickBreakfast = { openTimePicker(breakfastHour, breakfastMinute) { h, m -> breakfastHour = h; breakfastMinute = m } },
                                    lunchHour = lunchHour, lunchMinute = lunchMinute,
                                    onPickLunch = { openTimePicker(lunchHour, lunchMinute) { h, m -> lunchHour = h; lunchMinute = m } },
                                    dinnerHour = dinnerHour, dinnerMinute = dinnerMinute,
                                    onPickDinner = { openTimePicker(dinnerHour, dinnerMinute) { h, m -> dinnerHour = h; dinnerMinute = m } },
                                    addToClockApp = addToClockApp,
                                    onAddToClockChange = { addToClockApp = it },
                                    isEditing = isEditing,
                                    targets = liveTargets
                                )
                            }
                        }
                    }

                    // Live Auto-Calculated Preview Card
                    LiveTargetsPreviewCard(targets = liveTargets)
                    Spacer(Modifier.height(10.dp))
                }

                // Bottom Action Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (step > 0) {
                            OutlinedButton(
                                onClick = { step -= 1 },
                                shape = RoundedCornerShape(100.dp),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("onboarding_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Back", fontWeight = FontWeight.Bold)
                            }
                        }
                        Button(
                            onClick = {
                                if (step < 2) step += 1 else submitWithPermission()
                            },
                            shape = RoundedCornerShape(100.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag(if (step < 2) "onboarding_next_button" else "onboarding_finish_button")
                        ) {
                            if (step < 2) {
                                Text("Continue", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            } else {
                                Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Save & Set Smart Alarms", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BodyStepContent(
    heightText: String,
    onHeightChange: (String) -> Unit,
    weightText: String,
    onWeightChange: (String) -> Unit,
    ageText: String,
    onAgeChange: (String) -> Unit,
    gender: String,
    onGenderChange: (String) -> Unit
) {
    val isDark = LocalAppDarkTheme.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Gender",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf("Male", "Female", "Other").forEach { option ->
                    val selected = gender.equals(option, ignoreCase = true)
                    Surface(
                        onClick = { onGenderChange(option) },
                        shape = RoundedCornerShape(100.dp),
                        color = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (selected) EmeraldPrimary else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("gender_chip_${option.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = option,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = heightText,
                    onValueChange = onHeightChange,
                    label = { Text("Height (cm)") },
                    placeholder = { Text("170") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("onboarding_height_input")
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = onWeightChange,
                    label = { Text("Weight (kg)") },
                    placeholder = { Text("70") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("onboarding_weight_input")
                )
            }

            OutlinedTextField(
                value = ageText,
                onValueChange = onAgeChange,
                label = { Text("Age (years)") },
                placeholder = { Text("24") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = EmeraldPrimary) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_age_input")
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isDark) Color(0xFF143521) else EmeraldLight
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Tip: 5'7\" ≈ 170 cm • 5'10\" ≈ 178 cm • 5'3\" ≈ 160 cm",
                        fontSize = 12.sp,
                        color = if (isDark) Color(0xFFBBF7D0) else EmeraldDark
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalOccupationStepContent(
    selectedGoal: NutritionGoal,
    onGoalSelected: (NutritionGoal) -> Unit,
    selectedOccupation: OccupationType,
    onOccupationSelected: (OccupationType) -> Unit
) {
    val isDark = LocalAppDarkTheme.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Why are you joining Mera Khana AI?",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            NutritionGoal.entries.forEach { item ->
                val selected = item == selectedGoal
                val icon = when (item) {
                    NutritionGoal.LOSE_WEIGHT -> Icons.Default.TrendingDown
                    NutritionGoal.MAINTAIN -> Icons.Default.Check
                    NutritionGoal.GAIN_WEIGHT -> Icons.Default.TrendingUp
                    NutritionGoal.MUSCLE_GAIN -> Icons.Default.FitnessCenter
                }
                val accent = when (item) {
                    NutritionGoal.LOSE_WEIGHT -> Color(0xFFEC3D5E)
                    NutritionGoal.MAINTAIN -> EmeraldPrimary
                    NutritionGoal.GAIN_WEIGHT -> MacroCarbs
                    NutritionGoal.MUSCLE_GAIN -> Color(0xFF7B2FF7)
                }
                Surface(
                    onClick = { onGoalSelected(item) },
                    shape = RoundedCornerShape(18.dp),
                    color = if (selected) accent.copy(alpha = if (isDark) 0.22f else 0.12f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_option_${item.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.displayName, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                            Text(item.subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "What do you do?",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OccupationType.entries.forEach { occ ->
                    val selected = occ == selectedOccupation
                    val icon: ImageVector = when (occ) {
                        OccupationType.STUDENT -> Icons.Default.School
                        OccupationType.OFFICE_WORKER -> Icons.Default.Work
                        OccupationType.BUSINESS_OWNER -> Icons.Default.BusinessCenter
                        OccupationType.HOMEMAKER -> Icons.Default.Home
                        OccupationType.ATHLETE -> Icons.Default.DirectionsRun
                        OccupationType.OTHER -> Icons.Default.Person
                    }
                    Surface(
                        onClick = { onOccupationSelected(occ) },
                        shape = RoundedCornerShape(100.dp),
                        color = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (selected) EmeraldPrimary else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("occupation_chip_${occ.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                icon,
                                contentDescription = null,
                                tint = if (selected) Color.White else EmeraldPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                occ.displayName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutineStepContent(
    wakeHour: Int, wakeMinute: Int, onPickWake: () -> Unit,
    sleepHour: Int, sleepMinute: Int, onPickSleep: () -> Unit,
    breakfastHour: Int, breakfastMinute: Int, onPickBreakfast: () -> Unit,
    lunchHour: Int, lunchMinute: Int, onPickLunch: () -> Unit,
    dinnerHour: Int, dinnerMinute: Int, onPickDinner: () -> Unit,
    addToClockApp: Boolean,
    onAddToClockChange: (Boolean) -> Unit,
    isEditing: Boolean,
    targets: CalculatedTargets
) {
    val isDark = LocalAppDarkTheme.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Tap any time to adjust your routine",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            RoutineTimeRow("Wake Up Time", wakeHour, wakeMinute, Icons.Default.WbSunny, Color(0xFFF59E0B), onPickWake)
            RoutineTimeRow("Breakfast Time", breakfastHour, breakfastMinute, Icons.Default.FreeBreakfast, EmeraldPrimary, onPickBreakfast)
            RoutineTimeRow("Lunch Time", lunchHour, lunchMinute, Icons.Default.LunchDining, Color(0xFF0EA5E9), onPickLunch)
            RoutineTimeRow("Dinner Time", dinnerHour, dinnerMinute, Icons.Default.DinnerDining, Color(0xFFEC3D5E), onPickDinner)
            RoutineTimeRow("Sleep Time", sleepHour, sleepMinute, Icons.Default.Bedtime, Color(0xFF7B2FF7), onPickSleep)
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isDark) Color(0xFF0E2F44) else WaterBlueSoft,
        border = BorderStroke(1.dp, if (isDark) Color(0xFF1D4ED8).copy(alpha = 0.4f) else WaterBlue.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(WaterBlue.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Alarm, contentDescription = null, tint = WaterBlue, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (isEditing) "Clock App Alarms (New Accounts Only)"
                    else "Save All Alarms to Phone Clock App",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    if (isEditing) "In-app background alarms will update. Bulk Clock sync only runs on new account setup."
                    else "Adds meal + water alarms one by one (10s wait after each) so every alarm saves safely.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!isEditing) {
                Switch(
                    checked = addToClockApp,
                    onCheckedChange = onAddToClockChange,
                    colors = SwitchDefaults.colors(checkedTrackColor = WaterBlue)
                )
            }
        }
    }
}

@Composable
private fun RoutineTimeRow(
    label: String,
    hour: Int,
    minute: Int,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
                Text(label, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
            }
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
            ) {
                Text(
                    text = OnboardingCalculator.formatTime12h(hour, minute),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun LiveTargetsPreviewCard(targets: CalculatedTargets) {
    val isDark = LocalAppDarkTheme.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (isDark) Color(0xFF13261A) else EmeraldLight.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(18.dp))
                    Text(
                        "Your Auto Daily Plan",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = if (isDark) Color(0xFFDCFCE7) else EmeraldDeep
                    )
                }
                Text(
                    "${targets.calories} kcal / day",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = EmeraldPrimary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniTargetPill("Protein", "${targets.proteinG}g", MacroProtein, if (isDark) Color(0xFF12301C) else MacroProteinSoft, Modifier.weight(1f))
                MiniTargetPill("Carbs", "${targets.carbsG}g", MacroCarbs, if (isDark) Color(0xFF332610) else MacroCarbsSoft, Modifier.weight(1f))
                MiniTargetPill("Fat", "${targets.fatG}g", MacroFat, if (isDark) Color(0xFF35181C) else MacroFatSoft, Modifier.weight(1f))
                MiniTargetPill("Water", "${"%.1f".format(targets.waterMl / 1000.0)}L", WaterBlue, if (isDark) Color(0xFF0E293D) else WaterBlueSoft, Modifier.weight(1f))
            }
            Text(
                "7 Days Meal Creator stays manual so you can create plans anytime.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniTargetPill(
    label: String,
    value: String,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = accent, maxLines = 1)
        Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}
