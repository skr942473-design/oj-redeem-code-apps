package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.example.data.local.DailyReportSummary
import com.example.data.local.MonthlyReportSummary
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun ReportsScreen(
    dailyReport: DailyReportSummary,
    monthlyReport: MonthlyReportSummary
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = "Daily Activity Report",
                subtitle = "Verified ledger report for ${dailyReport.dateKey}"
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricStatTile(
                    label = "Total Earned",
                    value = "${dailyReport.totalCoinsEarned} ₹",
                    icon = Icons.Rounded.AccountBalanceWallet,
                    accent = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
                MetricStatTile(
                    label = "From Games",
                    value = "${dailyReport.gameCoinsEarned} ₹",
                    icon = Icons.Rounded.SportsEsports,
                    accent = ElectricViolet,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricStatTile(
                    label = "From Missions",
                    value = "${dailyReport.missionCoinsEarned} ₹",
                    icon = Icons.Rounded.Flag,
                    accent = CyberGold,
                    modifier = Modifier.weight(1f)
                )
                MetricStatTile(
                    label = "Redeemed Today",
                    value = "${dailyReport.totalCoinsRedeemed} ₹",
                    icon = Icons.Rounded.Redeem,
                    accent = EmeraldMint,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricStatTile(
                    label = "Pending Payouts",
                    value = "${dailyReport.pendingWithdrawalCount} (${dailyReport.pendingWithdrawalCoins} ₹)",
                    icon = Icons.Rounded.Schedule,
                    accent = AmberPending,
                    modifier = Modifier.weight(1f)
                )
                MetricStatTile(
                    label = "Tasks Completed",
                    value = "${dailyReport.completedTasksCount}",
                    icon = Icons.Rounded.CheckCircle,
                    accent = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Visual breakdown bar
        item {
            val totalEarn = dailyReport.totalCoinsEarned.coerceAtLeast(1L).toFloat()
            val gamesRatio = (dailyReport.gameCoinsEarned / totalEarn).coerceIn(0f, 1f)
            val missionsRatio = (dailyReport.missionCoinsEarned / totalEarn).coerceIn(0f, 1f)
            val otherRatio = (1f - gamesRatio - missionsRatio).coerceAtLeast(0f)

            NeonGlassCard(accentColor = NeonCyan) {
                Text(
                    text = "Earnings Source Breakdown",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                LevelProgressBar(level = dailyReport.currentLevel, xp = dailyReport.currentXp)
                Spacer(modifier = Modifier.height(14.dp))

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp)
                        .clip(RoundedCornerShape(50))
                ) {
                    if (dailyReport.totalCoinsEarned == 0L) {
                        drawRoundRect(
                            color = ElevatedCard,
                            size = size,
                            cornerRadius = CornerRadius(24f, 24f)
                        )
                    } else {
                        val w1 = size.width * gamesRatio
                        val w2 = size.width * missionsRatio
                        val w3 = size.width * otherRatio
                        drawRect(color = ElectricViolet, topLeft = Offset.Zero, size = Size(w1, size.height))
                        drawRect(color = CyberGold, topLeft = Offset(w1, 0f), size = Size(w2, size.height))
                        drawRect(color = NeonCyan, topLeft = Offset(w1 + w2, 0f), size = Size(w3, size.height))
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Games: ${dailyReport.gameCoinsEarned}", style = MaterialTheme.typography.labelSmall, color = ElectricViolet)
                    Text("Missions: ${dailyReport.missionCoinsEarned}", style = MaterialTheme.typography.labelSmall, color = CyberGold)
                    Text(
                        "Other/Campaigns: ${(dailyReport.totalCoinsEarned - dailyReport.gameCoinsEarned - dailyReport.missionCoinsEarned).coerceAtLeast(0L)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan
                    )
                }
            }
        }

        // Monthly Summary
        item {
            SectionHeader(
                title = "Monthly Summary (${monthlyReport.monthKey})",
                subtitle = "Platform-wide verified reward & payout flow"
            )
        }

        item {
            NeonGlassCard(accentColor = ElectricViolet) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Monthly Coins Earned", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Text("${monthlyReport.totalCoinsEarned} Coins", style = MaterialTheme.typography.titleLarge, color = NeonCyan)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Settled Payouts", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Text("₹${monthlyReport.totalCoinsRedeemed}", style = MaterialTheme.typography.titleLarge, color = EmeraldMint)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = CardStroke)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Success: ${monthlyReport.successfulPayoutsCount}", style = MaterialTheme.typography.labelMedium, color = EmeraldMint)
                    Text("Pending: ${monthlyReport.pendingPayoutsCount}", style = MaterialTheme.typography.labelMedium, color = AmberPending)
                    Text("Rejected/Failed: ${monthlyReport.rejectedOrFailedCount}", style = MaterialTheme.typography.labelMedium, color = CrimsonAlert)
                }
            }
        }

        item {
            SecurityDisclosureBanner(
                text = "Eligibility & Conditions: 1 Coin = ₹1. Rewards require verified gameplay sessions, unique daily mission claims, and pass anti-fraud telemetry checks before payout settlement."
            )
        }
    }
}
