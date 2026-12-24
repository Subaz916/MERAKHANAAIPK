package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.PakistanCities
import com.example.data.PrayerTimesService
import com.example.data.RamadanSchedule
import com.example.data.UiState
import com.example.notifications.ReminderScheduler
import com.example.ui.components.SectionCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.TealHero

@Composable
fun RamadanScreen(
    ramadanEnabled: Boolean,
    initialCity: String,
    initialMethod: Int,
    scheduleState: UiState<RamadanSchedule>?,
    onToggleRamadan: (Boolean) -> Unit,
    onFetchSchedule: (String, Int) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedCity by remember { mutableStateOf(initialCity.ifBlank { "Lahore" }) }
    var selectedMethod by remember { mutableIntStateOf(initialMethod) }
    var sehriAlarmOn by remember { mutableStateOf(false) }
    var iftarAlarmOn by remember { mutableStateOf(false) }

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

    LaunchedEffect(selectedCity, selectedMethod) {
        onFetchSchedule(selectedCity, selectedMethod)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(title = "Ramadan Mode", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(162.dp)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ramadan_banner),
                        contentDescription = "Ramadan twilight illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF0A2E2B).copy(alpha = 0.92f), Color(0xFF0F766E).copy(alpha = 0.35f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("RAMADAN KAREEM", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = GoldAccent)
                        Spacer(Modifier.height(4.dp))
                        Text("Live Sehri & Iftar", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Real prayer timings + daily push notification\nalarms for your city in Pakistan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            item {
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Ramadan Diary Mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Switches home & diary slots to Sehri & Iftar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = ramadanEnabled, onCheckedChange = onToggleRamadan)
                    }
                }
            }

            item {
                SectionCard {
                    Text("City & Calculation Method", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PakistanCities.list.forEach { city ->
                            FilterChip(
                                selected = selectedCity == city,
                                onClick = { selectedCity = city },
                                label = { Text(city) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PrayerTimesService.methods.forEach { (id, label) ->
                            FilterChip(
                                selected = selectedMethod == id,
                                onClick = { selectedMethod = id },
                                label = { Text(label.substringBefore(","), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }

            // Live Schedule + Push Notification Alarm Toggles
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = TealHero,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = GoldAccent)
                            Spacer(Modifier.width(8.dp))
                            Text("Today's Timings & Push Alarms", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Spacer(Modifier.height(12.dp))
                        when (scheduleState) {
                            null, is UiState.Loading -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(color = GoldAccent, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Text("Fetching live timings from Aladhan API...", style = MaterialTheme.typography.bodySmall, color = Color.White)
                                }
                            }
                            is UiState.Error -> {
                                Text("Could not load prayer times: ${scheduleState.message}", color = GoldSoft, style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = { onFetchSchedule(selectedCity, selectedMethod) },
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF1F1600))
                                ) { Text("Retry") }
                            }
                            is UiState.Success -> {
                                val s = scheduleState.data
                                val sehriHm = parseHourMinute(s.sehriEndsFajr, 4, 15)
                                val iftarHm = parseHourMinute(s.iftarTimeMaghrib, 18, 15)

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    RamadanAlarmCard(
                                        title = "SEHRI ENDS",
                                        time = s.sehriEndsFajr,
                                        enabled = sehriAlarmOn,
                                        onToggle = { enable ->
                                            if (enable && !notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                            sehriAlarmOn = enable
                                            ReminderScheduler.scheduleRamadanAlarm(
                                                context = context,
                                                type = "SEHRI",
                                                hour = sehriHm.first,
                                                minute = sehriHm.second,
                                                label = "Sehri Alarm • $selectedCity",
                                                enabled = enable
                                            )
                                            onNotify(if (enable) "Sehri push alarm set for ${s.sehriEndsFajr}" else "Sehri alarm turned off")
                                        },
                                        onAddClock = {
                                            ReminderScheduler.createClockAppAlarm(context, sehriHm.first, sehriHm.second, "Sehri - Mera Khana AI")
                                            onNotify("Opening Clock app for Sehri alarm")
                                        },
                                        modifier = Modifier.weight(1f),
                                        testTag = "ramadan_sehri_alarm_switch"
                                    )
                                    RamadanAlarmCard(
                                        title = "IFTAR TIME",
                                        time = s.iftarTimeMaghrib,
                                        enabled = iftarAlarmOn,
                                        onToggle = { enable ->
                                            if (enable && !notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                            iftarAlarmOn = enable
                                            ReminderScheduler.scheduleRamadanAlarm(
                                                context = context,
                                                type = "IFTAR",
                                                hour = iftarHm.first,
                                                minute = iftarHm.second,
                                                label = "Iftar Alarm • $selectedCity",
                                                enabled = enable
                                            )
                                            onNotify(if (enable) "Iftar push alarm set for ${s.iftarTimeMaghrib}" else "Iftar alarm turned off")
                                        },
                                        onAddClock = {
                                            ReminderScheduler.createClockAppAlarm(context, iftarHm.first, iftarHm.second, "Iftar - Mera Khana AI")
                                            onNotify("Opening Clock app for Iftar alarm")
                                        },
                                        modifier = Modifier.weight(1f),
                                        testTag = "ramadan_iftar_alarm_switch"
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    "Dhuhr ${s.dhuhr} • Asr ${s.asr} • Isha ${s.isha} • ${s.hijriDate}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.WbTwilight, contentDescription = null, tint = TealHero)
                        Spacer(Modifier.width(8.dp))
                        Text("Sehri & Iftar Nutrition Guide", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("• Sehri: Combine complex carbs (whole wheat roti, oats), protein (eggs, dahi, daal), and 2–3 glasses of water.", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    Text("• Iftar: Break fast gently with 1–2 dates and water, then add protein (chana chaat, grilled chicken) before fried items.", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    Text("• Hydration: Sip 8–10 glasses steadily between Iftar and Sehri instead of drinking all at once.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun RamadanAlarmCard(
    title: String,
    time: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onAddClock: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.14f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = GoldAccent)
            Text(time, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Push Alert", style = MaterialTheme.typography.labelSmall, color = Color.White)
                Switch(
                    checked = enabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.testTag(testTag)
                )
            }
            OutlinedButton(
                onClick = onAddClock,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Filled.AlarmAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Clock", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

private fun parseHourMinute(raw: String, fallbackH: Int, fallbackM: Int): Pair<Int, Int> {
    val match = Regex("(\\d{1,2}):(\\d{2})").find(raw) ?: return fallbackH to fallbackM
    val h = match.groupValues[1].toIntOrNull()?.coerceIn(0, 23) ?: fallbackH
    val m = match.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: fallbackM
    return h to m
}
