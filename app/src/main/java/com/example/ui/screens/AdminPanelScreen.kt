package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun AdminPanelScreen(
    isPasscodeConfigured: Boolean,
    isUnlocked: Boolean,
    allUsers: List<UserAccountEntity>,
    allRedemptions: List<RedemptionRequestEntity>,
    giftCards: List<GiftCardInventoryEntity>,
    games: List<GameItemEntity>,
    missions: List<MissionEntity>,
    fraudAlerts: List<AntiFraudAlertEntity>,
    dailyReport: DailyReportSummary,
    monthlyReport: MonthlyReportSummary,
    onClaimPasscode: (String) -> Unit,
    onUnlock: (String) -> Unit,
    onLock: () -> Unit,
    onProcessWithdrawal: (String, RedemptionStatus, String, String) -> Unit,
    onAddGiftCard: (Long, String) -> Unit,
    onSaveGame: (String, GameCategory, String, Long, Int, Int, String) -> Unit,
    onDeleteGame: (String) -> Unit,
    onCreateMission: (String, String, String, Int, Long, Boolean) -> Unit,
    onDeleteMission: (String) -> Unit,
    onToggleFreezeUser: (String, Boolean) -> Unit,
    onAdjustUserCoins: (String, Long, String) -> Unit,
    onResolveAlert: (Long) -> Unit
) {
    if (!isUnlocked) {
        AdminPasscodeGate(
            isPasscodeConfigured = isPasscodeConfigured,
            onClaimPasscode = onClaimPasscode,
            onUnlock = onUnlock
        )
        return
    }

    var selectedSection by remember { mutableIntStateOf(0) }
    val sections = listOf("Withdrawals", "Inventory", "Games", "Missions", "Users & Fraud")

    // Form states
    var newCardDenom by remember { mutableLongStateOf(10L) }
    var newCardCode by remember { mutableStateOf("") }

    var gameTitle by remember { mutableStateOf("") }
    var gameCategory by remember { mutableStateOf(GameCategory.REFLEX) }
    var gameDesc by remember { mutableStateOf("") }
    var gameReward by remember { mutableStateOf("10") }
    var gameStoreUrl by remember { mutableStateOf("") }

    var missionTitle by remember { mutableStateOf("") }
    var missionDesc by remember { mutableStateOf("") }
    var missionReward by remember { mutableStateOf("15") }
    var missionTarget by remember { mutableStateOf("2") }
    var isDailyChallenge by remember { mutableStateOf(false) }

    var bonusTargetUser by remember { mutableStateOf<UserAccountEntity?>(null) }
    var bonusAmount by remember { mutableStateOf("20") }
    var bonusReason by remember { mutableStateOf("Promotional support adjustment") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Admin Operations Console", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                    Text(
                        "Month ${monthlyReport.monthKey}: Earned ${monthlyReport.totalCoinsEarned} • Settled ₹${monthlyReport.totalCoinsRedeemed}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NeonCyan
                    )
                }
                OutlinedButton(onClick = onLock) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Lock")
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sections.indices.toList()) { idx ->
                    FilterChip(
                        selected = selectedSection == idx,
                        onClick = { selectedSection = idx },
                        label = { Text(sections[idx]) },
                        modifier = Modifier.testTag("admin_tab_$idx")
                    )
                }
            }
        }

        when (selectedSection) {
            0 -> {
                item {
                    SectionHeader(
                        title = "Withdrawal Requests (${allRedemptions.size})",
                        subtitle = "Approve with real code/ref or reject to refund held coins"
                    )
                }
                if (allRedemptions.isEmpty()) {
                    item {
                        NeonGlassCard {
                            Text("No withdrawal requests submitted yet.", color = TextSecondary)
                        }
                    }
                } else {
                    items(allRedemptions, key = { it.id }) { req ->
                        val status = runCatching { RedemptionStatus.valueOf(req.status) }.getOrDefault(RedemptionStatus.PENDING)
                        NeonGlassCard(accentColor = AmberPending) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("${req.userName} • ₹${req.rupeeValue}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text("${req.method} • ${req.destinationMasked}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                                StatusPill(status)
                            }
                            if (status == RedemptionStatus.PENDING || status == RedemptionStatus.PROCESSING) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (status == RedemptionStatus.PENDING) {
                                        OutlinedButton(
                                            onClick = {
                                                onProcessWithdrawal(req.id, RedemptionStatus.PROCESSING, "PROC-${req.id.take(6).uppercase()}", "In provider settlement queue")
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Processing")
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            onProcessWithdrawal(req.id, RedemptionStatus.SUCCESS, "TXN-${req.id.take(8).uppercase()}", "Approved & settled by Admin")
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("admin_approve_${req.id}")
                                    ) {
                                        Text("Approve")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onProcessWithdrawal(req.id, RedemptionStatus.REJECTED, "", "Rejected by Admin; coins refunded")
                                        },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonAlert),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("admin_reject_${req.id}")
                                    ) {
                                        Text("Reject")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    NeonGlassCard(accentColor = EmeraldMint) {
                        Text("Add Google Play Gift Card Code", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(RedeemCatalog.plans) { plan ->
                                FilterChip(
                                    selected = newCardDenom == plan.coins,
                                    onClick = { newCardDenom = plan.coins },
                                    label = { Text("₹${plan.rupees}") }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = newCardCode,
                            onValueChange = { newCardCode = it },
                            label = { Text("Gift Card Code (8–32 chars)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_gift_code_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                onAddGiftCard(newCardDenom, newCardCode)
                                newCardCode = ""
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_add_gift_code_button")
                        ) {
                            Text("Add to Inventory")
                        }
                    }
                }

                items(giftCards, key = { it.id }) { card ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CarbonSurface,
                        border = BorderStroke(1.dp, if (card.status == "AVAILABLE") EmeraldMint else CardStroke)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("₹${card.denominationCoins} • ${card.giftCode}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("Status: ${card.status}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                    }
                }
            }

            2 -> {
                item {
                    NeonGlassCard(accentColor = NeonCyan) {
                        Text("Add Game or Verified Campaign", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = gameTitle,
                            onValueChange = { gameTitle = it },
                            label = { Text("Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(GameCategory.entries) { cat ->
                                FilterChip(
                                    selected = gameCategory == cat,
                                    onClick = { gameCategory = cat },
                                    label = { Text(cat.label) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = gameDesc,
                            onValueChange = { gameDesc = it },
                            label = { Text("Description") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = gameReward,
                            onValueChange = { gameReward = it.filter(Char::isDigit) },
                            label = { Text("Reward Coins") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (gameCategory == GameCategory.CAMPAIGN) {
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = gameStoreUrl,
                                onValueChange = { gameStoreUrl = it },
                                label = { Text("Play Store URL") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                val reward = gameReward.toLongOrNull() ?: 10L
                                onSaveGame(gameTitle, gameCategory, gameDesc, reward, 40, 1, gameStoreUrl)
                                gameTitle = ""
                                gameDesc = ""
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Save Game / Campaign")
                        }
                    }
                }

                items(games, key = { it.id }) { g ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CarbonSurface,
                        border = BorderStroke(1.dp, CardStroke)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(g.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("${g.category} • +${g.rewardCoins} Coins", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            IconButton(onClick = { onDeleteGame(g.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove game", tint = CrimsonAlert)
                            }
                        }
                    }
                }
            }

            3 -> {
                item {
                    NeonGlassCard(accentColor = CyberGold) {
                        Text("Create Mission or Daily Challenge", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = missionTitle,
                            onValueChange = { missionTitle = it },
                            label = { Text("Mission Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = missionDesc,
                            onValueChange = { missionDesc = it },
                            label = { Text("Description") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = missionTarget,
                                onValueChange = { missionTarget = it.filter(Char::isDigit) },
                                label = { Text("Target Rounds") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = missionReward,
                                onValueChange = { missionReward = it.filter(Char::isDigit) },
                                label = { Text("Reward Coins") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = isDailyChallenge, onCheckedChange = { isDailyChallenge = it })
                            Text("Mark as Daily Challenge", color = TextSecondary)
                        }
                        Button(
                            onClick = {
                                onCreateMission(
                                    missionTitle,
                                    missionDesc,
                                    "PLAY_ROUNDS",
                                    missionTarget.toIntOrNull() ?: 2,
                                    missionReward.toLongOrNull() ?: 15L,
                                    isDailyChallenge
                                )
                                missionTitle = ""
                                missionDesc = ""
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Publish Mission")
                        }
                    }
                }

                items(missions, key = { it.id }) { m ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CarbonSurface,
                        border = BorderStroke(1.dp, CardStroke)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("Target: ${m.targetCount} • +${m.rewardCoins} Coins", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            IconButton(onClick = { onDeleteMission(m.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete mission", tint = CrimsonAlert)
                            }
                        }
                    }
                }
            }

            else -> {
                item {
                    SectionHeader(
                        title = "Anti-Fraud Alerts (${fraudAlerts.count { !it.resolved }} Open)",
                        subtitle = "Suspicious velocity & invalid telemetry events"
                    )
                }
                if (fraudAlerts.isEmpty()) {
                    item {
                        NeonGlassCard {
                            Text("No suspicious activity detected.", color = EmeraldMint)
                        }
                    }
                } else {
                    items(fraudAlerts, key = { it.id }) { alert ->
                        NeonGlassCard(accentColor = if (alert.resolved) CardStroke else CrimsonAlert) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("[${alert.severity}] ${alert.reason}", style = MaterialTheme.typography.titleMedium, color = if (alert.resolved) TextSecondary else CrimsonAlert)
                                    Text("${alert.userName}: ${alert.details}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                                if (!alert.resolved) {
                                    TextButton(onClick = { onResolveAlert(alert.id) }) {
                                        Text("Resolve")
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    SectionHeader(title = "Registered Players (${allUsers.size})")
                }
                items(allUsers, key = { it.uid }) { u ->
                    NeonGlassCard(accentColor = if (u.frozen) CrimsonAlert else CardStroke) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${u.displayName} (Lv.${u.level})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("${u.email} • ${u.coinBalance} Coins", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = { bonusTargetUser = u }) {
                                    Text("+Coins")
                                }
                                OutlinedButton(
                                    onClick = { onToggleFreezeUser(u.uid, !u.frozen) },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = if (u.frozen) EmeraldMint else CrimsonAlert
                                    )
                                ) {
                                    Text(if (u.frozen) "Unfreeze" else "Freeze")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    bonusTargetUser?.let { target ->
        AlertDialog(
            onDismissRequest = { bonusTargetUser = null },
            containerColor = CarbonSurface,
            title = { Text("Grant Bonus to ${target.displayName}", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bonusAmount,
                        onValueChange = { bonusAmount = it.filter(Char::isDigit) },
                        label = { Text("Coins") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bonusReason,
                        onValueChange = { bonusReason = it },
                        label = { Text("Audit Reason") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = bonusAmount.toLongOrNull() ?: 0L
                    onAdjustUserCoins(target.uid, amt, bonusReason)
                    bonusTargetUser = null
                }) {
                    Text("Credit Coins")
                }
            },
            dismissButton = {
                TextButton(onClick = { bonusTargetUser = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminPasscodeGate(
    isPasscodeConfigured: Boolean,
    onClaimPasscode: (String) -> Unit,
    onUnlock: (String) -> Unit
) {
    var passcode by remember { mutableStateOf("") }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        NeonGlassCard(
            accentColor = ElectricViolet,
            modifier = Modifier.widthIn(max = 460.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AdminPanelSettings,
                contentDescription = "Admin security gate",
                tint = ElectricViolet,
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (isPasscodeConfigured) "Unlock Admin Panel" else "Set First-Run Admin Passcode",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isPasscodeConfigured)
                    "Enter your salted SHA-256 verified admin passcode to manage withdrawals, gift cards, games, and fraud alerts."
                else
                    "No admin passcode is configured yet. Claim this console by setting a 6+ character passcode (stored as a salted hash).",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = passcode,
                onValueChange = { passcode = it },
                label = { Text("Admin Passcode (min 6 chars)") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_passcode_input")
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    if (isPasscodeConfigured) onUnlock(passcode) else onClaimPasscode(passcode)
                    passcode = ""
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_unlock_button")
            ) {
                Text(
                    if (isPasscodeConfigured) "Verify & Open Console" else "Configure & Open Console",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
