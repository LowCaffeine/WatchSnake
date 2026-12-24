package com.khl.snakeonwatch

import android.content.Context
import android.os.VibrationEffect
import android.os.VibratorManager

class Haptics(context: Context) {
    private val vibrator = context.getSystemService(VibratorManager::class.java).defaultVibrator
    private val eat = VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE)
    private val gameOver = VibrationEffect.createOneShot(350, VibrationEffect.DEFAULT_AMPLITUDE)

    fun eat() = vibrator.vibrate(eat)
    fun gameOver() = vibrator.vibrate(gameOver)
}
