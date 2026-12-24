package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.NutritionGoal
import com.example.data.OnboardingCalculator
import com.example.data.PakistanCities
import com.example.data.PlanStatus
import com.example.data.ReminderConfig
import com.example.data.ReminderType
import com.example.data.SubscriptionTier
import com.example.data.UserProfile
import com.example.ui.components.SectionCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.TagPill
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.RoseHero
import com.example.ui.theme.SlateHero
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.WaterBlue

@Composable
fun ProfileSettingsScreen(
    profile: UserProfile?,
    reminders: List<ReminderConfig>,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    onEditOnboarding: () -> Unit = {},
    onSaveProfile: (
        fullName: String,
        age: Int?,
        dietaryPreferences: String,
        foodPreferences: String,
        dailyCalorieTarget: Int,
        dailyProteinTargetG: Int,
        dailyCarbsTargetG: Int,
        dailyFatTargetG: Int,
        dailyWaterTargetMl: Int,
        city: String,
        prayerMethod: Int,
        ramadanModeEnabled: Boolean
    ) -> Unit,
    onSaveReminder: (ReminderConfig) -> Unit,
    onSubmitSupport: (String, String) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onBack: () -> Unit
) {
    val isDark = LocalAppDarkTheme.current
    val context = LocalContext.current
    var fullName by remember(profile?.fullName) { mutableStateOf(profile?.fullName ?: "") }
    var ageText by remember(profile?.age) { mutableStateOf(profile?.age?.toString() ?: "") }
    var diet by remember(profile?.dietaryPreferences) { mutableStateOf(profile?.dietaryPreferences ?: "Halal, Balanced Pakistani") }
    var foodPref by remember(profile?.foodPreferences) { mutableStateOf(profile?.foodPreferences ?: "") }
    var calTarget by remember(profile?.dailyCalorieTarget) { mutableStateOf((profile?.dailyCalorieTarget ?: 2000).toString()) }
    var protTarget by remember(profile?.dailyProteinTargetG) { mutableStateOf((profile?.dailyProteinTargetG ?: 90).toString()) }
    var carbTarget by remember(profile?.dailyCarbsTargetG) { mutableStateOf((profile?.dailyCarbsTargetG ?: 240).toString()) }
    var fatTarget by remember(profile?.dailyFatTargetG) { mutableStateOf((profile?.dailyFatTargetG ?: 65).toString()) }
    var waterTarget by remember(profile?.dailyWaterTargetMl) { mutableStateOf((profile?.dailyWaterTargetMl ?: 2500).toString()) }
    var city by remember(profile?.city) { mutableStateOf(profile?.city ?: "Lahore") }
    var ramadan by remember(profile?.ramadanModeEnabled) { mutableStateOf(profile?.ramadanModeEnabled ?: false) }

    var supportSubject by remember { mutableStateOf("") }
    var supportMsg by remember { mutableStateOf("") }
    var showDeleteDialog by remember { mutableStateOf(false) }

    var notifGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { notifGranted = it }

    val initials = remember(profile?.fullName) {
        profile?.fullName?.trim()?.split(" ")
            ?.filter { it.isNotBlank() }
            ?.take(2)
            ?.joinToString("") { it.first().uppercase() }
            ?.ifBlank { "MK" } ?: "MK"
    }

    val goalLabel = NutritionGoal.fromRaw(profile?.goal).displayName
    val occupationLabel = profile?.occupation?.ifBlank { "Student" } ?: "Student"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(title = "Profile & Account", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Curved Emerald & Slate Profile Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(10.dp, RoundedCornerShape(30.dp), ambientColor = EmeraldDark.copy(alpha = 0.25f))
                        .clip(RoundedCornerShape(30.dp))
                        .background(Brush.linearGradient(listOf(SlateHero, EmeraldDeep, EmeraldDark)))
                        .padding(20.dp)
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val curve = Path().apply {
                            moveTo(size.width * 0.35f, size.height)
                            quadraticTo(size.width * 0.65f, size.height * 0.4f, size.width, size.height * 0.72f)
                            lineTo(size.width, size.height)
                            close()
                        }
                        drawPath(curve, Color.White.copy(alpha = 0.08f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f))
                                .border(2.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(initials, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.fullName?.ifBlank { "Member" } ?: "Member",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = profile?.email ?: "Signed in with Google",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TagPill(
                                    text = PlanStatus.fromRaw(profile?.planStatus).displayName,
                                    containerColor = GoldSoft,
                                    contentColor = Color(0xFF92400E)
                                )
                                TagPill(
                                    text = goalLabel,
                                    containerColor = Color.White.copy(alpha = 0.22f),
                                    contentColor = Color.White
                                )
                                TagPill(
                                    text = occupationLabel,
                                    containerColor = Color.White.copy(alpha = 0.22f),
                                    contentColor = Color.White
                                )
                                TagPill(
                                    text = SubscriptionTier.fromRaw(profile?.subscriptionTier).displayName,
                                    containerColor = Color.White.copy(alpha = 0.22f),
                                    contentColor = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // 2. App Theme Selector Card (System Default / Light / Dark)
            item {
                SectionCard {
                    Text("App Appearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Default follows your phone's System theme.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = mode == themeMode
                            val icon = when (mode) {
                                ThemeMode.SYSTEM -> Icons.Default.SettingsBrightness
                                ThemeMode.LIGHT -> Icons.Default.LightMode
                                ThemeMode.DARK -> Icons.Default.DarkMode
                            }
                            Surface(
                                onClick = { onThemeModeChange(mode) },
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, if (selected) EmeraldPrimary else MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_mode_${mode.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        icon,
                                        contentDescription = mode.label,
                                        tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        mode.label,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        mode.subtitle,
                                        fontSize = 10.sp,
                                        color = if (selected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Body & Daily Routine Summary Card with One-Tap Edit Wizard Button
            item {
                SectionCard(
                    containerColor = if (isDark) Color(0xFF13261A) else EmeraldLight.copy(alpha = 0.65f),
                    borderColor = EmeraldPrimary.copy(alpha = 0.35f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Body & Daily Routine", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            Text(
                                "Height ${profile?.heightCm?.toInt() ?: "--"} cm • Weight ${profile?.weightKg?.toInt() ?: "--"} kg • ${profile?.gender ?: "--"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = onEditOnboarding,
                            shape = RoundedCornerShape(100.dp),
                            border = BorderStroke(1.dp, EmeraldPrimary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("edit_routine_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp), tint = EmeraldPrimary)
                            Spacer(Modifier.width(4.dp))
                            Text("Edit", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RoutineMiniChip("Wake", OnboardingCalculator.formatTime12h(profile?.wakeHour ?: 7, profile?.wakeMinute ?: 0), Modifier.weight(1f))
                        RoutineMiniChip("Breakfast", OnboardingCalculator.formatTime12h(profile?.breakfastHour ?: 8, profile?.breakfastMinute ?: 30), Modifier.weight(1f))
                        RoutineMiniChip("Lunch", OnboardingCalculator.formatTime12h(profile?.lunchHour ?: 13, profile?.lunchMinute ?: 30), Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RoutineMiniChip("Dinner", OnboardingCalculator.formatTime12h(profile?.dinnerHour ?: 20, profile?.dinnerMinute ?: 0), Modifier.weight(1f))
                        RoutineMiniChip("Sleep", OnboardingCalculator.formatTime12h(profile?.sleepHour ?: 23, profile?.sleepMinute ?: 0), Modifier.weight(1f))
                        RoutineMiniChip("Alarms", "Auto ON", Modifier.weight(1f), accent = WaterBlue)
                    }
                }
            }

            item {
                SectionCard {
                    Text("Personal Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it.filter { c -> c.isDigit() } },
                        label = { Text("Age (optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = diet, onValueChange = { diet = it }, label = { Text("Dietary Preferences") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = foodPref, onValueChange = { foodPref = it }, label = { Text("Favorite Foods / Allergies") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Text("City (for Ramadan Prayer Times)", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PakistanCities.list.forEach { c ->
                            FilterChip(selected = city == c, onClick = { city = c }, label = { Text(c) })
                        }
                    }
                }
            }

            item {
                SectionCard {
                    Text("Daily Nutrition Targets", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = calTarget,
                            onValueChange = { calTarget = it.filter { c -> c.isDigit() } },
                            label = { Text("Calories") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = waterTarget,
                            onValueChange = { waterTarget = it.filter { c -> c.isDigit() } },
                            label = { Text("Water (mL)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = protTarget, onValueChange = { protTarget = it.filter { c -> c.isDigit() } }, label = { Text("Prot (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = carbTarget, onValueChange = { carbTarget = it.filter { c -> c.isDigit() } }, label = { Text("Carbs (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = fatTarget, onValueChange = { fatTarget = it.filter { c -> c.isDigit() } }, label = { Text("Fat (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Ramadan Mode", style = MaterialTheme.typography.titleSmall)
                        Switch(checked = ramadan, onCheckedChange = { ramadan = it })
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            onSaveProfile(
                                fullName, ageText.toIntOrNull(), diet, foodPref,
                                calTarget.toIntOrNull() ?: 2000,
                                protTarget.toIntOrNull() ?: 90,
                                carbTarget.toIntOrNull() ?: 240,
                                fatTarget.toIntOrNull() ?: 65,
                                waterTarget.toIntOrNull() ?: 2500,
                                city, profile?.prayerMethod ?: 1, ramadan
                            )
                        },
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_profile_button")
                    ) { Text("Save Profile & Targets", fontWeight = FontWeight.Bold) }
                }
            }

            item {
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Alarm, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                        Text("Meal & Ramadan Reminders", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(Modifier.height(6.dp))
                    ReminderType.entries.forEach { type ->
                        val cfg = reminders.firstOrNull { it.type == type.name }
                            ?: ReminderConfig(type = type.name, label = type.displayName, hour = type.defaultHour, minute = type.defaultMinute)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(type.displayName, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    OnboardingCalculator.formatTime12h(cfg.hour, cfg.minute),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = cfg.enabled,
                                onCheckedChange = { enable ->
                                    if (enable && !notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    onSaveReminder(cfg.copy(enabled = enable))
                                }
                            )
                        }
                    }
                }
            }

            item {
                SectionCard {
                    Text("Support & Feedback", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = supportSubject, onValueChange = { supportSubject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = supportMsg, onValueChange = { supportMsg = it }, label = { Text("Message") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            onSubmitSupport(supportSubject, supportMsg)
                            supportSubject = ""
                            supportMsg = ""
                        },
                        enabled = supportSubject.trim().length >= 2 && supportMsg.trim().length >= 5,
                        shape = RoundedCornerShape(100.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Send Support Request") }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(100.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
                    ) {
                        Icon(Icons.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sign Out", fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = { showDeleteDialog = true },
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoseHero, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("delete_account_button")
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Delete Account Permanently", fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Account?", fontWeight = FontWeight.Bold) },
            text = { Text("This will permanently remove your Mera Khana AI profile, diary, meal plans, and account. This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseHero, contentColor = Color.White)
                ) { Text("Delete Forever") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun RoutineMiniChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color = EmeraldPrimary
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp, color = accent, maxLines = 1)
        Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}
