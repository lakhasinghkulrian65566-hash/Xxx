package com.example.game

import android.app.Application
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEffectsManager
import com.example.data.UserPreferencesRepository
import com.example.data.UserSettings
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface HapticPulse {
    data object Slice : HapticPulse
    data object Combo : HapticPulse
    data object Explosion : HapticPulse
}

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = UserPreferencesRepository(application.applicationContext)
    private val soundManager = SoundEffectsManager()
    private val engine = FruitSliceEngine()

    val settings: StateFlow<UserSettings> = prefsRepo.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserSettings(),
        )

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val _haptics = MutableSharedFlow<HapticPulse>(extraBufferCapacity = 8)
    val haptics = _haptics.asSharedFlow()

    private var lastPointerPos: Offset? = null
    private var canvasWidthPx: Float = 0f
    private var canvasHeightPx: Float = 0f

    init {
        viewModelScope.launch {
            settings.collect { userSettings ->
                soundManager.enabled = userSettings.soundEnabled
            }
        }
    }

    fun updateCanvasSize(widthPx: Float, heightPx: Float) {
        canvasWidthPx = widthPx
        canvasHeightPx = heightPx
    }

    fun startGame(mode: GameMode) {
        lastPointerPos = null
        val fresh = engine.startNewRound(mode)
        _uiState.update { current ->
            fresh.copy(bestScores = current.bestScores)
        }
        soundManager.playGameStart()
    }

    fun pauseGame() {
        _uiState.update {
            if (it.phase == GamePhase.PLAYING) it.copy(phase = GamePhase.PAUSED) else it
        }
    }

    fun resumeGame() {
        _uiState.update {
            if (it.phase == GamePhase.PAUSED) it.copy(phase = GamePhase.PLAYING) else it
        }
    }

    fun returnToMenu() {
        lastPointerPos = null
        _uiState.update { current ->
            GameUiState(
                phase = GamePhase.MENU,
                selectedMode = current.selectedMode,
                bestScores = current.bestScores,
            )
        }
    }

    fun stepFrame(dtSec: Float) {
        if (canvasWidthPx <= 0f || canvasHeightPx <= 0f) return
        val current = _uiState.value
        val (nextState, events) = engine.step(current, dtSec, canvasWidthPx, canvasHeightPx)
        val finalized = finalizeBestIfGameOver(current, nextState)
        _uiState.value = finalized
        dispatchEvents(events)
    }

    fun onSwipeStart(pos: Offset) {
        lastPointerPos = pos
        val (nextState, _) = engine.handleSwipeSegment(
            state = _uiState.value,
            prevPoint = null,
            currPoint = pos,
            widthPx = canvasWidthPx,
            heightPx = canvasHeightPx,
        )
        _uiState.value = nextState
    }

    fun onSwipeMove(pos: Offset) {
        val prev = lastPointerPos
        lastPointerPos = pos
        val current = _uiState.value
        if (current.phase == GamePhase.PLAYING && prev != null) {
            val dx = pos.x - prev.x
            val dy = pos.y - prev.y
            if (dx * dx + dy * dy > 320f && engine.shouldPlaySwipeSound()) {
                soundManager.playSwipe()
            }
        }
        val (nextState, events) = engine.handleSwipeSegment(
            state = current,
            prevPoint = prev,
            currPoint = pos,
            widthPx = canvasWidthPx,
            heightPx = canvasHeightPx,
        )
        val finalized = finalizeBestIfGameOver(current, nextState)
        _uiState.value = finalized
        dispatchEvents(events)
    }

    fun onSwipeEnd() {
        lastPointerPos = null
        engine.endSwipe()
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setSoundEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHapticsEnabled(enabled) }
    }

    fun setSelectedBlade(blade: BladeStyle) {
        viewModelScope.launch { prefsRepo.setSelectedBlade(blade) }
    }

    private fun finalizeBestIfGameOver(prev: GameUiState, next: GameUiState): GameUiState {
        if (prev.phase != GamePhase.GAME_OVER && next.phase == GamePhase.GAME_OVER) {
            val prevBest = next.bestScores[next.selectedMode] ?: 0
            val isNewBest = next.score > prevBest && next.score > 0
            val updatedBest = if (isNewBest) {
                next.bestScores + (next.selectedMode to next.score)
            } else {
                next.bestScores
            }
            return next.copy(bestScores = updatedBest, isNewBest = isNewBest)
        }
        return next
    }

    private fun dispatchEvents(events: List<EngineEvent>) {
        if (events.isEmpty()) return
        val hapticsOn = settings.value.hapticsEnabled
        for (event in events) {
            when (event) {
                is EngineEvent.FruitSliced -> {
                    soundManager.playFruitSlice(highPitch = event.isCritical || event.fruitKind == FruitKind.GOLDEN_APPLE)
                    if (hapticsOn) _haptics.tryEmit(HapticPulse.Slice)
                }
                is EngineEvent.ComboAchieved -> {
                    soundManager.playCombo(event.count)
                    if (hapticsOn) _haptics.tryEmit(HapticPulse.Combo)
                }
                is EngineEvent.BombExploded -> {
                    soundManager.playBombExplosion()
                    if (hapticsOn) _haptics.tryEmit(HapticPulse.Explosion)
                }
                is EngineEvent.FruitMissed -> {
                    soundManager.playMiss()
                }
                is EngineEvent.GameOverTriggered -> {
                    soundManager.playGameOver()
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundManager.release()
    }
}
