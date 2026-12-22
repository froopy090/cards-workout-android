package com.example.cardsworkout.data

import android.content.Context
import androidx.core.content.edit
import com.example.cardsworkout.model.DeckConfig
import com.example.cardsworkout.model.Preset
import com.example.cardsworkout.model.WorkoutSession
import org.json.JSONArray
import org.json.JSONObject

/** Saves the current setup, named presets and workout history in SharedPreferences as JSON. */
class AppStorage(context: Context) {
    private val prefs = context.getSharedPreferences("cards_workout", Context.MODE_PRIVATE)

    fun loadCurrent(): DeckConfig =
        prefs.getString(KEY_CURRENT, null)?.let { runCatching { configFromJson(JSONObject(it)) }.getOrNull() }
            ?: DeckConfig()

    fun saveCurrent(config: DeckConfig) {
        prefs.edit { putString(KEY_CURRENT, configToJson(config).toString()) }
    }

    fun loadPresets(): List<Preset> {
        val raw = prefs.getString(KEY_PRESETS, null) ?: return emptyList()
        return runCatching { presetsFromJson(JSONArray(raw)) }.getOrDefault(emptyList())
    }

    /** Adds the preset, replacing any existing preset with the same name. Returns the new list. */
    fun savePreset(preset: Preset): List<Preset> {
        writePresets(loadPresets().filterNot { it.name == preset.name } + preset)
        return loadPresets()
    }

    /** The caller makes sure [newName] isn't taken by another preset. */
    fun renamePreset(oldName: String, newName: String): List<Preset> {
        writePresets(loadPresets().map { if (it.name == oldName) it.copy(name = newName) else it })
        return loadPresets()
    }

    fun deletePreset(name: String): List<Preset> {
        writePresets(loadPresets().filterNot { it.name == name })
        return loadPresets()
    }

    private fun writePresets(presets: List<Preset>) {
        prefs.edit { putString(KEY_PRESETS, presetsToJson(presets.sortedBy { it.name.lowercase() }).toString()) }
    }

    fun loadWorkouts(): List<WorkoutSession> {
        val raw = prefs.getString(KEY_WORKOUTS, null) ?: return emptyList()
        return runCatching { workoutsFromJson(JSONArray(raw)) }.getOrDefault(emptyList())
    }

    private fun writeWorkouts(workouts: List<WorkoutSession>) {
        prefs.edit { putString(KEY_WORKOUTS, workoutsToJson(workouts.sortedBy { it.id }).toString()) }
    }

    /**
     * The workout in progress is saved on its own after every card, so the history isn't rewritten on each tap
     * and a workout survives the app being killed mid-deck.
     */
    fun saveActiveWorkout(session: WorkoutSession) {
        prefs.edit { putString(KEY_ACTIVE_WORKOUT, workoutToJson(session).toString()) }
    }

    /** Drops the workout in progress without adding it to the history. */
    fun discardActiveWorkout() {
        prefs.edit { remove(KEY_ACTIVE_WORKOUT) }
    }

    /** Moves the workout in progress, if any, into the history. Returns the history. */
    fun finishActiveWorkout(): List<WorkoutSession> {
        val active = prefs.getString(KEY_ACTIVE_WORKOUT, null)
            ?.let { runCatching { workoutFromJson(JSONObject(it)) }.getOrNull() }
        val workouts = loadWorkouts()
        if (active == null) {
            prefs.edit { remove(KEY_ACTIVE_WORKOUT) }
            return workouts
        }
        val updated = workouts.filterNot { it.id == active.id } + active
        writeWorkouts(updated)
        prefs.edit { remove(KEY_ACTIVE_WORKOUT) }
        return loadWorkouts()
    }

    fun loadAll() = AppData(loadCurrent(), loadPresets(), loadWorkouts())

    /** Replaces everything saved here with [data], e.g. from a backup. Returns everything now saved. */
    fun replaceAll(data: AppData): AppData {
        prefs.edit { remove(KEY_ACTIVE_WORKOUT) }
        saveCurrent(data.currentConfig)
        writePresets(data.presets)
        writeWorkouts(data.workouts)
        return loadAll()
    }

    /** Deletes the deck setup, presets and workout history. Returns what is left: the defaults. */
    fun deleteAll(): AppData {
        prefs.edit { clear() }
        return loadAll()
    }

    private companion object {
        const val KEY_CURRENT = "current_config"
        const val KEY_PRESETS = "presets"
        const val KEY_WORKOUTS = "workouts"
        const val KEY_ACTIVE_WORKOUT = "active_workout"
    }
}
