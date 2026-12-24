package com.khl.snakeonwatch

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.max
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.IconButton
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.Text
import kotlin.math.abs

// Positions and sizes below are fractions of the screen diameter, so the layout is the same
// on every round watch and cannot run past the edge of the circle.

@Composable
fun StartScreen(theme: SnakeTheme, best: Int, onPlay: () -> Unit, onLeave: () -> Unit) =
    MenuScreen(theme, theme.menuBackground, theme.startRing, onSwipeRight = onLeave) { d ->
        Label("SNAKE", theme.text, d, centerY = 0.25f, size = 0.125f, weight = FontWeight.Black, spacing = 0.12f)
        IconButton(
            onClick = onPlay,
            modifier = Modifier.at(d, 0.52f).size(d * 0.29f).semantics { contentDescription = "Play" },
            colors = IconButtonDefaults.iconButtonColors(containerColor = theme.accent),
        ) { PlayIcon(theme.menuBackground, d * 0.13f) }
        Label("BEST $best", theme.text.copy(alpha = 0.75f), d, centerY = 0.78f, size = 0.066f)
    }

@Composable
fun PausedScreen(theme: SnakeTheme, score: Int, onResume: () -> Unit, onQuit: () -> Unit) =
    MenuScreen(theme, theme.menuBackground.copy(alpha = 0.88f), theme.startRing, onSwipeRight = onResume) { d ->
        Label("PAUSED", theme.text, d, centerY = 0.18f, size = 0.08f, weight = FontWeight.Bold)
        Label("$score", theme.accent, d, centerY = 0.305f, size = 0.12f, weight = FontWeight.Black)
        PillButton("RESUME", d, centerY = 0.51f, width = 0.56f, theme.accent, theme.menuBackground, onResume)
        PillButton("QUIT", d, centerY = 0.755f, width = 0.42f, theme.text.copy(alpha = 0.18f), theme.text, onQuit)
    }

@Composable
fun GameOverScreen(theme: SnakeTheme, state: GameUiState, onRetry: () -> Unit, onHome: () -> Unit) =
    MenuScreen(theme, theme.menuBackground, theme.gameOverRing, onSwipeRight = onHome) { d ->
        Label("GAME OVER", theme.text, d, centerY = 0.19f, size = 0.08f, weight = FontWeight.Bold)
        Label("${state.score}", theme.accent, d, centerY = 0.38f, size = 0.23f, weight = FontWeight.Black)
        if (state.isNewBest) {
            Label("🏆 ${state.best}", theme.text, d, centerY = 0.56f, size = 0.075f, weight = FontWeight.Bold)
        } else {
            Label("BEST ${state.best}", theme.text.copy(alpha = 0.75f), d, centerY = 0.56f, size = 0.066f)
        }
        Row(
            Modifier.at(d, 0.745f),
            horizontalArrangement = Arrangement.spacedBy(d * 0.03f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PillButton("RETRY", d, width = 0.4f, theme.accent, theme.menuBackground, onRetry)
            IconButton(
                onClick = onHome,
                modifier = Modifier.size(touchSize(d)).semantics { contentDescription = "Home" },
                colors = IconButtonDefaults.iconButtonColors(containerColor = theme.text.copy(alpha = 0.18f)),
            ) { HomeIcon(theme.text, d * 0.095f) }
        }
    }

@Composable
private fun MenuScreen(
    theme: SnakeTheme,
    background: Color,
    ring: Color,
    onSwipeRight: () -> Unit,
    content: @Composable BoxScope.(diameter: Dp) -> Unit,
) {
    val swipeRight by rememberUpdatedState(onSwipeRight)
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(background)
            // The system swipe-to-dismiss is off, so menus provide their own "swipe right to go back".
            .pointerInput(Unit) { detectSwipeRight { swipeRight() } },
        contentAlignment = Alignment.Center,
    ) {
        val diameter = minOf(maxWidth, maxHeight)
        Canvas(Modifier.size(diameter)) {
            drawCircle(ring, radius = size.width * 0.472f, style = Stroke(size.width * 0.009f))
        }
        content(diameter)
    }
}

/** Sees touches before the buttons do, so a swipe may also start on a button without pressing it. */
private suspend fun PointerInputScope.detectSwipeRight(onSwipe: () -> Unit) = awaitEachGesture {
    val start = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial).position
    var isSwipe = false
    while (true) {
        val change = awaitPointerEvent(PointerEventPass.Initial).changes.first()
        val moved = change.position - start
        if (moved.x > 24.dp.toPx() && moved.x > 1.5f * abs(moved.y)) isSwipe = true
        if (isSwipe) change.consume()
        if (!change.pressed) {
            if (isSwipe && moved.x > size.width * 0.2f) onSwipe()
            break
        }
    }
}

/** Centres an element at [centerY], a fraction of the diameter measured from the top. */
private fun Modifier.at(diameter: Dp, centerY: Float) = offset(y = diameter * (centerY - 0.5f))

/** At least 48dp, whatever the screen size. */
private fun touchSize(diameter: Dp) = max(48.dp, diameter * 0.2125f)

@Composable
private fun Label(
    text: String,
    color: Color,
    diameter: Dp,
    centerY: Float,
    size: Float,
    weight: FontWeight = FontWeight.Medium,
    spacing: Float = 0f,
) {
    val fontSize = with(LocalDensity.current) { (diameter * size).toSp() }
    Text(
        text = text,
        modifier = Modifier.at(diameter, centerY),
        color = color,
        fontSize = fontSize,
        lineHeight = fontSize,
        fontWeight = weight,
        letterSpacing = spacing.em,
        maxLines = 1,
        softWrap = false,
    )
}

@Composable
private fun PillButton(
    text: String,
    diameter: Dp,
    width: Float,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = Button(
    onClick = onClick,
    modifier = modifier.size(diameter * width, touchSize(diameter)),
    colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
    contentPadding = PaddingValues(0.dp),
) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth(),
        fontSize = with(LocalDensity.current) { (diameter * 0.075f).toSp() },
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        maxLines = 1,
    )
}

@Composable
private fun PillButton(
    text: String,
    diameter: Dp,
    centerY: Float,
    width: Float,
    container: Color,
    content: Color,
    onClick: () -> Unit,
) = PillButton(text, diameter, width, container, content, onClick, Modifier.at(diameter, centerY))

@Composable
private fun PlayIcon(color: Color, iconSize: Dp) = Canvas(Modifier.size(iconSize)) {
    drawPath(
        Path().apply {
            // Shifted right a little so the triangle looks centred in the circle.
            moveTo(size.width * 0.14f, 0f)
            lineTo(size.width * 1.06f, size.height / 2)
            lineTo(size.width * 0.14f, size.height)
            close()
        },
        color,
    )
}

@Composable
private fun HomeIcon(color: Color, iconSize: Dp) = Box(Modifier.size(iconSize)) {
    Canvas(Modifier.fillMaxSize()) {
        fun x(f: Float) = size.width * f
        fun y(f: Float) = size.height * f
        drawPath(
            Path().apply {
                moveTo(x(0.5f), y(0.04f))
                lineTo(x(1f), y(0.5f))
                lineTo(x(0.86f), y(0.5f))
                lineTo(x(0.86f), y(0.96f))
                lineTo(x(0.6f), y(0.96f))
                lineTo(x(0.6f), y(0.64f))
                lineTo(x(0.4f), y(0.64f))
                lineTo(x(0.4f), y(0.96f))
                lineTo(x(0.14f), y(0.96f))
                lineTo(x(0.14f), y(0.5f))
                lineTo(x(0f), y(0.5f))
                close()
            },
            color,
        )
    }
}
