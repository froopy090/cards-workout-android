package com.example.cardsworkout.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.cardsworkout.model.DeckStats
import com.example.cardsworkout.model.ExerciseTotal
import com.example.cardsworkout.model.deckKey
import com.example.cardsworkout.model.deckStats
import com.example.cardsworkout.model.exerciseSummary
import com.example.cardsworkout.model.StatsPeriod
import com.example.cardsworkout.model.currentStreak
import com.example.cardsworkout.model.exerciseTotals
import com.example.cardsworkout.model.formatDuration
import com.example.cardsworkout.model.intensityLevel
import com.example.cardsworkout.model.longestStreak
import com.example.cardsworkout.model.periodStart
import com.example.cardsworkout.model.repsByDay
import com.example.cardsworkout.model.totalDurationMillis
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
fun StatsScreen(vm: WorkoutViewModel, modifier: Modifier = Modifier) {
    var openDeckKey by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(enabled = openDeckKey == null, onBack = vm::closeStats)

    val today = remember { LocalDate.now() }
    val firstDayOfWeek = remember { WeekFields.of(Locale.getDefault()).firstDayOfWeek }
    val workouts = vm.workouts
    val daily = remember(workouts) { repsByDay(workouts) }
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    var period by remember { mutableStateOf(StatsPeriod.Week) }

    val from = periodStart(period, today, firstDayOfWeek)
    val periodWorkouts = workouts.filter { from == null || it.date >= from }
    val totals = remember(workouts, period) { exerciseTotals(workouts, from) }
    val decks = remember(workouts) { deckStats(workouts) }
    val presetNames = vm.presets.associate { deckKey(it.config) to it.name }
    fun deckName(stats: DeckStats) = presetNames[stats.key] ?: exerciseSummary(stats.deck)

    decks.firstOrNull { it.key == openDeckKey }?.let { open ->
        DeckDetail(open, deckName(open), onBack = { openDeckKey = null }, modifier = modifier)
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Progress",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(onClick = vm::closeStats) { Text("Back") }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("Current streak", days(currentStreak(daily.keys, today)), Modifier.weight(1f))
                StatTile("Longest streak", days(longestStreak(daily.keys)), Modifier.weight(1f))
                StatTile("Workouts", "${workouts.size}", Modifier.weight(1f))
            }
        }

        item {
            MonthCalendar(
                month = month,
                onMonthChange = { month = it },
                daily = daily,
                today = today,
                firstDayOfWeek = firstDayOfWeek,
            )
        }

        item { Text("Exercises", style = MaterialTheme.typography.titleLarge) }
        item {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                StatsPeriod.entries.forEachIndexed { i, p ->
                    SegmentedButton(
                        selected = p == period,
                        onClick = { period = p },
                        shape = SegmentedButtonDefaults.itemShape(i, StatsPeriod.entries.size),
                        icon = {},
                    ) { Text(p.label) }
                }
            }
        }
        item {
            val heading = when (period) {
                StatsPeriod.Week -> "This week"
                StatsPeriod.Month -> "This month"
                StatsPeriod.Year -> "This year"
                StatsPeriod.All -> "All time"
            }
            Text(heading, style = MaterialTheme.typography.titleMedium)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("Workouts", "${periodWorkouts.size}", Modifier.weight(1f))
                StatTile("Reps", "${totals.sumOf { it.reps }}", Modifier.weight(1f))
                StatTile("Time", formatDuration(totalDurationMillis(periodWorkouts)), Modifier.weight(1f))
            }
        }
        if (totals.isEmpty()) {
            item {
                Text(
                    if (workouts.isEmpty()) "Finish some cards in a deck and your reps will show up here."
                    else "No workouts in this period yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        val maxReps = totals.maxOfOrNull { it.reps } ?: 0
        items(totals, key = { it.name }) { ExerciseRow(it, maxReps) }

        if (decks.isNotEmpty()) {
            item { Spacer(Modifier.height(4.dp)) }
            item { Text("Decks", style = MaterialTheme.typography.titleLarge) }
            items(decks, key = { "deck:" + it.key }) { stats ->
                DeckRow(stats, deckName(stats), onClick = { openDeckKey = stats.key })
            }
        }
    }
}

@Composable
private fun DeckRow(stats: DeckStats, name: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                val best = stats.bestMillis?.let { " · best ${formatDuration(it)}" } ?: ""
                Text(
                    "${count(stats.completions, "completion")}$best",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text("›", style = MaterialTheme.typography.titleLarge)
        }
    }
}

/** One deck's times and every workout drawn from it. */
@Composable
private fun DeckDetail(stats: DeckStats, name: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    BackHandler(onBack = onBack)
    val locale = Locale.getDefault()
    val dateFormat = remember(locale) { DateTimeFormatter.ofPattern("EEE d MMM yyyy", locale) }
    val best = stats.bestMillis
    val bestId = stats.sessions.filter { it.completedDeck && it.durationMillis == best }.minOfOrNull { it.id }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = onBack) { Text("Back") }
            }
        }
        item {
            Text(
                "${exerciseSummary(stats.deck)} · ${stats.deck.totalCards} cards · Ace ${stats.deck.aceValue}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("Best time", best?.let(::formatDuration) ?: "–", Modifier.weight(1f))
                StatTile("Average", stats.averageMillis?.let(::formatDuration) ?: "–", Modifier.weight(1f))
                StatTile("Completed", "${stats.completions}", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("Workouts", "${stats.plays}", Modifier.weight(1f))
                StatTile("Reps", "${stats.sessions.sumOf { it.totalReps }}", Modifier.weight(1f))
                StatTile("Total time", formatDuration(stats.totalMillis), Modifier.weight(1f))
            }
        }
        item { Text("History", style = MaterialTheme.typography.titleLarge) }
        items(stats.sessions, key = { it.id }) { session ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(session.date.format(dateFormat), style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (session.completedDeck) "Complete · ${session.totalReps} reps"
                        else "Ended early · ${session.cards} of ${stats.deck.totalCards} cards · ${session.totalReps} reps",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    (session.durationMillis?.let(::formatDuration) ?: "–") + if (session.id == bestId) "  ★" else "",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (session.id == bestId) MaterialTheme.colorScheme.primary else Color.Unspecified,
                )
            }
        }
    }
}

private fun days(n: Int) = if (n == 1) "1 day" else "$n days"

private fun count(n: Int, noun: String) = if (n == 1) "1 $noun" else "$n ${noun}s"

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge)
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A month grid of squares, shaded by that day's reps like a contribution graph. */
@Composable
private fun MonthCalendar(
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    daily: Map<LocalDate, Int>,
    today: LocalDate,
    firstDayOfWeek: DayOfWeek,
) {
    val locale = Locale.getDefault()
    val maxReps = daily.values.maxOrNull() ?: 0
    val leadingBlanks = (month.atDay(1).dayOfWeek.value - firstDayOfWeek.value + 7) % 7
    val cells = leadingBlanks + month.lengthOfMonth()
    val weekdays = (0 until 7).map { firstDayOfWeek.plus(it.toLong()) }
    val monthDays = (1..month.lengthOfMonth()).map(month::atDay)
    val activeInMonth = monthDays.count { it in daily }
    val repsInMonth = monthDays.sumOf { daily[it] ?: 0 }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onMonthChange(month.minusMonths(1)) }) { Text("‹") }
                Text(
                    month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = { onMonthChange(month.plusMonths(1)) },
                    enabled = month < YearMonth.from(today),
                ) { Text("›") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                weekdays.forEach {
                    Text(
                        it.getDisplayName(TextStyle.NARROW, locale),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            for (week in 0 until (cells + 6) / 7) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (col in 0 until 7) {
                        val dayOfMonth = week * 7 + col - leadingBlanks + 1
                        val cellModifier = Modifier.weight(1f).aspectRatio(1f)
                        if (dayOfMonth in 1..month.lengthOfMonth()) {
                            val date = month.atDay(dayOfMonth)
                            DaySquare(
                                day = dayOfMonth,
                                level = intensityLevel(daily[date] ?: 0, maxReps),
                                isToday = date == today,
                                isFuture = date > today,
                                modifier = cellModifier,
                            )
                        } else {
                            Spacer(cellModifier)
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${days(activeInMonth)} · $repsInMonth reps",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text("Less ", style = MaterialTheme.typography.labelSmall)
                (0..4).forEach {
                    Box(
                        Modifier.padding(horizontal = 1.dp).size(12.dp)
                            .background(levelColor(it), RoundedCornerShape(2.dp)),
                    )
                }
                Text(" More", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun levelColor(level: Int): Color {
    val primary = MaterialTheme.colorScheme.primary
    return when (level) {
        0 -> MaterialTheme.colorScheme.surfaceVariant
        1 -> primary.copy(alpha = 0.3f)
        2 -> primary.copy(alpha = 0.5f)
        3 -> primary.copy(alpha = 0.75f)
        else -> primary
    }
}

@Composable
private fun DaySquare(day: Int, level: Int, isToday: Boolean, isFuture: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(4.dp)
    var m = modifier.background(levelColor(level), shape)
    if (isToday) m = m.border(2.dp, MaterialTheme.colorScheme.onSurface, shape)
    val textColor = when {
        level >= 3 -> MaterialTheme.colorScheme.onPrimary
        isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(m, contentAlignment = Alignment.Center) {
        Text("$day", style = MaterialTheme.typography.labelSmall, color = textColor)
    }
}

@Composable
private fun ExerciseRow(total: ExerciseTotal, maxReps: Int) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(total.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text("${total.reps} reps", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier.fillMaxWidth().height(6.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(3.dp)),
        ) {
            Box(
                Modifier.fillMaxHeight()
                    .fillMaxWidth(if (maxReps > 0) total.reps.toFloat() / maxReps else 0f)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(3.dp)),
            )
        }
    }
}
