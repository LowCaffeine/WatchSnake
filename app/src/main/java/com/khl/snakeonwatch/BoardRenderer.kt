package com.khl.snakeonwatch

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.roundToInt

/**
 * Draws the world. The fixed part (field and wall) is painted once into a bitmap, and the path and
 * strokes are reused, so drawing a frame allocates nothing.
 */
class BoardRenderer(private val theme: SnakeTheme, private val sizePx: Int) {
    private val cell = sizePx / World.SIZE.toFloat()
    private val background: ImageBitmap = paintBackground()
    private val path = Path()
    private val bodyStroke = Stroke(cell * 0.82f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val tongueStroke = Stroke(cell * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    fun DrawScope.drawBackground() = drawImage(background)

    /** [progress] is how far the snake has glided from the previous step to this one, 0..1. */
    fun DrawScope.drawPieces(board: BoardSnapshot, progress: Float, timeMs: Long) {
        if (board.food >= 0) drawFood(board.food)
        when (theme.pieces) {
            PieceStyle.SMOOTH -> drawSmoothSnake(board, progress, timeMs)
            PieceStyle.BLOCKS -> drawBlockSnake(board, progress)
        }
    }

    private fun DrawScope.drawFood(food: Int) {
        val x = centerX(food)
        val y = centerY(food)
        if (theme.pieces == PieceStyle.BLOCKS) {
            drawBlock(theme.food, x, y)
            return
        }
        drawCircle(theme.food, cell * 0.46f, Offset(x, y))
        theme.foodStem?.let {
            drawLine(
                it, Offset(x, y - cell * 0.38f), Offset(x + cell * 0.24f, y - cell * 0.8f),
                strokeWidth = cell * 0.16f, cap = StrokeCap.Round,
            )
        }
    }

    private fun DrawScope.drawBlockSnake(board: BoardSnapshot, progress: Float) {
        val snake = board.snake
        for (i in snake.indices) {
            val from = if (i == snake.lastIndex) board.previousTail else snake[i + 1]
            drawBlock(
                theme.snake,
                lerp(centerX(from), centerX(snake[i]), progress),
                lerp(centerY(from), centerY(snake[i]), progress),
            )
        }
    }

    private fun DrawScope.drawBlock(color: Color, x: Float, y: Float) {
        val side = cell * (1 - 2 * theme.blockGap)
        drawRect(color, Offset(x - side / 2, y - side / 2), Size(side, side))
    }

    private fun DrawScope.drawSmoothSnake(board: BoardSnapshot, progress: Float, timeMs: Long) {
        val snake = board.snake
        val last = snake.lastIndex
        val headX = lerp(centerX(snake[1]), centerX(snake[0]), progress)
        val headY = lerp(centerY(snake[1]), centerY(snake[0]), progress)

        path.rewind()
        path.moveTo(headX, headY)
        for (i in 1..last) path.lineTo(centerX(snake[i]), centerY(snake[i]))
        path.lineTo(
            lerp(centerX(board.previousTail), centerX(snake[last]), progress),
            lerp(centerY(board.previousTail), centerY(snake[last]), progress),
        )
        drawPath(path, theme.snake, style = bodyStroke)

        // Unit vector pointing where the head moves.
        val dx = (World.x(snake[0]) - World.x(snake[1])).toFloat()
        val dy = (World.y(snake[0]) - World.y(snake[1])).toFloat()
        if (theme.hasFace && timeMs % TONGUE_PERIOD_MS < TONGUE_OUT_MS) drawTongue(headX, headY, dx, dy)
        drawCircle(theme.head, cell * 0.47f, Offset(headX, headY))
        if (theme.hasFace) {
            drawEye(headX, headY, dx, dy, side = 1)
            drawEye(headX, headY, dx, dy, side = -1)
        }
    }

    private fun DrawScope.drawTongue(x: Float, y: Float, dx: Float, dy: Float) {
        val forkX = x + dx * cell * 1.05f
        val forkY = y + dy * cell * 1.05f
        val tipX = x + dx * cell * 1.3f
        val tipY = y + dy * cell * 1.3f
        val spread = cell * 0.2f
        path.rewind()
        path.moveTo(x, y)
        path.lineTo(forkX, forkY)
        path.lineTo(tipX - dy * spread, tipY + dx * spread)
        path.moveTo(forkX, forkY)
        path.lineTo(tipX + dy * spread, tipY - dx * spread)
        drawPath(path, TONGUE, style = tongueStroke)
    }

    private fun DrawScope.drawEye(x: Float, y: Float, dx: Float, dy: Float, side: Int) {
        val eyeX = x + dx * cell * 0.1f - dy * side * cell * 0.38f
        val eyeY = y + dy * cell * 0.1f + dx * side * cell * 0.38f
        drawCircle(Color.White, cell * 0.34f, Offset(eyeX, eyeY))
        drawCircle(PUPIL, cell * 0.17f, Offset(eyeX + dx * cell * 0.11f, eyeY + dy * cell * 0.11f))
    }

    private fun paintBackground(): ImageBitmap {
        val image = ImageBitmap(sizePx, sizePx)
        val canvas = Canvas(image)
        val paint = Paint()
        paint.color = theme.outside
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), paint)
        for (y in 0 until World.SIZE) for (x in 0 until World.SIZE) {
            val wall = World.isWall(x, y)
            if (!wall && !World.isPlayable(x, y)) continue
            paint.color = if ((x + y) % 2 == 0 || wall) theme.field else theme.fieldAlternate
            // Whole pixels, so neighbouring cells meet without seams.
            if (!wall || theme.blockGap > 0f) canvas.drawRect(edge(x), edge(y), edge(x + 1), edge(y + 1), paint)
            if (wall) {
                val gap = cell * theme.blockGap
                paint.color = theme.wall
                canvas.drawRect(edge(x) + gap, edge(y) + gap, edge(x + 1) - gap, edge(y + 1) - gap, paint)
            }
        }
        theme.wallEdge?.let { color ->
            paint.color = color
            paint.style = PaintingStyle.Stroke
            paint.strokeWidth = cell * 0.1f
            for (y in 0 until World.SIZE) for (x in 0 until World.SIZE) {
                if (World.isWall(x, y)) canvas.drawRect(edge(x), edge(y), edge(x + 1), edge(y + 1), paint)
            }
        }
        return image
    }

    private fun edge(i: Int) = (i * cell).roundToInt().toFloat()
    private fun centerX(c: Int) = (World.x(c) + 0.5f) * cell
    private fun centerY(c: Int) = (World.y(c) + 0.5f) * cell
    private fun lerp(from: Float, to: Float, t: Float) = from + (to - from) * t

    private companion object {
        const val TONGUE_PERIOD_MS = 1500L
        const val TONGUE_OUT_MS = 350L
        val TONGUE = Color(0xFFC8191E)
        val PUPIL = Color(0xFF1B2A6B)
    }
}
