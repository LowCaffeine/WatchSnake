package com.khl.snakeonwatch

import android.hardware.display.DisplayManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Display
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.wear.compose.material3.MaterialTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    /** Pauses when the display leaves the normal "on" state, which is what ambient mode does. */
    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayChanged(displayId: Int) {
            if (displayId == display?.displayId && display?.state != Display.STATE_ON) viewModel.pause()
        }
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
    }

    /** Off on the Start screen, where back leaves the app as usual. */
    private val backCallback = object : OnBackPressedCallback(false) {
        private var isSwipe = false

        override fun handleOnBackStarted(backEvent: BackEventCompat) {
            isSwipe = backEvent.swipeEdge != BackEventCompat.EDGE_NONE
            // If the watch still turns a right swipe into a back gesture, it must steer.
            if (isSwipe) viewModel.turn(Direction.RIGHT)
        }

        override fun handleOnBackCancelled() {
            isSwipe = false
        }

        override fun handleOnBackPressed() {
            when (viewModel.ui.value.status) {
                Status.PLAYING -> if (!isSwipe) viewModel.pause()
                Status.PAUSED -> viewModel.resume()
                Status.GAME_OVER -> viewModel.home()
                Status.START, Status.CRASHED -> Unit
            }
            isSwipe = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        onBackPressedDispatcher.addCallback(this, backCallback)
        val theme = SnakeTheme.named(BuildConfig.THEME)
        setContent { MaterialTheme { SnakeApp(viewModel, theme, onLeave = ::finish) } }
        lifecycleScope.launch {
            viewModel.ui.collect { backCallback.isEnabled = it.status != Status.START }
        }
    }

    /** Something covers the game (a call, or the quick panel, whose swipe an app can't block): pause. */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) viewModel.pause()
    }

    override fun onStart() {
        super.onStart()
        getSystemService(DisplayManager::class.java)
            .registerDisplayListener(displayListener, Handler(Looper.getMainLooper()))
    }

    override fun onPause() {
        viewModel.pause()
        super.onPause()
    }

    override fun onStop() {
        getSystemService(DisplayManager::class.java).unregisterDisplayListener(displayListener)
        super.onStop()
    }
}

@Composable
private fun SnakeApp(viewModel: GameViewModel, theme: SnakeTheme, onLeave: () -> Unit) {
    val state by viewModel.ui.collectAsStateWithLifecycle()
    when (state.status) {
        Status.START -> StartScreen(theme, state.best, viewModel::play, onLeave)
        Status.GAME_OVER -> GameOverScreen(theme, state, viewModel::play, viewModel::home)
        else -> {
            GameScreen(viewModel, theme, state)
            if (state.status == Status.PAUSED) {
                PausedScreen(theme, state.score, viewModel::resume, viewModel::home)
            }
        }
    }
}
