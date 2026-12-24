package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.FoodScanResult
import com.example.ai.MeraKhanaAiService
import com.example.data.AiMessage
import com.example.data.AuditLog
import com.example.data.BillingCycle
import com.example.data.BmiHelper
import com.example.data.BmiRecord
import com.example.data.CalculatedTargets
import com.example.data.DateUtils
import com.example.data.DayOfWeekKey
import com.example.data.DetectedFoodItem
import com.example.data.FoodDiaryEntry
import com.example.data.FoodSource
import com.example.data.GymPartner
import com.example.data.MealCategory
import com.example.data.MeraKhanaRepository
import com.example.data.NutritionGoal
import com.example.data.OccupationType
import com.example.data.OnboardingCalculator
import com.example.data.PartnerAndAdminRepository
import com.example.data.PaymentMethod
import com.example.data.PaymentRequest
import com.example.data.PlannedMeal
import com.example.data.PrayerTimesService
import com.example.data.QuantityUnit
import com.example.data.RamadanSchedule
import com.example.data.Referral
import com.example.data.ReminderConfig
import com.example.data.ReminderType
import com.example.data.SmartAlarmItem
import com.example.data.SubscriptionPlan
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.data.WaterLog
import com.example.data.sumTotals
import com.example.notifications.ReminderScheduler
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ClockAlarmSyncState(
    val visible: Boolean = false,
    val isRunning: Boolean = false,
    val currentIndex: Int = 0,
    val total: Int = 0,
    val savedCount: Int = 0,
    val currentLabel: String = "",
    val currentTimeText: String = "",
    val nextLabel: String = "",
    val secondsUntilNext: Int = 0,
    val completed: Boolean = false,
    val cancelled: Boolean = false
)

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data object Analyzing : ScanUiState
    data class Review(val bitmap: Bitmap, val result: FoodScanResult) : ScanUiState
    data class Error(val message: String) : ScanUiState
}

class MeraKhanaViewModel(
    private val repo: MeraKhanaRepository,
    private val partnerRepo: PartnerAndAdminRepository,
    private val aiService: MeraKhanaAiService = MeraKhanaAiService()
) : ViewModel() {

    private fun unwrapFirestoreError(
        error: Throwable,
        fallback: String
    ): UiState.Error {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        return UiState.Error(fsError?.message ?: error.localizedMessage ?: fallback)
    }

    // Core User Streams (Two-Tier Flow Error Unwrapping)
    val userProfileState: StateFlow<UiState<UserProfile?>> = repo.observeUserProfile()
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "Failed to load profile.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val foodDiaryState: StateFlow<UiState<List<FoodDiaryEntry>>> = repo.observeFoodDiary()
        .map<List<FoodDiaryEntry>, UiState<List<FoodDiaryEntry>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "Failed to load food diary.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val waterLogsState: StateFlow<UiState<List<WaterLog>>> = repo.observeWaterLogs()
        .map<List<WaterLog>, UiState<List<WaterLog>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "Failed to load water logs.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val bmiRecordsState: StateFlow<UiState<List<BmiRecord>>> = repo.observeBmiRecords()
        .map<List<BmiRecord>, UiState<List<BmiRecord>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "Failed to load BMI history.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val remindersState: StateFlow<UiState<List<ReminderConfig>>> = repo.observeReminders()
        .map<List<ReminderConfig>, UiState<List<ReminderConfig>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "Failed to load reminders.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val mealPlanState: StateFlow<UiState<List<PlannedMeal>>> = repo.observeMealPlan()
        .map<List<PlannedMeal>, UiState<List<PlannedMeal>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "Failed to load meal plan.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val walletState: StateFlow<UiState<List<WalletTransaction>>> = partnerRepo.observeWalletTransactions()
        .map<List<WalletTransaction>, UiState<List<WalletTransaction>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "Failed to load wallet ledger.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val referralsState: StateFlow<UiState<List<Referral>>> = partnerRepo.observeMyReferrals()
        .map<List<Referral>, UiState<List<Referral>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "Failed to load referrals.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val gymPartnerState: StateFlow<UiState<GymPartner?>> = partnerRepo.observeMyGymPartner()
        .map<GymPartner?, UiState<GymPartner?>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "Failed to load partner profile.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val paymentRequestsState: StateFlow<UiState<List<PaymentRequest>>> = partnerRepo.observeMyPaymentRequests()
        .map<List<PaymentRequest>, UiState<List<PaymentRequest>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "Failed to load payment requests.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val subscriptionPlansState: StateFlow<UiState<List<SubscriptionPlan>>> =
        partnerRepo.observeSubscriptionPlans()
            .map<List<SubscriptionPlan>, UiState<List<SubscriptionPlan>>> { plans ->
                UiState.Success(plans.ifEmpty { PartnerAndAdminRepository.defaultPlans })
            }
            .catch { emit(UiState.Success(PartnerAndAdminRepository.defaultPlans)) }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000L),
                UiState.Success(PartnerAndAdminRepository.defaultPlans)
            )

    private val _coachMessages = MutableStateFlow<List<AiMessage>>(emptyList())
    val coachMessages: StateFlow<List<AiMessage>> = _coachMessages.asStateFlow()

    private val _streamingCoachText = MutableStateFlow<String?>(null)
    val streamingCoachText: StateFlow<String?> = _streamingCoachText.asStateFlow()

    private val _coachBusy = MutableStateFlow(false)
    val coachBusy: StateFlow<Boolean> = _coachBusy.asStateFlow()

    private val _coachError = MutableStateFlow<String?>(null)
    val coachError: StateFlow<String?> = _coachError.asStateFlow()

    private val _scanState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val scanState: StateFlow<ScanUiState> = _scanState.asStateFlow()

    private val _ramadanState = MutableStateFlow<UiState<RamadanSchedule>?>(null)
    val ramadanState: StateFlow<UiState<RamadanSchedule>?> = _ramadanState.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _plannerGenerating = MutableStateFlow(false)
    val plannerGenerating: StateFlow<Boolean> = _plannerGenerating.asStateFlow()

    private val _plannerError = MutableStateFlow<String?>(null)
    val plannerError: StateFlow<String?> = _plannerError.asStateFlow()

    private val _plannerSummary = MutableStateFlow<String?>(null)
    val plannerSummary: StateFlow<String?> = _plannerSummary.asStateFlow()

    // AI Smart Water & Missed-Meal Alarm Schedule
    private val _smartAlarms = MutableStateFlow<List<SmartAlarmItem>>(emptyList())
    val smartAlarms: StateFlow<List<SmartAlarmItem>> = _smartAlarms.asStateFlow()

    private val _smartAlarmsSummary = MutableStateFlow<String?>(null)
    val smartAlarmsSummary: StateFlow<String?> = _smartAlarmsSummary.asStateFlow()

    private val _smartAlarmsBusy = MutableStateFlow(false)
    val smartAlarmsBusy: StateFlow<Boolean> = _smartAlarmsBusy.asStateFlow()

    private val _smartAlarmsError = MutableStateFlow<String?>(null)
    val smartAlarmsError: StateFlow<String?> = _smartAlarmsError.asStateFlow()

    // Sequential 10-second spaced Clock Alarm Sync
    private val _clockAlarmSyncState = MutableStateFlow(ClockAlarmSyncState())
    val clockAlarmSyncState: StateFlow<ClockAlarmSyncState> = _clockAlarmSyncState.asStateFlow()
    private var clockSyncJob: Job? = null

    // Admin streams (loaded on demand when admin opens dashboard)
    private val _adminUsers = MutableStateFlow<List<UserProfile>>(emptyList())
    val adminUsers: StateFlow<List<UserProfile>> = _adminUsers.asStateFlow()

    private val _adminPartners = MutableStateFlow<List<GymPartner>>(emptyList())
    val adminPartners: StateFlow<List<GymPartner>> = _adminPartners.asStateFlow()

    private val _adminReferrals = MutableStateFlow<List<Referral>>(emptyList())
    val adminReferrals: StateFlow<List<Referral>> = _adminReferrals.asStateFlow()

    private val _adminAuditLogs = MutableStateFlow<List<AuditLog>>(emptyList())
    val adminAuditLogs: StateFlow<List<AuditLog>> = _adminAuditLogs.asStateFlow()

    init {
        viewModelScope.launch {
            repo.ensureUserProfile()
            _isAdmin.value = repo.checkIsAdmin()
            val convResult = repo.ensureDefaultConversation()
            if (convResult.isSuccess) {
                observeCoach(convResult.getOrThrow())
            }
        }
    }

    private fun observeCoach(conversationId: String) {
        viewModelScope.launch {
            repo.observeAiMessages(conversationId)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    _coachError.value = fsError?.message ?: error.localizedMessage
                }
                .collect { messages ->
                    _coachMessages.value = messages
                }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    // --- Scanner ---
    fun analyzeBitmap(bitmap: Bitmap) {
        viewModelScope.launch {
            _scanState.value = ScanUiState.Analyzing
            val result = aiService.analyzeFoodImage(bitmap)
            _scanState.value = result.fold(
                onSuccess = { ScanUiState.Review(bitmap, it) },
                onFailure = { ScanUiState.Error(it.localizedMessage ?: "Food scan failed.") }
            )
        }
    }

    fun updateScannedItem(updated: DetectedFoodItem) {
        val current = _scanState.value
        if (current is ScanUiState.Review) {
            val newItems = current.result.items.map {
                if (it.localId == updated.localId) updated else it
            }
            _scanState.value = current.copy(result = current.result.copy(items = newItems))
        }
    }

    fun resetScanner() {
        _scanState.value = ScanUiState.Idle
    }

    fun saveScannedItemsToDiary(
        items: List<DetectedFoodItem>,
        mealCategory: MealCategory,
        dateKey: String = DateUtils.todayKey(),
        context: Context? = null
    ) {
        val selected = items.filter { it.selected }
        if (selected.isEmpty()) {
            _toastMessage.value = "Select at least one item to save."
            return
        }
        viewModelScope.launch {
            var saved = 0
            selected.forEach { item ->
                val res = repo.addFoodDiaryEntry(
                    FoodDiaryEntry(
                        foodName = item.foodName,
                        category = item.category,
                        mealCategory = mealCategory.name,
                        dateKey = dateKey,
                        quantityAmount = item.quantityAmount,
                        quantityUnit = item.quantityUnit.name,
                        estimatedGrams = item.effectiveGrams,
                        calories = item.calories,
                        proteinG = item.proteinG,
                        carbsG = item.carbsG,
                        fatG = item.fatG,
                        fiberG = item.fiberG,
                        sugarG = item.sugarG,
                        ingredients = item.ingredients,
                        source = FoodSource.AI_SCAN.name,
                        confidence = item.confidence.name,
                        notes = item.uncertaintyNote
                    )
                )
                if (res.isSuccess) saved++
            }
            if (saved > 0 && context != null) {
                ReminderScheduler.markMealLoggedToday(context, mealCategory.name)
            }
            _scanState.value = ScanUiState.Idle
            _toastMessage.value = if (saved == 1) "Saved 1 item to ${mealCategory.displayName}" else "Saved $saved items to ${mealCategory.displayName}"
        }
    }

    // --- Food Diary ---
    fun addManualFoodEntry(entry: FoodDiaryEntry, context: Context? = null) {
        viewModelScope.launch {
            repo.addFoodDiaryEntry(entry).fold(
                onSuccess = {
                    if (context != null) {
                        ReminderScheduler.markMealLoggedToday(context, entry.mealCategory)
                    }
                    _toastMessage.value = "Added ${entry.foodName}"
                },
                onFailure = { _toastMessage.value = it.localizedMessage ?: "Failed to save meal" }
            )
        }
    }

    fun updateFoodEntry(entry: FoodDiaryEntry) {
        viewModelScope.launch {
            repo.updateFoodDiaryEntry(entry).fold(
                onSuccess = { _toastMessage.value = "Updated ${entry.foodName}" },
                onFailure = { _toastMessage.value = it.localizedMessage ?: "Failed to update meal" }
            )
        }
    }

    fun deleteFoodEntry(entryId: String) {
        viewModelScope.launch {
            repo.deleteFoodDiaryEntry(entryId).fold(
                onSuccess = { _toastMessage.value = "Meal removed" },
                onFailure = { _toastMessage.value = it.localizedMessage ?: "Failed to delete meal" }
            )
        }
    }

    // --- Water Tracker ---
    fun addWater(amountMl: Int, label: String, dateKey: String = DateUtils.todayKey()) {
        viewModelScope.launch {
            repo.addWaterLog(amountMl, label, dateKey).fold(
                onSuccess = { _toastMessage.value = "+$label logged" },
                onFailure = { _toastMessage.value = it.localizedMessage ?: "Failed to log water" }
            )
        }
    }

    fun deleteWaterLog(logId: String) {
        viewModelScope.launch {
            repo.deleteWaterLog(logId).fold(
                onSuccess = { _toastMessage.value = "Water entry removed" },
                onFailure = { _toastMessage.value = it.localizedMessage ?: "Failed to delete water entry" }
            )
        }
    }

    // --- BMI Calculator ---
    fun saveBmi(heightCm: Double, weightKg: Double, age: Int, sex: String) {
        val bmi = BmiHelper.calculate(heightCm, weightKg)
        val interpretation = BmiHelper.interpret(bmi, age)
        viewModelScope.launch {
            repo.addBmiRecord(heightCm, weightKg, age, sex, bmi, interpretation).fold(
                onSuccess = { _toastMessage.value = "BMI saved ($bmi)" },
                onFailure = { _toastMessage.value = it.localizedMessage ?: "Failed to save BMI" }
            )
        }
    }

    fun deleteBmiRecord(recordId: String) {
        viewModelScope.launch {
            repo.deleteBmiRecord(recordId)
        }
    }

    // --- AI Coach ---
    fun sendCoachMessage(message: String) {
        val trimmed = message.trim()
        if (trimmed.isEmpty() || _coachBusy.value) return

        viewModelScope.launch {
            _coachBusy.value = true
            _coachError.value = null
            _streamingCoachText.value = ""

            val profile = (userProfileState.value as? UiState.Success)?.data
            val todayKey = DateUtils.todayKey()
            val allDiary = (foodDiaryState.value as? UiState.Success)?.data.orEmpty()
            val todayEntries = allDiary.filter { it.dateKey == todayKey }
            val todayTotals = todayEntries.sumTotals()
            val todayWater = (waterLogsState.value as? UiState.Success)?.data.orEmpty()
                .filter { it.dateKey == todayKey }
                .sumOf { it.amountMl }

            val history = _coachMessages.value.map { it.role to it.text }
            val convId = repo.ensureDefaultConversation().getOrNull() ?: "main_coach"
            repo.addAiMessage(convId, "user", trimmed)

            val replyRes = aiService.streamCoachReply(
                history = history,
                userMessage = trimmed,
                profile = profile,
                todayEntries = todayEntries,
                todayTotals = todayTotals,
                todayWaterMl = todayWater,
                onChunk = { partial -> _streamingCoachText.value = partial }
            )

            _streamingCoachText.value = null
            replyRes.fold(
                onSuccess = { finalText ->
                    repo.addAiMessage(convId, "model", finalText)
                },
                onFailure = { error ->
                    _coachError.value = error.localizedMessage ?: "AI Coach could not respond."
                }
            )
            _coachBusy.value = false
        }
    }

    // --- Reminders ---
    fun saveAndScheduleReminder(context: Context, config: ReminderConfig) {
        viewModelScope.launch {
            repo.saveReminder(config).fold(
                onSuccess = {
                    ReminderScheduler.scheduleReminder(context, config)
                    _toastMessage.value = if (config.enabled) "${config.label} reminder enabled" else "${config.label} reminder off"
                },
                onFailure = { _toastMessage.value = it.localizedMessage ?: "Failed to save reminder" }
            )
        }
    }

    // --- Ramadan Prayer Times (Real Aladhan API) ---
    fun fetchRamadanSchedule(city: String, method: Int) {
        viewModelScope.launch {
            _ramadanState.value = UiState.Loading
            val result = PrayerTimesService.fetchSchedule(city, method)
            _ramadanState.value = result.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.localizedMessage ?: "Unable to fetch prayer times.") }
            )
        }
    }

    fun toggleRamadanMode(enabled: Boolean) {
        viewModelScope.launch {
            repo.toggleRamadanMode(enabled).fold(
                onSuccess = {
                    _toastMessage.value = if (enabled) "Ramadan Mode enabled" else "Ramadan Mode turned off"
                },
                onFailure = { _toastMessage.value = it.localizedMessage ?: "Update failed" }
            )
        }
    }

    // --- Profile ---
    fun updateProfile(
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
    ) {
        viewModelScope.launch {
            repo.updateProfile(
                fullName, age, dietaryPreferences, foodPreferences,
                dailyCalorieTarget, dailyProteinTargetG, dailyCarbsTargetG,
                dailyFatTargetG, dailyWaterTargetMl, city, prayerMethod, ramadanModeEnabled
            ).fold(
                onSuccess = { _toastMessage.value = "Profile & targets saved" },
                onFailure = { _toastMessage.value = it.localizedMessage ?: "Failed to update profile" }
            )
        }
    }

    fun completeOnboarding(
        context: Context,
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
        addToClockApp: Boolean,
        isNewAccountOnboarding: Boolean
    ) {
        val appContext = context.applicationContext
        val uid = Firebase.auth.currentUser?.uid.orEmpty()
        viewModelScope.launch {
            repo.completeOnboarding(
                heightCm = heightCm,
                weightKg = weightKg,
                age = age,
                gender = gender,
                goal = goal,
                occupation = occupation,
                wakeHour = wakeHour,
                wakeMinute = wakeMinute,
                sleepHour = sleepHour,
                sleepMinute = sleepMinute,
                breakfastHour = breakfastHour,
                breakfastMinute = breakfastMinute,
                lunchHour = lunchHour,
                lunchMinute = lunchMinute,
                dinnerHour = dinnerHour,
                dinnerMinute = dinnerMinute,
                targets = targets
            ).fold(
                onSuccess = {
                    val waterStartHour = (wakeHour + 1) % 24
                    val routineReminders = listOf(
                        ReminderConfig(
                            type = ReminderType.WATER.name,
                            label = ReminderType.WATER.displayName,
                            enabled = true,
                            hour = waterStartHour,
                            minute = wakeMinute.coerceIn(0, 59),
                            frequencyHours = targets.recommendedWaterIntervalHours,
                            quietStartHour = sleepHour.coerceIn(0, 23),
                            quietEndHour = wakeHour.coerceIn(0, 23)
                        ),
                        ReminderConfig(
                            type = ReminderType.BREAKFAST.name,
                            label = ReminderType.BREAKFAST.displayName,
                            enabled = true,
                            hour = breakfastHour.coerceIn(0, 23),
                            minute = breakfastMinute.coerceIn(0, 59),
                            frequencyHours = 24,
                            quietStartHour = sleepHour.coerceIn(0, 23),
                            quietEndHour = wakeHour.coerceIn(0, 23)
                        ),
                        ReminderConfig(
                            type = ReminderType.LUNCH.name,
                            label = ReminderType.LUNCH.displayName,
                            enabled = true,
                            hour = lunchHour.coerceIn(0, 23),
                            minute = lunchMinute.coerceIn(0, 59),
                            frequencyHours = 24,
                            quietStartHour = sleepHour.coerceIn(0, 23),
                            quietEndHour = wakeHour.coerceIn(0, 23)
                        ),
                        ReminderConfig(
                            type = ReminderType.DINNER.name,
                            label = ReminderType.DINNER.displayName,
                            enabled = true,
                            hour = dinnerHour.coerceIn(0, 23),
                            minute = dinnerMinute.coerceIn(0, 59),
                            frequencyHours = 24,
                            quietStartHour = sleepHour.coerceIn(0, 23),
                            quietEndHour = wakeHour.coerceIn(0, 23)
                        )
                    )
                    routineReminders.forEach { cfg ->
                        repo.saveReminder(cfg)
                        ReminderScheduler.scheduleReminder(appContext, cfg)
                    }
                    val allRoutineItems = ReminderScheduler.scheduleAutoRoutineAlarms(
                        context = appContext,
                        waterTargetMl = targets.waterMl,
                        intervalHours = targets.recommendedWaterIntervalHours,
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

                    val alreadySeeded = ReminderScheduler.hasClockAlarmsSeededForUser(appContext, uid)
                    if (isNewAccountOnboarding && addToClockApp && !alreadySeeded && allRoutineItems.isNotEmpty()) {
                        ReminderScheduler.markClockAlarmsSeededForUser(appContext, uid)
                        queueClockAlarmsWithSpacing(appContext, allRoutineItems, delaySeconds = 10)
                        _toastMessage.value = "Saved! Adding ${allRoutineItems.size} alarms to Clock (10s gap each)."
                    } else if (isNewAccountOnboarding && !addToClockApp) {
                        ReminderScheduler.markClockAlarmsSeededForUser(appContext, uid)
                        _toastMessage.value = "Setup saved! All ${allRoutineItems.size} smart alarms scheduled."
                    } else {
                        _toastMessage.value = "Routine updated! Background alarms refreshed."
                    }
                },
                onFailure = {
                    _toastMessage.value = it.localizedMessage ?: "Failed to save setup."
                }
            )
        }
    }

    /**
     * Queues Clock app alarm requests one by one with a 10-second gap after each alarm
     * so the device Clock app reliably confirms and saves every alarm.
     */
    fun queueClockAlarmsWithSpacing(
        context: Context,
        items: List<SmartAlarmItem>,
        delaySeconds: Int = 10
    ) {
        if (items.isEmpty()) return
        val appContext = context.applicationContext
        clockSyncJob?.cancel()
        clockSyncJob = viewModelScope.launch {
            var saved = 0
            _clockAlarmSyncState.value = ClockAlarmSyncState(
                visible = true,
                isRunning = true,
                currentIndex = 0,
                total = items.size,
                savedCount = 0,
                currentLabel = items.first().label,
                currentTimeText = OnboardingCalculator.formatTime12h(items.first().hour, items.first().minute),
                secondsUntilNext = 0
            )
            try {
                saved = ReminderScheduler.createMultipleClockAlarmsSequential(
                    context = appContext,
                    items = items,
                    delaySeconds = delaySeconds,
                    onAlarmSent = { idx, total, item, sentOk ->
                        val nextSaved = if (sentOk) _clockAlarmSyncState.value.savedCount + 1 else _clockAlarmSyncState.value.savedCount
                        _clockAlarmSyncState.value = _clockAlarmSyncState.value.copy(
                            visible = true,
                            isRunning = idx < total,
                            currentIndex = idx,
                            total = total,
                            savedCount = nextSaved,
                            currentLabel = item.label,
                            currentTimeText = OnboardingCalculator.formatTime12h(item.hour, item.minute),
                            nextLabel = if (idx < total) items[idx].label else "",
                            secondsUntilNext = if (idx < total) delaySeconds else 0,
                            completed = idx == total
                        )
                    },
                    onCountdownTick = { idx, total, nextItem, secondsLeft ->
                        _clockAlarmSyncState.value = _clockAlarmSyncState.value.copy(
                            visible = true,
                            isRunning = true,
                            currentIndex = idx,
                            total = total,
                            nextLabel = nextItem.label,
                            secondsUntilNext = secondsLeft
                        )
                    }
                )
                _clockAlarmSyncState.value = _clockAlarmSyncState.value.copy(
                    visible = true,
                    isRunning = false,
                    savedCount = saved,
                    secondsUntilNext = 0,
                    completed = true
                )
                _toastMessage.value = "All $saved/${items.size} alarms confirmed & sent to Clock app!"
            } catch (e: CancellationException) {
                _clockAlarmSyncState.value = _clockAlarmSyncState.value.copy(
                    visible = false,
                    isRunning = false,
                    cancelled = true
                )
                throw e
            }
        }
    }

    fun cancelClockAlarmSync() {
        clockSyncJob?.cancel()
        clockSyncJob = null
        _clockAlarmSyncState.value = ClockAlarmSyncState()
        _toastMessage.value = "Clock alarm sync cancelled. Background alarms stay active."
    }

    fun dismissClockAlarmSyncBanner() {
        _clockAlarmSyncState.value = ClockAlarmSyncState()
    }

    // --- Wallet & Referrals ---
    fun claimSignupBonus() {
        viewModelScope.launch {
            partnerRepo.claimSignupBonus().fold(
                onSuccess = { claimed ->
                    _toastMessage.value = if (claimed) "PKR 10 signup credit added!" else "Signup bonus already claimed."
                },
                onFailure = { _toastMessage.value = it.localizedMessage ?: "Could not claim bonus." }
            )
        }
    }

    fun applyReferralCode(code: String) {
        val name = (userProfileState.value as? UiState.Success)?.data?.fullName ?: "Member"
        viewModelScope.launch {
            partnerRepo.applyReferralCode(code, name).fold(
                onSuccess = { _toastMessage.value = "Referral code recorded (pending verification)." },
                onFailure = { _toastMessage.value = it.localizedMessage ?: "Invalid referral code." }
            )
        }
    }

    // --- Gym Partner ---
    fun submitGymPartnerApplication(
        gymName: String,
        city: String,
        phone: String,
        ownerCnic: String,
        bankName: String,
        bankAccountTitle: String,
        bankAccountNumber: String,
        chequePhotoBase64: String
    ) {
        viewModelScope.launch {
            partnerRepo.applyAsGymPartner(
                gymName = gymName,
                city = city,
                phone = phone,
                ownerCnic = ownerCnic,
                bankName = bankName,
                bankAccountTitle = bankAccountTitle,
                bankAccountNumber = bankAccountNumber,
                chequePhotoBase64 = chequePhotoBase64
            ).fold(
                onSuccess = { _toastMessage.value = "Gym partner application & bank details saved (pending admin review)." },
                onFailure = { _toastMessage.value = it.localizedMessage ?: "Failed to save application." }
            )
        }
    }

    // --- Support ---
    fun submitSupportRequest(subject: String, message: String) {
        viewModelScope.launch {
            partnerRepo.submitSupportRequest(subject, message).fold(
                onSuccess = { _toastMessage.value = "Support request sent!" },
                onFailure = { _toastMessage.value = it.localizedMessage ?: "Failed to send request." }
            )
        }
    }

    // --- Admin Dashboard ---
    fun loadAdminStreams() {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            partnerRepo.observeAllUsersForAdmin().catch { }.collect { _adminUsers.value = it }
        }
        viewModelScope.launch {
            partnerRepo.observeAllPartnersForAdmin().catch { }.collect { _adminPartners.value = it }
        }
        viewModelScope.launch {
            partnerRepo.observeAllReferralsForAdmin().catch { }.collect { _adminReferrals.value = it }
        }
        viewModelScope.launch {
            partnerRepo.observeAuditLogsForAdmin().catch { }.collect { _adminAuditLogs.value = it }
        }
    }

    fun adminUpdatePartnerStatus(partnerId: String, status: String) {
        viewModelScope.launch {
            partnerRepo.updateGymPartnerStatus(partnerId, status).fold(
                onSuccess = { _toastMessage.value = "Partner marked $status" },
                onFailure = { _toastMessage.value = it.localizedMessage ?: "Action failed" }
            )
        }
    }

    fun adminApproveReferral(referral: Referral) {
        viewModelScope.launch {
            partnerRepo.approveReferralAndCredit(referral).fold(
                onSuccess = { _toastMessage.value = "Referral approved • PKR 30 credited" },
                onFailure = { _toastMessage.value = it.localizedMessage ?: "Approval failed" }
            )
        }
    }

    fun adminSavePlan(plan: SubscriptionPlan) {
        viewModelScope.launch {
            partnerRepo.saveSubscriptionPlan(plan).fold(
                onSuccess = { _toastMessage.value = "${plan.title} pricing updated" },
                onFailure = { _toastMessage.value = it.localizedMessage ?: "Could not update plan" }
            )
        }
    }

    // --- Weekly Meal Planner ---
    fun clearPlannerError() {
        _plannerError.value = null
    }

    fun generateWeeklyMealPlan(
        dailyCalorieTarget: Int,
        goalFocus: String,
        dietPreference: String,
        customNotes: String
    ) {
        if (_plannerGenerating.value) return
        val profile = (userProfileState.value as? UiState.Success)?.data
        viewModelScope.launch {
            _plannerGenerating.value = true
            _plannerError.value = null
            val aiRes = aiService.generateWeeklyMealPlan(
                dailyCalorieTarget = dailyCalorieTarget.coerceIn(1000, 6000),
                goalFocus = goalFocus,
                dietPreference = dietPreference,
                customNotes = customNotes,
                ramadanMode = profile?.ramadanModeEnabled == true,
                city = profile?.city ?: "Lahore"
            )
            aiRes.fold(
                onSuccess = { (summary, meals) ->
                    repo.replaceWeekMealPlan(meals).fold(
                        onSuccess = { count ->
                            _plannerSummary.value = summary
                            _toastMessage.value = "Created 7-day Pakistani plan ($count meals)"
                        },
                        onFailure = { err ->
                            _plannerError.value = err.localizedMessage ?: "Failed to save meal plan."
                        }
                    )
                },
                onFailure = { err ->
                    _plannerError.value = err.localizedMessage ?: "Could not generate meal plan."
                }
            )
            _plannerGenerating.value = false
        }
    }

    fun savePlannedMeal(meal: PlannedMeal) {
        viewModelScope.launch {
            val res = if (meal.id.isBlank()) {
                repo.savePlannedMeal(meal).map { }
            } else {
                repo.updatePlannedMeal(meal)
            }
            res.fold(
                onSuccess = { _toastMessage.value = "Saved ${meal.dishName}" },
                onFailure = { _toastMessage.value = it.localizedMessage ?: "Failed to save planned meal" }
            )
        }
    }

    fun deletePlannedMeal(planItemId: String) {
        viewModelScope.launch {
            repo.deletePlannedMeal(planItemId).fold(
                onSuccess = { _toastMessage.value = "Removed from meal plan" },
                onFailure = { _toastMessage.value = it.localizedMessage ?: "Failed to remove meal" }
            )
        }
    }

    fun copyDayMeals(fromMeals: List<PlannedMeal>, targetDay: DayOfWeekKey) {
        if (fromMeals.isEmpty()) {
            _toastMessage.value = "No meals to copy for this day."
            return
        }
        viewModelScope.launch {
            repo.copyDayMeals(fromMeals, targetDay).fold(
                onSuccess = { count ->
                    _toastMessage.value = "Copied $count meals to ${targetDay.fullLabel}"
                },
                onFailure = { _toastMessage.value = it.localizedMessage ?: "Failed to copy day" }
            )
        }
    }

    fun clearDayMeals(day: DayOfWeekKey) {
        viewModelScope.launch {
            repo.clearDayMealPlan(day).fold(
                onSuccess = { _toastMessage.value = "Cleared ${day.fullLabel}'s plan" },
                onFailure = { _toastMessage.value = it.localizedMessage ?: "Failed to clear day" }
            )
        }
    }

    fun logPlannedMealToDiary(meal: PlannedMeal, context: Context? = null) {
        viewModelScope.launch {
            val entry = FoodDiaryEntry(
                foodName = meal.dishName,
                category = "Meal Plan",
                mealCategory = meal.mealCategory,
                dateKey = DateUtils.todayKey(),
                quantityAmount = 1.0,
                quantityUnit = QuantityUnit.SERVING.name,
                estimatedGrams = 250.0,
                calories = meal.calories,
                proteinG = meal.proteinG,
                carbsG = meal.carbsG,
                fatG = meal.fatG,
                fiberG = 0.0,
                sugarG = 0.0,
                ingredients = meal.portionText,
                source = FoodSource.MANUAL.name,
                confidence = "MEDIUM",
                notes = meal.notes.ifBlank { "Logged from Weekly Meal Planner" }
            )
            repo.addFoodDiaryEntry(entry).fold(
                onSuccess = {
                    if (context != null) {
                        ReminderScheduler.markMealLoggedToday(context, meal.mealCategory)
                    }
                    _toastMessage.value = "Logged ${meal.dishName} to today's diary"
                },
                onFailure = {
                    _toastMessage.value = it.localizedMessage ?: "Failed to log meal"
                }
            )
        }
    }

    // --- Manual Pakistani Payments, Instant Cancel & Wallet Deposits ---
    fun submitPlanPayment(
        planTier: String,
        billingCycle: BillingCycle,
        method: PaymentMethod,
        amountPkr: Int,
        senderAccount: String,
        transactionId: String,
        screenshotBase64: String
    ) {
        viewModelScope.launch {
            partnerRepo.submitPaymentRequest(
                purpose = "PLAN_PURCHASE",
                planTier = planTier,
                billingCycle = billingCycle,
                paymentMethod = method,
                amountPkr = amountPkr,
                senderAccount = senderAccount,
                transactionId = transactionId,
                screenshotBase64 = screenshotBase64
            ).fold(
                onSuccess = {
                    repo.setPlanPendingPayment()
                    _toastMessage.value = "Payment submitted! Waiting for admin approval."
                },
                onFailure = {
                    _toastMessage.value = it.localizedMessage ?: "Failed to submit payment."
                }
            )
        }
    }

    fun submitWalletDeposit(
        method: PaymentMethod,
        amountPkr: Int,
        senderAccount: String,
        transactionId: String,
        screenshotBase64: String
    ) {
        viewModelScope.launch {
            partnerRepo.submitPaymentRequest(
                purpose = "WALLET_DEPOSIT",
                planTier = "WALLET",
                billingCycle = BillingCycle.LIFETIME,
                paymentMethod = method,
                amountPkr = amountPkr,
                senderAccount = senderAccount,
                transactionId = transactionId,
                screenshotBase64 = screenshotBase64,
                notes = "Wallet deposit request"
            ).fold(
                onSuccess = {
                    _toastMessage.value = "Deposit submitted! Will reflect after admin verification."
                },
                onFailure = {
                    _toastMessage.value = it.localizedMessage ?: "Failed to submit deposit."
                }
            )
        }
    }

    fun cancelPaymentRequest(requestId: String) {
        viewModelScope.launch {
            partnerRepo.cancelPaymentRequest(requestId).fold(
                onSuccess = {
                    _toastMessage.value = "Request cancelled immediately."
                },
                onFailure = {
                    _toastMessage.value = it.localizedMessage ?: "Failed to cancel request."
                }
            )
        }
    }

    fun cancelCurrentPlan() {
        viewModelScope.launch {
            repo.cancelCurrentPlan().fold(
                onSuccess = {
                    _toastMessage.value = "Plan cancelled immediately."
                },
                onFailure = {
                    _toastMessage.value = it.localizedMessage ?: "Failed to cancel plan."
                }
            )
        }
    }

    // --- AI Smart Water & Missed-Meal Alarm Schedule ---
    fun generateSmartAlarmSchedule() {
        if (_smartAlarmsBusy.value) return
        val profile = (userProfileState.value as? UiState.Success)?.data
        viewModelScope.launch {
            _smartAlarmsBusy.value = true
            _smartAlarmsError.value = null
            aiService.generateSmartAlarmSchedule(
                waterTargetMl = profile?.dailyWaterTargetMl ?: 2500,
                ramadanMode = profile?.ramadanModeEnabled == true,
                city = profile?.city ?: "Lahore"
            ).fold(
                onSuccess = { (summary, alarms) ->
                    _smartAlarmsSummary.value = summary
                    _smartAlarms.value = alarms
                    _toastMessage.value = "Generated ${alarms.size} smart alarms!"
                },
                onFailure = { err ->
                    _smartAlarmsError.value = err.localizedMessage ?: "Could not generate smart alarm schedule."
                }
            )
            _smartAlarmsBusy.value = false
        }
    }

    // --- Delete Account ---
    fun deleteAccount(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repo.deleteAccount().fold(
                onSuccess = {
                    _toastMessage.value = "Account permanently deleted."
                    onDeleted()
                },
                onFailure = { err ->
                    val msg = if (err is FirebaseAuthRecentLoginRequiredException) {
                        "For security, please sign out and sign in again before deleting your account."
                    } else {
                        err.localizedMessage ?: "Could not delete account."
                    }
                    _toastMessage.value = msg
                }
            )
        }
    }
}
