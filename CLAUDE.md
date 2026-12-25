# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

Cards Workout: a single-module Android app (Kotlin, Jetpack Compose, Material 3) that turns a deck of playing cards into a workout. Each exercise the user adds puts one 13-card set (2–10, J/Q/K = 10 reps, Ace = configurable) into a shuffled deck. The user taps through the deck one card at a time; completed cards are logged as timed workout history, shown on a Progress screen (streaks, a contribution-style month calendar, reps and time by week/month/year, and per-deck best/average times and history).

## Commands

Run from the repo root:

```bash
./gradlew assembleDebug                 # build debug APK
./gradlew installDebug                  # install on connected device/emulator
./gradlew testDebugUnitTest             # JVM unit tests (app/src/test)
./gradlew testDebugUnitTest --tests "com.example.cardsworkout.DeckTest.customAceValueIsUsed"  # single test
./gradlew connectedDebugAndroidTest     # instrumented tests (needs a device)
./gradlew lint                          # Android lint
```

Build setup: AGP 9.x with its built-in Kotlin support (no separate `kotlin-android` plugin, only `kotlin.compose`), dependencies in `gradle/libs.versions.toml`, compileSdk/targetSdk 36, minSdk 24, Java 11. Core library desugaring is on so `java.time` works on API 24. Unit tests pull in the real `org.json` because Android's is a stub on the JVM.

## Architecture

Package `com.example.cardsworkout`, three layers, no DI framework and no navigation library:

- **`model/`** — pure Kotlin, no Android deps, unit tested. `Deck.kt`: `DeckConfig`, `Preset`, `Card`, `buildDeck(config, random)` (injectable `Random`) and `deckKey` (groups workouts of the same deck regardless of exercise order/case). `Workout.kt`: `WorkoutSession` (per-exercise rep totals for one deck, keyed by start-time `id`, dated by local `LocalDate`, with `durationMillis` and the `deck` it came from, both null in older saves) and the stats functions (streaks, period totals, `deckStats`, calendar intensity levels) the Progress screen uses.
- **`data/Backup.kt`** — `AppData` (everything the app saves), the export file format (`Backup.encode`/`decode`, versioned JSON with `"format": "cards-workout-backup"`), and the `org.json` codecs shared with storage.
- **`data/AppStorage.kt`** — SharedPreferences (`cards_workout`) holding JSON strings: current config, presets, workout history, and the in-progress workout under its own key (written after every card, folded into history when the deck ends, or on next launch if the app was killed). Import replaces everything saved (`replaceAll`); "Delete all data" clears the prefs (`deleteAll`).
- **`ui/WorkoutViewModel.kt`** — a single `AndroidViewModel` holds all app state as Compose `mutableStateOf` properties with private setters (no StateFlow). Config changes go through `updateConfig`, which also saves. It owns the draw state, records workouts, and runs export/import through the Storage Access Framework URIs the UI hands it; results surface via `message` as a snackbar in `MainActivity`.
- **Screens** — `MainActivity` switches on `vm.screen` (`Setup` / `Draw` / `Stats`) instead of a NavHost; system back is handled per screen with `BackHandler`. Screens take the ViewModel directly. The SAF launchers for export/import live in `SetupScreen`.

Draw flow: `startDeck()` builds a shuffled deck into `drawPile`; each `draw()` counts the face-up card as completed, then moves the head into `currentCard`; one tap after the pile is empty sets `finished`. The clock starts when the first card is turned over (the Draw screen shows it ticking live until the deck is complete); a workout's duration runs to when its last completed card was tapped past, so a deck ended early (or killed mid-deck) is timed only through the cards that count. Best/average deck times only use decks played to the end. Ending early (`requestEndWorkout`, from the button or system back) with at least one completed exercise card asks via `confirmingEarlyEnd` whether to track it: yes saves only the completed cards, no discards the in-progress workout. The card still showing never counts.

**Adding saved data:** anything new that is persisted must also go into `AppData`, `Backup.encode`/`decode` and `AppStorage.replaceAll`, so export/import keeps covering everything. Read new JSON fields with `opt*` and defaults so old saves and old backups still load; bump `Backup`'s `VERSION` only for changes old app versions can't read.
