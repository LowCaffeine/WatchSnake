package com.khl.snakeonwatch

import android.view.ViewConfiguration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import kotlin.math.abs

@Composable
fun GameScreen(viewModel: GameViewModel, theme: SnakeTheme, state: GameUiState) {
    val playing = state.status == Status.PLAYING
    var progress by remember { mutableFloatStateOf(0f) }
    var timeMs by remember { mutableLongStateOf(0L) }

    val view = LocalView.current
    DisposableEffect(playing) {
        view.keepScreenOn = playing
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) withFrameNanos { now ->
            // A long hitch slows the game down instead of making the snake jump.
            val elapsed = ((now - last) / 1_000_000f).coerceAtMost(MAX_FRAME_MS)
            last = now
            timeMs = now / 1_000_000
            // advance() also publishes the new board, so both are current when this frame is drawn.
            if (viewModel.ui.value.status == Status.PLAYING) progress = viewModel.advance(elapsed)
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val sizePx = minOf(constraints.maxWidth, constraints.maxHeight)
        val renderer = remember(theme, sizePx) { BoardRenderer(theme, sizePx) }
        val cellPx = sizePx / World.SIZE.toFloat()
        val measurer = rememberTextMeasurer()
        val fontSize = with(LocalDensity.current) { (cellPx * 1.7f).toSp() }
        val score = remember(state.score, theme, fontSize) {
            measurer.measure(
                state.score.toString(),
                TextStyle(color = theme.scoreText, fontSize = fontSize, fontWeight = FontWeight.Black),
            )
        }

        Canvas(
            Modifier
                .fillMaxSize()
                .systemGestureExclusion()
                .semantics { contentDescription = "Snake board. Score ${state.score}" }
                .pointerInput(viewModel) { detectSteering(viewModel::turn, viewModel::pause) },
        ) {
            with(renderer) {
                drawBackground()
                drawText(
                    score,
                    topLeft = Offset((sizePx - score.size.width) / 2f, cellPx * 3.5f - score.size.height / 2f),
                )
                drawPieces(viewModel.board.value, progress, timeMs)
            }
        }
    }
}

/** Turns while the finger is still moving; one long drag can make several turns. */
private suspend fun PointerInputScope.detectSteering(onTurn: (Direction) -> Unit, onTap: () -> Unit) {
    val turnDistance = 10.dp.toPx()
    val tapSlop = 7.dp.toPx()
    awaitEachGesture {
        val down = awaitFirstDown()
        down.consume()
        var origin = down.position
        var isTap = true
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            val moved = change.position - origin
            if ((change.position - down.position).getDistance() > tapSlop) isTap = false
            if (maxOf(abs(moved.x), abs(moved.y)) >= turnDistance) {
                onTurn(
                    if (abs(moved.x) > abs(moved.y)) {
                        if (moved.x > 0) Direction.RIGHT else Direction.LEFT
                    } else {
                        if (moved.y > 0) Direction.DOWN else Direction.UP
                    },
                )
                origin = change.position
            }
            change.consume()
            if (!change.pressed) {
                val heldMs = change.uptimeMillis - down.uptimeMillis
                if (isTap && heldMs < ViewConfiguration.getLongPressTimeout()) onTap()
                break
            }
        }
    }
}

private const val MAX_FRAME_MS = 100f
