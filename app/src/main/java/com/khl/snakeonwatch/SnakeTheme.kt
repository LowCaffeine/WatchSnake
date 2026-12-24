package com.khl.snakeonwatch

import androidx.compose.ui.graphics.Color

enum class PieceStyle { SMOOTH, BLOCKS }

/** Everything that differs between the looks. */
data class SnakeTheme(
    // Board
    val outside: Color,
    val field: Color,
    val fieldAlternate: Color,
    val wall: Color,
    val wallEdge: Color?,
    /** Gap around wall and snake blocks, as a fraction of a cell. */
    val blockGap: Float,
    val snake: Color,
    val head: Color,
    val hasFace: Boolean,
    val food: Color,
    val foodStem: Color?,
    val pieces: PieceStyle,
    val scoreText: Color,
    // Menus
    val menuBackground: Color,
    val accent: Color,
    val text: Color,
    val startRing: Color,
    val gameOverRing: Color,
) {
    companion object {
        fun named(name: String) = when (name) {
            "NEON" -> Neon
            "RETRO" -> Retro
            else -> Classic
        }

        val Classic = SnakeTheme(
            outside = Color(0xFF1F3312),
            field = Color(0xFFAAD751),
            fieldAlternate = Color(0xFF9CCC43),
            wall = Color(0xFF578A34),
            wallEdge = Color(0xFF3D6623),
            blockGap = 0f,
            snake = Color(0xFF4A75E8),
            head = Color(0xFF4A75E8),
            hasFace = true,
            food = Color(0xFFE7471D),
            foodStem = Color(0xFF4C7A2B),
            pieces = PieceStyle.SMOOTH,
            scoreText = Color(0xFF1F3D10),
            menuBackground = Color(0xFF1F3312),
            accent = Color(0xFFAAD751),
            text = Color.White,
            startRing = Color(0xFF578A34),
            gameOverRing = Color(0xFFE7471D),
        )

        val Neon = SnakeTheme(
            outside = Color.Black,
            field = Color(0xFF06130C),
            fieldAlternate = Color(0xFF06130C),
            wall = Color(0xFF0D5C33),
            wallEdge = Color(0xFF39FF88),
            blockGap = 0f,
            snake = Color(0xFF39FF88),
            head = Color(0xFFC8FFDD),
            hasFace = false,
            food = Color(0xFFFF3D81),
            foodStem = null,
            pieces = PieceStyle.SMOOTH,
            scoreText = Color.White,
            menuBackground = Color.Black,
            accent = Color(0xFF39FF88),
            text = Color.White,
            startRing = Color(0xFF0D5C33),
            gameOverRing = Color(0xFFFF3D81),
        )

        val Retro = SnakeTheme(
            outside = Color(0xFF0B1406),
            field = Color(0xFFB4D455),
            fieldAlternate = Color(0xFFB4D455),
            wall = Color(0xFF0F380F),
            wallEdge = null,
            blockGap = 0.07f,
            snake = Color(0xFF0F380F),
            head = Color(0xFF0F380F),
            hasFace = false,
            food = Color(0xFFC8191E),
            foodStem = null,
            pieces = PieceStyle.BLOCKS,
            scoreText = Color(0xFF0F380F),
            menuBackground = Color(0xFF9BBC0F),
            accent = Color(0xFF0F380F),
            text = Color(0xFF0F380F),
            startRing = Color(0xFF306230),
            gameOverRing = Color(0xFFC8191E),
        )
    }
}
