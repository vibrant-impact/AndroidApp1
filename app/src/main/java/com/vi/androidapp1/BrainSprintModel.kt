package com.vi.androidapp1

import android.app.Application
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds

/**
 * Defines available game modes with specific countdown timers and streak thresholds.
 *
 * @property title Display label used on the UI selector chips.
 * @property seconds Total countdown length in seconds for this mode.
 * @property streakStep Number of consecutive correct taps required to increment the score multiplier by +1x.
 */
enum class GameDuration(val title: String, val seconds: Int, val streakStep: Int) {
    BLITZ("15s", 15, 5),
    SPRINT("30s", 30, 10),
    ENDURANCE("60s", 60, 15)
}

/**
 * Represents a color pairing consisting of a display name and its Compose [Color] value.
 *
 * @property name The text representation of the color (e.g., "RED").
 * @property color The graphical ink color used to render the prompt text.
 */
data class ColorItem(
    val name: String,
    val color: Color
)

/**
 * Immutable state model representing the complete snapshot of the BrainSprint game.
 *
 * @property selectedDuration The active game mode configuration.
 * @property currentWord The color name text currently displayed in the prompt card.
 * @property displayColor The ink color applied to [currentWord].
 * @property isMatch True if the semantic meaning of [currentWord] equals the rendered [displayColor].
 * @property score Current points accumulated in the active round.
 * @property highScore Highest score recorded locally for [selectedDuration].
 * @property streak Current active streak of consecutive correct answers.
 * @property multiplier Active score multiplier derived from [streak] and [GameDuration.streakStep].
 * @property currentRunMaxStreak Peak streak achieved within the current round.
 * @property bestStreak All-time highest streak recorded locally for [selectedDuration].
 * @property timeLeftSeconds Remaining countdown time in seconds.
 * @property totalTimeSeconds Base duration of the mode used for calculating HUD progress rings.
 * @property isGameActive True when a game round is actively being played.
 * @property isGameOver True when the clock reaches zero and the summary dialog is visible.
 * @property isNewHighScore True if the completed run surpassed the previous high score.
 * @property isNewBestStreak True if the completed run set a new peak streak record.
 */
data class BrainSprintGameState(
    val selectedDuration: GameDuration = GameDuration.BLITZ,
    val currentWord: String = "READY?",
    val displayColor: Color = Color.White,
    val isMatch: Boolean = false,
    val score: Int = 0,
    val highScore: Int = 0,
    val streak: Int = 0,
    val multiplier: Int = 1,
    val currentRunMaxStreak: Int = 0,
    val bestStreak: Int = 0,
    val timeLeftSeconds: Int = 15,
    val totalTimeSeconds: Int = 15,
    val isGameActive: Boolean = false,
    val isGameOver: Boolean = false,
    val isNewHighScore: Boolean = false,
    val isNewBestStreak: Boolean = false
)

/**
 * ViewModel responsible for managing game logic, timer coroutines, audio triggers,
 * and high score / streak persistence via SharedPreferences.
 */
class BrainSprintModel(application: Application) : AndroidViewModel(application) {

    // Persistent storage for high scores and best streaks
    private val sharedPrefs = application.getSharedPreferences("brainsprint_prefs", Context.MODE_PRIVATE)

    // Audio engine for low-latency sound effects
    private val soundManager = SoundManager(application)

    // Palette of vibrant colors used for Stroop effect prompt generation
    private val colorPalette = listOf(
        ColorItem("RED", Color(0xFFFF3366)),
        ColorItem("CYAN", Color(0xFF00E5FF)),
        ColorItem("GREEN", Color(0xFF00E676)),
        ColorItem("YELLOW", Color(0xFFFFD600)),
        ColorItem("PURPLE", Color(0xFFD500F9))
    )

    // Observable UI state flow backed by an immutable data class
    private val _gameState = MutableStateFlow(
        BrainSprintGameState(
            selectedDuration = GameDuration.BLITZ,
            highScore = loadHighScore(GameDuration.BLITZ),
            bestStreak = loadBestStreak(GameDuration.BLITZ),
            timeLeftSeconds = GameDuration.BLITZ.seconds,
            totalTimeSeconds = GameDuration.BLITZ.seconds
        )
    )
    val gameState: StateFlow<BrainSprintGameState> = _gameState.asStateFlow()

    // Background coroutine job managing the active countdown timer
    private var timerJob: Job? = null

    /**
     * Retrieves the saved high score for a specific game mode from SharedPreferences.
     */
    private fun loadHighScore(duration: GameDuration): Int {
        return sharedPrefs.getInt("key_high_score_${duration.name}", 0)
    }

    /**
     * Persists a new high score for a specific game mode to SharedPreferences.
     */
    private fun saveHighScore(duration: GameDuration, score: Int) {
        sharedPrefs.edit {
            putInt("key_high_score_${duration.name}", score)
        }
    }

    /**
     * Retrieves the saved best streak for a specific game mode from SharedPreferences.
     */
    private fun loadBestStreak(duration: GameDuration): Int {
        return sharedPrefs.getInt("key_best_streak_${duration.name}", 0)
    }

    /**
     * Persists a new best streak for a specific game mode to SharedPreferences.
     */
    private fun saveBestStreak(duration: GameDuration, streak: Int) {
        sharedPrefs.edit {
            putInt("key_best_streak_${duration.name}", streak)
        }
    }

    /**
     * Switches the active game duration mode and updates associated high score and streak records.
     *
     * @param duration The target game duration selected by the user.
     */
    fun selectDuration(duration: GameDuration) {
        if (_gameState.value.isGameActive) return
        _gameState.update {
            it.copy(
                selectedDuration = duration,
                timeLeftSeconds = duration.seconds,
                totalTimeSeconds = duration.seconds,
                highScore = loadHighScore(duration),
                bestStreak = loadBestStreak(duration)
            )
        }
    }

    /**
     * Initializes a new game session, resets active counters, generates the first prompt,
     * and launches the countdown timer coroutine.
     */
    fun startGame() {
        timerJob?.cancel()
        val duration = _gameState.value.selectedDuration
        _gameState.update {
            it.copy(
                score = 0,
                highScore = loadHighScore(duration),
                bestStreak = loadBestStreak(duration),
                timeLeftSeconds = duration.seconds,
                totalTimeSeconds = duration.seconds,
                isGameActive = true,
                isGameOver = false,
                streak = 0,
                multiplier = 1,
                currentRunMaxStreak = 0,
                isNewHighScore = false,
                isNewBestStreak = false
            )
        }
        generateNewPrompt()
        startCountdown()
    }

    /**
     * Starts a coroutine loop on the viewModelScope that ticks down every second,
     * triggers audio warnings for remaining time, and finishes the game when time expires.
     */
    private fun startCountdown() {
        timerJob = viewModelScope.launch {
            while (_gameState.value.timeLeftSeconds > 0 && _gameState.value.isGameActive) {
                delay(1.seconds)
                _gameState.update { state ->
                    val updatedTime = state.timeLeftSeconds - 1

                    // Trigger warning ticks when time is running low (1 to 4 seconds remaining)
                    if (updatedTime in 1..4) {
                        soundManager.playSound(SoundManager.SoundType.TICK)
                    }

                    if (updatedTime <= 0) {
                        finishGame(state.score, state.currentRunMaxStreak, state.selectedDuration)
                        state.copy(timeLeftSeconds = 0, isGameActive = false, isGameOver = true)
                    } else {
                        state.copy(timeLeftSeconds = updatedTime)
                    }
                }
            }
        }
    }

    /**
     * Generates a randomized Stroop effect prompt (word text vs. font color) ensuring that
     * identical color/word combinations do not appear twice in consecutive succession.
     */
    private fun generateNewPrompt() {
        val previousWord = _gameState.value.currentWord
        val previousColor = _gameState.value.displayColor

        var wordItem: ColorItem
        var inkItem: ColorItem
        var shouldMatch: Boolean

        do {
            wordItem = colorPalette.random()
            shouldMatch = Random.nextBoolean()

            inkItem = if (shouldMatch) {
                wordItem
            } else {
                colorPalette.filter { it.name != wordItem.name }.random()
            }
        } while (
            _gameState.value.isGameActive &&
            wordItem.name == previousWord &&
            inkItem.color == previousColor
        )

        _gameState.update {
            it.copy(
                currentWord = wordItem.name,
                displayColor = inkItem.color,
                isMatch = shouldMatch
            )
        }
    }

    /**
     * Evaluates user input against the current prompt.
     *
     * Handles score accumulation, streak bonuses, multiplier scaling, penalty deductions,
     * sound triggers, and game completion if penalties drain remaining time to zero.
     *
     * @param userGuessedMatch True if user clicked "MATCH", false if user clicked "NO MATCH".
     */
    fun submitAnswer(userGuessedMatch: Boolean) {
        val currentState = _gameState.value
        // Prevent answer evaluation if game is not active or already finished
        if (!currentState.isGameActive || currentState.isGameOver) return

        val isCorrect = userGuessedMatch == currentState.isMatch

        if (isCorrect) {
            soundManager.playSound(SoundManager.SoundType.CORRECT)
            val updatedStreak = currentState.streak + 1
            val updatedMaxStreak = max(currentState.currentRunMaxStreak, updatedStreak)

            // Calculate multiplier dynamically based on mode threshold
            val step = currentState.selectedDuration.streakStep
            val currentMultiplier = 1 + (updatedStreak / step)
            val pointsEarned = 10 * currentMultiplier

            // Add +1s bonus time for hitting milestone streaks
            val bonusTime = if (updatedStreak % step == 0) 1 else 0

            _gameState.update {
                it.copy(
                    score = it.score + pointsEarned,
                    streak = updatedStreak,
                    multiplier = currentMultiplier,
                    currentRunMaxStreak = updatedMaxStreak,
                    timeLeftSeconds = (it.timeLeftSeconds + bonusTime).coerceAtMost(it.totalTimeSeconds + 10)
                )
            }
        } else {
            soundManager.playSound(SoundManager.SoundType.WRONG)
            _gameState.update {
                it.copy(
                    score = (it.score - 5).coerceAtLeast(0), // Score floor at 0
                    streak = 0,
                    multiplier = 1,
                    timeLeftSeconds = (it.timeLeftSeconds - 2).coerceAtLeast(0) // Dock 2 seconds
                )
            }
        }

        // Generate next prompt or end run if penalty depleted the clock
        if (_gameState.value.timeLeftSeconds > 0) {
            generateNewPrompt()
        } else {
            finishGame(_gameState.value.score, _gameState.value.currentRunMaxStreak, _gameState.value.selectedDuration)
        }
    }

    /**
     * Finalizes the current game run.
     *
     * Cancels the active timer, plays the game-over sound, evaluates records,
     * and updates SharedPreferences if new high scores or streaks are established.
     *
     * @param finalScore The ending score of the run.
     * @param maxStreak The highest streak achieved during the run.
     * @param duration The duration mode that was played.
     */
    private fun finishGame(finalScore: Int, maxStreak: Int, duration: GameDuration) {
        // Prevent duplicate execution from race conditions
        if (_gameState.value.isGameOver) return

        timerJob?.cancel()
        soundManager.playSound(SoundManager.SoundType.GAME_OVER)

        val currentHighScore = loadHighScore(duration)
        val currentBestStreak = loadBestStreak(duration)
        var isNewHighScore = false
        var isNewBestStreak = false

        if (finalScore > currentHighScore) {
            saveHighScore(duration, finalScore)
            isNewHighScore = true
        }

        if (maxStreak > currentBestStreak) {
            saveBestStreak(duration, maxStreak)
            isNewBestStreak = true
        }

        _gameState.update {
            it.copy(
                isGameActive = false,
                isGameOver = true,
                highScore = max(currentHighScore, finalScore),
                bestStreak = max(currentBestStreak, maxStreak),
                isNewHighScore = isNewHighScore,
                isNewBestStreak = isNewBestStreak
            )
        }
    }

    /**
     * Dismisses the game over dialog and returns to the mode selection screen
     * with the latest high score and streak loaded for the selected duration.
     */
    fun dismissGameOver() {
        val duration = _gameState.value.selectedDuration
        _gameState.update {
            it.copy(
                isGameOver = false,
                isGameActive = false,
                timeLeftSeconds = duration.seconds,
                totalTimeSeconds = duration.seconds,
                highScore = loadHighScore(duration),
                bestStreak = loadBestStreak(duration),
                isNewHighScore = false,
                isNewBestStreak = false
            )
        }
    }

    /**
     * Clears all saved high scores and best streaks across all game modes from SharedPreferences
     * and resets active HUD records to 0.
     */
    fun clearAllRecords() {
        sharedPrefs.edit {
            GameDuration.entries.forEach { duration ->
                remove("key_high_score_${duration.name}")
                remove("key_best_streak_${duration.name}")
            }
        }

        val currentDuration = _gameState.value.selectedDuration
        _gameState.update {
            it.copy(
                highScore = 0,
                bestStreak = 0,
                isNewHighScore = false,
                isNewBestStreak = false
            )
        }
    }

    /**
     * Clean up resources when the ViewModel is destroyed.
     */
    override fun onCleared() {
        soundManager.release()
    }
}