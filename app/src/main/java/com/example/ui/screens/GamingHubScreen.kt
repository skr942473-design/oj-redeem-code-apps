package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.GameCategory
import com.example.data.local.GameItemEntity
import com.example.data.local.UserAccountEntity
import com.example.ui.components.CoinBadge
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.*
import com.example.ui.viewmodel.AchievementWithStatus

@Composable
fun GamingHubScreen(
    user: UserAccountEntity,
    games: List<GameItemEntity>,
    achievements: List<AchievementWithStatus>,
    onPlayGame: (GameItemEntity) -> Unit,
    onClaimCampaign: (GameItemEntity, String) -> Unit
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var campaignToVerify by remember { mutableStateOf<GameItemEntity?>(null) }
    var verificationToken by remember { mutableStateOf("") }

    val filteredGames = remember(games, selectedCategory) {
        if (selectedCategory == null) games else games.filter { it.category == selectedCategory }
    }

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
                    .height(140.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_game_reflex),
                    contentDescription = "Gaming Arena Artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(ObsidianBg.copy(alpha = 0.9f), ObsidianBg.copy(alpha = 0.35f))
                            )
                        )
                        .padding(18.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "SKILL ARENA & CAMPAIGNS",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan
                        )
                        Text(
                            text = "Level ${user.level} • ${user.gamesPlayedCount} Rounds Verified",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "Every completed round & campaign logs into your coin ledger.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Category filter chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All") },
                        modifier = Modifier.testTag("filter_all_games")
                    )
                }
                items(GameCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat.name,
                        onClick = { selectedCategory = cat.name },
                        label = { Text(cat.label) },
                        modifier = Modifier.testTag("filter_cat_${cat.name.lowercase()}")
                    )
                }
            }
        }

        items(filteredGames, key = { it.id }) { game ->
            val unlocked = user.level >= game.minLevel
            NeonGlassCard(
                accentColor = if (game.playableInApp) NeonCyan else ElectricViolet
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ElevatedCard
                    ) {
                        Text(
                            text = if (game.playableInApp) "${game.category} • IN-APP" else "VERIFIED CAMPAIGN",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (game.playableInApp) NeonCyan else ElectricViolet,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    CoinBadge(coins = game.rewardCoins)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = game.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Min Lv.${game.minLevel} • +${game.xpReward} XP • Max ${game.maxDailyClaims}/day",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    if (game.playableInApp) {
                        Button(
                            onClick = { onPlayGame(game) },
                            enabled = unlocked && !user.frozen,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("play_game_${game.id}")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (unlocked) "Play Now" else "Lv.${game.minLevel}")
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val url = game.campaignStoreUrl.ifBlank { "https://play.google.com/store/apps" }
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Open Store")
                            }
                            Button(
                                onClick = {
                                    verificationToken = ""
                                    campaignToVerify = game
                                },
                                enabled = unlocked && !user.frozen,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("verify_campaign_${game.id}")
                            ) {
                                Text("Verify")
                            }
                        }
                    }
                }
            }
        }

        // Achievements
        item {
            SectionHeader(
                title = "Achievement Badges",
                subtitle = "Automatic milestone rewards credited once per account"
            )
        }

        items(achievements, key = { it.achievement.id }) { item ->
            val ach = item.achievement
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CarbonSurface,
                border = BorderStroke(1.dp, if (item.unlocked) EmeraldMint else CardStroke)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (item.unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (item.unlocked) CyberGold else TextMuted,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                text = ach.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = ach.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                    CoinBadge(coins = ach.rewardCoins, showRupeeValue = false)
                }
            }
        }
    }

    campaignToVerify?.let { campaign ->
        AlertDialog(
            onDismissRequest = { campaignToVerify = null },
            containerColor = CarbonSurface,
            title = { Text("Verify ${campaign.title}", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter the 6+ character completion code provided by the partner game campaign after completing the required milestone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = verificationToken,
                        onValueChange = { verificationToken = it },
                        label = { Text("Campaign Verification Code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClaimCampaign(campaign, verificationToken)
                        campaignToVerify = null
                    }
                ) {
                    Text("Submit & Claim", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { campaignToVerify = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
