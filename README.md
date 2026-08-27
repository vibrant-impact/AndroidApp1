# BrainSprint

An arcade-style cognitive reflex game built for Android using **Kotlin** and **Jetpack Compose**. Based on the psychological **Stroop Effect**, players must rapidly determine whether a displayed color name matches the font ink color before the countdown timer expires.

---

## Features

- **Stroop Effect Mechanics:** Fast-paced decision-making testing cognitive agility and reaction time.
- **Multiple Time Modes:**
  - **Blitz (15s):** Fast, intense bursts; combo multiplier increases every 5 streak hits.
  - **Sprint (30s):** Balanced reflex pacing; combo multiplier increases every 10 streak hits.
  - **Endurance (60s):** High-focus run; combo multiplier increases every 15 streak hits.
- **Dynamic Scoring & Multipliers:**
  - Base points scale with active streak multipliers ($1\times, 2\times, 3\times\dots$).
  - Milestone streaks reward bonus time back onto the clock.
  - Penalty deductions for incorrect guesses to discourage button spamming.
- **Per-Mode Persistence:** High scores and peak combo streaks are saved independently for each duration using `SharedPreferences`.
- **Low-Latency Audio & Haptics:** Custom `SoundPool` audio engine for click feedback, ticking countdown warnings, and game-over stingers alongside tactile haptics.
- **Arcade Dark UI:** Neon high-contrast visual design built natively with Material 3 and Jetpack Compose animations.
- **Record Management:** Integrated option to clear and reset local records across all modes with confirmation safeguards.

---

## Architecture & Tech Stack

- **Language:** Kotlin
- **UI Framework:** Jetpack Compose (Material 3)
- **Architecture Pattern:** MVVM (Model-View-ViewModel)
- **State Management:** Kotlin Coroutines & `StateFlow`
- **Audio Engine:** Android `SoundPool` API
- **Local Persistence:** Android `SharedPreferences`
- **Target SDK:** 35 (Android 15)
- **Min SDK:** 24 (Android 7.0 Nougat)

---

## Project Structure

```text
com.vi.androidapp1/
├── MainActivity.kt          # Application entry point and theme host
├── BrainSprintModel.kt      # ViewModel managing game logic, timer coroutines, and persistence
├── BrainSprintScreen.kt     # Jetpack Compose UI layout, HUD, prompts, and dialogs
├── SoundManager.kt          # SoundPool wrapper for low-latency audio effects
└── ui/
    └── theme/
        ├── Color.kt         # Custom neon color palette tokens
        ├── Theme.kt         # Material 3 arcade dark color scheme configuration
        └── Type.kt          # Custom typography and font scaling
```

## Getting Started

**Prerequisites**

- Android Studio Ladybug (or newer)
- JDK 17+
- Android SDK with API level 35

**Installation**

1. Clone the repository:

`git clone [https://github.com/YOUR_USERNAME/AndroidApp1.git](https://github.com/YOUR_USERNAME/AndroidApp1.git)`

2. Open the project directory in Android Studio.
3. Allow Gradle to synchronize dependencies.
4. Run the application on an emulator or a connected physical device (`Shift + F10`).

## How to Play

1. Select your preferred run length (15s, 30s, or 60s).
2. Tap PLAY to start the countdown.
3. Read the prompt:
   - Tap MATCH if the word text matches the ink color.
   - Tap NO MATCH if the word text and ink color differ.
4. Chain consecutive correct answers to unlock higher score multipliers and bonus time before the clock hits zero.
