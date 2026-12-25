package com.example

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.GamePhase
import com.example.game.GameViewModel
import com.example.game.HapticPulse
import com.example.game.rememberDojoSprites
import com.example.ui.components.DojoCanvas
import com.example.ui.screens.DojoHudOverlay
import com.example.ui.screens.DojoMenuOverlay
import com.example.ui.screens.DojoSettingsSheet
import com.example.ui.screens.GameOverOverlay
import com.example.ui.screens.PausedOverlay
import com.example.ui.theme.FruitSlashTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            FruitSlashTheme {
                FruitSlashApp()
            }
        }
    }
}

@Composable
fun FruitSlashApp(
    viewModel: GameViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sprites = rememberDojoSprites()
    val view = LocalView.current

    var showSettings by remember { mutableStateOf(false) }

    // Auto-pause if app goes to background mid-round
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        if (state.phase == GamePhase.PLAYING) {
            viewModel.pauseGame()
        }
    }

    // Dispatch tactile haptics on slices, combos, and bomb explosions
    LaunchedEffect(Unit) {
        viewModel.haptics.collect { pulse ->
            val feedback = when (pulse) {
                HapticPulse.Slice -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.CONFIRM
                } else {
                    HapticFeedbackConstants.KEYBOARD_TAP
                }
                HapticPulse.Combo -> HapticFeedbackConstants.LONG_PRESS
                HapticPulse.Explosion -> HapticFeedbackConstants.LONG_PRESS
            }
            view.performHapticFeedback(feedback)
        }
    }

    // 60+ FPS frame-accurate physics loop
    LaunchedEffect(state.phase) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = (frameNanos - lastNanos) / 1_000_000_000f
                    viewModel.stepFrame(dt)
                }
                lastNanos = frameNanos
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        DojoCanvas(
            state = state,
            sprites = sprites,
            bladeStyle = settings.selectedBlade,
            onCanvasSizeChanged = viewModel::updateCanvasSize,
            onSwipeStart = viewModel::onSwipeStart,
            onSwipeMove = viewModel::onSwipeMove,
            onSwipeEnd = viewModel::onSwipeEnd,
        )

        when (state.phase) {
            GamePhase.MENU -> {
                DojoMenuOverlay(
                    bestScores = state.bestScores,
                    selectedBlade = settings.selectedBlade,
                    onStartMode = viewModel::startGame,
                    onOpenSettings = { showSettings = true },
                )
            }
            GamePhase.PLAYING -> {
                DojoHudOverlay(
                    state = state,
                    soundEnabled = settings.soundEnabled,
                    onToggleSound = { viewModel.setSoundEnabled(!settings.soundEnabled) },
                    onPause = viewModel::pauseGame,
                )
            }
            GamePhase.PAUSED -> {
                DojoHudOverlay(
                    state = state,
                    soundEnabled = settings.soundEnabled,
                    onToggleSound = { viewModel.setSoundEnabled(!settings.soundEnabled) },
                    onPause = viewModel::resumeGame,
                )
                PausedOverlay(
                    onResume = viewModel::resumeGame,
                    onRestart = { viewModel.startGame(state.selectedMode) },
                    onMainMenu = viewModel::returnToMenu,
                )
            }
            GamePhase.GAME_OVER -> {
                GameOverOverlay(
                    state = state,
                    onPlayAgain = { viewModel.startGame(state.selectedMode) },
                    onMainMenu = viewModel::returnToMenu,
                )
            }
        }

        if (showSettings) {
            DojoSettingsSheet(
                settings = settings,
                onSelectBlade = viewModel::setSelectedBlade,
                onSoundChanged = viewModel::setSoundEnabled,
                onHapticsChanged = viewModel::setHapticsEnabled,
                onDismiss = { showSettings = false },
            )
        }
    }
}
