package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.DateUtils
import com.example.data.ReminderConfig
import com.example.data.SmartAlarmItem
import java.util.Calendar
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive

const val REMINDER_CHANNEL_ID = "mera_khana_reminders"
const val WATER_ALARM_CHANNEL_ID = "mera_khana_water_alarm_v2"
const val RAMADAN_ALARM_CHANNEL_ID = "mera_khana_ramadan_alarm_v1"

private const val ACTION_SNOOZE_WATER = "com.example.ACTION_SNOOZE_WATER_ALARM"
private const val ACTION_DISMISS_WATER = "com.example.ACTION_DISMISS_WATER_ALARM"
private const val WATER_NOTIFICATION_ID = 4401
private const val PREFS_MEAL_LOG = "mera_khana_meal_log_prefs"

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action

        if (action == ACTION_DISMISS_WATER) {
            NotificationManagerCompat.from(context).cancel(WATER_NOTIFICATION_ID)
            return
        }

        if (action == ACTION_SNOOZE_WATER) {
            NotificationManagerCompat.from(context).cancel(WATER_NOTIFICATION_ID)
            ReminderScheduler.scheduleSnoozeAlarm(context, minutes = 15)
            return
        }

        val type = intent.getStringExtra("type") ?: "WATER"
        val label = intent.getStringExtra("label") ?: "Drink Water Reminder"
        val message = intent.getStringExtra("message") ?: "Time to drink a fresh glass of water!"
        val isWaterAlarm = type == "WATER" || intent.getBooleanExtra("is_water_alarm", false)
        val isRamadanAlarm = type == "SEHRI" || type == "IFTAR"
        val isMealCheck = type in setOf("BREAKFAST", "LUNCH", "DINNER")
        val isSmartSchedule = intent.getBooleanExtra("is_smart_schedule", false)
        val quietStart = intent.getIntExtra("quiet_start", 22)
        val quietEnd = intent.getIntExtra("quiet_end", 7)
        val isTest = intent.getBooleanExtra("is_test", false)
        val freqHours = intent.getIntExtra("freq_hours", 2)

        // Reschedule repeating occurrences
        if (!isTest) {
            if (isSmartSchedule) {
                val h = intent.getIntExtra("alarm_hour", 9)
                val m = intent.getIntExtra("alarm_minute", 0)
                val reqCode = intent.getIntExtra("req_code", 5000)
                ReminderScheduler.scheduleDailySmartItem(context, reqCode, type, label, message, h, m)
            } else if (isWaterAlarm) {
                ReminderScheduler.scheduleNextWaterAlarm(context, freqHours, quietStart, quietEnd)
            } else if (isRamadanAlarm) {
                val h = intent.getIntExtra("alarm_hour", if (type == "SEHRI") 4 else 18)
                val m = intent.getIntExtra("alarm_minute", 15)
                ReminderScheduler.scheduleRamadanAlarm(context, type, h, m, label, enabled = true)
            }
        }

        // Smart missed-meal check: if already logged today, stay silent
        if (isMealCheck && !isTest && ReminderScheduler.isMealLoggedToday(context, type)) {
            return
        }

        if (!isTest && !isRamadanAlarm) {
            val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val inQuietHours = if (quietStart <= quietEnd) {
                currentHour in quietStart until quietEnd
            } else {
                currentHour >= quietStart || currentHour < quietEnd
            }
            if (inQuietHours) return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        ReminderScheduler.ensureChannel(context)

        val openRoute = when {
            isRamadanAlarm -> "ramadan"
            isMealCheck -> "diary"
            isWaterAlarm -> "water"
            else -> "home"
        }

        val notifId = when {
            isWaterAlarm -> WATER_NOTIFICATION_ID
            isRamadanAlarm -> if (type == "SEHRI") 4601 else 4602
            else -> label.hashCode()
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_route", openRoute)
        }
        val contentPending = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = when {
            isRamadanAlarm -> RAMADAN_ALARM_CHANNEL_ID
            isWaterAlarm || isMealCheck -> WATER_ALARM_CHANNEL_ID
            else -> REMINDER_CHANNEL_ID
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(label)
            .setContentText(message)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        if (isWaterAlarm || isRamadanAlarm || isMealCheck) {
            val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            builder
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setSound(alarmSound)
                .setVibrate(longArrayOf(0, 400, 200, 400, 200, 600))

            if (isWaterAlarm) {
                val snoozeIntent = Intent(context, ReminderReceiver::class.java).apply {
                    this.action = ACTION_SNOOZE_WATER
                }
                val snoozePending = PendingIntent.getBroadcast(
                    context,
                    4402,
                    snoozeIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val dismissIntent = Intent(context, ReminderReceiver::class.java).apply {
                    this.action = ACTION_DISMISS_WATER
                }
                val dismissPending = PendingIntent.getBroadcast(
                    context,
                    4403,
                    dismissIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder
                    .addAction(0, "Snooze 15m", snoozePending)
                    .addAction(0, "Dismiss", dismissPending)
            }
        } else {
            builder.setPriority(NotificationCompat.PRIORITY_DEFAULT)
        }

        NotificationManagerCompat.from(context).notify(notifId, builder.build())
    }
}

object ReminderScheduler {
    fun markMealLoggedToday(context: Context, mealCategory: String) {
        val normalized = mealCategory.uppercase()
        if (normalized !in setOf("BREAKFAST", "LUNCH", "DINNER", "SEHRI", "IFTAR")) return
        val key = "${DateUtils.todayKey()}_$normalized"
        context.getSharedPreferences(PREFS_MEAL_LOG, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(key, true)
            .apply()
    }

    fun isMealLoggedToday(context: Context, mealCategory: String): Boolean {
        val key = "${DateUtils.todayKey()}_${mealCategory.uppercase()}"
        return context.getSharedPreferences(PREFS_MEAL_LOG, Context.MODE_PRIVATE)
            .getBoolean(key, false)
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return

            val reminderChannel = NotificationChannel(
                REMINDER_CHANNEL_ID,
                "Meal & General Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Daily reminders for meals and check-ins."
            }
            nm.createNotificationChannel(reminderChannel)

            val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttrs = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_ALARM)
                .build()

            val waterAlarmChannel = NotificationChannel(
                WATER_ALARM_CHANNEL_ID,
                "Water & Missed Meal Alarms",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "High-priority ringing alarms to drink water and log missed meals."
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 400, 200, 400, 200, 600)
                setSound(alarmSound, audioAttrs)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(waterAlarmChannel)

            val ramadanChannel = NotificationChannel(
                RAMADAN_ALARM_CHANNEL_ID,
                "Ramadan Sehri & Iftar Alarms",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Daily push notification alarms for Sehri and Iftar."
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 250, 500)
                setSound(alarmSound, audioAttrs)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(ramadanChannel)
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            am?.canScheduleExactAlarms() == true
        } else {
            true
        }
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:${context.packageName}")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Creates a single real alarm inside Android's Clock app.
     */
    fun createClockAppAlarm(
        context: Context,
        hour: Int,
        minute: Int,
        label: String = "Drink Water - Mera Khana AI",
        skipUi: Boolean = false,
        repeatDays: List<Int> = listOf(
            Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
            Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY
        )
    ): Boolean {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
                putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
                putExtra(AlarmClock.EXTRA_DAYS, ArrayList(repeatDays))
                putExtra(AlarmClock.EXTRA_VIBRATE, true)
                putExtra(AlarmClock.EXTRA_SKIP_UI, skipUi)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private const val ALARM_PREFS_NAME = "mera_khana_alarm_prefs"
    private const val CLOCK_SEEDED_PREFIX = "clock_alarms_seeded_"

    fun hasClockAlarmsSeededForUser(context: Context, userId: String): Boolean {
        if (userId.isBlank()) return true
        return context.getSharedPreferences(ALARM_PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean("$CLOCK_SEEDED_PREFIX$userId", false)
    }

    fun markClockAlarmsSeededForUser(context: Context, userId: String) {
        if (userId.isBlank()) return
        context.getSharedPreferences(ALARM_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("$CLOCK_SEEDED_PREFIX$userId", true)
            .apply()
    }

    /**
     * Legacy immediate helper kept only as a fallback; delegates only the first alarm
     * to avoid flooding the Clock app in a single millisecond. Prefer
     * [createMultipleClockAlarmsSequential] for all batch additions.
     */
    fun createMultipleClockAlarms(
        context: Context,
        items: List<SmartAlarmItem>
    ): Int {
        val first = items.firstOrNull() ?: return 0
        return if (
            createClockAppAlarm(
                context = context,
                hour = first.hour,
                minute = first.minute,
                label = "${first.label} • Mera Khana AI",
                skipUi = true
            )
        ) 1 else 0
    }

    /**
     * Sends Clock app alarm intents one by one, waiting [delaySeconds] (default 10s)
     * AFTER each alarm is sent before sending the next one so the device Clock app
     * reliably confirms and saves every single alarm.
     */
    suspend fun createMultipleClockAlarmsSequential(
        context: Context,
        items: List<SmartAlarmItem>,
        delaySeconds: Int = 10,
        onAlarmSent: (indexOneBased: Int, total: Int, item: SmartAlarmItem, sentOk: Boolean) -> Unit = { _, _, _, _ -> },
        onCountdownTick: (indexOneBased: Int, total: Int, nextItem: SmartAlarmItem, secondsLeft: Int) -> Unit = { _, _, _, _ -> }
    ): Int {
        if (items.isEmpty()) return 0
        val appContext = context.applicationContext
        val total = items.size
        val safeDelay = delaySeconds.coerceAtLeast(1)
        var added = 0

        for (i in items.indices) {
            currentCoroutineContext().ensureActive()
            val item = items[i]
            val ok = createClockAppAlarm(
                context = appContext,
                hour = item.hour,
                minute = item.minute,
                label = "${item.label} • Mera Khana AI",
                skipUi = true
            )
            if (ok) added++
            onAlarmSent(i + 1, total, item, ok)

            if (i < total - 1) {
                val nextItem = items[i + 1]
                for (sec in safeDelay downTo 1) {
                    onCountdownTick(i + 1, total, nextItem, sec)
                    delay(1000L)
                }
            }
        }
        return added
    }

    /**
     * Schedules background exact AlarmManager alarms for every item in the AI smart schedule.
     */
    fun scheduleSmartAlarmSchedule(
        context: Context,
        items: List<SmartAlarmItem>
    ) {
        ensureChannel(context)
        items.forEachIndexed { idx, item ->
            val reqCode = 5000 + idx
            val message = when (item.type) {
                "WATER" -> item.reason.ifBlank { "Time for a glass of water!" }
                else -> "Haven't logged ${item.type.lowercase().replaceFirstChar { it.uppercase() }} yet? Tap to log your meal."
            }
            scheduleDailySmartItem(
                context = context,
                reqCode = reqCode,
                type = item.type,
                label = item.label,
                message = message,
                hour = item.hour,
                minute = item.minute
            )
        }
    }

    /**
     * Builds the complete list of routine alarms (Breakfast, Lunch, Dinner + up to 5 Water alarms).
     */
    fun buildAutoRoutineAlarmItems(
        waterTargetMl: Int,
        intervalHours: Int,
        wakeHour: Int,
        wakeMinute: Int,
        sleepHour: Int,
        breakfastHour: Int,
        breakfastMinute: Int,
        lunchHour: Int,
        lunchMinute: Int,
        dinnerHour: Int,
        dinnerMinute: Int
    ): List<SmartAlarmItem> {
        val items = mutableListOf<SmartAlarmItem>()
        items += SmartAlarmItem(breakfastHour, breakfastMinute, "BREAKFAST", "Breakfast Time", "Start your day strong!")
        items += SmartAlarmItem(lunchHour, lunchMinute, "LUNCH", "Lunch Time", "Log or scan your lunch!")
        items += SmartAlarmItem(dinnerHour, dinnerMinute, "DINNER", "Dinner Time", "Keep dinner light & balanced!")

        val step = intervalHours.coerceIn(1, 4)
        val firstWaterHour = (wakeHour + 1) % 24
        val endHour = if (sleepHour > wakeHour) sleepHour else sleepHour + 24
        var cursor = firstWaterHour
        var waterCount = 0
        while (cursor < endHour - 1 && waterCount < 5) {
            val h = cursor % 24
            items += SmartAlarmItem(
                h,
                wakeMinute.coerceIn(0, 59),
                "WATER",
                "Drink Water (${waterTargetMl / 5} mL)",
                "Stay hydrated toward your daily goal!"
            )
            cursor += step
            waterCount++
        }
        return items
    }

    /**
     * Builds all smart water & meal alarm items from the user's daily routine and schedules
     * exact background AlarmManager notifications for ALL of them.
     *
     * Does NOT fire Clock app intents instantly — returns the full list so callers can
     * queue Clock app intents sequentially with a 10-second gap per alarm.
     */
    fun scheduleAutoRoutineAlarms(
        context: Context,
        waterTargetMl: Int,
        intervalHours: Int,
        wakeHour: Int,
        wakeMinute: Int,
        sleepHour: Int,
        breakfastHour: Int,
        breakfastMinute: Int,
        lunchHour: Int,
        lunchMinute: Int,
        dinnerHour: Int,
        dinnerMinute: Int
    ): List<SmartAlarmItem> {
        val items = buildAutoRoutineAlarmItems(
            waterTargetMl = waterTargetMl,
            intervalHours = intervalHours,
            wakeHour = wakeHour,
            wakeMinute = wakeMinute,
            sleepHour = sleepHour,
            breakfastHour = breakfastHour,
            breakfastMinute = breakfastMinute,
            lunchHour = lunchHour,
            lunchMinute = lunchMinute,
            dinnerHour = dinnerHour,
            dinnerMinute = dinnerMinute
        )

        scheduleSmartAlarmSchedule(context, items)

        val step = intervalHours.coerceIn(1, 4)
        val firstWaterHour = (wakeHour + 1) % 24
        val waterConfig = ReminderConfig(
            type = "WATER",
            label = "Water Intake",
            enabled = true,
            hour = firstWaterHour,
            minute = wakeMinute.coerceIn(0, 59),
            frequencyHours = step,
            quietStartHour = sleepHour.coerceIn(0, 23),
            quietEndHour = wakeHour.coerceIn(0, 23)
        )
        scheduleReminder(context, waterConfig)

        return items
    }

    fun scheduleDailySmartItem(
        context: Context,
        reqCode: Int,
        type: String,
        label: String,
        message: String,
        hour: Int,
        minute: Int
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("type", type)
            putExtra("label", label)
            putExtra("message", message)
            putExtra("is_water_alarm", type == "WATER")
            putExtra("is_smart_schedule", true)
            putExtra("alarm_hour", hour)
            putExtra("alarm_minute", minute)
            putExtra("req_code", reqCode)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        setExactSafe(context, alarmManager, cal.timeInMillis, pending)
    }

    fun scheduleRamadanAlarm(
        context: Context,
        type: String, // "SEHRI" or "IFTAR"
        hour: Int,
        minute: Int,
        label: String,
        enabled: Boolean
    ) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val reqCode = if (type == "SEHRI") 4601 else 4602
        val message = if (type == "SEHRI") {
            "Sehri time is ending soon — eat protein & drink plenty of water."
        } else {
            "Iftar time — break your fast gently with dates & water."
        }
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("type", type)
            putExtra("label", label)
            putExtra("message", message)
            putExtra("alarm_hour", hour)
            putExtra("alarm_minute", minute)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (!enabled) {
            alarmManager.cancel(pending)
            return
        }
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        setExactSafe(context, alarmManager, cal.timeInMillis, pending)
    }

    fun openClockAlarms(context: Context): Boolean {
        return try {
            val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun scheduleReminder(context: Context, config: ReminderConfig) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val isWater = config.type == "WATER"

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("type", config.type)
            putExtra("label", if (isWater) "Drink Water Alarm" else "Mera Khana • ${config.label}")
            putExtra("message", messageForType(config.type))
            putExtra("is_water_alarm", isWater)
            putExtra("freq_hours", config.frequencyHours)
            putExtra("quiet_start", config.quietStartHour)
            putExtra("quiet_end", config.quietEndHour)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            config.type.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!config.enabled) {
            alarmManager.cancel(pending)
            return
        }

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, config.hour.coerceIn(0, 23))
            set(Calendar.MINUTE, config.minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        if (isWater) {
            setExactSafe(context, alarmManager, cal.timeInMillis, pending)
        } else {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pending
            )
        }
    }

    fun scheduleNextWaterAlarm(
        context: Context,
        frequencyHours: Int,
        quietStartHour: Int,
        quietEndHour: Int
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = System.currentTimeMillis() + frequencyHours.coerceIn(1, 12) * 3_600_000L
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("type", "WATER")
            putExtra("label", "Drink Water Alarm")
            putExtra("message", "Time for a glass of water! Stay hydrated today.")
            putExtra("is_water_alarm", true)
            putExtra("freq_hours", frequencyHours)
            putExtra("quiet_start", quietStartHour)
            putExtra("quiet_end", quietEndHour)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            "WATER".hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setExactSafe(context, alarmManager, triggerAt, pending)
    }

    fun scheduleSnoozeAlarm(context: Context, minutes: Int = 15) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = System.currentTimeMillis() + minutes * 60_000L
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("type", "WATER")
            putExtra("label", "Drink Water Alarm (Snoozed)")
            putExtra("message", "Snooze finished — drink a fresh glass of water now!")
            putExtra("is_water_alarm", true)
            putExtra("is_test", true)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            4499,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setExactSafe(context, alarmManager, triggerAt, pending)
    }

    fun triggerTestAlarm(context: Context) {
        ensureChannel(context)
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("type", "WATER")
            putExtra("label", "Drink Water Alarm")
            putExtra("message", "Your mobile water alarm is working! Tap to log +1 Glass.")
            putExtra("is_water_alarm", true)
            putExtra("is_test", true)
        }
        context.sendBroadcast(intent)
    }

    private fun setExactSafe(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMs: Long,
        pending: PendingIntent
    ) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pending)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pending)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pending)
        }
    }

    private fun messageForType(type: String): String = when (type) {
        "WATER" -> "Time to drink a fresh glass of water! Tap to log your intake."
        "BREAKFAST" -> "Log your Pakistani breakfast to start the day strong."
        "LUNCH" -> "Time to scan or log your lunch."
        "DINNER" -> "Keep your food diary up to date with dinner."
        "SNACKS" -> "Had chai or a snack? Track it in seconds."
        "SEHRI" -> "Sehri reminder — eat protein, complex carbs & hydrate well."
        "IFTAR" -> "Iftar reminder — break fast with dates, water & balanced foods."
        else -> "Check in with Mera Khana AI."
    }
}
