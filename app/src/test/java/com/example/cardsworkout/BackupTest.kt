package com.example.cardsworkout

import com.example.cardsworkout.data.AppData
import com.example.cardsworkout.data.Backup
import com.example.cardsworkout.data.BackupException
import com.example.cardsworkout.data.merge
import com.example.cardsworkout.model.DeckConfig
import com.example.cardsworkout.model.Preset
import com.example.cardsworkout.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate

class BackupTest {
    private val data = AppData(
        currentConfig = DeckConfig(listOf("Pushups", "Squats"), aceValue = 15, jokersEnabled = true, jokerCount = 3),
        presets = listOf(Preset("Legs", DeckConfig(listOf("Squats", "Lunges")))),
        workouts = listOf(
            WorkoutSession(1_700_000_000_000, LocalDate.of(2026, 12, 20), mapOf("Pushups" to 42, "Squats" to 17), 6),
        ),
    )

    @Test
    fun roundTrip() {
        assertEquals(data, Backup.decode(Backup.encode(data)))
    }

    @Test
    fun rejectsOtherFiles() {
        assertThrows(BackupException::class.java) { Backup.decode("not json") }
        assertThrows(BackupException::class.java) { Backup.decode("""{"presets": []}""") }
        assertThrows(BackupException::class.java) {
            Backup.decode("""{"format": "cards-workout-backup", "version": 99}""")
        }
        assertThrows(BackupException::class.java) {
            Backup.decode("""{"format": "cards-workout-backup", "version": 1, "workouts": [{"id": 1}]}""")
        }
    }

    @Test
    fun mergeAddsAndReplacesButKeepsTheRest() {
        val local = AppData(
            presets = listOf(Preset("Arms", DeckConfig(listOf("Curls"))), Preset("Legs", DeckConfig())),
            workouts = listOf(WorkoutSession(5, LocalDate.of(2026, 12, 1))),
        )
        val merged = local.merge(data)
        assertEquals(data.currentConfig, merged.currentConfig)
        assertEquals(listOf("Arms", "Legs"), merged.presets.map { it.name })
        assertEquals(data.presets.first(), merged.presets.last())
        assertEquals(listOf(5L, 1_700_000_000_000), merged.workouts.map { it.id })
        assertEquals(merged, merged.merge(data)) // importing twice changes nothing
    }
}
