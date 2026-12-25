# Cards Workout

An Android app that turns a deck of playing cards into a workout.

Pick your exercises, and each one adds a 13-card set (2–10, J/Q/K = 10 reps, Ace = configurable) to a shuffled deck. Tap through the deck one card at a time and do the reps shown. Finished workouts are timed and saved to your history.

## Features

- Build a deck from any exercises you like, and save setups as presets
- Live timer while you work through the deck
- End a workout early and choose whether to keep the cards you finished
- Progress screen: streaks, a month calendar of activity, reps and time by week/month/year, and best/average times per deck
- Export and import all your data as a backup file

## Building

There is no release build yet. To use the app, build it yourself and install it on your phone: open the project in Android Studio, connect your phone (with USB debugging enabled), and press Run. Or use the commands below.

Requires Android Studio (or the Android SDK) and JDK 11+. Runs on Android 7.0 (API 24) and up.

```bash
./gradlew assembleDebug        # build a debug APK
./gradlew installDebug         # install on a connected device or emulator
./gradlew testDebugUnitTest    # run unit tests
```

## Tech

Kotlin, Jetpack Compose, Material 3. Data is stored locally on the device; there is no account or network access.

## License

MIT. See [LICENSE](LICENSE).
