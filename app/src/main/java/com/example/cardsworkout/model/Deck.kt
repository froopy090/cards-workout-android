package com.example.cardsworkout.model

import kotlin.random.Random

/** Everything needed to build a deck. Each entry in [exercises] adds one 13-card set. */
data class DeckConfig(
    val exercises: List<String> = emptyList(),
    val aceValue: Int = DEFAULT_ACE_VALUE,
) {
    val totalCards: Int get() = exercises.size * CARDS_PER_SET

    companion object {
        const val CARDS_PER_SET = 13
        const val DEFAULT_ACE_VALUE = 11
    }
}

/**
 * Identifies a deck regardless of exercise order or name case, so workouts from the same deck group together.
 */
fun deckKey(config: DeckConfig): String =
    (listOf(config.aceValue.toString()) + config.exercises.map { it.trim().lowercase() }.sorted()).joinToString("\n")

/** "Pushups ×2, Squats": each exercise once, with how many sets of it. */
fun exerciseSummary(config: DeckConfig): String =
    config.exercises.groupingBy { it }.eachCount()
        .entries.joinToString(", ") { (name, n) -> if (n > 1) "$name ×$n" else name }

data class Preset(val name: String, val config: DeckConfig)

/** One card: [reps] of exercise [name]. [label] is the traditional rank ("2".."10", "J", "Q", "K", "A"). */
data class Card(val name: String, val reps: Int, val label: String)

/** The 13 ranks of one set, as (label, reps). */
fun setRanks(aceValue: Int): List<Pair<String, Int>> =
    (2..10).map { it.toString() to it } +
        listOf("J" to 10, "Q" to 10, "K" to 10, "A" to aceValue)

/** Builds and shuffles a deck: one 13-card set per exercise entry. */
fun buildDeck(config: DeckConfig, random: Random = Random.Default): List<Card> {
    val cards = mutableListOf<Card>()
    for (exercise in config.exercises) {
        for ((label, reps) in setRanks(config.aceValue)) {
            cards += Card(exercise, reps, label)
        }
    }
    cards.shuffle(random)
    return cards
}
