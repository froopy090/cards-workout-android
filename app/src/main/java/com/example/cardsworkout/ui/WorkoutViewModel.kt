package com.example.cardsworkout.ui

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cardsworkout.data.AppData
import com.example.cardsworkout.data.AppStorage
import com.example.cardsworkout.data.Backup
import com.example.cardsworkout.data.BackupException
import com.example.cardsworkout.model.Card
import com.example.cardsworkout.model.DeckConfig
import com.example.cardsworkout.model.Preset
import com.example.cardsworkout.model.WorkoutSession
import com.example.cardsworkout.model.buildDeck
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.Instant
import java.time.ZoneId

enum class Screen { Setup, Draw, Stats }

class WorkoutViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = AppStorage(application)

    var config by mutableStateOf(storage.loadCurrent())
        private set
    var presets by mutableStateOf(storage.loadPresets())
        private set
    /** Finished workouts. A workout left in progress when the app was killed is added here on launch. */
    var workouts by mutableStateOf(storage.finishActiveWorkout())
        private set
    var screen by mutableStateOf(Screen.Setup)
        private set
    /** A one-off message for a snackbar; the UI calls [messageShown] once it is displayed. */
    var message by mutableStateOf<String?>(null)
        private set

    /** Cards still face down. */
    var drawPile by mutableStateOf<List<Card>>(emptyList())
        private set
    var currentCard by mutableStateOf<Card?>(null)
        private set
    var deckSize by mutableStateOf(0)
        private set
    /** True once the user taps past the last card. */
    var finished by mutableStateOf(false)
        private set
    /** True while asking whether a workout ended before the last card should be saved. */
    var confirmingEarlyEnd by mutableStateOf(false)
        private set

    /** Cards completed in this deck so far; null until the first one. */
    private var activeWorkout: WorkoutSession? = null
    /** When the first card of this deck was turned over, in epoch millis; null before that. Drives the live clock. */
    var deckStartedAt by mutableStateOf<Long?>(null)
        private set
    /** The setup the deck being drawn was built from. */
    private var deckConfig: DeckConfig? = null
    /** How long the deck just finished took, shown on the Deck complete panel. */
    var finishedDurationMillis by mutableStateOf<Long?>(null)
        private set

    private fun updateConfig(newConfig: DeckConfig) {
        config = newConfig
        storage.saveCurrent(newConfig)
    }

    fun addExercise(name: String) {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty()) updateConfig(config.copy(exercises = config.exercises + trimmed))
    }

    fun removeExercise(index: Int) {
        updateConfig(config.copy(exercises = config.exercises.filterIndexed { i, _ -> i != index }))
    }

    fun setAceValue(value: Int) = updateConfig(config.copy(aceValue = value.coerceIn(1, 999)))

    fun savePreset(name: String) {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty()) presets = storage.savePreset(Preset(trimmed, config))
    }

    /** Error text for renaming [preset] to [newName], or null if the name is fine. */
    fun presetRenameError(preset: Preset, newName: String): String? {
        val trimmed = newName.trim()
        return if (trimmed != preset.name && presets.any { it.name == trimmed }) "A preset with this name already exists"
        else null
    }

    fun renamePreset(preset: Preset, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty() || trimmed == preset.name || presetRenameError(preset, trimmed) != null) return
        presets = storage.renamePreset(preset.name, trimmed)
    }

    fun loadPreset(preset: Preset) = updateConfig(preset.config)

    fun deletePreset(preset: Preset) {
        presets = storage.deletePreset(preset.name)
    }

    fun showStats() {
        screen = Screen.Stats
    }

    fun closeStats() {
        screen = Screen.Setup
    }

    fun startDeck() {
        if (config.exercises.isEmpty()) return
        shuffleNewDeck()
        screen = Screen.Draw
    }

    fun reshuffle() = shuffleNewDeck()

    private fun shuffleNewDeck() {
        finishWorkout()
        deckConfig = config
        drawPile = buildDeck(config)
        deckSize = drawPile.size
        currentCard = null
        finished = false
        deckStartedAt = null
        finishedDurationMillis = null
    }

    /** Tapping the card means the face-up one is done; then the next one is turned over. */
    fun draw() {
        if (finished) return
        recordCompleted(currentCard)
        val pile = drawPile
        if (pile.isEmpty()) {
            finished = true
            finishedDurationMillis = activeWorkout?.durationMillis
            finishWorkout()
            return
        }
        if (deckStartedAt == null) deckStartedAt = System.currentTimeMillis()
        currentCard = pile.first()
        drawPile = pile.drop(1)
    }

    /** Exercise cards completed so far in the deck being drawn. */
    val completedCards: Int get() = activeWorkout?.cards ?: 0

    /**
     * The End workout button and system back. Leaving before the deck is done asks whether to save the cards
     * completed so far; with nothing completed there is nothing to ask about.
     */
    fun requestEndWorkout() {
        if (!finished && activeWorkout != null) confirmingEarlyEnd = true
        else endWorkout(save = true)
    }

    fun cancelEndWorkout() {
        confirmingEarlyEnd = false
    }

    /**
     * Leaves the deck. With [save] the cards completed so far go into the history, otherwise they are dropped.
     * The card still showing never counts: it hasn't been tapped past.
     */
    fun endWorkout(save: Boolean) {
        if (save) finishWorkout() else discardWorkout()
        confirmingEarlyEnd = false
        screen = Screen.Setup
        drawPile = emptyList()
        currentCard = null
        finished = false
        deckStartedAt = null
        finishedDurationMillis = null
    }

    /** Time on the cards completed so far: from turning over the first card to finishing the last one. */
    val completedDurationMillis: Long? get() = activeWorkout?.durationMillis

    private fun recordCompleted(card: Card?) {
        if (card == null) return
        val now = System.currentTimeMillis()
        val startedAt = deckStartedAt ?: now
        val session = activeWorkout ?: WorkoutSession(
            id = startedAt,
            date = Instant.ofEpochMilli(startedAt).atZone(ZoneId.systemDefault()).toLocalDate(),
            deck = deckConfig,
        )
        activeWorkout = session.plus(card, completedAt = now).also(storage::saveActiveWorkout)
    }

    private fun finishWorkout() {
        if (activeWorkout == null) return
        activeWorkout = null
        workouts = storage.finishActiveWorkout()
    }

    private fun discardWorkout() {
        activeWorkout = null
        storage.discardActiveWorkout()
    }

    /** Deletes the deck setup, presets and workout history. */
    fun deleteAllData() {
        applyData(storage.deleteAll())
        message = "All data deleted"
    }

    fun exportTo(uri: Uri) {
        val text = Backup.encode(storage.loadAll())
        viewModelScope.launch {
            message = try {
                withContext(Dispatchers.IO) {
                    val out = getApplication<Application>().contentResolver.openOutputStream(uri, "wt")
                        ?: throw IOException("Couldn't open file")
                    out.bufferedWriter().use { it.write(text) }
                }
                "Exported ${presets.size.plural("preset")} and ${workouts.size.plural("workout")}"
            } catch (e: IOException) {
                "Export failed: ${e.message}"
            }
        }
    }

    /** Replaces everything saved with the backup in [uri]. */
    fun importFrom(uri: Uri) {
        viewModelScope.launch {
            message = try {
                val text = withContext(Dispatchers.IO) {
                    val input = getApplication<Application>().contentResolver.openInputStream(uri)
                        ?: throw IOException("Couldn't open file")
                    input.bufferedReader().use { it.readText() }
                }
                val imported = Backup.decode(text)
                applyData(storage.replaceAll(imported))
                "Imported ${imported.presets.size.plural("preset")} and ${imported.workouts.size.plural("workout")}"
            } catch (e: BackupException) {
                e.message
            } catch (e: IOException) {
                "Import failed: ${e.message}"
            }
        }
    }

    private fun applyData(data: AppData) {
        config = data.currentConfig
        presets = data.presets
        workouts = data.workouts
    }

    fun messageShown() {
        message = null
    }
}

private fun Int.plural(noun: String) = if (this == 1) "1 $noun" else "$this ${noun}s"
