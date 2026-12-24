package com.khl.snakeonwatch

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** CRASHED is the short moment where the final board stays visible before the game-over screen. */
enum class Status { START, PLAYING, PAUSED, CRASHED, GAME_OVER }

data class GameUiState(
    val status: Status = Status.START,
    val score: Int = 0,
    val best: Int = 0,
    val isNewBest: Boolean = false,
)

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val store = BestScoreStore(app)
    private val haptics = Haptics(app)
    private var game = SnakeGame()
    private var sinceStepMs = 0f

    private val _ui = MutableStateFlow(GameUiState())
    val ui: StateFlow<GameUiState> = _ui.asStateFlow()

    private val _board = MutableStateFlow(game.snapshot())
    val board: StateFlow<BoardSnapshot> = _board.asStateFlow()

    init {
        viewModelScope.launch {
            val stored = store.load()
            _ui.update { it.copy(best = maxOf(it.best, stored)) }
        }
    }

    fun play() {
        game = SnakeGame()
        sinceStepMs = 0f
        _board.value = game.snapshot()
        _ui.update { it.copy(status = Status.PLAYING, score = 0, isNewBest = false) }
    }

    fun turn(direction: Direction) {
        if (_ui.value.status == Status.PLAYING) game.turn(direction)
    }

    fun pause() = _ui.update { if (it.status == Status.PLAYING) it.copy(status = Status.PAUSED) else it }

    fun resume() = _ui.update { if (it.status == Status.PAUSED) it.copy(status = Status.PLAYING) else it }

    /** Back to the Start screen. Quitting a paused game still counts its score. */
    fun home() {
        recordBest()
        _ui.update { it.copy(status = Status.START) }
    }

    /** Advances the game by [elapsedMs] and returns how far the snake is into its current step, 0..1. */
    fun advance(elapsedMs: Float): Float {
        sinceStepMs += elapsedMs
        while (sinceStepMs >= game.stepMillis) {
            sinceStepMs -= game.stepMillis
            when (game.step()) {
                StepResult.MOVED -> Unit
                StepResult.ATE -> {
                    haptics.eat()
                    _ui.update { it.copy(score = game.score) }
                }
                StepResult.CRASHED, StepResult.BOARD_FULL -> {
                    _board.value = game.snapshot()
                    endGame()
                    return 1f
                }
            }
            _board.value = game.snapshot()
        }
        return sinceStepMs / game.stepMillis
    }

    private fun endGame() {
        haptics.gameOver()
        _ui.update { it.copy(status = Status.CRASHED, score = game.score) }
        recordBest()
        viewModelScope.launch {
            delay(CRASH_PAUSE_MS)
            _ui.update { it.copy(status = Status.GAME_OVER) }
        }
    }

    private fun recordBest() {
        val state = _ui.value
        if (state.score <= state.best) return
        _ui.update { it.copy(best = it.score, isNewBest = true) }
        viewModelScope.launch { store.save(state.score) }
    }

    private companion object {
        const val CRASH_PAUSE_MS = 700L
    }
}
