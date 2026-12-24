package com.example.cardsworkout.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * One pass through a deck. A card counts once the user taps past it.
 * [id] is the start time in epoch millis; [date] is the local day the workout started.
 * [reps] maps exercise name to the reps completed for it.
 * [durationMillis] runs from turning over the first card to finishing the last completed one;
 * null for workouts saved before durations were tracked.
 * [deck] is the deck it was drawn from; null for workouts saved before decks were recorded.
 */
data class WorkoutSession(
    val id: Long,
    val date: LocalDate,
    val reps: Map<String, Int> = emptyMap(),
    val cards: Int = 0,
    val durationMillis: Long? = null,
    val deck: DeckConfig? = null,
) {
    val totalReps: Int get() = reps.values.sum()

    /** True when every card of [deck] was completed, not ended early. */
    val completedDeck: Boolean get() = deck != null && deck.totalCards > 0 && cards >= deck.totalCards

    /** Adds [card], completed at [completedAt] epoch millis (defaults to keeping the current duration). */
    fun plus(card: Card, completedAt: Long? = null) = copy(
        reps = reps + (card.name to (reps[card.name] ?: 0) + card.reps),
        cards = cards + 1,
        durationMillis = if (completedAt != null) (completedAt - id).coerceAtLeast(0) else durationMillis,
    )
}

/** Total time of [sessions] that have a duration. */
fun totalDurationMillis(sessions: List<WorkoutSession>): Long = sessions.sumOf { it.durationMillis ?: 0L }

/**
 * Workouts of one deck. [deck] is the most recent config seen for it (for its name and exercise order).
 * Best and average times only count decks played to the end.
 */
data class DeckStats(
    val key: String,
    val deck: DeckConfig,
    val sessions: List<WorkoutSession>,
) {
    private val timedCompletions get() = sessions.filter { it.completedDeck }.mapNotNull { it.durationMillis }
    val plays: Int get() = sessions.size
    val completions: Int get() = sessions.count { it.completedDeck }
    val bestMillis: Long? get() = timedCompletions.minOrNull()
    val averageMillis: Long? get() = timedCompletions.takeIf { it.isNotEmpty() }?.let { it.sum() / it.size }
    val totalMillis: Long get() = totalDurationMillis(sessions)
    val lastPlayed: LocalDate get() = sessions.maxOf { it.date }
}

/** Workouts grouped by deck, most recently played first; each deck's sessions newest first. */
fun deckStats(sessions: List<WorkoutSession>): List<DeckStats> =
    sessions.filter { it.deck != null }
        .groupBy { deckKey(it.deck!!) }
        .map { (key, group) ->
            val newestFirst = group.sortedByDescending { it.id }
            DeckStats(key, newestFirst.first().deck!!, newestFirst)
        }
        .sortedByDescending { it.sessions.first().id }

/** "m:ss" under an hour, "h:mm:ss" from an hour up. */
fun formatDuration(millis: Long): String {
    val totalSeconds = millis.coerceAtLeast(0) / 1000
    val h = totalSeconds / 3600
    val m = totalSeconds % 3600 / 60
    val s = totalSeconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

enum class StatsPeriod(val label: String) { Week("Week"), Month("Month"), Year("Year"), All("All") }

/** First day of [period] that contains [today], or null for all time. */
fun periodStart(period: StatsPeriod, today: LocalDate, firstDayOfWeek: DayOfWeek): LocalDate? = when (period) {
    StatsPeriod.Week -> today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
    StatsPeriod.Month -> today.withDayOfMonth(1)
    StatsPeriod.Year -> today.withDayOfYear(1)
    StatsPeriod.All -> null
}

data class ExerciseTotal(val name: String, val reps: Int)

/** Reps per exercise for workouts on or after [from], most reps first. Names are grouped ignoring case. */
fun exerciseTotals(sessions: List<WorkoutSession>, from: LocalDate?): List<ExerciseTotal> {
    val totals = linkedMapOf<String, ExerciseTotal>()
    for (session in sessions.sortedBy { it.id }) {
        if (from != null && session.date < from) continue
        for ((name, reps) in session.reps) {
            val key = name.trim().lowercase()
            val existing = totals[key]
            totals[key] = ExerciseTotal(existing?.name ?: name.trim(), (existing?.reps ?: 0) + reps)
        }
    }
    return totals.values.sortedByDescending { it.reps }
}

/** Total reps per day, only for days with at least one rep. */
fun repsByDay(sessions: List<WorkoutSession>): Map<LocalDate, Int> =
    sessions.groupBy { it.date }
        .mapValues { (_, day) -> day.sumOf { it.totalReps } }
        .filterValues { it > 0 }

/** Consecutive active days ending today, or ending yesterday if today has no workout yet. */
fun currentStreak(activeDays: Set<LocalDate>, today: LocalDate): Int {
    var day = if (today in activeDays) today else today.minusDays(1)
    var streak = 0
    while (day in activeDays) {
        streak++
        day = day.minusDays(1)
    }
    return streak
}

fun longestStreak(activeDays: Set<LocalDate>): Int {
    var longest = 0
    for (day in activeDays) {
        if (day.minusDays(1) in activeDays) continue // not the start of a run
        var length = 0
        var d = day
        while (d in activeDays) {
            length++
            d = d.plusDays(1)
        }
        longest = maxOf(longest, length)
    }
    return longest
}

/** Shade level 0..4 for a calendar square, relative to the busiest day. */
fun intensityLevel(reps: Int, maxReps: Int): Int = when {
    reps <= 0 || maxReps <= 0 -> 0
    else -> ((4 * reps + maxReps - 1) / maxReps).coerceIn(1, 4) // ceil(4 * reps / max)
}
