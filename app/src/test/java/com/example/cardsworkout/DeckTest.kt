package com.example.cardsworkout

import com.example.cardsworkout.data.configFromJson
import com.example.cardsworkout.model.DeckConfig
import com.example.cardsworkout.model.buildDeck
import com.example.cardsworkout.model.deckKey
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import kotlin.random.Random

class DeckTest {

    @Test
    fun oneExerciseGivesThirteenCards() {
        assertEquals(13, buildDeck(DeckConfig(listOf("Pushups"))).size)
    }

    @Test
    fun fiveExercisesGiveSixtyFiveCards() {
        val config = DeckConfig(List(5) { "Ex$it" })
        assertEquals(65, buildDeck(config).size)
        assertEquals(65, config.totalCards)
    }

    @Test
    fun oneSetHasExpectedReps() {
        val reps = buildDeck(DeckConfig(listOf("Pushups")))
            .map { it.reps }.sorted()
        assertEquals(listOf(2, 3, 4, 5, 6, 7, 8, 9, 10, 10, 10, 10, 11), reps)
    }

    @Test
    fun customAceValueIsUsed() {
        val aces = buildDeck(DeckConfig(List(4) { "Pushups" }, aceValue = 20))
            .filter { it.label == "A" }
        assertEquals(4, aces.size)
        assertEquals(setOf(20), aces.map { it.reps }.toSet())
    }

    @Test
    fun deckKeyIgnoresOrderAndCase() {
        assertEquals(
            deckKey(DeckConfig(listOf("Pushups", "Squats"))),
            deckKey(DeckConfig(listOf("squats ", "Pushups"))),
        )
        assertNotEquals(deckKey(DeckConfig(listOf("Pushups"))), deckKey(DeckConfig(listOf("Pushups"), aceValue = 1)))
        assertNotEquals(deckKey(DeckConfig(listOf("Pushups"))), deckKey(DeckConfig(listOf("Pushups", "Pushups"))))
    }

    @Test
    fun oldConfigWithJokersStillLoads() {
        val old = JSONObject("""{"exercises": ["Squats"], "aceValue": 14, "jokersEnabled": true, "jokerCount": 3}""")
        assertEquals(DeckConfig(listOf("Squats"), aceValue = 14), configFromJson(old))
    }

    @Test
    fun shuffleKeepsSameCards() {
        val config = DeckConfig(listOf("Pushups", "Squats"))
        val a = buildDeck(config, Random(1))
        val b = buildDeck(config, Random(2))
        assertEquals(a.groupingBy { it }.eachCount(), b.groupingBy { it }.eachCount())
    }
}
