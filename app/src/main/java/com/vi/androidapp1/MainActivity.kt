package com.vi.androidapp1

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.vi.androidapp1.ui.theme.AndroidApp1Theme

/**
 * Main application entry point for BrainSprint.
 *
 * Extends [ComponentActivity] to host the Jetpack Compose UI hierarchy,
 * manages the lifecycle-aware [BrainSprintModel] ViewModel, and configures
 * edge-to-edge window insets.
 */
class MainActivity : ComponentActivity() {

    // Instantiates the ViewModel scoped to this Activity lifecycle using the viewModels delegate
    private val brainSprintModel: BrainSprintModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Enables modern edge-to-edge rendering behind system status and navigation bars
        enableEdgeToEdge()

        // Sets the Composable content tree wrapped in the arcade dark theme
        setContent {
            AndroidApp1Theme {
                BrainSprintScreen(model = brainSprintModel)
            }
        }
    }
}