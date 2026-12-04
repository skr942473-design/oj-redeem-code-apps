package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.GameCategory
import com.example.data.local.GameItemEntity
import com.example.ui.components.CoinBadge
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import java.util.UUID
import kotlin.math.hypot
import kotlin.random.Random

@Composable
fun MiniGameArenaDialog(
    game: GameItemEntity,
    onDismiss: () -> Unit,
    onCompleteVerified: (score: Int, durationMillis: Long, sessionToken: String) -> Unit
) {
    val sessionToken = remember(game.id) {
        UUID.randomUUID().toString().replace("-", "").take(10)
    }
    val startedAtMillis = remember(game.id) { System.currentTimeMillis() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(24.dp),
            color = CarbonSurface,
            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = game.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "Skill Arena • +${game.xpReward} XP",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NeonCyan
                        )
                    }
                    CoinBadge(coins = game.rewardCoins)
                }

                when (game.category) {
                    GameCategory.MEMORY.name -> QuantumMemoryMiniGame(
                        onFinished = { score ->
                            val duration = System.currentTimeMillis() - startedAtMillis
                            onCompleteVerified(score, duration, sessionToken)
                        }
                    )
                    GameCategory.LOGIC.name -> CodeBreakerMiniGame(
                        onFinished = { score ->
                            val duration = System.currentTimeMillis() - startedAtMillis
                            onCompleteVerified(score, duration, sessionToken)
                        }
                    )
                    else -> CyberReflexMiniGame(
                        onFinished = { score ->
                            val duration = System.currentTimeMillis() - startedAtMillis
                            onCompleteVerified(score, duration, sessionToken)
                        }
                    )
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.End)
                        .testTag("close_minigame_button")
                ) {
                    Text("Exit Arena", color = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun CyberReflexMiniGame(
    onFinished: (score: Int) -> Unit
) {
    var timeLeftSec by remember { mutableIntStateOf(10) }
    var score by remember { mutableIntStateOf(0) }
    var targetNormX by remember { mutableFloatStateOf(0.5f) }
    var targetNormY by remember { mutableFloatStateOf(0.5f) }
    var finished by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (timeLeftSec > 0) {
            delay(1000L)
            timeLeftSec -= 1
        }
        finished = true
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Score: $score", style = MaterialTheme.typography.titleMedium, color = CyberGold)
            Text("Time: ${timeLeftSec}s", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
        }
        Text(
            text = "Tap the glowing cyan energy cores rapidly before the timer ends (min 6 hits to claim).",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(ObsidianBg)
                .pointerInput(finished) {
                    detectTapGestures { tapOffset ->
                        if (finished) return@detectTapGestures
                        val cx = targetNormX * size.width
                        val cy = targetNormY * size.height
                        val dist = hypot(tapOffset.x - cx, tapOffset.y - cy)
                        if (dist <= 75f) {
                            score += 3
                            targetNormX = Random.nextFloat().coerceIn(0.18f, 0.82f)
                            targetNormY = Random.nextFloat().coerceIn(0.2f, 0.8f)
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(targetNormX * size.width, targetNormY * size.height)
                drawCircle(
                    color = NeonCyan.copy(alpha = 0.2f),
                    radius = 52f,
                    center = center
                )
                drawCircle(
                    color = NeonCyan,
                    radius = 44f,
                    center = center,
                    style = Stroke(width = 4f)
                )
                drawCircle(
                    color = ElectricViolet,
                    radius = 24f,
                    center = center
                )
            }
        }

        if (finished) {
            val qualified = score >= 6
            Button(
                onClick = { onFinished(score) },
                enabled = qualified,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("claim_reflex_reward_button")
            ) {
                Text(
                    if (qualified) "Claim Verified Reward (Score $score)"
                    else "Score $score too low (Need 6+)"
                )
            }
        }
    }
}

@Composable
private fun QuantumMemoryMiniGame(
    onFinished: (score: Int) -> Unit
) {
    var round by remember { mutableIntStateOf(1) }
    var sequence by remember { mutableStateOf(listOf(Random.nextInt(9), Random.nextInt(9), Random.nextInt(9))) }
    var showingIndex by remember { mutableIntStateOf(-1) }
    var isShowing by remember { mutableStateOf(true) }
    var userStep by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var completed by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val minWaitDone = remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(4200L)
        minWaitDone.value = true
    }

    LaunchedEffect(round, sequence) {
        isShowing = true
        showingIndex = -1
        delay(350L)
        for (tile in sequence) {
            showingIndex = tile
            delay(450L)
            showingIndex = -1
            delay(180L)
        }
        isShowing = false
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Level $round / 2", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
            Text("Score: $score", style = MaterialTheme.typography.titleMedium, color = CyberGold)
        }
        Text(
            text = when {
                completed -> "Matrix Decrypted! Claim your verified reward."
                failed -> "Sequence mismatch! Tap Restart to try again."
                isShowing -> "Watch the glowing neon pattern..."
                else -> "Repeat the ${sequence.size}-tile pattern (${userStep}/${sequence.size})."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (row in 0 until 3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (col in 0 until 3) {
                        val idx = row * 3 + col
                        val highlighted = showingIndex == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    when {
                                        highlighted -> NeonCyan
                                        else -> ElevatedCard
                                    }
                                )
                                .clickable(enabled = !isShowing && !completed && !failed) {
                                    if (sequence[userStep] == idx) {
                                        score += 5
                                        userStep += 1
                                        if (userStep >= sequence.size) {
                                            if (round >= 2) {
                                                completed = true
                                            } else {
                                                round += 1
                                                userStep = 0
                                                sequence = sequence + Random.nextInt(9)
                                            }
                                        }
                                    } else {
                                        failed = true
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Memory,
                                contentDescription = "Matrix node $idx",
                                tint = if (highlighted) ObsidianBg else TextMuted
                            )
                        }
                    }
                }
            }
        }

        if (failed) {
            OutlinedButton(
                onClick = {
                    failed = false
                    round = 1
                    userStep = 0
                    score = 0
                    sequence = listOf(Random.nextInt(9), Random.nextInt(9), Random.nextInt(9))
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Retry Matrix")
            }
        } else if (completed) {
            Button(
                onClick = { onFinished(score) },
                enabled = minWaitDone.value,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("claim_memory_reward_button")
            ) {
                Text(if (minWaitDone.value) "Claim Verified Reward" else "Verifying Telemetry...")
            }
        }
    }
}

@Composable
private fun CodeBreakerMiniGame(
    onFinished: (score: Int) -> Unit
) {
    var questionIndex by remember { mutableIntStateOf(1) }
    var score by remember { mutableIntStateOf(0) }
    var a by remember { mutableIntStateOf(Random.nextInt(4, 18)) }
    var b by remember { mutableIntStateOf(Random.nextInt(3, 15)) }
    var completed by remember { mutableStateOf(false) }
    val minWaitDone = remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(4100L)
        minWaitDone.value = true
    }

    val correct = a + b
    val options = remember(a, b) {
        listOf(correct, correct + 2, (correct - 3).coerceAtLeast(1), correct + 5).shuffled()
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Cipher $questionIndex / 3", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
            Text("Score: $score", style = MaterialTheme.typography.titleMedium, color = CyberGold)
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = ObsidianBg,
            border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.5f))
        ) {
            Text(
                text = if (completed) "ALL CIPHERS SOLVED!" else "$a + $b = ?",
                style = MaterialTheme.typography.displaySmall,
                color = TextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 26.dp)
            )
        }

        if (!completed) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                options.forEach { opt ->
                    Button(
                        onClick = {
                            if (opt == correct) {
                                score += 8
                                if (questionIndex >= 3) {
                                    completed = true
                                } else {
                                    questionIndex += 1
                                    a = Random.nextInt(5, 24)
                                    b = Random.nextInt(4, 21)
                                }
                            } else {
                                score = (score - 2).coerceAtLeast(0)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElevatedCard, contentColor = TextPrimary)
                    ) {
                        Text("$opt", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            Button(
                onClick = { onFinished(score) },
                enabled = minWaitDone.value,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("claim_logic_reward_button")
            ) {
                Text(if (minWaitDone.value) "Claim Verified Reward" else "Verifying Telemetry...")
            }
        }
    }
}
