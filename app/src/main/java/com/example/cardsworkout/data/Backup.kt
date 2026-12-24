package com.example.cardsworkout.data

import com.example.cardsworkout.model.DeckConfig
import com.example.cardsworkout.model.Preset
import com.example.cardsworkout.model.WorkoutSession
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate

/**
 * Everything the app saves. Export writes all of it to one JSON file and import reads it back,
 * replacing everything saved, so any new saved data must be added here and to [Backup.encode] and [Backup.decode].
 */
data class AppData(
    val currentConfig: DeckConfig = DeckConfig(),
    val presets: List<Preset> = emptyList(),
    val workouts: List<WorkoutSession> = emptyList(),
)

class BackupException(message: String) : Exception(message)

object Backup {
    private const val FORMAT = "cards-workout-backup"
    private const val VERSION = 1

    fun encode(data: AppData, exportedAt: Instant = Instant.now()): String = JSONObject()
        .put("format", FORMAT)
        .put("version", VERSION)
        .put("exportedAt", exportedAt.toString())
        .put("currentConfig", configToJson(data.currentConfig))
        .put("presets", presetsToJson(data.presets))
        .put("workouts", workoutsToJson(data.workouts))
        .toString(2)

    fun decode(text: String): AppData {
        val root = try {
            JSONObject(text)
        } catch (e: JSONException) {
            throw BackupException("That file isn't a Cards Workout backup")
        }
        if (root.optString("format") != FORMAT) throw BackupException("That file isn't a Cards Workout backup")
        if (root.optInt("version", 0) > VERSION) {
            throw BackupException("That backup was made by a newer version of the app")
        }
        return try {
            AppData(
                currentConfig = root.optJSONObject("currentConfig")?.let(::configFromJson) ?: DeckConfig(),
                presets = root.optJSONArray("presets")?.let(::presetsFromJson) ?: emptyList(),
                workouts = root.optJSONArray("workouts")?.let(::workoutsFromJson) ?: emptyList(),
            )
        } catch (e: JSONException) {
            throw BackupException("That backup file is damaged")
        }
    }
}

// JSON codecs, shared by the backup file and SharedPreferences storage.

internal fun configToJson(config: DeckConfig): JSONObject = JSONObject()
    .put("exercises", JSONArray(config.exercises))
    .put("aceValue", config.aceValue)

internal fun configFromJson(obj: JSONObject): DeckConfig {
    val exercises = obj.optJSONArray("exercises")
    return DeckConfig(
        exercises = if (exercises == null) emptyList()
        else (0 until exercises.length()).map { exercises.getString(it) },
        aceValue = obj.optInt("aceValue", DeckConfig.DEFAULT_ACE_VALUE),
    )
}

internal fun presetsToJson(presets: List<Preset>): JSONArray = JSONArray().apply {
    presets.forEach { put(JSONObject().put("name", it.name).put("config", configToJson(it.config))) }
}

internal fun presetsFromJson(array: JSONArray): List<Preset> = (0 until array.length()).map { i ->
    val obj = array.getJSONObject(i)
    Preset(obj.getString("name"), configFromJson(obj.getJSONObject("config")))
}

internal fun workoutToJson(session: WorkoutSession): JSONObject = JSONObject()
    .put("id", session.id)
    .put("date", session.date.toString())
    .put("cards", session.cards)
    .put("reps", JSONObject().apply { session.reps.forEach { (name, reps) -> put(name, reps) } })
    .apply { session.durationMillis?.let { put("durationMillis", it) } }
    .apply { session.deck?.let { put("deck", configToJson(it)) } }

internal fun workoutFromJson(obj: JSONObject): WorkoutSession {
    val reps = obj.getJSONObject("reps")
    return WorkoutSession(
        id = obj.getLong("id"),
        date = try {
            LocalDate.parse(obj.getString("date"))
        } catch (e: java.time.format.DateTimeParseException) {
            throw JSONException("Bad date: ${obj.optString("date")}")
        },
        reps = reps.keys().asSequence().associateWith { reps.getInt(it) },
        cards = obj.optInt("cards", 0),
        durationMillis = if (obj.has("durationMillis")) obj.getLong("durationMillis") else null,
        deck = obj.optJSONObject("deck")?.let(::configFromJson),
    )
}

internal fun workoutsToJson(workouts: List<WorkoutSession>): JSONArray =
    JSONArray().apply { workouts.forEach { put(workoutToJson(it)) } }

internal fun workoutsFromJson(array: JSONArray): List<WorkoutSession> =
    (0 until array.length()).map { workoutFromJson(array.getJSONObject(it)) }
