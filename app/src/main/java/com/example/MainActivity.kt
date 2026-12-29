package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.BandFeelApp
import com.example.ui.theme.BandFeelTheme
import com.example.viewmodel.BandFeelViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: BandFeelViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Immersive workstation feel on landscape devices
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.statusBars())
        }

        setContent {
            BandFeelTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                BandFeelApp(
                    state = uiState,
                    viewModel = viewModel,
                    onExitApp = { finish() },
                )
            }
        }
    }
}
