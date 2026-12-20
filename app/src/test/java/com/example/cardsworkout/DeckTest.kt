package com.example.cardsworkout

import com.example.cardsworkout.model.Card
import com.example.cardsworkout.model.DeckConfig
import com.example.cardsworkout.model.buildDeck
import org.junit.Assert.assertEquals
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
            .map { (it as Card.Exercise).reps }.sorted()
        assertEquals(listOf(2, 3, 4, 5, 6, 7, 8, 9, 10, 10, 10, 10, 11), reps)
    }

    @Test
    fun customAceValueIsUsed() {
        val aces = buildDeck(DeckConfig(List(4) { "Pushups" }, aceValue = 20))
            .filterIsInstance<Card.Exercise>().filter { it.label == "A" }
        assertEquals(4, aces.size)
        assertEquals(setOf(20), aces.map { it.reps }.toSet())
    }

    @Test
    fun jokersOnlyAddedWhenEnabled() {
        val off = DeckConfig(listOf("Squats"), jokersEnabled = false, jokerCount = 3)
        val on = off.copy(jokersEnabled = true)
        assertEquals(0, buildDeck(off).count { it == Card.Rest })
        assertEquals(3, buildDeck(on).count { it == Card.Rest })
        assertEquals(16, on.totalCards)
    }

    @Test
    fun shuffleKeepsSameCards() {
        val config = DeckConfig(listOf("Pushups", "Squats"), jokersEnabled = true)
        val a = buildDeck(config, Random(1))
        val b = buildDeck(config, Random(2))
        assertEquals(a.groupingBy { it }.eachCount(), b.groupingBy { it }.eachCount())
    }
}
