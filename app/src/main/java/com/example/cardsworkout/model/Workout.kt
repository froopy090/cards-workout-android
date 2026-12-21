package com.example.cardsworkout.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * One pass through a deck. A card counts once the user taps past it.
 * [id] is the start time in epoch millis; [date] is the local day the workout started.
 * [reps] maps exercise name to the reps completed for it.
 */
data class WorkoutSession(
    val id: Long,
    val date: LocalDate,
    val reps: Map<String, Int> = emptyMap(),
    val cards: Int = 0,
) {
    val totalReps: Int get() = reps.values.sum()

    fun plus(card: Card.Exercise) = copy(
        reps = reps + (card.name to (reps[card.name] ?: 0) + card.reps),
        cards = cards + 1,
    )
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
