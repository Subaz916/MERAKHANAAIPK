package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.DateUtils
import com.example.data.ReminderConfig
import com.example.data.ReminderType
import com.example.data.SmartAlarmItem
import com.example.data.WaterLog
import com.example.notifications.ReminderScheduler
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.SectionCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.TagPill
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.OceanHero
import com.example.ui.theme.WaterBlue
import com.example.ui.theme.WaterBlueSoft
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaterTrackerScreen(
    dailyTargetMl: Int,
    allLogs: List<WaterLog>,
    reminders: List<ReminderConfig>,
    smartAlarms: List<SmartAlarmItem>,
    smartAlarmsSummary: String?,
    smartAlarmsBusy: Boolean,
    smartAlarmsError: String?,
    onGenerateSmartAlarms: () -> Unit,
    onAddWater: (Int, String) -> Unit,
    onDeleteLog: (String) -> Unit,
    onSaveReminder: (ReminderConfig) -> Unit,
    onQueueClockAlarms: (List<SmartAlarmItem>) -> Unit = {},
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val todayKey = DateUtils.todayKey()
    val todayLogs = allLogs.filter { it.dateKey == todayKey }
    val consumedMl = todayLogs.sumOf { it.amountMl }
    val remainingMl = (dailyTargetMl - consumedMl).coerceAtLeast(0)
    val progress = (consumedMl.toFloat() / dailyTargetMl.coerceAtLeast(1)).coerceIn(0f, 1f)

    var showCustomDialog by remember { mutableStateOf(false) }
    var showTimePickerDialog by remember { mutableStateOf(false) }

    val waterReminder = reminders.firstOrNull { it.type == ReminderType.WATER.name }
        ?: ReminderConfig(type = ReminderType.WATER.name, label = "Water Alarm", hour = 9, minute = 0, frequencyHours = 2)

    var alarmHour by remember(waterReminder.hour) { mutableIntStateOf(waterReminder.hour) }
    var alarmMinute by remember(waterReminder.minute) { mutableIntStateOf(waterReminder.minute) }

    var notifPermissionGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> notifPermissionGranted = granted }

    val exactAlarmAllowed = remember { ReminderScheduler.canScheduleExactAlarms(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(title = "Water & Smart Alarms", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Ocean Blue Hydration Hero Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(Brush.linearGradient(listOf(OceanHero, WaterBlue)))
                        .padding(20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(modifier = Modifier.size(154.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.size(154.dp)) {
                                val stroke = 13.dp.toPx()
                                val inset = stroke / 2f
                                val arc = Size(size.width - stroke, size.height - stroke)
                                drawArc(
                                    color = Color.White.copy(alpha = 0.25f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arc,
                                    style = Stroke(stroke, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = Color.White,
                                    startAngle = -90f,
                                    sweepAngle = 360f * progress,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arc,
                                    style = Stroke(stroke, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$consumedMl", style = MaterialTheme.typography.displaySmall, color = Color.White, fontWeight = FontWeight.Bold)
                                Text("of $dailyTargetMl mL", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                                Text(
                                    if (remainingMl == 0) "Goal reached!" else "$remainingMl mL left",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldSoft
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onAddWater(250, "1 Glass (250 mL)") },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = OceanHero),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("water_add_glass")
                            ) { Text("+1 Glass", fontWeight = FontWeight.Bold) }
                            Button(
                                onClick = { onAddWater(500, "500 mL") },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.22f), contentColor = Color.White),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("water_add_500")
                            ) { Text("+500 mL") }
                            Button(
                                onClick = { onAddWater(1000, "1 Liter") },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.22f), contentColor = Color.White),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("water_add_1l")
                            ) { Text("+1 L") }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { showCustomDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("water_add_custom")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Custom Amount")
                        }
                    }
                }
            }

            // 2. AI Smart Water & Missed-Meal One-Tap Alarm Schedule
            item {
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(GoldSoft, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color(0xFFB45309))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("AI Smart Water & Meal Alarms", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Auto-picks your daily times and alerts you only if you haven't logged a meal yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onGenerateSmartAlarms,
                        enabled = !smartAlarmsBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = OceanHero, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_smart_alarms_button")
                    ) {
                        if (smartAlarmsBusy) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Generating Schedule...")
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Generate Smart Schedule")
                        }
                    }

                    smartAlarmsError?.let { err ->
                        Spacer(Modifier.height(8.dp))
                        Text(err, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }

                    if (!smartAlarmsSummary.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Surface(shape = RoundedCornerShape(12.dp), color = WaterBlueSoft, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                smartAlarmsSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF0C4A6E),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (smartAlarms.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        smartAlarms.forEach { item ->
                            val isWater = item.type == "WATER"
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isWater) WaterBlueSoft.copy(alpha = 0.65f) else GoldSoft.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(
                                            imageVector = if (isWater) Icons.Filled.WaterDrop else Icons.Filled.Restaurant,
                                            contentDescription = null,
                                            tint = if (isWater) WaterBlue else Color(0xFFB45309),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(item.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                            Text(item.reason, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    TagPill(
                                        text = formatTime12h(item.hour, item.minute),
                                        containerColor = Color.White,
                                        contentColor = if (isWater) OceanHero else Color(0xFF92400E)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (!notifPermissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                ReminderScheduler.scheduleSmartAlarmSchedule(context, smartAlarms)
                                onQueueClockAlarms(smartAlarms)
                                onNotify("Scheduled ${smartAlarms.size} alarms. Adding to Clock app one every 10s.")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF1F1600)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("start_all_smart_alarms_button")
                        ) {
                            Icon(Icons.Filled.AlarmAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Start All Alarms & Add to Clock", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 3. Single Manual Mobile Clock Alarm Card
            item {
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AlarmAdd, contentDescription = null, tint = WaterBlue)
                        Spacer(Modifier.width(10.dp))
                        Text("Custom Single Clock Alarm", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = WaterBlueSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(formatTime12h(alarmHour, alarmMinute), style = MaterialTheme.typography.headlineSmall, color = OceanHero, fontWeight = FontWeight.Bold)
                            TextButton(onClick = { showTimePickerDialog = true }, modifier = Modifier.testTag("pick_alarm_time_button")) {
                                Text("Change Time")
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val ok = ReminderScheduler.createClockAppAlarm(context, alarmHour, alarmMinute, "Drink Water - Mera Khana AI")
                                onSaveReminder(waterReminder.copy(hour = alarmHour, minute = alarmMinute))
                                onNotify(if (ok) "Opening Clock app..." else "No Clock app found.")
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("create_mobile_clock_alarm_button")
                        ) { Text("Set Alarm") }
                        OutlinedButton(
                            onClick = {
                                if (!ReminderScheduler.openClockAlarms(context)) onNotify("Could not open Clock app.")
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("My Alarms")
                        }
                    }
                }
            }

            // 4. Repeating Background Water Alarm
            item {
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Repeating Water Alarm", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Every ${waterReminder.frequencyHours}h • Sound & snooze", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = waterReminder.enabled,
                            onCheckedChange = { enable ->
                                if (enable && !notifPermissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                onSaveReminder(waterReminder.copy(enabled = enable, hour = alarmHour, minute = alarmMinute))
                            },
                            modifier = Modifier.testTag("toggle_repeating_water_alarm")
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 3, 4).forEach { hrs ->
                            FilterChip(
                                selected = waterReminder.frequencyHours == hrs,
                                onClick = { onSaveReminder(waterReminder.copy(frequencyHours = hrs, hour = alarmHour, minute = alarmMinute)) },
                                label = { Text("Every ${hrs}h") }
                            )
                        }
                    }
                    if (!exactAlarmAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Spacer(Modifier.height(8.dp))
                        Surface(shape = RoundedCornerShape(12.dp), color = GoldSoft, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Allow exact alarms for on-time ringing", style = MaterialTheme.typography.labelSmall, color = Color(0xFF92400E), modifier = Modifier.weight(1f))
                                TextButton(onClick = { ReminderScheduler.openExactAlarmSettings(context) }) { Text("Allow") }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    FilledTonalButton(
                        onClick = {
                            if (!notifPermissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                ReminderScheduler.triggerTestAlarm(context)
                                onNotify("Test water alarm sent!")
                            }
                        },
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = WaterBlueSoft, contentColor = OceanHero),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("test_water_alarm_button")
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Test Alarm Now")
                    }
                }
            }

            // 5. Today's Water Log
            item { Text("Today's Log", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            if (todayLogs.isEmpty()) {
                item {
                    SectionCard {
                        EmptyStateBox(Icons.Filled.WaterDrop, "No water logged yet", "Tap +1 Glass above to start tracking your hydration.")
                    }
                }
            } else {
                items(todayLogs, key = { it.id }) { log ->
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = WaterBlue)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(log.unitLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("${log.amountMl} mL • ${DateUtils.formatTimestamp(log.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            IconButton(onClick = { onDeleteLog(log.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete log", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTimePickerDialog) {
        val state = rememberTimePickerState(initialHour = alarmHour, initialMinute = alarmMinute, is24Hour = false)
        AlertDialog(
            onDismissRequest = { showTimePickerDialog = false },
            title = { Text("Pick Water Alarm Time") },
            text = { TimePicker(state = state) },
            confirmButton = {
                Button(onClick = {
                    alarmHour = state.hour
                    alarmMinute = state.minute
                    showTimePickerDialog = false
                    onSaveReminder(waterReminder.copy(hour = alarmHour, minute = alarmMinute))
                }) { Text("Set Time") }
            },
            dismissButton = { TextButton(onClick = { showTimePickerDialog = false }) { Text("Cancel") } }
        )
    }

    if (showCustomDialog) {
        var amountText by remember { mutableStateOf("250") }
        var selectedUnit by remember { mutableStateOf("mL") }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text("Add Custom Water") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("mL", "Liters", "Glasses").forEach { unit ->
                            FilterChip(selected = selectedUnit == unit, onClick = { selectedUnit = unit }, label = { Text(unit) })
                        }
                    }
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Quantity ($selectedUnit)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val value = amountText.toDoubleOrNull() ?: 0.0
                    val ml = when (selectedUnit) {
                        "Liters" -> (value * 1000).toInt()
                        "Glasses" -> (value * 250).toInt()
                        else -> value.toInt()
                    }.coerceIn(10, 5000)
                    onAddWater(ml, "$amountText $selectedUnit")
                    showCustomDialog = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showCustomDialog = false }) { Text("Cancel") } }
        )
    }
}

private fun formatTime12h(hour24: Int, minute: Int): String {
    val amPm = if (hour24 < 12) "AM" else "PM"
    val h12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return String.format(Locale.getDefault(), "%d:%02d %s", h12, minute, amPm)
}
