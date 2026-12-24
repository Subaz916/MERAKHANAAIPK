package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class MealCategory(val displayName: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner"),
    SNACKS("Snacks"),
    SEHRI("Sehri"),
    IFTAR("Iftar");

    companion object {
        fun fromRaw(raw: String?): MealCategory =
            entries.firstOrNull { it.name == raw } ?: LUNCH
    }
}

enum class DayOfWeekKey(val shortLabel: String, val fullLabel: String, val calendarDay: Int) {
    MON("Mon", "Monday", Calendar.MONDAY),
    TUE("Tue", "Tuesday", Calendar.TUESDAY),
    WED("Wed", "Wednesday", Calendar.WEDNESDAY),
    THU("Thu", "Thursday", Calendar.THURSDAY),
    FRI("Fri", "Friday", Calendar.FRIDAY),
    SAT("Sat", "Saturday", Calendar.SATURDAY),
    SUN("Sun", "Sunday", Calendar.SUNDAY);

    companion object {
        fun fromRaw(raw: String?): DayOfWeekKey =
            entries.firstOrNull { it.name == raw?.uppercase(Locale.US) } ?: MON

        fun today(): DayOfWeekKey {
            val day = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
            return entries.firstOrNull { it.calendarDay == day } ?: MON
        }
    }
}

enum class QuantityUnit(val displayName: String, val approxGramsPerUnit: Double) {
    GRAMS("Grams (g)", 1.0),
    KG("Kilograms (kg)", 1000.0),
    SERVING("Serving", 200.0),
    PIECE("Piece", 80.0),
    BOWL("Bowl", 250.0),
    PLATE("Plate", 320.0),
    CUP("Cup", 220.0);

    companion object {
        fun fromRaw(raw: String?): QuantityUnit =
            entries.firstOrNull { it.name == raw } ?: SERVING
    }
}

enum class FoodSource(val displayName: String) {
    AI_SCAN("AI Scan"),
    MANUAL("Manual");

    companion object {
        fun fromRaw(raw: String?): FoodSource =
            entries.firstOrNull { it.name == raw } ?: MANUAL
    }
}

enum class ConfidenceLevel(val displayName: String) {
    HIGH("High confidence"),
    MEDIUM("Medium confidence"),
    LOW("Low confidence — please review");

    companion object {
        fun fromRaw(raw: String?): ConfidenceLevel =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class SubscriptionTier(val displayName: String) {
    STARTER("Starter"),
    PLUS("Plus"),
    PRO("Pro Family"),
    LIFETIME("Lifetime");

    companion object {
        fun fromRaw(raw: String?): SubscriptionTier =
            entries.firstOrNull { it.name == raw } ?: STARTER
    }
}

enum class PlanStatus(val displayName: String) {
    TRIAL("2-Day Free Trial"),
    ACTIVE("Active"),
    PENDING_PAYMENT("Pending Approval"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): PlanStatus =
            entries.firstOrNull { it.name == raw } ?: TRIAL
    }
}

enum class BillingCycle(val displayName: String, val shortSuffix: String) {
    WEEKLY("Weekly", "/wk"),
    MONTHLY("Monthly", "/mo"),
    YEARLY("Yearly", "/yr"),
    LIFETIME("Lifetime", "one-time");

    companion object {
        fun fromRaw(raw: String?): BillingCycle =
            entries.firstOrNull { it.name == raw?.uppercase(Locale.US) } ?: MONTHLY
    }
}

enum class PaymentMethod(val displayName: String, val accountHint: String, val instructions: String) {
    JAZZCASH("JazzCash", "0300-0000000 (Mera Khana)", "Send via JazzCash app. Upload screenshot or enter TID."),
    EASYPAISA("EasyPaisa", "0345-0000000 (Mera Khana)", "Send via EasyPaisa app. Upload screenshot or enter TID."),
    SADAPAY("SadaPay", "0300-0000000 (SadaPay)", "Transfer via SadaPay / Raast. Upload screenshot or paste Ref ID."),
    ZINDIGI("Zindigi Pay", "0300-0000000 (Zindigi)", "Send via Zindigi app. Upload screenshot or paste confirmation ID.");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: JAZZCASH
    }
}

enum class ReminderType(val displayName: String, val defaultHour: Int, val defaultMinute: Int) {
    WATER("Water Intake", 10, 0),
    BREAKFAST("Breakfast", 8, 30),
    LUNCH("Lunch", 13, 30),
    DINNER("Dinner", 20, 0),
    SNACKS("Evening Snack", 17, 0),
    SEHRI("Sehri", 4, 15),
    IFTAR("Iftar", 18, 15);

    companion object {
        fun fromRaw(raw: String?): ReminderType =
            entries.firstOrNull { it.name == raw } ?: WATER
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String? = null,
    val photoUrl: String? = null,
    val age: Int? = null,
    val dietaryPreferences: String = "Halal, Balanced Pakistani",
    val foodPreferences: String = "",
    val dailyCalorieTarget: Int = 2000,
    val dailyProteinTargetG: Int = 90,
    val dailyCarbsTargetG: Int = 240,
    val dailyFatTargetG: Int = 65,
    val dailyWaterTargetMl: Int = 2500,
    val ramadanModeEnabled: Boolean = false,
    val city: String = "Lahore",
    val prayerMethod: Int = 1,
    val subscriptionTier: String = SubscriptionTier.STARTER.name,
    val planStatus: String = PlanStatus.TRIAL.name,
    val trialEndsAtMs: Long = 0L,
    val referralCode: String = "",
    val referredByCode: String = "",
    val heightCm: Double? = null,
    val weightKg: Double? = null,
    val gender: String = "Male",
    val goal: String = NutritionGoal.MAINTAIN.name,
    val occupation: String = "Student",
    val wakeHour: Int = 7,
    val wakeMinute: Int = 0,
    val sleepHour: Int = 23,
    val sleepMinute: Int = 0,
    val breakfastHour: Int = 8,
    val breakfastMinute: Int = 30,
    val lunchHour: Int = 13,
    val lunchMinute: Int = 30,
    val dinnerHour: Int = 20,
    val dinnerMinute: Int = 0,
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isTrialExpired(nowMs: Long = System.currentTimeMillis()): Boolean =
        planStatus == PlanStatus.TRIAL.name && trialEndsAtMs > 0L && nowMs >= trialEndsAtMs

    fun hasAppAccess(nowMs: Long = System.currentTimeMillis()): Boolean =
        when (planStatus) {
            PlanStatus.ACTIVE.name -> true
            PlanStatus.TRIAL.name -> trialEndsAtMs == 0L || nowMs < trialEndsAtMs
            else -> false
        }
}

enum class NutritionGoal(
    val displayName: String,
    val subtitle: String,
    val calorieDelta: Int,
    val proteinPct: Double,
    val carbsPct: Double,
    val fatPct: Double
) {
    LOSE_WEIGHT("Lose Weight", "Healthy fat loss", -450, 0.30, 0.42, 0.28),
    MAINTAIN("Stay Balanced", "Maintain weight", 0, 0.25, 0.48, 0.27),
    GAIN_WEIGHT("Gain Weight", "Steady surplus", 400, 0.24, 0.50, 0.26),
    MUSCLE_GAIN("Build Muscle", "High-protein lean gain", 250, 0.32, 0.44, 0.24);

    companion object {
        fun fromRaw(raw: String?): NutritionGoal =
            entries.firstOrNull { it.name == raw } ?: MAINTAIN
    }
}

enum class OccupationType(
    val displayName: String,
    val activityFactor: Double,
    val waterBonusMl: Int
) {
    STUDENT("Student", 1.375, 200),
    OFFICE_WORKER("Office Worker", 1.25, 100),
    BUSINESS_OWNER("Business Owner", 1.375, 200),
    HOMEMAKER("Homemaker", 1.45, 250),
    ATHLETE("Fitness / Worker", 1.65, 500),
    OTHER("Other", 1.35, 150);

    companion object {
        fun fromDisplay(raw: String?): OccupationType =
            entries.firstOrNull { it.displayName.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: STUDENT
    }
}

data class CalculatedTargets(
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val waterMl: Int,
    val recommendedWaterIntervalHours: Int
)

object OnboardingCalculator {
    fun calculateTargets(
        heightCm: Double,
        weightKg: Double,
        age: Int,
        gender: String,
        goal: NutritionGoal,
        occupation: OccupationType,
        wakeHour: Int,
        sleepHour: Int
    ): CalculatedTargets {
        val h = heightCm.coerceIn(100.0, 250.0)
        val w = weightKg.coerceIn(25.0, 250.0)
        val a = age.coerceIn(10, 100)
        val bmr = when {
            gender.equals("Female", ignoreCase = true) -> (10.0 * w) + (6.25 * h) - (5.0 * a) - 161.0
            gender.equals("Male", ignoreCase = true) -> (10.0 * w) + (6.25 * h) - (5.0 * a) + 5.0
            else -> (10.0 * w) + (6.25 * h) - (5.0 * a) - 78.0
        }
        val tdee = bmr * occupation.activityFactor
        val targetCalories = (tdee + goal.calorieDelta).roundToInt().coerceIn(1200, 4800)
        val proteinG = ((targetCalories * goal.proteinPct) / 4.0).roundToInt().coerceIn(45, 320)
        val carbsG = ((targetCalories * goal.carbsPct) / 4.0).roundToInt().coerceIn(60, 650)
        val fatG = ((targetCalories * goal.fatPct) / 9.0).roundToInt().coerceIn(30, 180)
        val rawWater = (w * 35.0).roundToInt() + occupation.waterBonusMl
        val waterMl = ((rawWater + 125) / 250 * 250).coerceIn(1750, 5000)

        val awakeHours = if (sleepHour > wakeHour) sleepHour - wakeHour else (24 - wakeHour + sleepHour)
        val safeAwake = awakeHours.coerceIn(8, 20)
        val intervalHours = (safeAwake / (waterMl / 350.0).coerceAtLeast(4.0)).roundToInt().coerceIn(1, 3)

        return CalculatedTargets(
            calories = targetCalories,
            proteinG = proteinG,
            carbsG = carbsG,
            fatG = fatG,
            waterMl = waterMl,
            recommendedWaterIntervalHours = intervalHours
        )
    }

    fun formatTime12h(hour: Int, minute: Int): String {
        val h = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val amPm = if (h < 12) "AM" else "PM"
        val h12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
    }
}

@Keep
@IgnoreExtraProperties
data class FoodDiaryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val foodName: String = "",
    val category: String = "Pakistani Main",
    val mealCategory: String = MealCategory.LUNCH.name,
    val dateKey: String = DateUtils.todayKey(),
    val quantityAmount: Double = 1.0,
    val quantityUnit: String = QuantityUnit.SERVING.name,
    val estimatedGrams: Double = 200.0,
    val calories: Double = 0.0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val sugarG: Double = 0.0,
    val ingredients: String = "",
    val source: String = FoodSource.MANUAL.name,
    val confidence: String = ConfidenceLevel.MEDIUM.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WaterLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = DateUtils.todayKey(),
    val amountMl: Int = 250,
    val unitLabel: String = "250 mL",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BmiRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val heightCm: Double = 170.0,
    val weightKg: Double = 70.0,
    val age: Int = 25,
    val sex: String = "Prefer not to say",
    val bmiValue: Double = 24.2,
    val interpretation: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiConversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Nutrition Chat",
    val lastMessagePreview: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReminderConfig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = ReminderType.WATER.name,
    val label: String = "Water Intake",
    val enabled: Boolean = false,
    val hour: Int = 10,
    val minute: Int = 0,
    val frequencyHours: Int = 2,
    val quietStartHour: Int = 22,
    val quietEndHour: Int = 7,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val amountPkr: Int = 0,
    val type: String = "SIGNUP_BONUS",
    val status: String = "COMPLETED",
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Referral(
    @DocumentId val id: String = "",
    val referrerUid: String = "",
    val referredUid: String = "",
    val referredName: String = "",
    val referralCode: String = "",
    val status: String = "pending_verification",
    val rewardAmountPkr: Int = 30,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GymPartner(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val gymName: String = "",
    val city: String = "Lahore",
    val contactPhone: String = "",
    val ownerCnic: String = "",
    val bankName: String = "",
    val bankAccountTitle: String = "",
    val bankAccountNumber: String = "",
    val chequePhotoBase64: String = "",
    val referralCode: String = "",
    val status: String = "pending",
    val commissionRatePct: Int = 50,
    val referredUsersCount: Int = 0,
    val payingCustomersCount: Int = 0,
    val pendingCommissionPkr: Int = 0,
    val approvedCommissionPkr: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubscriptionPlan(
    @DocumentId val id: String = "",
    val tier: String = SubscriptionTier.STARTER.name,
    val title: String = "",
    val subtitle: String = "",
    val promoPricePkr: Int = 0,
    val weeklyPricePkr: Int = 0,
    val monthlyPricePkr: Int = 0,
    val yearlyPricePkr: Int = 0,
    val lifetimePricePkr: Int = 0,
    val dailyScanLimit: Int = 5,
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val subject: String = "",
    val message: String = "",
    val status: String = "open",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val action: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlannedMeal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dayOfWeek: String = DayOfWeekKey.MON.name,
    val mealCategory: String = MealCategory.LUNCH.name,
    val dishName: String = "",
    val portionText: String = "1 serving",
    val calories: Double = 0.0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val notes: String = "",
    val aiGenerated: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val purpose: String = "PLAN_PURCHASE",
    val planTier: String = SubscriptionTier.PLUS.name,
    val billingCycle: String = BillingCycle.MONTHLY.name,
    val paymentMethod: String = PaymentMethod.JAZZCASH.name,
    val amountPkr: Int = 0,
    val senderAccount: String = "",
    val transactionId: String = "",
    val screenshotBase64: String = "",
    val status: String = "PENDING_VERIFICATION",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class SmartAlarmItem(
    val hour: Int,
    val minute: Int,
    val type: String, // "WATER" or "BREAKFAST"/"LUNCH"/"DINNER"
    val label: String,
    val reason: String
)

/**
 * Editable AI-detected food item with base per-gram nutrition for instant recalculation
 * when the user switches quantity units (grams, kg, serving, piece, bowl, plate, cup).
 */
data class DetectedFoodItem(
    val localId: String,
    val foodName: String,
    val category: String,
    val baseGrams: Double,
    val baseCalories: Double,
    val baseProteinG: Double,
    val baseCarbsG: Double,
    val baseFatG: Double,
    val baseFiberG: Double,
    val baseSugarG: Double,
    val ingredients: String,
    val confidence: ConfidenceLevel,
    val uncertaintyNote: String = "",
    val quantityAmount: Double = baseGrams,
    val quantityUnit: QuantityUnit = QuantityUnit.GRAMS,
    val selected: Boolean = true
) {
    val effectiveGrams: Double
        get() = when (quantityUnit) {
            QuantityUnit.GRAMS -> quantityAmount
            QuantityUnit.KG -> quantityAmount * 1000.0
            QuantityUnit.SERVING -> quantityAmount * baseGrams.coerceAtLeast(100.0)
            else -> quantityAmount * quantityUnit.approxGramsPerUnit
        }.coerceAtLeast(1.0)

    private val factor: Double
        get() = effectiveGrams / baseGrams.coerceAtLeast(1.0)

    val calories: Double get() = baseCalories * factor
    val proteinG: Double get() = baseProteinG * factor
    val carbsG: Double get() = baseCarbsG * factor
    val fatG: Double get() = baseFatG * factor
    val fiberG: Double get() = baseFiberG * factor
    val sugarG: Double get() = baseSugarG * factor
}

data class DailyNutritionTotals(
    val calories: Double = 0.0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val sugarG: Double = 0.0,
    val mealCount: Int = 0
)

fun List<FoodDiaryEntry>.sumTotals(): DailyNutritionTotals = DailyNutritionTotals(
    calories = sumOf { it.calories },
    proteinG = sumOf { it.proteinG },
    carbsG = sumOf { it.carbsG },
    fatG = sumOf { it.fatG },
    fiberG = sumOf { it.fiberG },
    sugarG = sumOf { it.sugarG },
    mealCount = size
)

object DateUtils {
    private val keyFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayFormat get() = SimpleDateFormat("EEE, d MMM", Locale.getDefault())
    private val fullDateFormat get() = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault())
    private val timeFormat get() = SimpleDateFormat("h:mm a", Locale.getDefault())

    fun todayKey(): String = keyFormat.format(Date())

    fun offsetDateKey(dateKey: String, deltaDays: Int): String {
        val cal = Calendar.getInstance()
        cal.time = keyFormat.parse(dateKey) ?: Date()
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        return keyFormat.format(cal.time)
    }

    fun displayDate(dateKey: String): String {
        val today = todayKey()
        if (dateKey == today) return "Today"
        if (dateKey == offsetDateKey(today, -1)) return "Yesterday"
        val parsed = keyFormat.parse(dateKey) ?: return dateKey
        return displayFormat.format(parsed)
    }

    fun fullDisplayToday(): String = fullDateFormat.format(Date())

    fun formatTimestamp(ts: Timestamp?): String {
        if (ts == null) return "Just now"
        return timeFormat.format(ts.toDate())
    }

    fun lastNDates(days: Int): List<String> {
        val today = todayKey()
        return (days - 1 downTo 0).map { offset -> offsetDateKey(today, -offset) }
    }

    fun shortDayLabel(dateKey: String): String {
        val parsed = keyFormat.parse(dateKey) ?: return dateKey.takeLast(2)
        return SimpleDateFormat("d MMM", Locale.getDefault()).format(parsed)
    }
}

object BmiHelper {
    fun calculate(heightCm: Double, weightKg: Double): Double {
        val heightM = (heightCm / 100.0).coerceAtLeast(0.4)
        return ((weightKg / (heightM * heightM)) * 10.0).roundToInt() / 10.0
    }

    fun interpret(bmi: Double, age: Int): String {
        if (age < 18) {
            return "Under 18: Adult BMI categories do not apply. Growth and development require age- and sex-specific clinical charts — please consult a pediatrician or healthcare professional."
        }
        val category = when {
            bmi < 18.5 -> "Below standard adult reference range (underweight)"
            bmi < 23.0 -> "Healthy range (South Asian reference)"
            bmi < 25.0 -> "Upper-normal / monitor (South Asian cut-off ~23)"
            bmi < 30.0 -> "Above standard reference range (overweight)"
            else -> "Elevated range — consider consulting a doctor or dietitian"
        }
        return "$category. BMI is a screening tool only and does not measure body composition or overall health."
    }
}

object PakistanCities {
    val list = listOf(
        "Lahore",
        "Karachi",
        "Islamabad",
        "Rawalpindi",
        "Faisalabad",
        "Multan",
        "Peshawar",
        "Quetta",
        "Hyderabad",
        "Sialkot",
        "Gujranwala",
        "Bahawalpur"
    )
}

data class QuickPakistaniDish(
    val name: String,
    val defaultMeal: MealCategory,
    val portion: String,
    val calories: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val tip: String
)

object PakistaniMealCatalog {
    val dishes = listOf(
        QuickPakistaniDish("2 Boiled Eggs + 1 Whole Wheat Roti", MealCategory.BREAKFAST, "2 eggs + 1 roti", 320.0, 17.0, 30.0, 13.0, "High-protein desi breakfast"),
        QuickPakistaniDish("Egg Bhurji + 1 Chapati", MealCategory.BREAKFAST, "1 bowl + 1 chapati", 350.0, 16.0, 32.0, 16.0, "Cook with 1 tsp oil"),
        QuickPakistaniDish("Oats Daliya with Milk & Dates", MealCategory.BREAKFAST, "1 bowl (300g)", 310.0, 11.0, 50.0, 7.0, "Great for sustained energy & Sehri"),
        QuickPakistaniDish("Whole Wheat Paratha + Low-Fat Dahi", MealCategory.BREAKFAST, "1 light paratha + 1/2 cup dahi", 390.0, 10.0, 48.0, 17.0, "Go light on ghee"),
        QuickPakistaniDish("Chana Masala + 1 Roti", MealCategory.BREAKFAST, "1 bowl + 1 roti", 360.0, 14.0, 56.0, 9.0, "High fiber weekend classic"),
        QuickPakistaniDish("Chicken Biryani (Home Style)", MealCategory.LUNCH, "1 plate (280g)", 480.0, 26.0, 58.0, 15.0, "Pair with raita & kachumber salad"),
        QuickPakistaniDish("Daal Chawal + Salad", MealCategory.LUNCH, "1 bowl daal + 1 cup rice", 440.0, 16.0, 68.0, 10.0, "Balanced plant protein lunch"),
        QuickPakistaniDish("Chicken Karahi + 1 Roti", MealCategory.LUNCH, "1 bowl + 1 roti", 490.0, 33.0, 34.0, 24.0, "Ask for less oil / light gravy"),
        QuickPakistaniDish("Mutton Pulao + Raita", MealCategory.LUNCH, "1 plate (300g)", 540.0, 24.0, 56.0, 24.0, "Enjoy mindfully with fresh salad"),
        QuickPakistaniDish("Chicken Tikka Wrap (Whole Wheat)", MealCategory.LUNCH, "1 large roti wrap", 430.0, 35.0, 38.0, 14.0, "Mint chutney instead of mayo"),
        QuickPakistaniDish("Grilled Chicken Seekh Kebab + Salad", MealCategory.DINNER, "2 skewers + salad + chutney", 380.0, 34.0, 14.0, 20.0, "Light protein-rich dinner"),
        QuickPakistaniDish("Chicken Shorba Salan + 1 Roti", MealCategory.DINNER, "1 bowl + 1 roti", 390.0, 29.0, 36.0, 14.0, "Lighter gravy than restaurant curry"),
        QuickPakistaniDish("Palak Paneer / Saag + 1 Roti", MealCategory.DINNER, "1 bowl + 1 roti", 370.0, 14.0, 36.0, 18.0, "Iron & calcium rich"),
        QuickPakistaniDish("Chicken Haleem (Light Oil)", MealCategory.DINNER, "1 bowl (260g)", 410.0, 22.0, 46.0, 14.0, "Top with ginger, lemon & green chili"),
        QuickPakistaniDish("Bhindi / Mix Sabzi + 1 Roti", MealCategory.DINNER, "1 bowl + 1 roti", 310.0, 9.0, 44.0, 11.0, "Great light evening meal"),
        QuickPakistaniDish("Chana Chaat (Light Papri)", MealCategory.SNACKS, "1 bowl (200g)", 220.0, 9.0, 34.0, 5.0, "Add fresh tomatoes, cucumber & lemon"),
        QuickPakistaniDish("Dahi Bhallay (Baked / Homemade)", MealCategory.SNACKS, "1 small bowl", 210.0, 8.0, 28.0, 7.0, "Low-fat yogurt keeps calories modest"),
        QuickPakistaniDish("Roasted Makhana + Almonds", MealCategory.SNACKS, "1 handful (35g)", 170.0, 5.0, 18.0, 9.0, "Crunchy evening chai companion"),
        QuickPakistaniDish("Namkeen Lassi (Low-Fat Yogurt)", MealCategory.SNACKS, "1 tall glass (250mL)", 120.0, 6.0, 11.0, 5.0, "Refreshing & hydrating"),
        QuickPakistaniDish("Fruit Chaat (No Added Sugar)", MealCategory.SNACKS, "1 medium bowl", 150.0, 2.0, 36.0, 1.0, "Naturally sweet with chaat masala"),
        QuickPakistaniDish("2 Dates + Water + Fruit Chaat", MealCategory.IFTAR, "2 dates + 1 small bowl", 180.0, 2.0, 44.0, 1.0, "Gentle Sunnah-style fast breaker"),
        QuickPakistaniDish("Grilled Chicken Tikka + 1 Whole Wheat Roti", MealCategory.SEHRI, "150g tikka + 1 roti + dahi", 420.0, 36.0, 38.0, 13.0, "Keeps you full through the fast")
    )
}
