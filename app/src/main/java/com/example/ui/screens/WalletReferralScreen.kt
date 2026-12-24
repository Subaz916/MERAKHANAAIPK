package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.PaymentMethod
import com.example.data.PaymentRequest
import com.example.data.Referral
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.SectionCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.TagPill
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.PurpleHero
import com.example.ui.theme.RoseHero
import com.example.ui.theme.RoseSoft

@Composable
fun WalletReferralScreen(
    profile: UserProfile?,
    transactions: List<WalletTransaction>,
    paymentRequests: List<PaymentRequest>,
    referrals: List<Referral>,
    onClaimSignupBonus: () -> Unit,
    onApplyReferralCode: (String) -> Unit,
    onSubmitDeposit: (method: PaymentMethod, amountPkr: Int, senderAccount: String, transactionId: String, screenshotBase64: String) -> Unit,
    onCancelDepositRequest: (String) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val balancePkr = transactions.filter { it.status == "COMPLETED" }.sumOf { it.amountPkr }.coerceAtLeast(0)
    val signupClaimed = transactions.any { it.type == "SIGNUP_BONUS" }
    val approvedReferrals = referrals.count { it.status == "approved" }
    val pendingReferrals = referrals.count { it.status == "pending_verification" }
    val depositRequests = remember(paymentRequests) {
        paymentRequests.filter { it.purpose == "WALLET_DEPOSIT" }
    }
    val myCode = profile?.referralCode.orEmpty()
    val shareLink = "https://merakhana.app/invite/$myCode"
    var inputCode by remember { mutableStateOf("") }
    var showDepositDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(title = "Wallet & Deposits", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Rich Emerald & Gold Virtual Wallet Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(EmeraldDeep, EmeraldDark, Color(0xFF0F766E))
                            )
                        )
                        .padding(22.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "MERA KHANA WALLET",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = GoldAccent
                            )
                            Icon(
                                imageVector = Icons.Filled.AccountBalanceWallet,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "PKR $balancePkr",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            "Available Balance • In-app plans & credits",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Approved Refs", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                                    Text("$approvedReferrals", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Pending Refs", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                                    Text("$pendingReferrals", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { showDepositDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF1F1600)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("wallet_deposit_button")
                        ) {
                            Icon(Icons.Filled.AddCard, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Deposit Money (JazzCash / EasyPaisa)", fontWeight = FontWeight.Bold)
                        }
                        if (!signupClaimed) {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onClaimSignupBonus,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("claim_signup_bonus_button")
                            ) {
                                Text("Claim PKR 10 Welcome Credit")
                            }
                        }
                    }
                }
            }

            // 2. Pending / Recent Deposits
            if (depositRequests.isNotEmpty()) {
                item {
                    Text("Deposit Requests", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                items(depositRequests, key = { it.id }) { req ->
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Deposit PKR ${req.amountPkr} • ${PaymentMethod.fromRaw(req.paymentMethod).displayName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                val detail = buildString {
                                    if (req.transactionId.isNotBlank()) append("TID: ${req.transactionId} • ")
                                    if (req.screenshotBase64.isNotBlank()) append("Screenshot attached • ")
                                    append("From: ${req.senderAccount}")
                                }
                                Text(detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            val (pillBg, pillFg) = when (req.status) {
                                "APPROVED" -> Color(0xFFDCFCE7) to EmeraldDark
                                "CANCELLED" -> RoseSoft to RoseHero
                                else -> GoldSoft to Color(0xFF92400E)
                            }
                            TagPill(req.status.replace("_", " "), containerColor = pillBg, contentColor = pillFg)
                        }
                        if (req.status == "PENDING_VERIFICATION") {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { onCancelDepositRequest(req.id) },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseHero),
                                border = BorderStroke(1.dp, RoseHero.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("Cancel Deposit Request") }
                        }
                    }
                }
            }

            // 3. Vibrant Referral Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = PurpleHero,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Invite Friends • Earn PKR 30", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Share your code with friends & earn credit after verification.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Code: ${myCode.ifBlank { "Generating..." }}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Referral Code", myCode))
                                    onNotify("Referral code copied!")
                                },
                                enabled = myCode.isNotBlank(),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy")
                            }
                            Button(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "Join me on Mera Khana AI! Use code $myCode: $shareLink")
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share Referral Link"))
                                },
                                enabled = myCode.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = PurpleHero),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (profile?.referredByCode.isNullOrBlank()) {
                item {
                    SectionCard {
                        Text("Have a Referral Code?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = inputCode,
                                onValueChange = { inputCode = it.uppercase().filter { c -> c.isLetterOrDigit() } },
                                placeholder = { Text("Enter code") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    onApplyReferralCode(inputCode)
                                    inputCode = ""
                                },
                                enabled = inputCode.length >= 4,
                                modifier = Modifier.height(52.dp)
                            ) { Text("Apply") }
                        }
                    }
                }
            }

            // 4. Transaction Ledger
            item {
                Text("Transaction History", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            if (transactions.isEmpty()) {
                item {
                    SectionCard {
                        EmptyStateBox(
                            icon = Icons.Filled.AccountBalanceWallet,
                            title = "No transactions yet",
                            subtitle = "Deposit funds or claim your welcome bonus above."
                        )
                    }
                }
            } else {
                items(transactions, key = { it.id }) { tx ->
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.description, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${tx.type.replace("_", " ")} • ${DateUtils.formatTimestamp(tx.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (tx.amountPkr >= 0) "+PKR ${tx.amountPkr}" else "-PKR ${-tx.amountPkr}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (tx.amountPkr >= 0) EmeraldPrimary else RoseHero
                                )
                                TagPill(tx.status)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDepositDialog) {
        PakistaniManualPaymentDialog(
            title = "Deposit to Wallet",
            defaultAmountPkr = 500,
            allowCustomAmount = true,
            onDismiss = { showDepositDialog = false },
            onSubmit = { method, amt, sender, tid, shotBase64 ->
                onSubmitDeposit(method, amt, sender, tid, shotBase64)
                showDepositDialog = false
            }
        )
    }
}
