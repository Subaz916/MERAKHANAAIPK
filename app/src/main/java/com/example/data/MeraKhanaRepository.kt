package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class MeraKhanaRepository(val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    fun currentUserIdOrNull(): String? = auth.currentUser?.uid?.takeIf { it.isNotBlank() }

    private fun requireUserId(): String =
        currentUserIdOrNull()
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun isAdminEmail(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals("subhantrader734@gmail.com", ignoreCase = true) && user.isEmailVerified
    }

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val exc = fsError ?: (error as? Exception)
            if (exc != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exc, op, path)
            }
            throw error
        }

    // --- User Profile ---
    fun observeUserProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun ensureUserProfile(): Result<UserProfile> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val profile = existing.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                return Result.success(profile ?: UserProfile(userId = uid))
            }
            val user = auth.currentUser
            val displayName = user?.displayName?.trim().takeUnless { it.isNullOrEmpty() } ?: "Mera Khana User"
            val refCode = generateReferralCode(uid)
            val payload = mapOf(
                "userId" to uid,
                "fullName" to displayName.take(100),
                "email" to user?.email?.take(150),
                "photoUrl" to user?.photoUrl?.toString()?.take(500),
                "dietaryPreferences" to "Halal, Balanced Pakistani",
                "foodPreferences" to "",
                "dailyCalorieTarget" to 2000,
                "dailyProteinTargetG" to 90,
                "dailyCarbsTargetG" to 240,
                "dailyFatTargetG" to 65,
                "dailyWaterTargetMl" to 2500,
                "ramadanModeEnabled" to false,
                "city" to "Lahore",
                "prayerMethod" to 1,
                "subscriptionTier" to SubscriptionTier.STARTER.name,
                "planStatus" to PlanStatus.TRIAL.name,
                "trialEndsAtMs" to (System.currentTimeMillis() + 2L * 24L * 60L * 60L * 1000L),
                "referralCode" to refCode,
                "referredByCode" to "",
                "onboardingCompleted" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()

            // Register unique referral code atomically if unused
            try {
                val codeRef = db.collection("referral_codes").document(refCode)
                if (!codeRef.get().await().exists()) {
                    codeRef.set(
                        mapOf(
                            "code" to refCode,
                            "ownerUid" to uid,
                            "ownerName" to displayName.take(100),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.CREATE, "referral_codes/$refCode")
            }

            Result.success(
                UserProfile(
                    userId = uid,
                    fullName = displayName.take(100),
                    email = user?.email,
                    photoUrl = user?.photoUrl?.toString(),
                    referralCode = refCode
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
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
    ): Result<Unit> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val path = "users/$uid"
        return try {
            val safeName = fullName.trim().ifBlank { "Mera Khana User" }.take(100)
            val updates = mutableMapOf<String, Any>(
                "fullName" to safeName,
                "dietaryPreferences" to dietaryPreferences.trim().take(200),
                "foodPreferences" to foodPreferences.trim().take(200),
                "dailyCalorieTarget" to dailyCalorieTarget.coerceIn(800, 8000),
                "dailyProteinTargetG" to dailyProteinTargetG.coerceIn(20, 500),
                "dailyCarbsTargetG" to dailyCarbsTargetG.coerceIn(20, 1000),
                "dailyFatTargetG" to dailyFatTargetG.coerceIn(10, 350),
                "dailyWaterTargetMl" to dailyWaterTargetMl.coerceIn(500, 10000),
                "city" to city.trim().ifBlank { "Lahore" }.take(80),
                "prayerMethod" to prayerMethod.coerceIn(0, 25),
                "ramadanModeEnabled" to ramadanModeEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (age != null && age in 1..120) {
                updates["age"] = age
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeOnboarding(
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
        targets: CalculatedTargets
    ): Result<Unit> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val path = "users/$uid"
        return try {
            val updates = mapOf(
                "heightCm" to heightCm.coerceIn(40.0, 280.0),
                "weightKg" to weightKg.coerceIn(10.0, 400.0),
                "age" to age.coerceIn(1, 120),
                "gender" to gender.trim().take(32),
                "goal" to goal.name,
                "occupation" to occupation.displayName.take(40),
                "wakeHour" to wakeHour.coerceIn(0, 23),
                "wakeMinute" to wakeMinute.coerceIn(0, 59),
                "sleepHour" to sleepHour.coerceIn(0, 23),
                "sleepMinute" to sleepMinute.coerceIn(0, 59),
                "breakfastHour" to breakfastHour.coerceIn(0, 23),
                "breakfastMinute" to breakfastMinute.coerceIn(0, 59),
                "lunchHour" to lunchHour.coerceIn(0, 23),
                "lunchMinute" to lunchMinute.coerceIn(0, 59),
                "dinnerHour" to dinnerHour.coerceIn(0, 23),
                "dinnerMinute" to dinnerMinute.coerceIn(0, 59),
                "dailyCalorieTarget" to targets.calories.coerceIn(800, 8000),
                "dailyProteinTargetG" to targets.proteinG.coerceIn(20, 500),
                "dailyCarbsTargetG" to targets.carbsG.coerceIn(20, 1000),
                "dailyFatTargetG" to targets.fatG.coerceIn(10, 350),
                "dailyWaterTargetMl" to targets.waterMl.coerceIn(500, 10000),
                "onboardingCompleted" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleRamadanMode(enabled: Boolean): Result<Unit> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "ramadanModeEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Food Diary ---
    fun observeFoodDiary(): Flow<List<FoodDiaryEntry>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/food_diary"
        emitAll(
            db.collection("users").document(uid).collection("food_diary")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(300)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FoodDiaryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun addFoodDiaryEntry(entry: FoodDiaryEntry): Result<String> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val colRef = db.collection("users").document(uid).collection("food_diary")
        val docRef = colRef.document()
        return try {
            val payload = mapOf(
                "userId" to uid,
                "foodName" to entry.foodName.trim().ifBlank { "Food Item" }.take(160),
                "category" to entry.category.trim().take(80),
                "mealCategory" to MealCategory.fromRaw(entry.mealCategory).name,
                "dateKey" to entry.dateKey,
                "quantityAmount" to entry.quantityAmount.coerceIn(0.01, 50000.0),
                "quantityUnit" to QuantityUnit.fromRaw(entry.quantityUnit).name,
                "estimatedGrams" to entry.estimatedGrams.coerceIn(1.0, 50000.0),
                "calories" to entry.calories.coerceIn(0.0, 15000.0),
                "proteinG" to entry.proteinG.coerceIn(0.0, 2000.0),
                "carbsG" to entry.carbsG.coerceIn(0.0, 3000.0),
                "fatG" to entry.fatG.coerceIn(0.0, 2000.0),
                "fiberG" to entry.fiberG.coerceIn(0.0, 500.0),
                "sugarG" to entry.sugarG.coerceIn(0.0, 2000.0),
                "ingredients" to entry.ingredients.trim().take(600),
                "source" to FoodSource.fromRaw(entry.source).name,
                "confidence" to ConfidenceLevel.fromRaw(entry.confidence).name,
                "notes" to entry.notes.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateFoodDiaryEntry(entry: FoodDiaryEntry): Result<Unit> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        if (entry.id.isBlank()) return Result.failure(IllegalArgumentException("Missing entry ID"))
        val docRef = db.collection("users").document(uid).collection("food_diary").document(entry.id)
        return try {
            val payload = mapOf(
                "foodName" to entry.foodName.trim().ifBlank { "Food Item" }.take(160),
                "category" to entry.category.trim().take(80),
                "mealCategory" to MealCategory.fromRaw(entry.mealCategory).name,
                "dateKey" to entry.dateKey,
                "quantityAmount" to entry.quantityAmount.coerceIn(0.01, 50000.0),
                "quantityUnit" to QuantityUnit.fromRaw(entry.quantityUnit).name,
                "estimatedGrams" to entry.estimatedGrams.coerceIn(1.0, 50000.0),
                "calories" to entry.calories.coerceIn(0.0, 15000.0),
                "proteinG" to entry.proteinG.coerceIn(0.0, 2000.0),
                "carbsG" to entry.carbsG.coerceIn(0.0, 3000.0),
                "fatG" to entry.fatG.coerceIn(0.0, 2000.0),
                "fiberG" to entry.fiberG.coerceIn(0.0, 500.0),
                "sugarG" to entry.sugarG.coerceIn(0.0, 2000.0),
                "ingredients" to entry.ingredients.trim().take(600),
                "notes" to entry.notes.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteFoodDiaryEntry(entryId: String): Result<Unit> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val docRef = db.collection("users").document(uid).collection("food_diary").document(entryId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Water Logs ---
    fun observeWaterLogs(): Flow<List<WaterLog>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/water_logs"
        emitAll(
            db.collection("users").document(uid).collection("water_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(250)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WaterLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun addWaterLog(amountMl: Int, unitLabel: String, dateKey: String = DateUtils.todayKey()): Result<Unit> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val docRef = db.collection("users").document(uid).collection("water_logs").document()
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "dateKey" to dateKey,
                    "amountMl" to amountMl.coerceIn(10, 5000),
                    "unitLabel" to unitLabel.trim().ifBlank { "${amountMl} mL" }.take(40),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteWaterLog(logId: String): Result<Unit> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val docRef = db.collection("users").document(uid).collection("water_logs").document(logId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- BMI Records ---
    fun observeBmiRecords(): Flow<List<BmiRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/bmi_records"
        emitAll(
            db.collection("users").document(uid).collection("bmi_records")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(BmiRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun addBmiRecord(
        heightCm: Double,
        weightKg: Double,
        age: Int,
        sex: String,
        bmiValue: Double,
        interpretation: String
    ): Result<Unit> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val docRef = db.collection("users").document(uid).collection("bmi_records").document()
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "heightCm" to heightCm.coerceIn(40.0, 280.0),
                    "weightKg" to weightKg.coerceIn(5.0, 400.0),
                    "age" to age.coerceIn(1, 120),
                    "sex" to sex.take(24),
                    "bmiValue" to bmiValue.coerceIn(5.0, 100.0),
                    "interpretation" to interpretation.take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteBmiRecord(recordId: String): Result<Unit> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val docRef = db.collection("users").document(uid).collection("bmi_records").document(recordId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- AI Coach Conversations ---
    fun observeAiMessages(conversationId: String): Flow<List<AiMessage>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/ai_conversations/$conversationId/messages"
        emitAll(
            db.collection("users").document(uid)
                .collection("ai_conversations").document(conversationId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AiMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun ensureDefaultConversation(): Result<String> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val convId = "main_coach"
        val docRef = db.collection("users").document(uid).collection("ai_conversations").document(convId)
        return try {
            if (!docRef.get().await().exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to "Mera Khana AI Coach",
                        "lastMessagePreview" to "Ask me about Pakistani meals & today's nutrition.",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun addAiMessage(conversationId: String, role: String, text: String): Result<Unit> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val convRef = db.collection("users").document(uid).collection("ai_conversations").document(conversationId)
        val msgRef = convRef.collection("messages").document()
        return try {
            val safeText = text.trim().ifBlank { "..." }.take(8000)
            msgRef.set(
                mapOf(
                    "userId" to uid,
                    "role" to if (role == "model") "model" else "user",
                    "text" to safeText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            convRef.update(
                mapOf(
                    "lastMessagePreview" to safeText.take(240),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    // --- Reminders ---
    fun observeReminders(): Flow<List<ReminderConfig>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/reminders"
        emitAll(
            db.collection("users").document(uid).collection("reminders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReminderConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveReminder(config: ReminderConfig): Result<Unit> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val id = config.type.lowercase(Locale.US)
        val docRef = db.collection("users").document(uid).collection("reminders").document(id)
        return try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "label" to config.label.take(60),
                        "enabled" to config.enabled,
                        "hour" to config.hour.coerceIn(0, 23),
                        "minute" to config.minute.coerceIn(0, 59),
                        "frequencyHours" to config.frequencyHours.coerceIn(1, 24),
                        "quietStartHour" to config.quietStartHour.coerceIn(0, 23),
                        "quietEndHour" to config.quietEndHour.coerceIn(0, 23),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "type" to ReminderType.fromRaw(config.type).name,
                        "label" to config.label.take(60),
                        "enabled" to config.enabled,
                        "hour" to config.hour.coerceIn(0, 23),
                        "minute" to config.minute.coerceIn(0, 59),
                        "frequencyHours" to config.frequencyHours.coerceIn(1, 24),
                        "quietStartHour" to config.quietStartHour.coerceIn(0, 23),
                        "quietEndHour" to config.quietEndHour.coerceIn(0, 23),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Weekly Meal Planner ---
    fun observeMealPlan(): Flow<List<PlannedMeal>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/meal_plan"
        emitAll(
            db.collection("users").document(uid).collection("meal_plan")
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PlannedMeal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun savePlannedMeal(meal: PlannedMeal): Result<String> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val docRef = db.collection("users").document(uid).collection("meal_plan").document()
        return try {
            val payload = mapOf(
                "userId" to uid,
                "dayOfWeek" to DayOfWeekKey.fromRaw(meal.dayOfWeek).name,
                "mealCategory" to MealCategory.fromRaw(meal.mealCategory).name,
                "dishName" to meal.dishName.trim().ifBlank { "Pakistani Meal" }.take(140),
                "portionText" to meal.portionText.trim().ifBlank { "1 serving" }.take(80),
                "calories" to meal.calories.coerceIn(0.0, 5000.0),
                "proteinG" to meal.proteinG.coerceIn(0.0, 500.0),
                "carbsG" to meal.carbsG.coerceIn(0.0, 800.0),
                "fatG" to meal.fatG.coerceIn(0.0, 400.0),
                "notes" to meal.notes.trim().take(300),
                "aiGenerated" to meal.aiGenerated,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updatePlannedMeal(meal: PlannedMeal): Result<Unit> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        if (meal.id.isBlank()) return Result.failure(IllegalArgumentException("Missing meal plan ID"))
        val docRef = db.collection("users").document(uid).collection("meal_plan").document(meal.id)
        return try {
            val payload = mapOf(
                "dayOfWeek" to DayOfWeekKey.fromRaw(meal.dayOfWeek).name,
                "mealCategory" to MealCategory.fromRaw(meal.mealCategory).name,
                "dishName" to meal.dishName.trim().ifBlank { "Pakistani Meal" }.take(140),
                "portionText" to meal.portionText.trim().ifBlank { "1 serving" }.take(80),
                "calories" to meal.calories.coerceIn(0.0, 5000.0),
                "proteinG" to meal.proteinG.coerceIn(0.0, 500.0),
                "carbsG" to meal.carbsG.coerceIn(0.0, 800.0),
                "fatG" to meal.fatG.coerceIn(0.0, 400.0),
                "notes" to meal.notes.trim().take(300),
                "aiGenerated" to meal.aiGenerated,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deletePlannedMeal(planItemId: String): Result<Unit> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val docRef = db.collection("users").document(uid).collection("meal_plan").document(planItemId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun replaceWeekMealPlan(newMeals: List<PlannedMeal>): Result<Int> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val colRef = db.collection("users").document(uid).collection("meal_plan")
        return try {
            val existing = colRef.get().await()
            val batch = db.batch()
            existing.documents.forEach { batch.delete(it.reference) }
            newMeals.take(60).forEach { meal ->
                val docRef = colRef.document()
                batch.set(
                    docRef,
                    mapOf(
                        "userId" to uid,
                        "dayOfWeek" to DayOfWeekKey.fromRaw(meal.dayOfWeek).name,
                        "mealCategory" to MealCategory.fromRaw(meal.mealCategory).name,
                        "dishName" to meal.dishName.trim().ifBlank { "Pakistani Meal" }.take(140),
                        "portionText" to meal.portionText.trim().ifBlank { "1 serving" }.take(80),
                        "calories" to meal.calories.coerceIn(0.0, 5000.0),
                        "proteinG" to meal.proteinG.coerceIn(0.0, 500.0),
                        "carbsG" to meal.carbsG.coerceIn(0.0, 800.0),
                        "fatG" to meal.fatG.coerceIn(0.0, 400.0),
                        "notes" to meal.notes.trim().take(300),
                        "aiGenerated" to meal.aiGenerated,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(newMeals.size.coerceAtMost(60))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, colRef.path)
            Result.failure(e)
        }
    }

    suspend fun copyDayMeals(fromMeals: List<PlannedMeal>, targetDay: DayOfWeekKey): Result<Int> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val colRef = db.collection("users").document(uid).collection("meal_plan")
        return try {
            val existing = colRef.whereEqualTo("dayOfWeek", targetDay.name).get().await()
            val batch = db.batch()
            existing.documents.forEach { batch.delete(it.reference) }
            fromMeals.forEach { meal ->
                val docRef = colRef.document()
                batch.set(
                    docRef,
                    mapOf(
                        "userId" to uid,
                        "dayOfWeek" to targetDay.name,
                        "mealCategory" to MealCategory.fromRaw(meal.mealCategory).name,
                        "dishName" to meal.dishName.trim().ifBlank { "Pakistani Meal" }.take(140),
                        "portionText" to meal.portionText.trim().ifBlank { "1 serving" }.take(80),
                        "calories" to meal.calories.coerceIn(0.0, 5000.0),
                        "proteinG" to meal.proteinG.coerceIn(0.0, 500.0),
                        "carbsG" to meal.carbsG.coerceIn(0.0, 800.0),
                        "fatG" to meal.fatG.coerceIn(0.0, 400.0),
                        "notes" to meal.notes.trim().take(300),
                        "aiGenerated" to meal.aiGenerated,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(fromMeals.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, colRef.path)
            Result.failure(e)
        }
    }

    suspend fun clearDayMealPlan(day: DayOfWeekKey): Result<Unit> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val colRef = db.collection("users").document(uid).collection("meal_plan")
        return try {
            val existing = colRef.whereEqualTo("dayOfWeek", day.name).get().await()
            val batch = db.batch()
            existing.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, colRef.path)
            Result.failure(e)
        }
    }

    suspend fun cancelCurrentPlan(): Result<Unit> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val docRef = db.collection("users").document(uid)
        return try {
            docRef.update(
                mapOf(
                    "planStatus" to PlanStatus.CANCELLED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun setPlanPendingPayment(): Result<Unit> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val docRef = db.collection("users").document(uid)
        return try {
            docRef.update(
                mapOf(
                    "planStatus" to PlanStatus.PENDING_PAYMENT.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAccount(): Result<Unit> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val uid = user.uid
        return try {
            // Delete user's own subcollections best-effort before deleting profile & auth user
            val userRef = db.collection("users").document(uid)
            listOf("food_diary", "water_logs", "bmi_records", "reminders", "meal_plan").forEach { col ->
                try {
                    val snap = userRef.collection(col).limit(100).get().await()
                    if (!snap.isEmpty) {
                        val batch = db.batch()
                        snap.documents.forEach { batch.delete(it.reference) }
                        batch.commit().await()
                    }
                } catch (_: Exception) { }
            }
            userRef.delete().await()
            user.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun checkIsAdmin(): Boolean {
        val uid = currentUserIdOrNull() ?: return false
        if (isAdminEmail()) return true
        return try {
            db.collection("admins").document(uid).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    private fun generateReferralCode(uid: String): String {
        val cleaned = uid.uppercase(Locale.US).filter { it.isLetterOrDigit() }
        return ("MK" + cleaned.take(6)).padEnd(8, 'X')
    }
}
