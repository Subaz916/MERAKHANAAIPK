package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.DateUtils
import com.example.data.MeraKhanaRepository
import com.example.data.PartnerAndAdminRepository
import com.example.data.PlanStatus
import com.example.data.UiState
import com.example.firebase.configureAppCheck
import com.example.ui.ClockAlarmSyncState
import com.example.ui.MeraKhanaViewModel
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BmiScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FoodDiaryScreen
import com.example.ui.screens.FoodScannerScreen
import com.example.ui.screens.GymPartnerScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.OnboardingDialog
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.RamadanScreen
import com.example.ui.screens.SubscriptionsScreen
import com.example.ui.screens.WalletReferralScreen
import com.example.ui.screens.WaterTrackerScreen
import com.example.ui.screens.WeeklyMealPlannerScreen
import com.example.ui.theme.BrandGreenBright
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.MeraKhanaTheme
import com.example.ui.theme.SurfaceCardBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ThemePreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class NavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val primaryTabs = listOf(
    NavDestination("home", "Home", Icons.Filled.Home),
    NavDestination("diary", "Diary", Icons.Filled.MenuBook),
    NavDestination("scan", "Scan", Icons.Filled.Home),
    NavDestination("coach", "Coach", Icons.Filled.EmojiEvents),
    NavDestination("more", "More", Icons.Filled.GridView)
)

class MainActivity : ComponentActivity() {
    private val pendingRouteState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        pendingRouteState.value = intent?.getStringExtra("open_route")
        enableEdgeToEdge()

        setContent {
            var themeMode by remember { mutableStateOf(ThemePreferences.loadThemeMode(this)) }
            MeraKhanaTheme(themeMode = themeMode) {
                MeraKhanaApp(
                    pendingRoute = pendingRouteState.value,
                    onRouteConsumed = { pendingRouteState.value = null },
                    themeMode = themeMode,
                    onThemeModeChange = { mode ->
                        themeMode = mode
                        ThemePreferences.saveThemeMode(this, mode)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra("open_route")?.let { route ->
            pendingRouteState.value = route
        }
    }
}

@Composable
private fun MeraKhanaApp(
    pendingRoute: String?,
    onRouteConsumed: () -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            AuthenticatedAppShell(
                uid = uid,
                pendingRoute = pendingRoute,
                onRouteConsumed = onRouteConsumed,
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                onSignedOut = { currentUser = Firebase.auth.currentUser }
            )
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    uid: String,
    pendingRoute: String?,
    onRouteConsumed: () -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: MeraKhanaViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val db = FirebaseFirestore.getInstance(
                    context.applicationContext.getString(R.string.firestore_database_id)
                )
                MeraKhanaViewModel(
                    repo = MeraKhanaRepository(db),
                    partnerRepo = PartnerAndAdminRepository(db)
                )
            }
        }
    )

    val profileState by vm.userProfileState.collectAsStateWithLifecycle()
    val diaryState by vm.foodDiaryState.collectAsStateWithLifecycle()
    val waterState by vm.waterLogsState.collectAsStateWithLifecycle()
    val bmiState by vm.bmiRecordsState.collectAsStateWithLifecycle()
    val remindersState by vm.remindersState.collectAsStateWithLifecycle()
    val mealPlanState by vm.mealPlanState.collectAsStateWithLifecycle()
    val plannerGenerating by vm.plannerGenerating.collectAsStateWithLifecycle()
    val plannerError by vm.plannerError.collectAsStateWithLifecycle()
    val plannerSummary by vm.plannerSummary.collectAsStateWithLifecycle()
    val smartAlarms by vm.smartAlarms.collectAsStateWithLifecycle()
    val smartAlarmsSummary by vm.smartAlarmsSummary.collectAsStateWithLifecycle()
    val smartAlarmsBusy by vm.smartAlarmsBusy.collectAsStateWithLifecycle()
    val smartAlarmsError by vm.smartAlarmsError.collectAsStateWithLifecycle()
    val clockSyncState by vm.clockAlarmSyncState.collectAsStateWithLifecycle()
    val walletState by vm.walletState.collectAsStateWithLifecycle()
    val paymentRequestsState by vm.paymentRequestsState.collectAsStateWithLifecycle()
    val referralsState by vm.referralsState.collectAsStateWithLifecycle()
    val gymPartnerState by vm.gymPartnerState.collectAsStateWithLifecycle()
    val plansState by vm.subscriptionPlansState.collectAsStateWithLifecycle()
    val coachMessages by vm.coachMessages.collectAsStateWithLifecycle()
    val streamingCoachText by vm.streamingCoachText.collectAsStateWithLifecycle()
    val coachBusy by vm.coachBusy.collectAsStateWithLifecycle()
    val coachError by vm.coachError.collectAsStateWithLifecycle()
    val scanState by vm.scanState.collectAsStateWithLifecycle()
    val ramadanState by vm.ramadanState.collectAsStateWithLifecycle()
    val toastMsg by vm.toastMessage.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val allDiary = (diaryState as? UiState.Success)?.data.orEmpty()
    val allWater = (waterState as? UiState.Success)?.data.orEmpty()
    val allBmi = (bmiState as? UiState.Success)?.data.orEmpty()
    val allReminders = (remindersState as? UiState.Success)?.data.orEmpty()
    val allPlannedMeals = (mealPlanState as? UiState.Success)?.data.orEmpty()
    val walletTxs = (walletState as? UiState.Success)?.data.orEmpty()
    val paymentRequests = (paymentRequestsState as? UiState.Success)?.data.orEmpty()
    val referrals = (referralsState as? UiState.Success)?.data.orEmpty()
    val partner = (gymPartnerState as? UiState.Success)?.data
    val plans = (plansState as? UiState.Success)?.data ?: PartnerAndAdminRepository.defaultPlans

    val todayKey = DateUtils.todayKey()
    val todayEntries = remember(allDiary, todayKey) { allDiary.filter { it.dateKey == todayKey } }
    val todayWaterMl = remember(allWater, todayKey) { allWater.filter { it.dateKey == todayKey }.sumOf { it.amountMl } }
    val walletBalancePkr = remember(walletTxs) {
        walletTxs.filter { it.status == "COMPLETED" }.sumOf { it.amountPkr }.coerceAtLeast(0)
    }

    var currentRoute by remember { mutableStateOf("home") }
    var lastOriginTab by remember { mutableStateOf("home") }
    var showEditOnboarding by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(pendingRoute) {
        if (!pendingRoute.isNullOrBlank() && pendingRoute != "admin") {
            currentRoute = pendingRoute
            onRouteConsumed()
        }
    }

    LaunchedEffect(toastMsg) {
        val msg = toastMsg
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

    val isSubScreen = currentRoute in setOf("planner", "water", "ramadan", "analytics", "bmi", "wallet", "subscriptions", "partner", "profile")
    if (isSubScreen) {
        BackHandler { currentRoute = lastOriginTab }
    } else if (currentRoute != "home") {
        BackHandler { currentRoute = "home" }
    }

    if (profileState is UiState.Loading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = EmeraldPrimary)
                Spacer(Modifier.height(12.dp))
                Text(
                    "Loading Mera Khana AI...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
        return
    }

    val hasAppAccess = profile?.hasAppAccess() ?: true
    if (!hasAppAccess) {
        val status = PlanStatus.fromRaw(profile?.planStatus)
        val (gateTitle, gateMessage) = when {
            profile?.isTrialExpired() == true ->
                "Your 2-Day Free Trial Has Ended" to "Please apply for a plan first to continue using Mera Khana AI."
            status == PlanStatus.PENDING_PAYMENT ->
                "Plan Payment Pending Approval" to "Your transfer is waiting for admin verification. You can cancel anytime or submit a new payment."
            else ->
                "No Active Plan" to "Your plan is cancelled. Please apply for a plan first to unlock the app."
        }
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                SubscriptionsScreen(
                    profile = profile,
                    plans = plans,
                    paymentRequests = paymentRequests,
                    onSubmitPlanPayment = vm::submitPlanPayment,
                    onCancelRequest = vm::cancelPaymentRequest,
                    onCancelCurrentPlan = vm::cancelCurrentPlan,
                    onBack = {},
                    showBackButton = false,
                    gateTitle = gateTitle,
                    gateMessage = gateMessage,
                    onSignOut = {
                        signOut(credentialManager, scope, onSignOutComplete = onSignedOut)
                    }
                )
            }
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail && currentRoute != "scan") {
                    FloatingScanBottomBar(
                        currentRoute = currentRoute,
                        isSubScreen = isSubScreen,
                        onNavigate = { target -> currentRoute = target }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && currentRoute != "scan") {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        primaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route ||
                                (tab.route == "more" && isSubScreen)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentRoute = tab.route },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                    }
                    VerticalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (clockSyncState.visible) {
                            ClockAlarmSyncBanner(
                                state = clockSyncState,
                                onCancel = vm::cancelClockAlarmSync,
                                onDismiss = vm::dismissClockAlarmSyncBanner
                            )
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (currentRoute) {
                        "home" -> DashboardScreen(
                            profile = profile,
                            todayEntries = todayEntries,
                            todayWaterMl = todayWaterMl,
                            onOpenScanner = { currentRoute = "scan" },
                            onOpenDiary = { currentRoute = "diary" },
                            onOpenPlanner = {
                                lastOriginTab = "home"
                                currentRoute = "planner"
                            },
                            onOpenWater = {
                                lastOriginTab = "home"
                                currentRoute = "water"
                            },
                            onOpenAnalytics = {
                                lastOriginTab = "home"
                                currentRoute = "analytics"
                            },
                            onOpenBmi = {
                                lastOriginTab = "home"
                                currentRoute = "bmi"
                            },
                            onOpenWallet = {
                                lastOriginTab = "home"
                                currentRoute = "wallet"
                            },
                            onOpenProfile = {
                                lastOriginTab = "home"
                                currentRoute = "profile"
                            },
                            onOpenPlans = {
                                lastOriginTab = "home"
                                currentRoute = "subscriptions"
                            },
                            onQuickAddWater = { vm.addWater(250, "1 Glass (250 mL)") }
                        )

                        "scan" -> FoodScannerScreen(
                            scanState = scanState,
                            ramadanMode = profile?.ramadanModeEnabled == true,
                            onAnalyzeBitmap = vm::analyzeBitmap,
                            onUpdateItem = vm::updateScannedItem,
                            onSaveItems = { items, mealCat ->
                                vm.saveScannedItemsToDiary(items, mealCat, context = context)
                                currentRoute = "diary"
                            },
                            onReset = vm::resetScanner,
                            onCancel = { currentRoute = "home" }
                        )

                        "diary" -> FoodDiaryScreen(
                            allEntries = allDiary,
                            ramadanMode = profile?.ramadanModeEnabled == true,
                            onAddManual = { entry -> vm.addManualFoodEntry(entry, context = context) },
                            onUpdateEntry = vm::updateFoodEntry,
                            onDeleteEntry = vm::deleteFoodEntry
                        )

                        "coach" -> AiCoachScreen(
                            messages = coachMessages,
                            streamingText = streamingCoachText,
                            isBusy = coachBusy,
                            errorMessage = coachError,
                            onSendMessage = vm::sendCoachMessage
                        )

                        "more" -> MoreHubScreen(
                            firstName = profile?.fullName ?: "Friend",
                            walletBalancePkr = walletBalancePkr,
                            currentTier = profile?.subscriptionTier ?: "STARTER",
                            onNavigate = { target ->
                                lastOriginTab = "more"
                                currentRoute = target
                            }
                        )

                        "planner" -> WeeklyMealPlannerScreen(
                            allPlannedMeals = allPlannedMeals,
                            dailyCalorieTarget = profile?.dailyCalorieTarget ?: 2000,
                            dailyProteinTargetG = profile?.dailyProteinTargetG ?: 90,
                            dailyCarbsTargetG = profile?.dailyCarbsTargetG ?: 240,
                            dailyFatTargetG = profile?.dailyFatTargetG ?: 65,
                            ramadanMode = profile?.ramadanModeEnabled == true,
                            isGenerating = plannerGenerating,
                            aiSummary = plannerSummary,
                            aiError = plannerError,
                            onDismissError = vm::clearPlannerError,
                            onGeneratePlan = vm::generateWeeklyMealPlan,
                            onSaveMeal = vm::savePlannedMeal,
                            onDeleteMeal = vm::deletePlannedMeal,
                            onCopyDay = vm::copyDayMeals,
                            onClearDay = vm::clearDayMeals,
                            onLogToDiary = { meal -> vm.logPlannedMealToDiary(meal, context = context) },
                            onBack = { currentRoute = lastOriginTab }
                        )

                        "water" -> WaterTrackerScreen(
                            dailyTargetMl = profile?.dailyWaterTargetMl ?: 2500,
                            allLogs = allWater,
                            reminders = allReminders,
                            smartAlarms = smartAlarms,
                            smartAlarmsSummary = smartAlarmsSummary,
                            smartAlarmsBusy = smartAlarmsBusy,
                            smartAlarmsError = smartAlarmsError,
                            onGenerateSmartAlarms = vm::generateSmartAlarmSchedule,
                            onAddWater = { ml, label -> vm.addWater(ml, label) },
                            onDeleteLog = vm::deleteWaterLog,
                            onSaveReminder = { vm.saveAndScheduleReminder(context, it) },
                            onQueueClockAlarms = { items ->
                                vm.queueClockAlarmsWithSpacing(context, items, delaySeconds = 10)
                            },
                            onNotify = vm::showToast,
                            onBack = { currentRoute = lastOriginTab }
                        )

                        "ramadan" -> RamadanScreen(
                            ramadanEnabled = profile?.ramadanModeEnabled == true,
                            initialCity = profile?.city ?: "Lahore",
                            initialMethod = profile?.prayerMethod ?: 1,
                            scheduleState = ramadanState,
                            onToggleRamadan = vm::toggleRamadanMode,
                            onFetchSchedule = vm::fetchRamadanSchedule,
                            onNotify = vm::showToast,
                            onBack = { currentRoute = lastOriginTab }
                        )

                        "analytics" -> AnalyticsScreen(
                            allEntries = allDiary,
                            allWaterLogs = allWater,
                            calorieTarget = profile?.dailyCalorieTarget ?: 2000,
                            onBack = { currentRoute = lastOriginTab }
                        )

                        "bmi" -> BmiScreen(
                            defaultAge = profile?.age,
                            records = allBmi,
                            onSaveBmi = vm::saveBmi,
                            onDeleteRecord = vm::deleteBmiRecord,
                            onBack = { currentRoute = lastOriginTab }
                        )

                        "wallet" -> WalletReferralScreen(
                            profile = profile,
                            transactions = walletTxs,
                            paymentRequests = paymentRequests,
                            referrals = referrals,
                            onClaimSignupBonus = vm::claimSignupBonus,
                            onApplyReferralCode = vm::applyReferralCode,
                            onSubmitDeposit = vm::submitWalletDeposit,
                            onCancelDepositRequest = vm::cancelPaymentRequest,
                            onNotify = vm::showToast,
                            onBack = { currentRoute = lastOriginTab }
                        )

                        "subscriptions" -> SubscriptionsScreen(
                            profile = profile,
                            plans = plans,
                            paymentRequests = paymentRequests,
                            onSubmitPlanPayment = vm::submitPlanPayment,
                            onCancelRequest = vm::cancelPaymentRequest,
                            onCancelCurrentPlan = vm::cancelCurrentPlan,
                            onBack = { currentRoute = lastOriginTab }
                        )

                        "partner" -> GymPartnerScreen(
                            partner = partner,
                            onSubmitApplication = vm::submitGymPartnerApplication,
                            onBack = { currentRoute = lastOriginTab }
                        )

                        "profile" -> ProfileSettingsScreen(
                            profile = profile,
                            reminders = allReminders,
                            themeMode = themeMode,
                            onThemeModeChange = onThemeModeChange,
                            onEditOnboarding = { showEditOnboarding = true },
                            onSaveProfile = vm::updateProfile,
                            onSaveReminder = { vm.saveAndScheduleReminder(context, it) },
                            onSubmitSupport = vm::submitSupportRequest,
                            onSignOut = {
                                signOut(credentialManager, scope, onSignOutComplete = onSignedOut)
                            },
                            onDeleteAccount = {
                                vm.deleteAccount {
                                    signOut(credentialManager, scope, onSignOutComplete = onSignedOut)
                                }
                            },
                            onBack = { currentRoute = lastOriginTab }
                        )
                    }
                        }
                    }
                }
            }
        }

        if (profile != null && (!profile.onboardingCompleted || showEditOnboarding)) {
            OnboardingDialog(
                initialProfile = profile,
                isEditing = profile.onboardingCompleted,
                onDismiss = { showEditOnboarding = false },
                onComplete = { heightCm, weightKg, age, gender, goal, occupation,
                               wakeHour, wakeMinute, sleepHour, sleepMinute,
                               breakfastHour, breakfastMinute, lunchHour, lunchMinute,
                               dinnerHour, dinnerMinute, targets, addToClockApp ->
                    vm.completeOnboarding(
                        context = context,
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
                        targets = targets,
                        addToClockApp = addToClockApp,
                        isNewAccountOnboarding = !profile.onboardingCompleted
                    )
                    showEditOnboarding = false
                }
            )
        }
    }
}

@Composable
private fun ClockAlarmSyncBanner(
    state: ClockAlarmSyncState,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalAppDarkTheme.current
    val bgColor = if (state.completed) {
        if (isDark) Color(0xFF14532D) else Color(0xFFDCFCE7)
    } else {
        if (isDark) Color(0xFF0C354D) else Color(0xFFE0F2FE)
    }
    val accent = if (state.completed) EmeraldPrimary else Color(0xFF0284C7)
    val contentColor = if (isDark) Color.White else Color(0xFF0F172A)
    val progress = if (state.total > 0) (state.currentIndex.toFloat() / state.total.toFloat()).coerceIn(0f, 1f) else 0f

    Surface(
        color = bgColor,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("clock_alarm_sync_banner"),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (state.completed) Icons.Filled.CheckCircle else Icons.Filled.Alarm,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            state.completed -> "All ${state.savedCount}/${state.total} Alarms Added to Clock"
                            else -> "Saving Alarm ${state.currentIndex.coerceAtLeast(1)} of ${state.total}: ${state.currentLabel}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                    Text(
                        text = when {
                            state.completed -> "All meal & water alarms are confirmed & active."
                            state.secondsUntilNext > 0 -> "Sent ${state.currentTimeText} • Waiting ${state.secondsUntilNext}s before ${state.nextLabel}"
                            else -> "Sending ${state.currentTimeText} to Clock app..."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.8f)
                    )
                }
                if (state.isRunning) {
                    TextButton(onClick = onCancel) {
                        Text("Stop", color = accent, fontWeight = FontWeight.Bold)
                    }
                } else {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = contentColor)
                    }
                }
            }
            if (state.isRunning) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    color = accent,
                    trackColor = accent.copy(alpha = 0.2f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
        }
    }
}

/**
 * Custom Floating Center-Scan Bottom Navigation Bar matching the user's mockup.
 */
@Composable
private fun FloatingScanBottomBar(
    currentRoute: String,
    isSubScreen: Boolean,
    onNavigate: (String) -> Unit
) {
    val isDark = LocalAppDarkTheme.current
    val navSurfaceColor = MaterialTheme.colorScheme.surface
    val navDividerColor = if (isDark) MaterialTheme.colorScheme.outline else SurfaceCardBorder.copy(alpha = 0.7f)
    val scanLabelColor = if (isDark) MaterialTheme.colorScheme.primary else EmeraldDark
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(78.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Bottom Bar Surface
        Surface(
            color = navSurfaceColor,
            shadowElevation = if (isDark) 4.dp else 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                HorizontalDivider(thickness = 1.dp, color = navDividerColor)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BottomTabItem(
                        label = "Home",
                        icon = Icons.Filled.Home,
                        selected = currentRoute == "home",
                        onClick = { onNavigate("home") },
                        modifier = Modifier.weight(1f).testTag("nav_home")
                    )
                    BottomTabItem(
                        label = "Diary",
                        icon = Icons.Filled.MenuBook,
                        selected = currentRoute == "diary",
                        onClick = { onNavigate("diary") },
                        modifier = Modifier.weight(1f).testTag("nav_diary")
                    )
                    // Space for elevated circular Scan button
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onNavigate("scan") }
                            .padding(top = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Scan",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            fontWeight = FontWeight.Bold,
                            color = scanLabelColor
                        )
                    }
                    BottomTabItem(
                        label = "Coach",
                        icon = Icons.Filled.EmojiEvents,
                        selected = currentRoute == "coach",
                        onClick = { onNavigate("coach") },
                        modifier = Modifier.weight(1f).testTag("nav_coach")
                    )
                    BottomTabItem(
                        label = "More",
                        icon = Icons.Filled.GridView,
                        selected = currentRoute == "more" || isSubScreen,
                        onClick = { onNavigate("more") },
                        modifier = Modifier.weight(1f).testTag("nav_more")
                    )
                }
            }
        }

        // Elevated Glowing Green Circular Scan Button with Viewfinder Icon
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-6).dp)
                .size(62.dp)
                .shadow(
                    elevation = 12.dp,
                    shape = CircleShape,
                    ambientColor = EmeraldPrimary.copy(alpha = 0.55f),
                    spotColor = EmeraldPrimary.copy(alpha = 0.55f)
                )
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(BrandGreenBright, EmeraldPrimary, Color(0xFF066E28))
                    )
                )
                .border(3.dp, if (isDark) MaterialTheme.colorScheme.surface else Color.White, CircleShape)
                .clickable { onNavigate("scan") }
                .testTag("nav_scan"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(28.dp)) {
                val w = size.width
                val h = size.height
                val len = w * 0.28f
                val sw = 2.6.dp.toPx()
                val c = Color.White
                // 4 corner viewfinder brackets
                drawLine(c, Offset(0f, 0f), Offset(len, 0f), sw, StrokeCap.Round)
                drawLine(c, Offset(0f, 0f), Offset(0f, len), sw, StrokeCap.Round)
                drawLine(c, Offset(w, 0f), Offset(w - len, 0f), sw, StrokeCap.Round)
                drawLine(c, Offset(w, 0f), Offset(w, len), sw, StrokeCap.Round)
                drawLine(c, Offset(0f, h), Offset(len, h), sw, StrokeCap.Round)
                drawLine(c, Offset(0f, h), Offset(0f, h - len), sw, StrokeCap.Round)
                drawLine(c, Offset(w, h), Offset(w - len, h), sw, StrokeCap.Round)
                drawLine(c, Offset(w, h), Offset(w, h - len), sw, StrokeCap.Round)
                // Horizontal scan line
                drawLine(c, Offset(w * 0.16f, h * 0.5f), Offset(w * 0.84f, h * 0.5f), sw, StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun BottomTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAppDarkTheme.current
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else TextMuted
    Column(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) activeColor else inactiveColor,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            color = if (selected) activeColor else inactiveColor,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 34.dp else 0.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (selected) EmeraldPrimary else Color.Transparent)
        )
    }
}
