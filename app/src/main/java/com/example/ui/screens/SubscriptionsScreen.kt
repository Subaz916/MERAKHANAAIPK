package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.BillingCycle
import com.example.data.PaymentMethod
import com.example.data.PaymentRequest
import com.example.data.PlanStatus
import com.example.data.SubscriptionPlan
import com.example.data.SubscriptionTier
import com.example.data.UserProfile
import com.example.ui.components.MeraKhanaAppleLogo
import com.example.ui.components.SectionCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.TagPill
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.PurpleHero
import com.example.ui.theme.RoseHero
import com.example.ui.theme.RoseSoft
import com.example.ui.theme.SurfaceCardBorder
import com.example.util.ImageEncoding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SubscriptionsScreen(
    profile: UserProfile?,
    plans: List<SubscriptionPlan>,
    paymentRequests: List<PaymentRequest>,
    onSubmitPlanPayment: (
        planTier: String,
        billingCycle: BillingCycle,
        method: PaymentMethod,
        amountPkr: Int,
        senderAccount: String,
        transactionId: String,
        screenshotBase64: String
    ) -> Unit,
    onCancelRequest: (String) -> Unit,
    onCancelCurrentPlan: () -> Unit,
    onBack: () -> Unit,
    showBackButton: Boolean = true,
    gateTitle: String? = null,
    gateMessage: String? = null,
    onSignOut: (() -> Unit)? = null
) {
    val isDark = LocalAppDarkTheme.current
    val currentTier = profile?.subscriptionTier ?: SubscriptionTier.STARTER.name
    val status = PlanStatus.fromRaw(profile?.planStatus)
    val isTrialExpired = profile?.isTrialExpired() == true
    val trialRemainingHours = remember(profile?.trialEndsAtMs) {
        val ends = profile?.trialEndsAtMs ?: 0L
        if (ends <= 0L) 48L else ((ends - System.currentTimeMillis()) / 3_600_000L).coerceAtLeast(0L)
    }

    var selectedCycle by remember { mutableStateOf(BillingCycle.MONTHLY) }
    var selectedPlanForCheckout by remember { mutableStateOf<Pair<SubscriptionPlan, BillingCycle>?>(null) }
    var showCancelPlanDialog by remember { mutableStateOf(false) }

    val planRequests = remember(paymentRequests) {
        paymentRequests.filter { it.purpose == "PLAN_PURCHASE" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (showBackButton) {
            SubScreenTopBar(title = "Plans & Trial", onBack = onBack)
        } else {
            // Blocking gate header (no back button to Home until a plan is active)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MeraKhanaAppleLogo(size = 38.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                "Mera Khana AI",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Activate a plan to continue",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoseHero
                            )
                        }
                    }
                    if (onSignOut != null) {
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("gate_sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Sign out",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Optional Hard Lock Banner when trial has ended / plan cancelled / pending
            if (!gateTitle.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = if (isDark) Color(0xFF3F1D24) else RoseSoft,
                        border = BorderStroke(1.5.dp, RoseHero.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(RoseHero.copy(alpha = if (isDark) 0.25f else 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = if (isDark) Color(0xFFFDA4AF) else RoseHero,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = gateTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (isDark) Color(0xFFFDA4AF) else RoseHero
                                )
                                if (!gateMessage.isNullOrBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = gateMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isDark) Color(0xFFFECDD3) else Color(0xFF7F1D1D)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 1. Rich Emerald & Gold Hero Card showing 2-Day Free Trial / Active / Pending / Cancelled
            item {
                val heroColors = when {
                    isTrialExpired -> listOf(Color(0xFF9F1239), RoseHero)
                    status == PlanStatus.CANCELLED -> listOf(Color(0xFF475569), Color(0xFF1E293B))
                    status == PlanStatus.PENDING_PAYMENT -> listOf(Color(0xFF92400E), GoldAccent)
                    else -> listOf(EmeraldDeep, EmeraldDark, Color(0xFF15803D))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(heroColors))
                        .padding(20.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TagPill(
                                text = when {
                                    isTrialExpired -> "TRIAL EXPIRED"
                                    status == PlanStatus.TRIAL -> "2-DAY FREE TRIAL"
                                    status == PlanStatus.ACTIVE -> "ACTIVE PLAN"
                                    status == PlanStatus.PENDING_PAYMENT -> "PENDING APPROVAL"
                                    else -> "CANCELLED"
                                },
                                containerColor = if (status == PlanStatus.TRIAL && !isTrialExpired) GoldSoft else Color.White.copy(alpha = 0.22f),
                                contentColor = if (status == PlanStatus.TRIAL && !isTrialExpired) Color(0xFF92400E) else Color.White
                            )
                            Icon(
                                imageVector = Icons.Filled.WorkspacePremium,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = SubscriptionTier.fromRaw(currentTier).displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = when {
                                isTrialExpired -> "Your 2-day free trial has ended. Apply for any plan below to unlock Mera Khana AI again."
                                status == PlanStatus.TRIAL -> "Trial active • ~$trialRemainingHours hours left. Upgrade anytime via JazzCash, EasyPaisa, SadaPay or Zindigi."
                                status == PlanStatus.PENDING_PAYMENT -> "Your payment is waiting for admin verification. You can cancel instantly below."
                                status == PlanStatus.CANCELLED -> "Your plan was cancelled immediately. Choose any plan below to restart."
                                else -> "Full access unlocked. Cancel anytime with instant effect."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                        if (status != PlanStatus.CANCELLED && !isTrialExpired) {
                            Spacer(Modifier.height(14.dp))
                            OutlinedButton(
                                onClick = { showCancelPlanDialog = true },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("cancel_plan_immediately_button")
                            ) {
                                Icon(Icons.Filled.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Cancel Plan Instantly")
                            }
                        }
                    }
                }
            }

            // 2. Billing Cycle Selector (Weekly / Monthly / Yearly)
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "Choose Billing Cycle",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(BillingCycle.WEEKLY, BillingCycle.MONTHLY, BillingCycle.YEARLY).forEach { cycle ->
                                val selected = selectedCycle == cycle
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) EmeraldPrimary else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { selectedCycle = cycle }
                                        .testTag("billing_cycle_${cycle.name}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (cycle == BillingCycle.YEARLY) "Yearly" else cycle.displayName,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Lifetime Access is always a one-time payment of PKR 10,000.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 3. Payment Methods Strip
            item {
                SectionCard(padding = 14.dp) {
                    Text("Supported Pakistani Payments", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaymentMethod.entries.forEach { method ->
                            val (bg, fg) = methodColors(method)
                            Surface(shape = RoundedCornerShape(10.dp), color = bg) {
                                Text(
                                    text = method.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = fg,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Upload your payment screenshot — Transaction ID (TID) is optional. Plan unlocks after admin verification.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 4. Plan Cards (Starter, Plus, Pro Family, Lifetime PKR 10,000)
            items(plans, key = { it.tier }) { plan ->
                val isCurrent = currentTier == plan.tier && status == PlanStatus.ACTIVE
                val isLifetime = plan.tier == "LIFETIME"
                val effectiveCycle = if (isLifetime) BillingCycle.LIFETIME else selectedCycle
                val priceToPay = resolvePlanPrice(plan, effectiveCycle)
                val accentColor = when (plan.tier) {
                    "PLUS" -> EmeraldPrimary
                    "PRO" -> PurpleHero
                    "LIFETIME" -> Color(0xFFB45309)
                    else -> Color(0xFF0F766E)
                }
                val displayTitle = if (plan.tier == "PRO") "Pro Family" else plan.title

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(if (isCurrent) 2.dp else 1.dp, if (isCurrent) accentColor else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(accentColor)
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = displayTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${plan.dailyScanLimit} AI scans / day",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                                TagPill(
                                    text = when {
                                        isCurrent -> "ACTIVE"
                                        isLifetime -> "PKR 10,000"
                                        else -> "PKR $priceToPay${effectiveCycle.shortSuffix}"
                                    },
                                    containerColor = Color.White.copy(alpha = 0.22f),
                                    contentColor = Color.White
                                )
                            }
                        }

                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(plan.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!isLifetime) {
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MiniPricePill("Weekly", "PKR ${resolvePlanPrice(plan, BillingCycle.WEEKLY)}", effectiveCycle == BillingCycle.WEEKLY, accentColor, Modifier.weight(1f))
                                    MiniPricePill("Monthly", "PKR ${resolvePlanPrice(plan, BillingCycle.MONTHLY)}", effectiveCycle == BillingCycle.MONTHLY, accentColor, Modifier.weight(1f))
                                    MiniPricePill("Yearly", "PKR ${resolvePlanPrice(plan, BillingCycle.YEARLY)}", effectiveCycle == BillingCycle.YEARLY, accentColor, Modifier.weight(1f))
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            val features = when (plan.tier) {
                                "STARTER" -> listOf("Pakistani food diary & macros", "Daily water & smart alarms", "Ramadan Sehri/Iftar times")
                                "PLUS" -> listOf("Unlimited multi-food AI scans", "AI Nutrition Coach & Meal Plan", "Detailed analytics & CSV export")
                                "PRO" -> listOf("Everything in Plus Plan", "Family profiles (up to 4 members)", "Priority support & custom targets")
                                else -> listOf("One-time payment of PKR 10,000", "Lifetime eligible features", "No weekly/monthly/yearly bills")
                            }
                            features.forEach { feat ->
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(feat, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = { selectedPlanForCheckout = plan to effectiveCycle },
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.White),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("buy_plan_${plan.tier}")
                            ) {
                                Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (isLifetime) "Buy Lifetime (PKR 10,000)"
                                    else "Pay $displayTitle • ${effectiveCycle.displayName} (PKR $priceToPay)"
                                )
                            }
                        }
                    }
                }
            }

            // 5. My Plan Payment Requests (with Instant Cancel & Proof Preview)
            if (planRequests.isNotEmpty()) {
                item {
                    Text("My Payment Requests", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                items(planRequests, key = { it.id }) { req ->
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${SubscriptionTier.fromRaw(req.planTier).displayName} (${BillingCycle.fromRaw(req.billingCycle).displayName}) • PKR ${req.amountPkr}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                val proofInfo = buildString {
                                    append(PaymentMethod.fromRaw(req.paymentMethod).displayName)
                                    if (req.transactionId.isNotBlank()) append(" • TID: ${req.transactionId}")
                                    if (req.screenshotBase64.isNotBlank()) append(" • Screenshot attached")
                                }
                                Text(
                                    proofInfo,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val (pillBg, pillFg) = when (req.status) {
                                "APPROVED" -> Color(0xFFDCFCE7) to EmeraldDark
                                "CANCELLED" -> RoseSoft to RoseHero
                                else -> GoldSoft to Color(0xFF92400E)
                            }
                            TagPill(req.status.replace("_", " "), containerColor = pillBg, contentColor = pillFg)
                        }
                        if (req.screenshotBase64.isNotBlank()) {
                            val bmp = remember(req.screenshotBase64) { ImageEncoding.decodeBase64ToBitmap(req.screenshotBase64) }
                            if (bmp != null) {
                                Spacer(Modifier.height(8.dp))
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Payment screenshot proof",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(110.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                        }
                        if (req.status == "PENDING_VERIFICATION") {
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { onCancelRequest(req.id) },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseHero),
                                border = BorderStroke(1.dp, RoseHero.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Cancel Request Instantly")
                            }
                        }
                    }
                }
            }
        }
    }

    // Manual Checkout Dialog (Screenshot + Optional TID + JazzCash/EasyPaisa/SadaPay/Zindigi)
    selectedPlanForCheckout?.let { (plan, cycle) ->
        val amount = resolvePlanPrice(plan, cycle)
        PakistaniManualPaymentDialog(
            title = "Pay ${if (plan.tier == "PRO") "Pro Family" else plan.title} (${cycle.displayName})",
            defaultAmountPkr = amount,
            allowCustomAmount = false,
            onDismiss = { selectedPlanForCheckout = null },
            onSubmit = { method, amt, sender, tid, shotBase64 ->
                onSubmitPlanPayment(plan.tier, cycle, method, amt, sender, tid, shotBase64)
                selectedPlanForCheckout = null
            }
        )
    }

    if (showCancelPlanDialog) {
        AlertDialog(
            onDismissRequest = { showCancelPlanDialog = false },
            title = { Text("Cancel Plan Instantly?") },
            text = { Text("Your plan status will be set to CANCELLED immediately with no waiting period.") },
            confirmButton = {
                Button(
                    onClick = {
                        onCancelCurrentPlan()
                        showCancelPlanDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseHero, contentColor = Color.White)
                ) { Text("Yes, Cancel Now") }
            },
            dismissButton = {
                TextButton(onClick = { showCancelPlanDialog = false }) { Text("Keep Plan") }
            }
        )
    }
}

@Composable
private fun MiniPricePill(
    label: String,
    price: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAppDarkTheme.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent.copy(alpha = if (isDark) 0.24f else 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (selected) accent else MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) (if (isDark) Color.White else accent) else MaterialTheme.colorScheme.onSurfaceVariant)
            Text(price, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (selected) (if (isDark) Color.White else accent) else MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
        }
    }
}

fun resolvePlanPrice(plan: SubscriptionPlan, cycle: BillingCycle): Int {
    return when (plan.tier) {
        "LIFETIME" -> 10000
        "STARTER" -> when (cycle) {
            BillingCycle.WEEKLY -> plan.weeklyPricePkr.takeIf { it > 0 } ?: 99
            BillingCycle.YEARLY -> plan.yearlyPricePkr.takeIf { it > 0 } ?: 2499
            else -> plan.monthlyPricePkr.takeIf { it > 0 } ?: 299
        }
        "PLUS" -> when (cycle) {
            BillingCycle.WEEKLY -> plan.weeklyPricePkr.takeIf { it > 0 } ?: 199
            BillingCycle.YEARLY -> plan.yearlyPricePkr.takeIf { it > 0 } ?: 4999
            else -> plan.monthlyPricePkr.takeIf { it > 0 } ?: 599
        }
        "PRO" -> when (cycle) {
            BillingCycle.WEEKLY -> plan.weeklyPricePkr.takeIf { it > 0 } ?: 299
            BillingCycle.YEARLY -> plan.yearlyPricePkr.takeIf { it > 0 } ?: 8499
            else -> plan.monthlyPricePkr.takeIf { it > 0 } ?: 999
        }
        else -> 299
    }
}

@Composable
fun PakistaniManualPaymentDialog(
    title: String,
    defaultAmountPkr: Int,
    allowCustomAmount: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (method: PaymentMethod, amountPkr: Int, senderAccount: String, transactionId: String, screenshotBase64: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedMethod by remember { mutableStateOf(PaymentMethod.JAZZCASH) }
    var amountText by remember { mutableStateOf(defaultAmountPkr.toString()) }
    var senderAccount by remember { mutableStateOf("") }
    var transactionId by remember { mutableStateOf("") }
    var screenshotBase64 by remember { mutableStateOf("") }
    var screenshotPreview by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var encodingImage by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }

    val pickScreenshot = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            encodingImage = true
            photoError = null
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    ImageEncoding.encodeUriToCompactBase64(context, uri, maxSidePx = 420, jpegQuality = 62)
                }
                if (encoded != null) {
                    screenshotBase64 = encoded
                    screenshotPreview = withContext(Dispatchers.IO) {
                        ImageEncoding.decodeBase64ToBitmap(encoded)
                    }
                } else {
                    photoError = "Could not read selected image. Please try another screenshot."
                }
                encodingImage = false
            }
        }
    }

    val hasValidProof = screenshotBase64.length >= 50 || transactionId.trim().length >= 4
    val canSubmit = !encodingImage && senderAccount.trim().length >= 6 && hasValidProof &&
        ((amountText.toIntOrNull() ?: 0) >= 50)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Select payment app:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaymentMethod.entries.forEach { method ->
                        FilterChip(
                            selected = selectedMethod == method,
                            onClick = { selectedMethod = method },
                            label = { Text(method.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
                val (bg, fg) = methodColors(selectedMethod)
                Surface(shape = RoundedCornerShape(12.dp), color = bg, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(selectedMethod.accountHint, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = fg)
                        Text(selectedMethod.instructions, style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.85f))
                    }
                }
                if (allowCustomAmount) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                        label = { Text("Deposit Amount (PKR)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        "Amount: PKR $defaultAmountPkr",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedTextField(
                    value = senderAccount,
                    onValueChange = { senderAccount = it },
                    label = { Text("Your ${selectedMethod.displayName} Number") },
                    placeholder = { Text("03XX-XXXXXXX") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Zero-permission Payment Screenshot Upload Box
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, if (screenshotBase64.isNotBlank()) EmeraldPrimary else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Payment Screenshot",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (screenshotPreview != null) {
                                IconButton(
                                    onClick = {
                                        screenshotBase64 = ""
                                        screenshotPreview = null
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove screenshot", tint = RoseHero)
                                }
                            }
                        }
                        if (screenshotPreview != null) {
                            Image(
                                bitmap = screenshotPreview!!.asImageBitmap(),
                                contentDescription = "Selected payment screenshot",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(Modifier.height(6.dp))
                        }
                        OutlinedButton(
                            onClick = {
                                pickScreenshot.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            border = BorderStroke(1.dp, EmeraldPrimary),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldDark),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("upload_payment_screenshot_button")
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                when {
                                    encodingImage -> "Processing screenshot..."
                                    screenshotBase64.isNotBlank() -> "Replace Screenshot"
                                    else -> "Upload Screenshot"
                                }
                            )
                        }
                        if (!photoError.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(photoError!!, style = MaterialTheme.typography.labelSmall, color = RoseHero)
                        }
                    }
                }

                OutlinedTextField(
                    value = transactionId,
                    onValueChange = { transactionId = it },
                    label = { Text("Transaction ID / TID (Optional)") },
                    placeholder = { Text("Optional if screenshot uploaded") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Attach a payment screenshot OR enter your TID. Submitted payments stay Pending until verified by Admin.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toIntOrNull() ?: defaultAmountPkr
                    onSubmit(
                        selectedMethod,
                        amt.coerceAtLeast(50),
                        senderAccount.trim(),
                        transactionId.trim(),
                        screenshotBase64
                    )
                },
                enabled = canSubmit,
                modifier = Modifier.testTag("submit_payment_button")
            ) {
                Text("Submit Payment")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

fun methodColors(method: PaymentMethod): Pair<Color, Color> = when (method) {
    PaymentMethod.JAZZCASH -> Color(0xFFFFE4E6) to Color(0xFF9F1239)
    PaymentMethod.EASYPAISA -> Color(0xFFDCFCE7) to Color(0xFF14532D)
    PaymentMethod.SADAPAY -> Color(0xFFCCFBF1) to Color(0xFF115E59)
    PaymentMethod.ZINDIGI -> Color(0xFFEDE9FE) to Color(0xFF5B21B6)
}
