# SnakeOnWatch

A classic Snake game for the Samsung Galaxy Watch Ultra, built for a round screen. Swipe to steer, eat apples, and stay away from the wall and your own tail.

<p align="center">
  <img src="docs/images/classic-start.png" width="200" alt="Start screen with the title, a Play button and the best score">
  <img src="docs/images/classic-play.png" width="200" alt="Blue snake on a round green checkerboard with a red apple">
  <img src="docs/images/classic-paused.png" width="200" alt="Paused screen with Resume and Quit buttons">
  <img src="docs/images/classic-new-best.png" width="200" alt="Game over screen with a trophy next to the new best score">
</p>

## Features

- A circular world with a pixel-style wall that fills the whole display
- Swipe anywhere to steer, with up to two queued turns for tight corners
- Smooth movement that speeds up every 4 apples
- Best score saved on the watch, with a 🏆 when you beat it
- Vibration when you eat and when the game ends
- Tap to pause. The game also pauses by itself when the watch sleeps or something covers it
- Works without a phone, and has no internet access, ads or tracking

## Themes

| Classic | Neon | Retro |
|:---:|:---:|:---:|
| <img src="docs/images/classic-play.png" width="200" alt="Classic theme"> | <img src="docs/images/neon-play.png" width="200" alt="Neon theme: bright green snake on black"> | <img src="docs/images/retro-play.png" width="200" alt="Retro theme: dark square blocks on a green LCD"> |
| <img src="docs/images/classic-game-over.png" width="200" alt="Classic game over screen"> | <img src="docs/images/neon-game-over.png" width="200" alt="Neon game over screen"> | <img src="docs/images/retro-game-over.png" width="200" alt="Retro game over screen"> |

The released APK uses Classic. To switch, change one line in `gradle.properties` and build again. The launcher icon changes too.

```properties
snake.theme=NEON
```

## Controls

| Action | How |
|---|---|
| Steer | Swipe up, down, left or right |
| Pause | Tap the screen or press the Back button |
| Leave the game | Swipe right on the Start screen |

Swiping down from the top middle of the screen opens the watch's quick panel. Apps can't block that, so the game pauses instead. Start your swipes below the score to avoid it.

## Install

You need a round watch with Wear OS 5 or newer, and [`adb`](https://developer.android.com/tools/adb) on a computer on the same Wi-Fi. Tested on a Galaxy Watch Ultra with Wear OS 6.

1. Download `SnakeOnWatch.apk` from the [Releases page](https://github.com/LowCaffeine/SnakeOnWatch/releases).
2. On the watch, open **Settings > About watch > Software information** and tap **Software version** repeatedly to turn on Developer options.
3. In **Settings > Developer options**, turn on **ADB debugging** and **Wireless debugging**.
4. Tap **Pair new device**, then pair using the address and code it shows:
   ```
   adb pair IP:PAIR_PORT
   ```
5. Connect using the address on the main Wireless debugging page (the port is different), then install:
   ```
   adb connect IP:PORT
   adb install -r SnakeOnWatch.apk
   ```

Turn Wireless debugging off again when you're done.

## Build

Open the project in Android Studio, or run this with JDK 17 or newer and the Android SDK installed:

```
./gradlew testDebugUnitTest assembleRelease
```

The APK is written to `app/build/outputs/apk/release/`. It is signed with your computer's debug key, so uninstall the released version before installing your own build.

Built with Kotlin and Jetpack Compose for Wear OS. The game rules live in [`SnakeGame.kt`](app/src/main/java/com/khl/snakeonwatch/SnakeGame.kt), a plain Kotlin class with [unit tests](app/src/test/java/com/khl/snakeonwatch/SnakeGameTest.kt).

## License

[MIT](LICENSE)
