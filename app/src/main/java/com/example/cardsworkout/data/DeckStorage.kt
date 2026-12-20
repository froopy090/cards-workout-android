package com.example.cardsworkout.data

import android.content.Context
import com.example.cardsworkout.model.DeckConfig
import com.example.cardsworkout.model.Preset
import org.json.JSONArray
import org.json.JSONObject

/** Saves the current setup and named presets in SharedPreferences as JSON. */
class DeckStorage(context: Context) {
    private val prefs = context.getSharedPreferences("cards_workout", Context.MODE_PRIVATE)

    fun loadCurrent(): DeckConfig =
        prefs.getString(KEY_CURRENT, null)?.let { runCatching { configFromJson(JSONObject(it)) }.getOrNull() }
            ?: DeckConfig()

    fun saveCurrent(config: DeckConfig) {
        prefs.edit().putString(KEY_CURRENT, configToJson(config).toString()).apply()
    }

    fun loadPresets(): List<Preset> {
        val raw = prefs.getString(KEY_PRESETS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { i ->
                val obj = array.getJSONObject(i)
                Preset(obj.getString("name"), configFromJson(obj.getJSONObject("config")))
            }
        }.getOrDefault(emptyList())
    }

    /** Adds the preset, replacing any existing preset with the same name. Returns the new list. */
    fun savePreset(preset: Preset): List<Preset> {
        val presets = loadPresets().filterNot { it.name == preset.name } + preset
        writePresets(presets.sortedBy { it.name.lowercase() })
        return loadPresets()
    }

    fun deletePreset(name: String): List<Preset> {
        writePresets(loadPresets().filterNot { it.name == name })
        return loadPresets()
    }

    private fun writePresets(presets: List<Preset>) {
        val array = JSONArray()
        presets.forEach {
            array.put(JSONObject().put("name", it.name).put("config", configToJson(it.config)))
        }
        prefs.edit().putString(KEY_PRESETS, array.toString()).apply()
    }

    private fun configToJson(config: DeckConfig) = JSONObject()
        .put("exercises", JSONArray(config.exercises))
        .put("aceValue", config.aceValue)
        .put("jokersEnabled", config.jokersEnabled)
        .put("jokerCount", config.jokerCount)

    private fun configFromJson(obj: JSONObject): DeckConfig {
        val exercises = obj.optJSONArray("exercises")
        return DeckConfig(
            exercises = if (exercises == null) emptyList()
            else (0 until exercises.length()).map { exercises.getString(it) },
            aceValue = obj.optInt("aceValue", DeckConfig.DEFAULT_ACE_VALUE),
            jokersEnabled = obj.optBoolean("jokersEnabled", false),
            jokerCount = obj.optInt("jokerCount", DeckConfig.DEFAULT_JOKER_COUNT),
        )
    }

    private companion object {
        const val KEY_CURRENT = "current_config"
        const val KEY_PRESETS = "presets"
    }
}
