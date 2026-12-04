package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RedeemScreen(
    user: UserAccountEntity,
    redemptions: List<RedemptionRequestEntity>,
    transactions: List<CoinTransactionEntity>,
    onSubmitRedemption: (
        plan: RedeemPlan,
        method: RedemptionMethod,
        destination: String,
        accountHolder: String,
        ifsc: String,
        onSuccess: () -> Unit
    ) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Redeem Plans, 1 = History, 2 = Coin Ledger
    var selectedMethod by remember { mutableStateOf(RedemptionMethod.GOOGLE_PLAY) }
    var selectedPlan by remember { mutableStateOf<RedeemPlan?>(null) }
    var destinationInput by remember { mutableStateOf(user.email) }
    var accountHolder by remember { mutableStateOf(user.displayName) }
    var ifscCode by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_wallet_vault),
                    contentDescription = "Reward Vault Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(ObsidianBg.copy(alpha = 0.92f), ObsidianBg.copy(alpha = 0.35f))
                            )
                        )
                        .padding(18.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "REWARD VAULT • 1 COIN = ₹1",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldMint
                        )
                        Text(
                            text = "${user.coinBalance} Coins Available (₹${user.coinBalance})",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "Pending: ${user.pendingCoins} Coins • Redeemed: ${user.lifetimeRedeemed} Coins",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("Redeem", "Withdrawals", "Ledger").forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        shape = SegmentedButtonDefaults.itemShape(index, 3)
                    ) {
                        Text(label)
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> {
                item {
                    SectionHeader(
                        title = "1. Select Redeem Method",
                        subtitle = "Authorized payout & gift card channels"
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(RedemptionMethod.entries) { method ->
                            val selected = selectedMethod == method
                            Surface(
                                modifier = Modifier
                                    .width(175.dp)
                                    .clickable {
                                        selectedMethod = method
                                        destinationInput = if (method == RedemptionMethod.GOOGLE_PLAY) user.email else ""
                                        ifscCode = ""
                                    }
                                    .testTag("method_${method.name.lowercase()}"),
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) NeonCyan.copy(alpha = 0.14f) else CarbonSurface,
                                border = BorderStroke(1.dp, if (selected) NeonCyan else CardStroke)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = method.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) NeonCyan else TextPrimary
                                    )
                                    Text(
                                        text = "Min: ${method.minCoins} Coins (₹${method.minCoins})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyberGold
                                    )
                                    Text(
                                        text = method.processingTime,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = "2. Choose Redeem Plan",
                        subtitle = "Plans from ₹10 up to ₹10,000"
                    )
                }

                // 3-column grid of all 9 plans
                item {
                    val rows = RedeemCatalog.plans.chunked(3)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { rowPlans ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowPlans.forEach { plan ->
                                    val meetsMin = plan.coins >= selectedMethod.minCoins
                                    val canAfford = user.coinBalance >= plan.coins
                                    val isSelected = selectedPlan == plan
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable(enabled = meetsMin) { selectedPlan = plan }
                                            .testTag("plan_${plan.coins}"),
                                        shape = RoundedCornerShape(16.dp),
                                        color = when {
                                            isSelected -> CyberGold.copy(alpha = 0.18f)
                                            !meetsMin -> CarbonSurface.copy(alpha = 0.45f)
                                            else -> CarbonSurface
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            when {
                                                isSelected -> CyberGold
                                                canAfford && meetsMin -> EmeraldMint.copy(alpha = 0.5f)
                                                else -> CardStroke
                                            }
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "₹${plan.rupees}",
                                                style = MaterialTheme.typography.titleLarge,
                                                color = if (meetsMin) TextPrimary else TextMuted
                                            )
                                            Text(
                                                text = "${plan.coins} Coins",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (meetsMin) CyberGold else TextMuted
                                            )
                                            if (!meetsMin) {
                                                Text(
                                                    text = "Min ₹${selectedMethod.minCoins}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = CrimsonAlert
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    SecurityDisclosureBanner(
                        text = "Processing time: 24–48 hrs. We NEVER ask for or store your UPI PIN, bank password, or OTPs."
                    )
                }
            }

            1 -> {
                if (redemptions.isEmpty()) {
                    item {
                        NeonGlassCard {
                            Text(
                                text = "No withdrawal requests yet. Choose a Redeem Plan to submit your first payout request.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                } else {
                    items(redemptions, key = { it.id }) { req ->
                        RedemptionHistoryCard(req)
                    }
                }
            }

            else -> {
                if (transactions.isEmpty()) {
                    item {
                        NeonGlassCard {
                            Text(
                                text = "Your coin ledger is empty.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                } else {
                    items(transactions, key = { it.id }) { tx ->
                        TransactionRow(tx = tx)
                    }
                }
            }
        }
    }

    selectedPlan?.let { plan ->
        AlertDialog(
            onDismissRequest = { selectedPlan = null },
            containerColor = CarbonSurface,
            title = {
                Text(
                    "Redeem ${plan.coins} Coins (₹${plan.rupees})",
                    color = TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Method: ${selectedMethod.displayName} • ${selectedMethod.processingTime}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NeonCyan
                    )
                    if (selectedMethod == RedemptionMethod.BANK_TRANSFER) {
                        OutlinedTextField(
                            value = accountHolder,
                            onValueChange = { accountHolder = it },
                            label = { Text("Account Holder Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = ifscCode,
                            onValueChange = { ifscCode = it.uppercase(Locale.US) },
                            label = { Text("IFSC Code (e.g. HDFC0001234)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = destinationInput,
                        onValueChange = { destinationInput = it },
                        label = { Text(selectedMethod.inputHint) },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = when (selectedMethod) {
                                RedemptionMethod.PAYTM, RedemptionMethod.BANK_TRANSFER -> KeyboardType.Number
                                RedemptionMethod.GOOGLE_PLAY -> KeyboardType.Email
                                RedemptionMethod.UPI -> KeyboardType.Text
                            }
                        ),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("redeem_destination_input")
                    )
                    Text(
                        text = "Note: Payout requests start as Pending and are never auto-marked successful without provider or admin settlement. Coins are safely held until finalized.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitRedemption(
                            plan,
                            selectedMethod,
                            destinationInput,
                            accountHolder,
                            ifscCode
                        ) {
                            selectedPlan = null
                            selectedTab = 1
                        }
                    },
                    enabled = user.coinBalance >= plan.coins && !user.frozen,
                    modifier = Modifier.testTag("confirm_redeem_button")
                ) {
                    Text(
                        if (user.coinBalance >= plan.coins) "Submit Request"
                        else "Need ${plan.coins - user.coinBalance} More Coins"
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedPlan = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun RedemptionHistoryCard(req: RedemptionRequestEntity) {
    val status = runCatching { RedemptionStatus.valueOf(req.status) }.getOrDefault(RedemptionStatus.PENDING)
    val methodLabel = runCatching { RedemptionMethod.valueOf(req.method).displayName }.getOrDefault(req.method)
    val formatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)

    NeonGlassCard(
        accentColor = when (status) {
            RedemptionStatus.SUCCESS -> EmeraldMint
            RedemptionStatus.PROCESSING -> NeonCyan
            RedemptionStatus.PENDING -> AmberPending
            RedemptionStatus.FAILED, RedemptionStatus.REJECTED -> CrimsonAlert
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "$methodLabel • ₹${req.rupeeValue}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = "${req.coins} Coins • ${req.destinationMasked}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
            StatusPill(status = status)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Requested: ${formatter.format(Date(req.createdAtMillis))}",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
        if (req.adminNote.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = req.adminNote,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
        if (req.assignedGiftCode.isNotBlank() && status == RedemptionStatus.SUCCESS) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = EmeraldMint.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, EmeraldMint.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Gift Code: ${req.assignedGiftCode}",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldMint
                    )
                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = EmeraldMint, modifier = Modifier.size(18.dp))
                }
            }
        }
        if (req.providerReferenceId.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Ref: ${req.providerReferenceId}",
                style = MaterialTheme.typography.labelSmall,
                color = NeonCyan
            )
        }
    }
}
