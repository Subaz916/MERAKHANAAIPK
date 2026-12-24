package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AuditLog
import com.example.data.DateUtils
import com.example.data.GymPartner
import com.example.data.Referral
import com.example.data.SubscriptionPlan
import com.example.data.UserProfile
import com.example.ui.components.SectionCard
import com.example.ui.components.StatBadge
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.TagPill

@Composable
fun AdminScreen(
    users: List<UserProfile>,
    partners: List<GymPartner>,
    referrals: List<Referral>,
    plans: List<SubscriptionPlan>,
    auditLogs: List<AuditLog>,
    onLoadAdmin: () -> Unit,
    onUpdatePartnerStatus: (String, String) -> Unit,
    onApproveReferral: (Referral) -> Unit,
    onSavePlan: (SubscriptionPlan) -> Unit,
    onBack: () -> Unit
) {
    LaunchedEffect(Unit) { onLoadAdmin() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(title = "Admin Dashboard", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionCard {
                    Text("Platform Overview", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatBadge("Users", "${users.size}", modifier = Modifier.weight(1f))
                        StatBadge("Gyms", "${partners.size}", modifier = Modifier.weight(1f))
                        StatBadge("Referrals", "${referrals.size}", modifier = Modifier.weight(1f))
                    }
                }
            }

            item {
                Text("Gym Partner Approvals", style = MaterialTheme.typography.titleLarge)
            }
            if (partners.isEmpty()) {
                item {
                    SectionCard { Text("No gym partner applications yet.", style = MaterialTheme.typography.bodySmall) }
                }
            } else {
                items(partners, key = { it.ownerUid }) { partner ->
                    SectionCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(partner.gymName, style = MaterialTheme.typography.titleMedium)
                                Text("${partner.city} • Code ${partner.referralCode}", style = MaterialTheme.typography.labelSmall)
                            }
                            TagPill(partner.status.uppercase())
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onUpdatePartnerStatus(partner.ownerUid, "approved") },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Approve") }
                            OutlinedButton(
                                onClick = { onUpdatePartnerStatus(partner.ownerUid, "suspended") },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Suspend") }
                        }
                    }
                }
            }

            item {
                Text("Pending Referral Verification", style = MaterialTheme.typography.titleLarge)
            }
            val pendingRefs = referrals.filter { it.status == "pending_verification" }
            if (pendingRefs.isEmpty()) {
                item {
                    SectionCard { Text("No pending referrals.", style = MaterialTheme.typography.bodySmall) }
                }
            } else {
                items(pendingRefs, key = { it.referredUid }) { ref ->
                    SectionCard {
                        Text("Code ${ref.referralCode} • Referred: ${ref.referredName}", style = MaterialTheme.typography.titleSmall)
                        Text("PKR 30 reward on approval", style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { onApproveReferral(ref) },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Approve & Credit PKR 30") }
                    }
                }
            }

            item {
                Text("Subscription Pricing Editor", style = MaterialTheme.typography.titleLarge)
            }
            items(plans, key = { it.tier }) { plan ->
                var monthly by remember(plan.tier, plan.monthlyPricePkr) { mutableStateOf(plan.monthlyPricePkr.toString()) }
                var limit by remember(plan.tier, plan.dailyScanLimit) { mutableStateOf(plan.dailyScanLimit.toString()) }
                SectionCard {
                    Text(plan.title, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = monthly,
                            onValueChange = { monthly = it.filter { c -> c.isDigit() } },
                            label = { Text("Monthly PKR") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = limit,
                            onValueChange = { limit = it.filter { c -> c.isDigit() } },
                            label = { Text("Scans/Day") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            onSavePlan(
                                plan.copy(
                                    monthlyPricePkr = monthly.toIntOrNull() ?: plan.monthlyPricePkr,
                                    dailyScanLimit = limit.toIntOrNull()?.coerceAtLeast(1) ?: plan.dailyScanLimit
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Save ${plan.title}") }
                }
            }

            item {
                Text("Audit Logs", style = MaterialTheme.typography.titleLarge)
            }
            items(auditLogs.take(15), key = { it.id }) { log ->
                SectionCard {
                    Text(log.action, style = MaterialTheme.typography.titleSmall)
                    Text("${log.details} • ${DateUtils.formatTimestamp(log.createdAt)}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
