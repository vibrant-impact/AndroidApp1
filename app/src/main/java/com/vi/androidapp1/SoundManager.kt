package com.vi.androidapp1

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

/**
 * Audio helper class managing low-latency game sound effects using Android's [SoundPool].
 *
 * Preloads short audio clips into memory upon initialization to ensure zero UI stutter
 * during fast gameplay interactions.
 *
 * @param context Application context used to load raw audio resource files.
 */
class SoundManager(context: Context) {

    // SoundPool engine configured for concurrent low-latency audio playback
    private val soundPool: SoundPool

    // Map storing loaded sound effect IDs associated with their SoundType key
    private val soundMap = mutableMapOf<SoundType, Int>()

    /**
     * Enumeration of sound events used throughout the game.
     */
    enum class SoundType {
        CORRECT,   // Audio feedback on a correct answer tap
        WRONG,     // Audio feedback on an incorrect answer tap
        GAME_OVER, // Played when the timer expires and the game ends
        TICK       // Warning click played during the final 4 seconds of countdown
    }

    init {
        // Configure audio attributes optimized for game feedback sound effects
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        // Build SoundPool with a maximum of 5 concurrent audio streams
        soundPool = SoundPool.Builder()
            .setMaxStreams(5)
            .setAudioAttributes(audioAttributes)
            .build()

        // Preload raw audio assets into memory (res/raw/ directory)
        soundMap[SoundType.CORRECT] = soundPool.load(context, R.raw.correct_tap, 1)
        soundMap[SoundType.WRONG] = soundPool.load(context, R.raw.wrong_tap, 1)
        soundMap[SoundType.GAME_OVER] = soundPool.load(context, R.raw.game_over, 1)
        soundMap[SoundType.TICK] = soundPool.load(context, R.raw.tick, 1)
    }

    /**
     * Plays the requested sound effect at full volume if loaded.
     *
     * @param type The [SoundType] event to trigger.
     */
    fun playSound(type: SoundType) {
        val soundId = soundMap[type] ?: return
        soundPool.play(soundId, 1f, 1f, 0, 0, 1f)
    }

    /**
     * Releases all SoundPool audio streams and resources from memory.
     * Called when the ViewModel is cleared.
     */
    fun release() {
        soundPool.release()
    }
}