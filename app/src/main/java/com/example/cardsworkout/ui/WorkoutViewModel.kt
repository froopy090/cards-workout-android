package com.example.cardsworkout.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.example.cardsworkout.data.DeckStorage
import com.example.cardsworkout.model.Card
import com.example.cardsworkout.model.DeckConfig
import com.example.cardsworkout.model.Preset
import com.example.cardsworkout.model.buildDeck

enum class Screen { Setup, Draw }

class WorkoutViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = DeckStorage(application)

    var config by mutableStateOf(storage.loadCurrent())
        private set
    var presets by mutableStateOf(storage.loadPresets())
        private set
    var screen by mutableStateOf(Screen.Setup)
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

    fun setJokersEnabled(enabled: Boolean) = updateConfig(config.copy(jokersEnabled = enabled))

    fun setJokerCount(count: Int) = updateConfig(config.copy(jokerCount = count.coerceIn(0, 99)))

    fun savePreset(name: String) {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty()) presets = storage.savePreset(Preset(trimmed, config))
    }

    fun loadPreset(preset: Preset) = updateConfig(preset.config)

    fun deletePreset(preset: Preset) {
        presets = storage.deletePreset(preset.name)
    }

    fun startDeck() {
        if (config.exercises.isEmpty()) return
        shuffleNewDeck()
        screen = Screen.Draw
    }

    fun reshuffle() = shuffleNewDeck()

    private fun shuffleNewDeck() {
        drawPile = buildDeck(config)
        deckSize = drawPile.size
        currentCard = null
        finished = false
    }

    fun draw() {
        val pile = drawPile
        if (pile.isEmpty()) {
            finished = true
            return
        }
        currentCard = pile.first()
        drawPile = pile.drop(1)
    }

    fun endWorkout() {
        screen = Screen.Setup
        drawPile = emptyList()
        currentCard = null
        finished = false
    }
}
