package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GymPartner
import com.example.ui.components.BrandHeroBanner
import com.example.ui.components.SectionCard
import com.example.ui.components.StatBadge
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.TagPill
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.PurpleHero
import com.example.ui.theme.PurpleLight
import com.example.ui.theme.RoseHero
import com.example.ui.theme.SurfaceCardBorder
import com.example.util.ImageEncoding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val pakistaniBanks = listOf(
    "Meezan Bank",
    "HBL",
    "UBL",
    "MCB",
    "Allied Bank",
    "Bank Alfalah",
    "JazzCash",
    "EasyPaisa",
    "SadaPay",
    "NayaPay",
    "Other"
)

@Composable
fun GymPartnerScreen(
    partner: GymPartner?,
    onSubmitApplication: (
        gymName: String,
        city: String,
        phone: String,
        ownerCnic: String,
        bankName: String,
        bankAccountTitle: String,
        bankAccountNumber: String,
        chequePhotoBase64: String
    ) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var gymName by remember(partner?.gymName) { mutableStateOf(partner?.gymName ?: "") }
    var city by remember(partner?.city) { mutableStateOf(partner?.city ?: "Lahore") }
    var phone by remember(partner?.contactPhone) { mutableStateOf(partner?.contactPhone ?: "") }
    var ownerCnic by remember(partner?.ownerCnic) { mutableStateOf(partner?.ownerCnic ?: "") }
    var bankName by remember(partner?.bankName) { mutableStateOf(partner?.bankName?.ifBlank { "Meezan Bank" } ?: "Meezan Bank") }
    var bankAccountTitle by remember(partner?.bankAccountTitle) { mutableStateOf(partner?.bankAccountTitle ?: "") }
    var bankAccountNumber by remember(partner?.bankAccountNumber) { mutableStateOf(partner?.bankAccountNumber ?: "") }
    var chequePhotoBase64 by remember(partner?.chequePhotoBase64) { mutableStateOf(partner?.chequePhotoBase64 ?: "") }
    var chequePreview by remember(partner?.chequePhotoBase64) {
        mutableStateOf(ImageEncoding.decodeBase64ToBitmap(partner?.chequePhotoBase64))
    }
    var encodingCheque by remember { mutableStateOf(false) }
    var chequeError by remember { mutableStateOf<String?>(null) }

    val pickChequePhoto = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            encodingCheque = true
            chequeError = null
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    ImageEncoding.encodeUriToCompactBase64(context, uri, maxSidePx = 420, jpegQuality = 62)
                }
                if (encoded != null) {
                    chequePhotoBase64 = encoded
                    chequePreview = withContext(Dispatchers.IO) {
                        ImageEncoding.decodeBase64ToBitmap(encoded)
                    }
                } else {
                    chequeError = "Could not load cheque image. Please try another photo."
                }
                encodingCheque = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(title = "Gym Partner Portal", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                BrandHeroBanner(
                    title = "Gym Partner Portal",
                    subtitle = "Earn 50% first-payment commission with verified bank details",
                    icon = Icons.Filled.FitnessCenter,
                    gradientColors = listOf(PurpleHero, PurpleLight)
                )
            }
            item {
                SectionCard {
                    Text("50% First-Payment Commission Model", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Approved gyms earn 50% commission on a referred member's first qualifying payment (no commission on renewals). Owner CNIC, bank account, and cancelled cheque help verify ownership.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (partner != null) {
                item {
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(partner.gymName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            TagPill(partner.status.uppercase())
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Partner Code: ${partner.referralCode}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        if (partner.ownerCnic.isNotBlank() || partner.bankAccountNumber.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = EmeraldLight,
                                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        if (partner.ownerCnic.isNotBlank()) {
                                            Text("CNIC: ${partner.ownerCnic}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = EmeraldDeep)
                                        }
                                        if (partner.bankName.isNotBlank() || partner.bankAccountNumber.isNotBlank()) {
                                            Text(
                                                "${partner.bankName} • ${partner.bankAccountNumber.takeLast(6).padStart(partner.bankAccountNumber.length.coerceAtMost(10), '•')}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmeraldDark
                                            )
                                        }
                                        if (partner.chequePhotoBase64.isNotBlank()) {
                                            Text("Cheque photo uploaded", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatBadge("Referred", "${partner.referredUsersCount}", modifier = Modifier.weight(1f))
                            StatBadge("Paying", "${partner.payingCustomersCount}", modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatBadge("Pending Comm.", "PKR ${partner.pendingCommissionPkr}", modifier = Modifier.weight(1f))
                            StatBadge("Approved Comm.", "PKR ${partner.approvedCommissionPkr}", modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Track your Pakistani meals with ${partner.gymName} on Mera Khana AI! Use gym code ${partner.referralCode}."
                                    )
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Gym Referral Code"))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Share Gym Referral Code")
                        }
                    }
                }
            }

            // Box 1: Gym Basic Details
            item {
                SectionCard {
                    Text(
                        if (partner == null) "Gym Details" else "Update Gym Details",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldDeep
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = gymName,
                        onValueChange = { gymName = it },
                        label = { Text("Gym / Studio Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Contact Phone (optional)") },
                        placeholder = { Text("03XX-XXXXXXX") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Box 2: NEW Owner CNIC, Bank Account & Cheque Photo Verification Box
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    border = BorderStroke(1.5.dp, PurpleHero.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AccountBalance,
                                contentDescription = null,
                                tint = PurpleHero,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    "Owner Verification & Bank Account",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldDeep
                                )
                                Text(
                                    "Required for gym owner identity & payout verification",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = ownerCnic,
                            onValueChange = { ownerCnic = it.take(15) },
                            label = { Text("Owner CNIC Number") },
                            placeholder = { Text("35202-1234567-1") },
                            leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("gym_owner_cnic_input")
                        )

                        Spacer(Modifier.height(10.dp))
                        Text("Select Bank / Wallet", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pakistaniBanks.forEach { bank ->
                                FilterChip(
                                    selected = bankName == bank,
                                    onClick = { bankName = bank },
                                    label = { Text(bank) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFFF0E8FF),
                                        selectedLabelColor = PurpleHero
                                    )
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = bankAccountTitle,
                            onValueChange = { bankAccountTitle = it },
                            label = { Text("Account Title (Owner Name)") },
                            placeholder = { Text("e.g. Muhammad Ali") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("gym_bank_title_input")
                        )

                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = bankAccountNumber,
                            onValueChange = { bankAccountNumber = it },
                            label = { Text("Bank Account / IBAN Number") },
                            placeholder = { Text("PKXX XXXX XXXX XXXX XXXX") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("gym_bank_account_input")
                        )

                        Spacer(Modifier.height(12.dp))
                        // Cheque Photo Upload Card (Zero-permission Photo Picker)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFF8F5FF),
                            border = BorderStroke(
                                1.dp,
                                if (chequePhotoBase64.isNotBlank()) PurpleHero else SurfaceCardBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Cancelled Cheque / Bank Proof Photo",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = PurpleHero
                                    )
                                    if (chequePreview != null) {
                                        IconButton(
                                            onClick = {
                                                chequePhotoBase64 = ""
                                                chequePreview = null
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = "Remove cheque photo", tint = RoseHero)
                                        }
                                    }
                                }
                                if (chequePreview != null) {
                                    Image(
                                        bitmap = chequePreview!!.asImageBitmap(),
                                        contentDescription = "Uploaded bank cheque photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Spacer(Modifier.height(8.dp))
                                } else {
                                    Text(
                                        "Upload a clear photo of your cheque leaf showing account title & IBAN.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(8.dp))
                                }
                                OutlinedButton(
                                    onClick = {
                                        pickChequePhoto.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    border = BorderStroke(1.dp, PurpleHero),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PurpleHero),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("upload_cheque_photo_button")
                                ) {
                                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        when {
                                            encodingCheque -> "Processing photo..."
                                            chequePhotoBase64.isNotBlank() -> "Replace Cheque Photo"
                                            else -> "Upload Cheque Photo"
                                        }
                                    )
                                }
                                if (!chequeError.isNullOrBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(chequeError!!, style = MaterialTheme.typography.labelSmall, color = RoseHero)
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = {
                                onSubmitApplication(
                                    gymName,
                                    city,
                                    phone,
                                    ownerCnic,
                                    bankName,
                                    bankAccountTitle,
                                    bankAccountNumber,
                                    chequePhotoBase64
                                )
                            },
                            enabled = gymName.trim().length >= 2 && !encodingCheque,
                            colors = ButtonDefaults.buttonColors(containerColor = PurpleHero, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("submit_gym_partner_button")
                        ) {
                            Text(
                                if (partner == null) "Submit for Admin Approval" else "Save Gym & Bank Details",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
