package com.khl.snakeonwatch

import kotlin.math.hypot
import kotlin.random.Random

enum class Direction(val dx: Int, val dy: Int) {
    UP(0, -1), DOWN(0, 1), LEFT(-1, 0), RIGHT(1, 0);

    fun isOpposite(other: Direction) = dx == -other.dx && dy == -other.dy
}

enum class StepResult { MOVED, ATE, CRASHED, BOARD_FULL }

/** The circular world. A cell is one Int: y * SIZE + x. */
object World {
    const val SIZE = 21
    const val CENTER = 10
    const val RADIUS = 8.8
    const val CELLS = SIZE * SIZE

    fun cell(x: Int, y: Int) = y * SIZE + x
    fun x(cell: Int) = cell % SIZE
    fun y(cell: Int) = cell / SIZE

    fun isPlayable(x: Int, y: Int) =
        hypot((x - CENTER).toDouble(), (y - CENTER).toDouble()) <= RADIUS

    /** A non-playable cell that touches a playable one, including diagonally. */
    fun isWall(x: Int, y: Int): Boolean {
        if (isPlayable(x, y)) return false
        for (dy in -1..1) for (dx in -1..1) if (isPlayable(x + dx, y + dy)) return true
        return false
    }

    /** Cells covered by the score (up to three digits), where food may not appear. */
    fun isUnderScore(x: Int, y: Int) = x in 8..12 && y in 2..4
}

/** What the screen needs to draw one step. Never changes after creation. */
class BoardSnapshot(
    /** Snake cells, head first. */
    val snake: IntArray,
    /** Cell the tail occupied before the last step; equals the tail right after growing. */
    val previousTail: Int,
    /** Food cell, or -1 when there is none. */
    val food: Int,
)

/** Snake rules. No Android, no clock, no UI. */
class SnakeGame(
    private val random: Random = Random.Default,
    start: List<Int> = listOf(World.cell(10, 10), World.cell(9, 10), World.cell(8, 10)),
    startDirection: Direction = Direction.RIGHT,
    food: Int? = null,
) {
    private val body = IntArray(World.CELLS)
    private var length = start.size
    private val occupied = BooleanArray(World.CELLS)
    private val turns = ArrayDeque<Direction>(MAX_QUEUED_TURNS)
    private var previousTail = start.last()

    var direction = startDirection
        private set
    var score = 0
        private set
    var food = -1
        private set
    var isOver = false
        private set

    val stepMillis: Int
        get() = stepMillisAt(score)

    init {
        start.forEachIndexed { i, cell ->
            body[i] = cell
            occupied[cell] = true
        }
        this.food = food ?: pickFoodCell()
    }

    /** Queues a turn. Returns false when it is ignored (same way, reversal or full queue). */
    fun turn(to: Direction): Boolean {
        val last = turns.lastOrNull() ?: direction
        if (isOver || to == last || to.isOpposite(last) || turns.size >= MAX_QUEUED_TURNS) return false
        turns.addLast(to)
        return true
    }

    fun step(): StepResult {
        if (isOver) return StepResult.CRASHED
        turns.removeFirstOrNull()?.let { direction = it }

        val x = World.x(body[0]) + direction.dx
        val y = World.y(body[0]) + direction.dy
        if (!World.isPlayable(x, y)) return crash()

        val next = World.cell(x, y)
        val eats = next == food
        val tail = body[length - 1]
        // The tail moves away in this same step, so its cell is free unless the snake grows.
        if (occupied[next] && (eats || next != tail)) return crash()

        previousTail = tail
        if (eats) length++ else occupied[tail] = false
        body.copyInto(body, destinationOffset = 1, startIndex = 0, endIndex = length - 1)
        body[0] = next
        occupied[next] = true
        if (!eats) return StepResult.MOVED

        score++
        food = pickFoodCell()
        if (food == -1) {
            isOver = true
            return StepResult.BOARD_FULL
        }
        return StepResult.ATE
    }

    fun snapshot() = BoardSnapshot(body.copyOf(length), previousTail, food)

    private fun crash(): StepResult {
        isOver = true
        return StepResult.CRASHED
    }

    private fun pickFoodCell(): Int {
        val free = FOOD_CELLS.count { !occupied[it] }
        if (free == 0) return -1
        var skip = random.nextInt(free)
        for (cell in FOOD_CELLS) if (!occupied[cell] && skip-- == 0) return cell
        return -1
    }

    companion object {
        const val MAX_QUEUED_TURNS = 2
        const val START_STEP_MS = 190
        const val MIN_STEP_MS = 100
        const val SPEEDUP_MS = 8
        const val FOODS_PER_SPEEDUP = 4

        fun stepMillisAt(score: Int) =
            (START_STEP_MS - score / FOODS_PER_SPEEDUP * SPEEDUP_MS).coerceAtLeast(MIN_STEP_MS)

        private val FOOD_CELLS = (0 until World.CELLS).filter {
            val x = World.x(it)
            val y = World.y(it)
            World.isPlayable(x, y) && !World.isUnderScore(x, y)
        }.toIntArray()
    }
}
