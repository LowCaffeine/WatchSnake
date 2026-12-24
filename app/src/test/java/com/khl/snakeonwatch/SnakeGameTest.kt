package com.khl.snakeonwatch

import com.khl.snakeonwatch.Direction.DOWN
import com.khl.snakeonwatch.Direction.LEFT
import com.khl.snakeonwatch.Direction.RIGHT
import com.khl.snakeonwatch.Direction.UP
import com.khl.snakeonwatch.World.cell
import kotlin.random.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SnakeGameTest {
    private val farFood = cell(10, 18)
    private val SnakeGame.head get() = snapshot().snake[0]

    // Movement

    @Test fun movesOneCellPerStepAndKeepsLength() {
        val game = SnakeGame(food = farFood)
        assertEquals(StepResult.MOVED, game.step())
        assertArrayEquals(intArrayOf(cell(11, 10), cell(10, 10), cell(9, 10)), game.snapshot().snake)
        assertEquals(cell(8, 10), game.snapshot().previousTail)
    }

    @Test fun turnsInAllFourDirections() {
        val game = SnakeGame(food = farFood)
        for ((turn, expected) in listOf(
            UP to cell(10, 9), LEFT to cell(9, 9), DOWN to cell(9, 10),
        )) {
            assertTrue(game.turn(turn))
            assertEquals(StepResult.MOVED, game.step())
            assertEquals(expected, game.head)
        }
        assertEquals(StepResult.MOVED, game.step())
        assertTrue(game.turn(RIGHT))
        assertEquals(StepResult.MOVED, game.step())
        assertEquals(cell(10, 11), game.head)
    }

    @Test fun queuesTwoTurnsAndIgnoresTheThird() {
        val game = SnakeGame(food = farFood)
        assertTrue(game.turn(UP))
        assertTrue(game.turn(LEFT))
        assertFalse(game.turn(DOWN))
        game.step()
        assertEquals(cell(10, 9), game.head)
        game.step()
        assertEquals(cell(9, 9), game.head)
        game.step()
        assertEquals(cell(8, 9), game.head)
    }

    // Reversal blocking

    @Test fun ignoresReversal() {
        val game = SnakeGame(food = farFood)
        assertFalse(game.turn(LEFT))
        game.step()
        assertEquals(cell(11, 10), game.head)
    }

    @Test fun ignoresReversalOfAQueuedTurn() {
        val game = SnakeGame(food = farFood)
        assertTrue(game.turn(UP))
        assertFalse(game.turn(DOWN))
        game.step()
        assertEquals(cell(10, 9), game.head)
    }

    // Growth and speed

    @Test fun eatingGrowsByOneAndScores() {
        val game = SnakeGame(food = cell(11, 10))
        assertEquals(StepResult.ATE, game.step())
        assertEquals(1, game.score)
        assertArrayEquals(
            intArrayOf(cell(11, 10), cell(10, 10), cell(9, 10), cell(8, 10)),
            game.snapshot().snake,
        )
        assertEquals("the tail stays put while growing", cell(8, 10), game.snapshot().previousTail)
        assertTrue(game.food != cell(11, 10))
    }

    @Test fun speedsUpEveryFourFoodsDownToAFloor() {
        val steps = (0..240).map(SnakeGame::stepMillisAt)
        assertEquals(listOf(190, 190, 190, 190, 182, 182, 182, 182, 174), steps.take(9))
        assertEquals("never slows down", steps.sortedDescending(), steps)
        assertEquals(100, steps.min())
        assertEquals(100, steps.last())
    }

    @Test fun aRunningGameUsesTheSpeedForItsScore() {
        val game = SnakeGame(Random(1))
        playSafely(game, maxFoods = 8) { assertEquals(SnakeGame.stepMillisAt(game.score), game.stepMillis) }
        assertEquals(8, game.score)
        assertEquals(174, game.stepMillis)
    }

    // Collisions

    @Test fun hittingTheWallEndsTheGame() {
        val game = SnakeGame(food = farFood)
        repeat(8) { assertEquals(StepResult.MOVED, game.step()) }
        assertEquals(cell(18, 10), game.head)
        assertTrue(World.isWall(19, 10))
        assertEquals(StepResult.CRASHED, game.step())
        assertTrue(game.isOver)
        assertEquals("the snake stays where it was", cell(18, 10), game.head)
        assertFalse(game.turn(UP))
    }

    @Test fun hittingItselfEndsTheGame() {
        val snake = listOf(cell(10, 10), cell(9, 10), cell(8, 10), cell(7, 10), cell(6, 10))
        val game = SnakeGame(start = snake, food = farFood)
        game.turn(UP)
        game.step()
        game.turn(LEFT)
        game.step()
        game.turn(DOWN)
        assertEquals(StepResult.CRASHED, game.step())
        assertTrue(game.isOver)
    }

    @Test fun mayFollowItsOwnTail() {
        val square = listOf(cell(10, 10), cell(10, 11), cell(9, 11), cell(9, 10))
        val game = SnakeGame(start = square, startDirection = UP, food = farFood)
        game.turn(LEFT)
        assertEquals(StepResult.MOVED, game.step())
        assertEquals(cell(9, 10), game.head)
    }

    // Food placement

    @Test fun foodIsAlwaysOnAFreeCellAwayFromTheScore() {
        repeat(200) { seed ->
            val game = SnakeGame(Random(seed))
            assertFoodIsValid(game)
            playSafely(game, maxFoods = 10) { assertFoodIsValid(game) }
        }
    }

    @Test fun fillingTheBoardEndsTheGame() {
        // Everything is snake except the food cell and the cells under the score.
        val head = cell(18, 10)
        val food = cell(18, 11)
        val rest = playable().filter { it != head && it != food && !underScore(it) }
        val game = SnakeGame(start = listOf(head) + rest, startDirection = DOWN, food = food)
        assertEquals(StepResult.BOARD_FULL, game.step())
        assertEquals(1, game.score)
        assertTrue(game.isOver)
    }

    // World shape

    @Test fun wallFullySurroundsThePlayfield() {
        for (c in playable()) for (dy in -1..1) for (dx in -1..1) {
            val x = World.x(c) + dx
            val y = World.y(c) + dy
            assertTrue(x in 0 until World.SIZE && y in 0 until World.SIZE)
            assertTrue(World.isPlayable(x, y) || World.isWall(x, y))
        }
        assertFalse("corners are plain background", World.isWall(0, 0))
    }

    private fun playable() = (0 until World.CELLS).filter { World.isPlayable(World.x(it), World.y(it)) }
    private fun underScore(c: Int) = World.isUnderScore(World.x(c), World.y(c))

    private fun assertFoodIsValid(game: SnakeGame) {
        val f = game.food
        assertTrue(World.isPlayable(World.x(f), World.y(f)))
        assertFalse(underScore(f))
        assertFalse(f in game.snapshot().snake)
    }

    /** Heads for the food by shortest free path (or any free cell) until it crashes. */
    private fun playSafely(game: SnakeGame, maxFoods: Int = Int.MAX_VALUE, onEat: () -> Unit) {
        while (!game.isOver && game.score < maxFoods) {
            firstMove(game)?.let(game::turn)
            if (game.step() == StepResult.ATE) onEat()
        }
    }

    private fun firstMove(game: SnakeGame): Direction? {
        val blocked = game.snapshot().snake.dropLast(1).toHashSet()
        val seen = HashSet<Int>()
        val queue = ArrayDeque<Pair<Int, Direction?>>()
        queue += game.head to null
        var fallback: Direction? = null
        while (queue.isNotEmpty()) {
            val (at, first) = queue.removeFirst()
            if (at == game.food) return first
            for (d in Direction.entries) {
                val x = World.x(at) + d.dx
                val y = World.y(at) + d.dy
                val c = cell(x, y)
                if (!World.isPlayable(x, y) || c in blocked || !seen.add(c)) continue
                if (first == null) fallback = d
                queue += c to (first ?: d)
            }
        }
        return fallback
    }
}
