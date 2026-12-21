package com.example.cardsworkout

import com.example.cardsworkout.model.Card
import com.example.cardsworkout.model.ExerciseTotal
import com.example.cardsworkout.model.StatsPeriod
import com.example.cardsworkout.model.WorkoutSession
import com.example.cardsworkout.model.currentStreak
import com.example.cardsworkout.model.exerciseTotals
import com.example.cardsworkout.model.intensityLevel
import com.example.cardsworkout.model.longestStreak
import com.example.cardsworkout.model.periodStart
import com.example.cardsworkout.model.repsByDay
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class WorkoutStatsTest {
    private val today = LocalDate.of(2026, 12, 21) // a Monday

    private fun day(offset: Long) = today.plusDays(offset)

    @Test
    fun sessionAddsUpCards() {
        val s = WorkoutSession(1, today)
            .plus(Card.Exercise("Pushups", 10, "K"))
            .plus(Card.Exercise("Pushups", 5, "5"))
            .plus(Card.Exercise("Squats", 2, "2"))
        assertEquals(mapOf("Pushups" to 15, "Squats" to 2), s.reps)
        assertEquals(3, s.cards)
        assertEquals(17, s.totalReps)
    }

    @Test
    fun currentStreakCountsBackFromTodayOrYesterday() {
        assertEquals(3, currentStreak(setOf(day(0), day(-1), day(-2), day(-4)), today))
        assertEquals(2, currentStreak(setOf(day(-1), day(-2)), today))
        assertEquals(0, currentStreak(setOf(day(-2), day(-3)), today))
        assertEquals(0, currentStreak(emptySet(), today))
    }

    @Test
    fun longestStreakFindsLongestRun() {
        assertEquals(4, longestStreak(setOf(day(-10), day(-9), day(-8), day(-7), day(-1), day(0))))
        assertEquals(0, longestStreak(emptySet()))
    }

    @Test
    fun periodStartsRespectFirstDayOfWeek() {
        val wednesday = LocalDate.of(2026, 12, 23)
        assertEquals(LocalDate.of(2026, 12, 21), periodStart(StatsPeriod.Week, wednesday, DayOfWeek.MONDAY))
        assertEquals(LocalDate.of(2026, 12, 20), periodStart(StatsPeriod.Week, wednesday, DayOfWeek.SUNDAY))
        assertEquals(LocalDate.of(2026, 12, 1), periodStart(StatsPeriod.Month, wednesday, DayOfWeek.MONDAY))
        assertEquals(LocalDate.of(2026, 1, 1), periodStart(StatsPeriod.Year, wednesday, DayOfWeek.MONDAY))
        assertEquals(null, periodStart(StatsPeriod.All, wednesday, DayOfWeek.MONDAY))
    }

    @Test
    fun totalsFilterByDateAndGroupNamesIgnoringCase() {
        val sessions = listOf(
            WorkoutSession(1, day(-30), mapOf("Pushups" to 100)),
            WorkoutSession(2, day(-1), mapOf("Pushups" to 20, "Squats" to 50)),
            WorkoutSession(3, day(0), mapOf("pushups " to 40)),
        )
        assertEquals(
            listOf(ExerciseTotal("Pushups", 60), ExerciseTotal("Squats", 50)),
            exerciseTotals(sessions, day(-7)),
        )
        assertEquals(ExerciseTotal("Pushups", 160), exerciseTotals(sessions, null).first())
    }

    @Test
    fun repsByDaySumsSessionsOnTheSameDay() {
        val sessions = listOf(
            WorkoutSession(1, today, mapOf("Pushups" to 10)),
            WorkoutSession(2, today, mapOf("Squats" to 5)),
            WorkoutSession(3, day(-1)),
        )
        assertEquals(mapOf(today to 15), repsByDay(sessions))
    }

    @Test
    fun intensityLevelsSpanOneToFour() {
        assertEquals(0, intensityLevel(0, 100))
        assertEquals(1, intensityLevel(1, 100))
        assertEquals(2, intensityLevel(50, 100))
        assertEquals(4, intensityLevel(100, 100))
        assertEquals(4, intensityLevel(7, 7))
    }
}
