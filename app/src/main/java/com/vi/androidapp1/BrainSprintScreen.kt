package com.vi.androidapp1

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Main game screen composable for BrainSprint.
 *
 * Renders the full arcade dashboard interface including:
 * 1. Top Title & Subtitle Branding Header
 * 2. Heads-Up Display (Score, High Score, Best Streak, Multiplier, and Animated Circular Timer)
 * 3. Central Stroop Prompt Card (Color Name vs. Ink Color)
 * 4. Dynamic Control Panel (Mode Selection Chips & Play Button vs. Reaction Match Buttons)
 * 5. Record Reset Confirmation Modal
 * 6. Game-Over Results & Ranking Overlay
 *
 * @param model The [BrainSprintModel] instance managing game state and logic.
 * @param modifier Optional [Modifier] for adjusting the root layout.
 */
@Composable
fun BrainSprintScreen(
    model: BrainSprintModel,
    modifier: Modifier = Modifier
) {
    // Collect the latest immutable game state from the ViewModel StateFlow
    val state by model.gameState.collectAsState()
    val haptic = LocalHapticFeedback.current

    // Normalize remaining countdown time (0.0 to 1.0) relative to the mode duration for the circular ring
    val timerProgress = remember(state.timeLeftSeconds, state.totalTimeSeconds) {
        if (state.totalTimeSeconds > 0) {
            (state.timeLeftSeconds.toFloat() / state.totalTimeSeconds.toFloat()).coerceIn(0f, 1f)
        } else 0f
    }

    // Local state controlling visibility of the "Clear All Records" confirmation dialog
    var showResetDialog by remember { mutableStateOf(false) }

    // Smoothly interpolate timer ring color from green -> yellow -> red as time runs out
    val timerColor by animateColorAsState(
        targetValue = when {
            state.timeLeftSeconds <= 4 -> Color(0xFFFF1744) // Urgent red for last 4 seconds
            state.timeLeftSeconds <= 8 -> Color(0xFFFFD600) // Caution yellow for 5-8 seconds
            else -> Color(0xFF00E676)                       // Normal arcade green
        },
        animationSpec = tween(300),
        label = "TimerColorAnimation"
    )

    // Root screen container with dark gradient background and edge-to-edge system insets
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0C14), Color(0xFF141724))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // -------------------------------------------------------------
            // 1. TOP HEADER BANNER
            // -------------------------------------------------------------
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF1E2235),
                    border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "BRAIN TRAIN // REFLEX",
                        color = Color(0xFF00E5FF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "BRAINSPRINT",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 3.sp
                )
            }

            // -------------------------------------------------------------
            // 2. HEADS-UP DISPLAY (HUD): SCORES, STREAKS & COUNTDOWN TIMER
            // -------------------------------------------------------------
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF141724).copy(alpha = 0.8f))
                    .border(1.dp, Color(0xFF272D45), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Score, High Score, Best Streak, and Multiplier badge
                Column {
                    Text(
                        text = "SCORE",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                    Text(
                        text = "${state.score}",
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "BEST: ${state.highScore}",
                            color = Color(0xFFFFD600),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "STREAK: ${state.bestStreak}",
                            color = Color(0xFF00E5FF),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Display active combo streak and score multiplier badge when streak > 0
                    if (state.streak > 0) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "STREAK: ${state.streak}",
                                color = Color(0xFFFF9100),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (state.multiplier > 1) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFFF3366).copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, Color(0xFFFF3366))
                                ) {
                                    Text(
                                        text = "${state.multiplier}x MULTIPLIER",
                                        color = Color(0xFFFF3366),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Animated circular countdown indicator ring
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(68.dp)
                ) {
                    CircularProgressIndicator(
                        progress = { timerProgress },
                        modifier = Modifier.fillMaxSize(),
                        color = timerColor,
                        strokeWidth = 6.dp,
                        trackColor = Color(0xFF23283E)
                    )
                    Text(
                        text = "${state.timeLeftSeconds}s",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // -------------------------------------------------------------
            // 3. STROOP EFFECT PROMPT CARD
            // -------------------------------------------------------------
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF141724))
                    .border(2.dp, Color(0xFF272D45), RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (!state.isGameActive && !state.isGameOver) {
                    Text(
                        text = "CHOOSE TIME & HIT START",
                        color = Color.LightGray,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    )
                } else if (state.isGameActive) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = state.currentWord,
                            color = state.displayColor,
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 4.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Does the word match the ink color?",
                            color = Color.Gray,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // -------------------------------------------------------------
            // 4. ACTION CONTROLS & DURATION SELECTOR
            // -------------------------------------------------------------
            if (state.isGameActive) {
                // Active Game: Dual Match / No Match Response Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            model.submitAnswer(userGuessedMatch = false)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF3366)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                    ) {
                        Text(
                            text = "NO MATCH",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            model.submitAnswer(userGuessedMatch = true)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                    ) {
                        Text(
                            text = "MATCH",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }
                }
            } else {
                // Menu State: Duration Chips, Play Button, and Reset Option
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Mode Selection Segmented Chips (15s, 30s, 60s)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GameDuration.entries.forEach { duration ->
                            val isSelected = state.selectedDuration == duration
                            OutlinedButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    model.selectDuration(duration)
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isSelected) Color(0xFF00E5FF).copy(alpha = 0.15f) else Color(0xFF141724),
                                    contentColor = if (isSelected) Color(0xFF00E5FF) else Color.Gray
                                ),
                                border = BorderStroke(
                                    width = 1.5.dp,
                                    color = if (isSelected) Color(0xFF00E5FF) else Color(0xFF272D45)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                            ) {
                                Text(
                                    text = duration.title,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    // Main Start Run Button
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            model.startGame()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                    ) {
                        Text(
                            text = if (state.isGameOver) "PLAY AGAIN" else "PLAY",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }

                    // Option to wipe saved records across all modes
                    TextButton(
                        onClick = { showResetDialog = true }
                    ) {
                        Text(
                            text = "RESET ALL RECORDS",
                            color = Color(0xFF616161),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }
        }

        // -------------------------------------------------------------
        // 5. CLEAR ALL RECORDS CONFIRMATION DIALOG
        // -------------------------------------------------------------
        if (showResetDialog) {
            AlertDialog(
                onDismissRequest = { showResetDialog = false },
                title = {
                    Text(
                        text = "CLEAR ALL RECORDS?",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Text(
                        text = "This will permanently reset all personal best scores and streaks across all time modes.",
                        color = Color.LightGray,
                        fontSize = 14.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            model.clearAllRecords()
                            showResetDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF3366))
                    ) {
                        Text("RESET", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResetDialog = false }) {
                        Text("CANCEL", color = Color.LightGray)
                    }
                },
                containerColor = Color(0xFF1E2235),
                shape = RoundedCornerShape(16.dp)
            )
        }

        // -------------------------------------------------------------
        // 6. GAME OVER SUMMARY & RANK DIALOG
        // -------------------------------------------------------------
        if (state.isGameOver) {
            AlertDialog(
                onDismissRequest = { model.dismissGameOver() },
                confirmButton = {
                    Button(
                        onClick = { model.startGame() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("PLAY AGAIN", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { model.dismissGameOver() }) {
                        Text("MENU / MODES", color = Color.LightGray, fontWeight = FontWeight.SemiBold)
                    }
                },
                title = {
                    Text(
                        text = when {
                            state.isNewHighScore && state.isNewBestStreak -> "👑 NEW RECORD & STREAK!"
                            state.isNewHighScore -> "🎉 NEW HIGH SCORE!"
                            state.isNewBestStreak -> "🔥 NEW BEST STREAK!"
                            else -> "TIME'S UP!"
                        },
                        fontWeight = FontWeight.Black,
                        color = if (state.isNewHighScore || state.isNewBestStreak) Color(0xFFFFD600) else Color.White,
                        fontSize = 20.sp
                    )
                },
                text = {
                    Column {
                        Text(text = "Final Score: ${state.score}", color = Color.LightGray, fontSize = 16.sp)
                        Text(text = "Best Score (${state.selectedDuration.title}): ${state.highScore}", color = Color.Gray, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = "Run Max Streak: ${state.currentRunMaxStreak}", color = Color.LightGray, fontSize = 16.sp)
                        Text(text = "Best Streak (${state.selectedDuration.title}): ${state.bestStreak}", color = Color.Gray, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = when {
                                state.score > 200 -> "Rank: Speed Demon ⚡"
                                state.score > 100 -> "Rank: Sharpshooter 🎯"
                                else -> "Rank: Rookie 🐣"
                            },
                            color = Color(0xFF00E5FF),
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                containerColor = Color(0xFF1E2235),
                shape = RoundedCornerShape(20.dp)
            )
        }
    }
}