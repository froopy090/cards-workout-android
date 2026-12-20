package com.example.cardsworkout.model

import kotlin.random.Random

/** Everything needed to build a deck. Each entry in [exercises] adds one 13-card set. */
data class DeckConfig(
    val exercises: List<String> = emptyList(),
    val aceValue: Int = DEFAULT_ACE_VALUE,
    val jokersEnabled: Boolean = false,
    val jokerCount: Int = DEFAULT_JOKER_COUNT,
) {
    val totalCards: Int
        get() = exercises.size * CARDS_PER_SET + if (jokersEnabled) jokerCount else 0

    companion object {
        const val CARDS_PER_SET = 13
        const val DEFAULT_ACE_VALUE = 11
        const val DEFAULT_JOKER_COUNT = 2
    }
}

data class Preset(val name: String, val config: DeckConfig)

sealed interface Card {
    /** [label] is the traditional rank ("2".."10", "J", "Q", "K", "A"). */
    data class Exercise(val name: String, val reps: Int, val label: String) : Card

    data object Rest : Card
}

/** The 13 ranks of one set, as (label, reps). */
fun setRanks(aceValue: Int): List<Pair<String, Int>> =
    (2..10).map { it.toString() to it } +
        listOf("J" to 10, "Q" to 10, "K" to 10, "A" to aceValue)

/** Builds and shuffles a deck: one 13-card set per exercise entry, plus jokers if enabled. */
fun buildDeck(config: DeckConfig, random: Random = Random.Default): List<Card> {
    val cards = mutableListOf<Card>()
    for (exercise in config.exercises) {
        for ((label, reps) in setRanks(config.aceValue)) {
            cards += Card.Exercise(exercise, reps, label)
        }
    }
    if (config.jokersEnabled) {
        repeat(config.jokerCount) { cards += Card.Rest }
    }
    cards.shuffle(random)
    return cards
}
