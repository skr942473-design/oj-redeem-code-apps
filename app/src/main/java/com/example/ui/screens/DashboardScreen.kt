package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.*
import com.example.data.security.SecurityUtils
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.MissionWithProgress
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    user: UserAccountEntity,
    dailyReport: DailyReportSummary,
    games: List<GameItemEntity>,
    missions: List<MissionWithProgress>,
    recentTransactions: List<CoinTransactionEntity>,
    onPlayGame: (GameItemEntity) -> Unit,
    onClaimMission: (MissionEntity) -> Unit,
    onDailyCheckIn: () -> Unit,
    onNavigateToRedeem: () -> Unit,
    onNavigateToArena: () -> Unit,
    onSignOut: () -> Unit
) {
    val today = SecurityUtils.todayDateKey()
    val checkedInToday = user.lastCheckInDate == today

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Profile Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_oj_emblem),
                        contentDescription = "Player avatar",
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                    )
                    Column {
                        Text(
                            text = user.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = CyberGold,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Streak: ${user.streakDays}d • Level ${user.level}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Sign out",
                        tint = TextSecondary
                    )
                }
            }
        }

        // Hero Wallet Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(CarbonSurface)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_arena),
                    contentDescription = "Wallet arena backdrop",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                    alpha = 0.28f
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    ObsidianBg.copy(alpha = 0.72f),
                                    ElectricViolet.copy(alpha = 0.25f)
                                )
                            )
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "AVAILABLE COIN WALLET",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )
                            Text(
                                text = "${user.coinBalance} Coins",
                                style = MaterialTheme.typography.displaySmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Reward Value: ₹${user.coinBalance} (1 Coin = ₹1)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CyberGold
                            )
                        }
                        Button(
                            onClick = onNavigateToRedeem,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("dashboard_redeem_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.CardGiftcard, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Redeem", fontWeight = FontWeight.Bold)
                        }
                    }

                    HorizontalDivider(color = CardStroke)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Pending Hold: ${user.pendingCoins} Coins",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AmberPending
                        )
                        Text(
                            text = "Lifetime: ${user.lifetimeEarned} Coins",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EmeraldMint
                        )
                    }

                    LevelProgressBar(level = user.level, xp = user.xp)
                }
            }
        }

        // Daily Check-in + Daily Summary Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricStatTile(
                    label = "Earned Today",
                    value = "+${dailyReport.totalCoinsEarned}",
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    accent = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
                MetricStatTile(
                    label = "Tasks Done",
                    value = "${dailyReport.completedTasksCount}",
                    icon = Icons.Rounded.TaskAlt,
                    accent = ElectricViolet,
                    modifier = Modifier.weight(1f)
                )
                MetricStatTile(
                    label = "Pending ₹",
                    value = "₹${dailyReport.pendingWithdrawalCoins}",
                    icon = Icons.Rounded.HourglassTop,
                    accent = AmberPending,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            NeonGlassCard(accentColor = if (checkedInToday) EmeraldMint else CyberGold) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (checkedInToday) "Daily Check-In Completed" else "Daily Streak Bonus Ready",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = if (checkedInToday) "Come back tomorrow to extend your ${user.streakDays}-day streak."
                            else "Claim daily check-in coins + streak bonus.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = onDailyCheckIn,
                        enabled = !checkedInToday && !user.frozen,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("daily_checkin_button")
                    ) {
                        Text(if (checkedInToday) "Claimed" else "Check In")
                    }
                }
            }
        }

        // Featured Playable Games
        item {
            SectionHeader(
                title = "Play & Earn Games",
                subtitle = "Skill-verified rounds award instant coins",
                actionLabel = "View All",
                onActionClick = onNavigateToArena
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(games.filter { it.playableInApp }, key = { it.id }) { game ->
                    Surface(
                        modifier = Modifier
                            .width(230.dp)
                            .clickable { onPlayGame(game) }
                            .testTag("featured_game_${game.id}"),
                        shape = RoundedCornerShape(20.dp),
                        color = CarbonSurface,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ElectricViolet.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = game.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricViolet,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                CoinBadge(coins = game.rewardCoins, showRupeeValue = false)
                            }
                            Text(
                                text = game.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = game.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Tap to Play • +${game.xpReward} XP",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonCyan
                            )
                        }
                    }
                }
            }
        }

        // Daily Missions
        item {
            SectionHeader(
                title = "Daily Missions",
                subtitle = "Verified tasks reset daily at midnight"
            )
        }

        items(missions.take(4), key = { it.mission.id }) { item ->
            val m = item.mission
            val readyToClaim = !item.claimed && item.currentCount >= m.targetCount
            NeonGlassCard(
                accentColor = if (m.dailyChallenge) CyberGold else CardStroke
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (m.dailyChallenge) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = "Daily Challenge",
                                    tint = CyberGold,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = m.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "${m.description} (${item.currentCount.coerceAtMost(m.targetCount)}/${m.targetCount})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onClaimMission(m) },
                        enabled = readyToClaim,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("claim_mission_${m.id}")
                    ) {
                        Text(
                            when {
                                item.claimed -> "Claimed"
                                readyToClaim -> "+${m.rewardCoins} ₹"
                                else -> "${item.currentCount}/${m.targetCount}"
                            }
                        )
                    }
                }
            }
        }

        // Recent Transactions
        item {
            SectionHeader(
                title = "Recent Ledger Activity",
                subtitle = "Tamper-protected reward & redemption history"
            )
        }

        if (recentTransactions.isEmpty()) {
            item {
                NeonGlassCard {
                    Text(
                        text = "No transactions yet. Play a skill game or complete your Daily Check-In to earn your first coins!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            items(recentTransactions.take(5), key = { it.id }) { tx ->
                TransactionRow(tx = tx)
            }
        }
    }
}

@Composable
fun TransactionRow(tx: CoinTransactionEntity) {
    val isPositive = tx.amount >= 0
    val formatter = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CarbonSurface,
        border = BorderStroke(1.dp, CardStroke)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (isPositive) EmeraldMint.copy(alpha = 0.16f)
                            else AmberPending.copy(alpha = 0.16f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPositive) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                        contentDescription = null,
                        tint = if (isPositive) EmeraldMint else AmberPending,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = tx.description,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatter.format(Date(tx.timestampMillis))} • Bal: ${tx.balanceAfter}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                }
            }
            Text(
                text = if (isPositive) "+${tx.amount} ₹" else "${tx.amount} ₹",
                style = MaterialTheme.typography.labelMedium,
                color = if (isPositive) EmeraldMint else AmberPending
            )
        }
    }
}
