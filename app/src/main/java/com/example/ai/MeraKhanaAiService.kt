package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.ConfidenceLevel
import com.example.data.DailyNutritionTotals
import com.example.data.DayOfWeekKey
import com.example.data.DetectedFoodItem
import com.example.data.FoodDiaryEntry
import com.example.data.MealCategory
import com.example.data.PlannedMeal
import com.example.data.QuantityUnit
import com.example.data.SmartAlarmItem
import com.example.data.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "MeraKhanaAI"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class FoodScanResult(
    val overallSummary: String,
    val uncertaintyWarning: String,
    val items: List<DetectedFoodItem>
)

class MeraKhanaAiService {

    private val foodScanSchema = Schema.obj(
        properties = mapOf(
            "overallSummary" to Schema.string(
                description = "Brief 1-sentence summary of the detected Pakistani or international meal"
            ),
            "uncertaintyWarning" to Schema.string(
                description = "Empty string if confident, or clear note reminding user to verify portion/oil/hidden ingredients"
            ),
            "items" to Schema.array(
                description = "List of distinct food items visible on the plate or table",
                items = Schema.obj(
                    properties = mapOf(
                        "foodName" to Schema.string(description = "Specific dish name, e.g. Chicken Biryani, Whole Wheat Roti, Chicken Karahi"),
                        "category" to Schema.string(description = "Category like Pakistani Main, Bread, Curry, Snack, Salad, Drink, Dessert, International"),
                        "estimatedGrams" to Schema.double(description = "Estimated edible portion weight in grams"),
                        "calories" to Schema.double(description = "Estimated kcal for that portion"),
                        "proteinG" to Schema.double(description = "Protein in grams"),
                        "carbsG" to Schema.double(description = "Carbohydrates in grams"),
                        "fatG" to Schema.double(description = "Fat in grams"),
                        "fiberG" to Schema.double(description = "Fiber in grams"),
                        "sugarG" to Schema.double(description = "Sugar in grams"),
                        "ingredients" to Schema.string(description = "Main ingredients separated by commas"),
                        "confidence" to Schema.enumeration(
                            values = listOf("HIGH", "MEDIUM", "LOW"),
                            description = "Confidence level in dish identification"
                        ),
                        "uncertaintyNote" to Schema.string(description = "Optional uncertainty note for visually similar dishes or cooking oil"),
                        "suggestedUnit" to Schema.enumeration(
                            values = listOf("GRAMS", "SERVING", "PIECE", "BOWL", "PLATE", "CUP"),
                            description = "Most natural serving unit for this item"
                        )
                    ),
                    optionalProperties = listOf("uncertaintyNote")
                )
            )
        )
    )

    private val scannerSystemInstruction = content {
        text(
            """
            You are Mera Khana AI, a Pakistani and international food recognition expert.
            When inspecting food photos:
            - Identify specific Pakistani dishes accurately (e.g., distinguish Chicken Biryani vs Beef Biryani vs Pulao, Chicken Karahi vs Mutton Karahi, Roti vs Chapati vs Paratha vs Naan, Haleem vs Nihari, Seekh Kebab vs Chapli Kebab, Dahi Bhallay vs Chana Chaat, Samosa, Pakora, Lassi, Dal Chawal, Halwa Puri, Kheer, Gulab Jamun).
            - If multiple foods appear on a plate (for example roti + chicken karahi + kachumber salad + raita), return each as a separate item in the items array.
            - Always give realistic portion weights and honest estimates accounting for typical Pakistani home/restaurant oil and ghee usage.
            - If the image is unclear, dark, partially visible, or visually ambiguous, set confidence to LOW or MEDIUM and explain clearly in uncertaintyWarning.
            - Never claim image-based estimates are exact lab measurements.
            - If no food is visible, return an empty items array and clearly explain in uncertaintyWarning.
            """.trimIndent()
        )
    }

    private fun scannerConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = foodScanSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryScannerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = scannerConfig(ThinkingLevel.LOW),
            systemInstruction = scannerSystemInstruction
        )
    }

    private val fallbackScannerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = scannerConfig(ThinkingLevel.MINIMAL),
            systemInstruction = scannerSystemInstruction
        )
    }

    private val coachSystemInstruction = content {
        text(
            """
            You are Mera Khana AI Coach, a warm, knowledgeable, culturally aware nutrition assistant tailored for Pakistan.
            Rules:
            - Ground diary-related answers strictly in the user's real nutrition snapshot provided in the prompt. Never invent food entries or fake stats.
            - Understand Pakistani dishes (Chicken Biryani, Karahi, Daal Chawal, Roti, Paratha, Haleem, Nihari, Chana Chaat, Lassi, Sehri & Iftar foods) and international cuisine.
            - Clarify that calorie and macro figures from photos are estimates, not exact measurements.
            - Give balanced, practical, age-appropriate guidance. Never encourage extreme dieting, meal skipping, starvation, or body-shaming.
            - Recommend consulting a registered dietitian or physician for medical conditions (diabetes, pregnancy, kidney disease, eating disorders, or under-18 growth concerns).
            - Keep answers crisp, scannable, and supportive with bullet points when helpful.
            """.trimIndent()
        )
    }

    private fun coachConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryCoachModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = coachConfig(ThinkingLevel.LOW),
            systemInstruction = coachSystemInstruction
        )
    }

    private val fallbackCoachModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = coachConfig(ThinkingLevel.MINIMAL),
            systemInstruction = coachSystemInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun scaleBitmapForUpload(bitmap: Bitmap, maxDimension: Int = 1280): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDimension) return bitmap
        val ratio = maxDimension.toFloat() / largest.toFloat()
        val width = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val height = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }

    suspend fun analyzeFoodImage(bitmap: Bitmap): Result<FoodScanResult> {
        return try {
            val scaled = scaleBitmapForUpload(bitmap)
            val prompt = content {
                image(scaled)
                text(
                    "Identify every visible Pakistani or international food item in this photo. " +
                        "Estimate realistic portions, ingredients, calories, protein, carbs, fat, fiber, and sugar."
                )
            }

            val jsonString = runWithFallback(
                primary = primaryScannerModel,
                fallback = fallbackScannerModel
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("AI returned an empty response. Please try again."))
            }

            val root = JSONObject(jsonString)
            val summary = root.optString("overallSummary", "Detected meal items ready for review.")
            val warning = root.optString("uncertaintyWarning", "")
            val itemsArr = root.optJSONArray("items")
            val items = mutableListOf<DetectedFoodItem>()

            if (itemsArr != null) {
                for (i in 0 until itemsArr.length()) {
                    val obj = itemsArr.getJSONObject(i)
                    val baseGrams = obj.optDouble("estimatedGrams", 200.0).coerceAtLeast(10.0)
                    val unit = QuantityUnit.fromRaw(obj.optString("suggestedUnit", "GRAMS"))
                    val initialAmount = when (unit) {
                        QuantityUnit.GRAMS -> baseGrams
                        QuantityUnit.KG -> baseGrams / 1000.0
                        QuantityUnit.SERVING -> 1.0
                        else -> (baseGrams / unit.approxGramsPerUnit).coerceAtLeast(0.5)
                            .let { (it * 2).roundToInt() / 2.0 }
                    }
                    items.add(
                        DetectedFoodItem(
                            localId = UUID.randomUUID().toString(),
                            foodName = obj.optString("foodName", "Food Item"),
                            category = obj.optString("category", "Pakistani Main"),
                            baseGrams = baseGrams,
                            baseCalories = obj.optDouble("calories", 0.0).coerceAtLeast(0.0),
                            baseProteinG = obj.optDouble("proteinG", 0.0).coerceAtLeast(0.0),
                            baseCarbsG = obj.optDouble("carbsG", 0.0).coerceAtLeast(0.0),
                            baseFatG = obj.optDouble("fatG", 0.0).coerceAtLeast(0.0),
                            baseFiberG = obj.optDouble("fiberG", 0.0).coerceAtLeast(0.0),
                            baseSugarG = obj.optDouble("sugarG", 0.0).coerceAtLeast(0.0),
                            ingredients = obj.optString("ingredients", ""),
                            confidence = ConfidenceLevel.fromRaw(obj.optString("confidence", "MEDIUM")),
                            uncertaintyNote = obj.optString("uncertaintyNote", ""),
                            quantityAmount = initialAmount,
                            quantityUnit = unit,
                            selected = true
                        )
                    )
                }
            }

            Result.success(
                FoodScanResult(
                    overallSummary = summary,
                    uncertaintyWarning = warning,
                    items = items
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Food scan timed out", e)
            Result.failure(Exception("Food scan timed out. Check your internet connection and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Food scan failed", e)
            Result.failure(e)
        }
    }

    suspend fun streamCoachReply(
        history: List<Pair<String, String>>,
        userMessage: String,
        profile: UserProfile?,
        todayEntries: List<FoodDiaryEntry>,
        todayTotals: DailyNutritionTotals,
        todayWaterMl: Int,
        onChunk: (String) -> Unit
    ): Result<String> {
        return try {
            val diaryContext = buildString {
                appendLine("=== USER CONTEXT (Real Database Snapshot) ===")
                appendLine("Name: ${profile?.fullName ?: "User"}")
                appendLine("City: ${profile?.city ?: "Pakistan"}")
                appendLine("Dietary Preferences: ${profile?.dietaryPreferences ?: "Halal, Balanced Pakistani"}")
                appendLine("Ramadan Mode: ${if (profile?.ramadanModeEnabled == true) "ON" else "OFF"}")
                appendLine("Daily Targets: ${profile?.dailyCalorieTarget ?: 2000} kcal | Protein ${profile?.dailyProteinTargetG ?: 90}g | Carbs ${profile?.dailyCarbsTargetG ?: 240}g | Fat ${profile?.dailyFatTargetG ?: 65}g | Water ${profile?.dailyWaterTargetMl ?: 2500} mL")
                appendLine("Today's Consumed Totals: ${todayTotals.calories.roundToInt()} kcal | Protein ${todayTotals.proteinG.roundToInt()}g | Carbs ${todayTotals.carbsG.roundToInt()}g | Fat ${todayTotals.fatG.roundToInt()}g | Fiber ${todayTotals.fiberG.roundToInt()}g | Water $todayWaterMl mL")
                if (todayEntries.isEmpty()) {
                    appendLine("Today's Food Diary: No meals logged yet today.")
                } else {
                    appendLine("Today's Food Diary Entries:")
                    todayEntries.forEach { entry ->
                        appendLine("- [${entry.mealCategory}] ${entry.foodName} (${entry.estimatedGrams.roundToInt()}g): ${entry.calories.roundToInt()} kcal, P ${entry.proteinG.roundToInt()}g, C ${entry.carbsG.roundToInt()}g, F ${entry.fatG.roundToInt()}g (${entry.source})")
                    }
                }
                appendLine("=== END CONTEXT ===")
            }

            val chatHistory: List<Content> = history.takeLast(14).map { (role, text) ->
                content(role = if (role == "model") "model" else "user") { text(text) }
            }

            val groundedPrompt = "$diaryContext\n\nUser Question: $userMessage"

            val fullReply = runWithFallback(
                primary = primaryCoachModel,
                fallback = fallbackCoachModel
            ) { model ->
                val chat = model.startChat(history = chatHistory)
                val buffer = StringBuilder()
                chat.sendMessageStream(groundedPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onChunk(buffer.toString())
                    }
                }
                buffer.toString()
            }

            if (fullReply.isBlank()) {
                Result.failure(IllegalStateException("Coach returned an empty response."))
            } else {
                Result.success(fullReply)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Coach reply timed out", e)
            Result.failure(Exception("AI Coach timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Coach reply failed", e)
            Result.failure(e)
        }
    }

    private val weeklyMealPlanSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "1-sentence overview of the Pakistani weekly meal plan"),
            "meals" to Schema.array(
                description = "28 meals covering MON..SUN with 4 slots per day matching the requested meal categories",
                items = Schema.obj(
                    properties = mapOf(
                        "dayOfWeek" to Schema.enumeration(
                            values = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"),
                            description = "Day of week code"
                        ),
                        "mealCategory" to Schema.enumeration(
                            values = listOf("BREAKFAST", "LUNCH", "DINNER", "SNACKS", "SEHRI", "IFTAR"),
                            description = "Meal slot category"
                        ),
                        "dishName" to Schema.string(description = "Authentic Pakistani dish name, e.g. Chicken Karahi & 1 Whole Wheat Roti"),
                        "portionText" to Schema.string(description = "Practical household portion like 1 bowl + 1 roti, 1 plate (280g)"),
                        "calories" to Schema.double(description = "Estimated kcal for this meal"),
                        "proteinG" to Schema.double(description = "Protein in grams"),
                        "carbsG" to Schema.double(description = "Carbohydrates in grams"),
                        "fatG" to Schema.double(description = "Fat in grams"),
                        "notes" to Schema.string(description = "Short Pakistani kitchen tip, e.g. less oil, pair with raita & salad")
                    )
                )
            )
        )
    )

    private val plannerSystemInstruction = content {
        text(
            """
            You are Mera Khana AI Meal Planner, an expert nutritionist specializing in everyday Pakistani home-style cuisine.
            Rules:
            - Create practical, varied 7-day meal plans (MON through SUN) using authentic Pakistani foods: Chicken/Beef Biryani, Pulao, Chicken/Mutton Karahi, Daal Chawal, Whole Wheat Roti/Chapati, Egg Bhurji, Chana Masala, Oats Daliya, Haleem, Nihari (light home portions), Seekh Kebab, Chicken Tikka, Bhindi/Mix Sabzi, Palak Paneer, Chana Chaat, Dahi Bhallay, Fruit Chaat, Raita, Lassi, dates, etc.
            - Keep every dish halal and realistic for Pakistani households (no exotic expensive hard-to-find ingredients).
            - Ensure each day's 4 meals add up close to the user's daily calorie target (within roughly ±100 kcal).
            - Balance variety across the week — do not repeat the exact same lunch or dinner every single day.
            - Keep notes concise (under 70 characters) with practical cooking/oil/pairing tips.
            - Always return valid JSON matching the exact responseSchema.
            """.trimIndent()
        )
    }

    private fun plannerConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = weeklyMealPlanSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryPlannerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = plannerConfig(ThinkingLevel.LOW),
            systemInstruction = plannerSystemInstruction
        )
    }

    private val fallbackPlannerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = plannerConfig(ThinkingLevel.MINIMAL),
            systemInstruction = plannerSystemInstruction
        )
    }

    suspend fun generateWeeklyMealPlan(
        dailyCalorieTarget: Int,
        goalFocus: String,
        dietPreference: String,
        customNotes: String,
        ramadanMode: Boolean,
        city: String
    ): Result<Pair<String, List<PlannedMeal>>> {
        return try {
            val slots = if (ramadanMode) "SEHRI, IFTAR, DINNER, SNACKS" else "BREAKFAST, LUNCH, DINNER, SNACKS"
            val prompt = buildString {
                appendLine("Generate a complete 7-day (MON, TUE, WED, THU, FRI, SAT, SUN) Pakistani meal plan.")
                appendLine("Exactly 4 meals per day (28 total) using these exact mealCategory values: $slots.")
                appendLine("Daily Calorie Target: $dailyCalorieTarget kcal per day.")
                appendLine("Goal Focus: $goalFocus")
                appendLine("Dietary Style: $dietPreference")
                appendLine("User City / Region context: $city, Pakistan")
                if (customNotes.isNotBlank()) {
                    appendLine("User preferences / exclusions: ${customNotes.trim()}")
                }
            }

            val jsonString = runWithFallback(
                primary = primaryPlannerModel,
                fallback = fallbackPlannerModel
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("AI returned an empty meal plan. Please try again."))
            }

            val root = JSONObject(jsonString)
            val summary = root.optString("summary", "7-day Pakistani meal plan generated for $dailyCalorieTarget kcal/day.")
            val arr = root.optJSONArray("meals")
                ?: return Result.failure(IllegalStateException("Meal plan JSON was missing meals array."))

            val meals = mutableListOf<PlannedMeal>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                meals.add(
                    PlannedMeal(
                        dayOfWeek = DayOfWeekKey.fromRaw(obj.optString("dayOfWeek")).name,
                        mealCategory = MealCategory.fromRaw(obj.optString("mealCategory")).name,
                        dishName = obj.optString("dishName", "Pakistani Meal").take(140),
                        portionText = obj.optString("portionText", "1 serving").take(80),
                        calories = obj.optDouble("calories", 400.0).coerceIn(0.0, 5000.0),
                        proteinG = obj.optDouble("proteinG", 15.0).coerceIn(0.0, 500.0),
                        carbsG = obj.optDouble("carbsG", 45.0).coerceIn(0.0, 800.0),
                        fatG = obj.optDouble("fatG", 12.0).coerceIn(0.0, 400.0),
                        notes = obj.optString("notes", "").take(300),
                        aiGenerated = true
                    )
                )
            }

            if (meals.isEmpty()) {
                Result.failure(IllegalStateException("No meals were generated. Please try again."))
            } else {
                Result.success(summary to meals)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Weekly meal plan generation timed out", e)
            Result.failure(Exception("Meal plan generation timed out. Check your internet connection and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Weekly meal plan generation failed", e)
            Result.failure(e)
        }
    }

    private val smartAlarmSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Brief 1-sentence hydration & meal rhythm summary"),
            "alarms" to Schema.array(
                description = "8 to 10 smart daily alarms combining water reminders and core meal reminders",
                items = Schema.obj(
                    properties = mapOf(
                        "hour" to Schema.integer(description = "24-hour format 0..23"),
                        "minute" to Schema.integer(description = "Minute 0..59"),
                        "type" to Schema.enumeration(
                            values = listOf("WATER", "BREAKFAST", "LUNCH", "DINNER"),
                            description = "Alarm type"
                        ),
                        "label" to Schema.string(description = "Short friendly alarm title"),
                        "reason" to Schema.string(description = "Brief 1-line why this timing helps")
                    )
                )
            )
        )
    )

    private fun alarmConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = smartAlarmSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryAlarmModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = alarmConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackAlarmModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = alarmConfig(ThinkingLevel.MINIMAL)
        )
    }

    suspend fun generateSmartAlarmSchedule(
        waterTargetMl: Int,
        ramadanMode: Boolean,
        city: String
    ): Result<Pair<String, List<SmartAlarmItem>>> {
        return try {
            val prompt = """
                Design an optimal daily mobile alarm schedule for a user in $city, Pakistan.
                Daily water target: $waterTargetMl mL.
                Ramadan mode: ${if (ramadanMode) "ON (schedule hydration and meals between Iftar and Sehri)" else "OFF (schedule between 7:30 AM and 9:30 PM)"}.
                Include 6 well-spaced WATER alarms and 3 meal check-in alarms (BREAKFAST, LUNCH, DINNER).
                Keep labels short (2-5 words) and reasons concise.
            """.trimIndent()

            val jsonString = runWithFallback(
                primary = primaryAlarmModel,
                fallback = fallbackAlarmModel
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) buffer.append(delta)
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("AI returned an empty alarm schedule."))
            }
            val root = JSONObject(jsonString)
            val summary = root.optString("summary", "Smart hydration & meal schedule ready.")
            val arr = root.optJSONArray("alarms")
                ?: return Result.failure(IllegalStateException("Missing alarms array."))

            val alarms = (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.getJSONObject(idx)
                SmartAlarmItem(
                    hour = obj.optInt("hour", 9).coerceIn(0, 23),
                    minute = obj.optInt("minute", 0).coerceIn(0, 59),
                    type = obj.optString("type", "WATER"),
                    label = obj.optString("label", "Drink Water").take(50),
                    reason = obj.optString("reason", "Stay hydrated").take(90)
                )
            }.sortedBy { it.hour * 60 + it.minute }

            Result.success(summary to alarms)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Smart alarm generation timed out", e)
            Result.failure(Exception("Smart alarm generator timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Smart alarm generation failed", e)
            Result.failure(e)
        }
    }
}
