package com.example.data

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

class PartnerAndAdminRepository(private val db: FirebaseFirestore) {

    private val auth = Firebase.auth

    private fun currentUserIdOrNull(): String? = auth.currentUser?.uid?.takeIf { it.isNotBlank() }

    private fun requireUserId(): String =
        currentUserIdOrNull()
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun <T> Flow<T>.logErrors(uid: String, op: OperationType, path: String): Flow<T> =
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

    // --- Wallet Ledger ---
    fun observeWalletTransactions(): Flow<List<WalletTransaction>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/wallet_transactions"
        emitAll(
            db.collection("users").document(uid).collection("wallet_transactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    /** Idempotent one-time PKR 10 signup reward enforced by deterministic doc ID `signup_bonus`. */
    suspend fun claimSignupBonus(): Result<Boolean> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val docRef = db.collection("users").document(uid)
            .collection("wallet_transactions").document("signup_bonus")
        return try {
            if (docRef.get().await().exists()) {
                return Result.success(false)
            }
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "amountPkr" to 10,
                    "type" to "SIGNUP_BONUS",
                    "status" to "COMPLETED",
                    "description" to "Welcome signup credit (in-app purchases only)",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Referrals ---
    fun observeMyReferrals(): Flow<List<Referral>> = flow {
        val uid = requireUserId()
        val path = "referrals"
        emitAll(
            db.collection("referrals")
                .whereEqualTo("referrerUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Referral::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun applyReferralCode(rawCode: String, myName: String): Result<Unit> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val code = rawCode.trim().uppercase(Locale.US).filter { it.isLetterOrDigit() }
        if (code.length < 4 || code.length > 24) {
            return Result.failure(IllegalArgumentException("Enter a valid referral code."))
        }
        return try {
            val codeDoc = db.collection("referral_codes").document(code).get().await()
            if (!codeDoc.exists()) {
                return Result.failure(IllegalArgumentException("Referral code not found."))
            }
            val referrerUid = codeDoc.getString("ownerUid") ?: ""
            if (referrerUid.isBlank()) {
                return Result.failure(IllegalStateException("Referral code owner missing."))
            }
            if (referrerUid == uid) {
                return Result.failure(IllegalArgumentException("Self-referrals are not allowed."))
            }
            val refDoc = db.collection("referrals").document(uid)
            if (refDoc.get().await().exists()) {
                return Result.failure(IllegalStateException("You have already applied a referral code."))
            }
            refDoc.set(
                mapOf(
                    "referrerUid" to referrerUid,
                    "referredUid" to uid,
                    "referredName" to myName.trim().ifBlank { "Member" }.take(100),
                    "referralCode" to code,
                    "status" to "pending_verification",
                    "rewardAmountPkr" to 30,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "referredByCode" to code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "referrals/$uid")
            Result.failure(e)
        }
    }

    // --- Gym Partner ---
    fun observeMyGymPartner(): Flow<GymPartner?> = flow {
        val uid = requireUserId()
        val path = "gym_partners/$uid"
        emitAll(
            db.collection("gym_partners").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(GymPartner::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun applyAsGymPartner(
        gymName: String,
        city: String,
        phone: String,
        ownerCnic: String = "",
        bankName: String = "",
        bankAccountTitle: String = "",
        bankAccountNumber: String = "",
        chequePhotoBase64: String = ""
    ): Result<Unit> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val safeName = gymName.trim()
        if (safeName.length < 2) {
            return Result.failure(IllegalArgumentException("Enter your gym name."))
        }
        val safeCnic = ownerCnic.trim().take(24)
        val safeBank = bankName.trim().take(60)
        val safeTitle = bankAccountTitle.trim().take(100)
        val safeAccNum = bankAccountNumber.trim().take(60)
        val safeCheque = chequePhotoBase64.take(175000)

        val code = ("GYM" + uid.uppercase(Locale.US).filter { it.isLetterOrDigit() }.take(5)).padEnd(8, 'G')
        val docRef = db.collection("gym_partners").document(uid)
        return try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "gymName" to safeName.take(120),
                        "city" to city.trim().ifBlank { "Lahore" }.take(80),
                        "contactPhone" to phone.trim().take(40),
                        "ownerCnic" to safeCnic,
                        "bankName" to safeBank,
                        "bankAccountTitle" to safeTitle,
                        "bankAccountNumber" to safeAccNum,
                        "chequePhotoBase64" to safeCheque,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "ownerUid" to uid,
                        "gymName" to safeName.take(120),
                        "city" to city.trim().ifBlank { "Lahore" }.take(80),
                        "contactPhone" to phone.trim().take(40),
                        "ownerCnic" to safeCnic,
                        "bankName" to safeBank,
                        "bankAccountTitle" to safeTitle,
                        "bankAccountNumber" to safeAccNum,
                        "chequePhotoBase64" to safeCheque,
                        "referralCode" to code,
                        "status" to "pending",
                        "commissionRatePct" to 50,
                        "referredUsersCount" to 0,
                        "payingCustomersCount" to 0,
                        "pendingCommissionPkr" to 0,
                        "approvedCommissionPkr" to 0,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                val codeRef = db.collection("referral_codes").document(code)
                if (!codeRef.get().await().exists()) {
                    codeRef.set(
                        mapOf(
                            "code" to code,
                            "ownerUid" to uid,
                            "ownerName" to safeName.take(100),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Subscription Plans ---
    fun observeSubscriptionPlans(): Flow<List<SubscriptionPlan>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("subscription_plans")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SubscriptionPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logErrors(uid, OperationType.LIST, "subscription_plans")
        )
    }

    // --- Support Requests ---
    suspend fun submitSupportRequest(subject: String, message: String): Result<Unit> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        if (subject.trim().length < 2 || message.trim().length < 5) {
            return Result.failure(IllegalArgumentException("Please enter a subject and message."))
        }
        val docRef = db.collection("support_requests").document()
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "userEmail" to (auth.currentUser?.email ?: "").take(150),
                    "subject" to subject.trim().take(120),
                    "message" to message.trim().take(2000),
                    "status" to "open",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    // --- Manual Pakistani Payments & Wallet Deposits ---
    fun observeMyPaymentRequests(): Flow<List<PaymentRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("payment_requests")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logErrors(uid, OperationType.LIST, "payment_requests")
        )
    }

    suspend fun submitPaymentRequest(
        purpose: String, // "PLAN_PURCHASE" or "WALLET_DEPOSIT"
        planTier: String,
        billingCycle: BillingCycle = BillingCycle.MONTHLY,
        paymentMethod: PaymentMethod,
        amountPkr: Int,
        senderAccount: String,
        transactionId: String,
        screenshotBase64: String = "",
        notes: String = ""
    ): Result<String> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val cleanSender = senderAccount.trim().take(40)
        val cleanTid = transactionId.trim().take(60)
        val cleanShot = screenshotBase64.take(175000)
        if (cleanSender.length < 6) {
            return Result.failure(IllegalArgumentException("Enter a valid sender account/phone number."))
        }
        if (cleanTid.length < 4 && cleanShot.length < 50) {
            return Result.failure(IllegalArgumentException("Upload a payment screenshot or enter a Transaction ID (TID)."))
        }
        val safeAmount = amountPkr.coerceIn(50, 250000)

        val docRef = db.collection("payment_requests").document()
        return try {
            val user = auth.currentUser
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "userName" to (user?.displayName ?: "Member").take(100),
                    "userEmail" to (user?.email ?: "").take(150),
                    "purpose" to purpose,
                    "planTier" to planTier,
                    "billingCycle" to billingCycle.name,
                    "paymentMethod" to paymentMethod.name,
                    "amountPkr" to safeAmount,
                    "senderAccount" to cleanSender,
                    "transactionId" to cleanTid,
                    "screenshotBase64" to cleanShot,
                    "status" to "PENDING_VERIFICATION",
                    "notes" to notes.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun cancelPaymentRequest(requestId: String): Result<Unit> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val docRef = db.collection("payment_requests").document(requestId)
        return try {
            docRef.update(
                mapOf(
                    "status" to "CANCELLED",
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

    // --- Admin Actions (Protected by Firestore Security Rules) ---
    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").limit(100)
                .snapshots()
                .map { it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logErrors(uid, OperationType.LIST, "users")
        )
    }

    fun observeAllPartnersForAdmin(): Flow<List<GymPartner>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("gym_partners").limit(100)
                .snapshots()
                .map { it.toObjects(GymPartner::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logErrors(uid, OperationType.LIST, "gym_partners")
        )
    }

    fun observeAllReferralsForAdmin(): Flow<List<Referral>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("referrals").limit(100)
                .snapshots()
                .map { it.toObjects(Referral::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logErrors(uid, OperationType.LIST, "referrals")
        )
    }

    fun observeAuditLogsForAdmin(): Flow<List<AuditLog>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("audit_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { it.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logErrors(uid, OperationType.LIST, "audit_logs")
        )
    }

    suspend fun updateGymPartnerStatus(partnerId: String, status: String): Result<Unit> {
        val uid = currentUserIdOrNull() ?: return Result.failure(IllegalStateException("Not authenticated"))
        return try {
            db.collection("gym_partners").document(partnerId).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(uid, "GYM_PARTNER_STATUS", partnerId, "Changed partner status to $status")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "gym_partners/$partnerId")
            Result.failure(e)
        }
    }

    suspend fun approveReferralAndCredit(referral: Referral): Result<Unit> {
        val uid = currentUserIdOrNull() ?: return Result.failure(IllegalStateException("Not authenticated"))
        return try {
            db.collection("referrals").document(referral.referredUid).update(
                mapOf(
                    "status" to "approved",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val txId = "ref_${referral.referredUid.take(24)}"
            val txRef = db.collection("users").document(referral.referrerUid)
                .collection("wallet_transactions").document(txId)
            if (!txRef.get().await().exists()) {
                txRef.set(
                    mapOf(
                        "userId" to referral.referrerUid,
                        "amountPkr" to 30,
                        "type" to "REFERRAL_BONUS",
                        "status" to "COMPLETED",
                        "description" to "Verified referral reward (${referral.referralCode})",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            writeAuditLog(uid, "REFERRAL_APPROVED", referral.referredUid, "Approved PKR 30 bonus for ${referral.referrerUid}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "referrals/${referral.referredUid}")
            Result.failure(e)
        }
    }

    suspend fun saveSubscriptionPlan(plan: SubscriptionPlan): Result<Unit> {
        val uid = currentUserIdOrNull() ?: return Result.failure(IllegalStateException("Not authenticated"))
        val planId = plan.tier.lowercase(Locale.US)
        val docRef = db.collection("subscription_plans").document(planId)
        return try {
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "title" to plan.title.take(60),
                        "subtitle" to plan.subtitle.take(180),
                        "promoPricePkr" to plan.promoPricePkr.coerceIn(0, 100000),
                        "weeklyPricePkr" to plan.weeklyPricePkr.coerceIn(0, 100000),
                        "monthlyPricePkr" to plan.monthlyPricePkr.coerceIn(0, 100000),
                        "yearlyPricePkr" to plan.yearlyPricePkr.coerceIn(0, 500000),
                        "lifetimePricePkr" to plan.lifetimePricePkr.coerceIn(0, 500000),
                        "dailyScanLimit" to plan.dailyScanLimit.coerceIn(1, 10000),
                        "active" to plan.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "tier" to plan.tier,
                        "title" to plan.title.take(60),
                        "subtitle" to plan.subtitle.take(180),
                        "promoPricePkr" to plan.promoPricePkr.coerceIn(0, 100000),
                        "weeklyPricePkr" to plan.weeklyPricePkr.coerceIn(0, 100000),
                        "monthlyPricePkr" to plan.monthlyPricePkr.coerceIn(0, 100000),
                        "yearlyPricePkr" to plan.yearlyPricePkr.coerceIn(0, 500000),
                        "lifetimePricePkr" to plan.lifetimePricePkr.coerceIn(0, 500000),
                        "dailyScanLimit" to plan.dailyScanLimit.coerceIn(1, 10000),
                        "active" to plan.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            writeAuditLog(uid, "PLAN_UPDATED", planId, "Monthly PKR ${plan.monthlyPricePkr}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    private suspend fun writeAuditLog(actorUid: String, action: String, targetId: String, details: String) {
        try {
            db.collection("audit_logs").document().set(
                mapOf(
                    "actorUid" to actorUid,
                    "action" to action.take(100),
                    "targetId" to targetId.take(128),
                    "details" to details.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Non-blocking audit log fallback
        }
    }

    companion object {
        val defaultPlans = listOf(
            SubscriptionPlan(
                id = "starter",
                tier = "STARTER",
                title = "Starter",
                subtitle = "Basic food diary, daily macros, and limited AI food scans",
                promoPricePkr = 49,
                weeklyPricePkr = 99,
                monthlyPricePkr = 299,
                yearlyPricePkr = 2499,
                lifetimePricePkr = 0,
                dailyScanLimit = 5,
                active = true
            ),
            SubscriptionPlan(
                id = "plus",
                tier = "PLUS",
                title = "Plus",
                subtitle = "Multi-food detection, AI Coach, extended history & CSV export",
                promoPricePkr = 49,
                weeklyPricePkr = 199,
                monthlyPricePkr = 599,
                yearlyPricePkr = 4999,
                lifetimePricePkr = 0,
                dailyScanLimit = 100,
                active = true
            ),
            SubscriptionPlan(
                id = "pro",
                tier = "PRO",
                title = "Pro Family",
                subtitle = "Premium AI Coach, advanced analytics & up to 4 family profiles",
                promoPricePkr = 0,
                weeklyPricePkr = 299,
                monthlyPricePkr = 999,
                yearlyPricePkr = 8499,
                lifetimePricePkr = 0,
                dailyScanLimit = 500,
                active = true
            ),
            SubscriptionPlan(
                id = "lifetime",
                tier = "LIFETIME",
                title = "Lifetime Access",
                subtitle = "One-time payment of PKR 10,000 — no recurring subscription",
                promoPricePkr = 0,
                weeklyPricePkr = 0,
                monthlyPricePkr = 0,
                yearlyPricePkr = 0,
                lifetimePricePkr = 10000,
                dailyScanLimit = 500,
                active = true
            )
        )
    }
}
