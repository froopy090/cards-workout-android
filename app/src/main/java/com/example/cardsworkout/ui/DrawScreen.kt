package com.example.cardsworkout.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cardsworkout.model.Card
import com.example.cardsworkout.model.formatDuration
import kotlinx.coroutines.delay

@Composable
fun DrawScreen(vm: WorkoutViewModel, modifier: Modifier = Modifier) {
    BackHandler(onBack = vm::requestEndWorkout)

    val remaining = vm.drawPile.size

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "$remaining of ${vm.deckSize} cards left",
                style = MaterialTheme.typography.titleMedium,
            )
            TextButton(onClick = vm::requestEndWorkout) { Text("End workout") }
        }

        val startedAt = vm.deckStartedAt
        if (startedAt != null && !vm.finished) ElapsedClock(startedAt)

        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            if (vm.finished) {
                FinishedPanel(vm)
            } else {
                FaceCard(card = vm.currentCard, isLast = remaining == 0, onClick = vm::draw)
            }
        }
    }

    if (vm.confirmingEarlyEnd) EarlyEndDialog(vm)
}

/** Time since the first card was turned over, updated every second while the deck is being played. */
@Composable
private fun ElapsedClock(startedAt: Long) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAt) {
        while (true) {
            now = System.currentTimeMillis()
            // Wake just after the next whole second so the display never lags or skips a second.
            delay(1000 - (now - startedAt).mod(1000L) + 5)
        }
    }
    Text(
        formatDuration(now - startedAt),
        style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun EarlyEndDialog(vm: WorkoutViewModel) {
    val cards = vm.completedCards
    val time = vm.completedDurationMillis?.let { " in ${formatDuration(it)}" } ?: ""
    AlertDialog(
        onDismissRequest = vm::cancelEndWorkout,
        title = { Text("End workout early?") },
        text = {
            Text(
                "You've completed ${if (cards == 1) "1 card" else "$cards cards"} of this deck$time. " +
                    "Track them in your progress? Cards you haven't finished won't count.",
            )
        },
        confirmButton = {
            Row {
                TextButton(onClick = { vm.endWorkout(save = false) }) { Text("Don't track") }
                TextButton(onClick = { vm.endWorkout(save = true) }) { Text("Track") }
            }
        },
        dismissButton = { TextButton(onClick = vm::cancelEndWorkout) { Text("Keep going") } },
    )
}

/** Shows the last drawn card face up, or the face-down deck before the first draw. Tap to draw. */
@Composable
private fun FaceCard(card: Card?, isLast: Boolean, onClick: () -> Unit) {
    val faceDown = card == null
    Surface(
        modifier = Modifier
            .fillMaxWidth(0.8f)
            .aspectRatio(0.7f)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = if (faceDown) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = if (faceDown) null else BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 6.dp,
    ) {
        Box(Modifier.fillMaxSize().padding(20.dp)) {
            when (card) {
                null -> Text(
                    "Tap to draw",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.align(Alignment.Center),
                )

                else -> {
                    Text(
                        card.label,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.align(Alignment.TopStart),
                    )
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("${card.reps}", fontSize = 96.sp, fontWeight = FontWeight.Bold)
                        Text(
                            card.name,
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center,
                        )
                    }
                    TapHint(isLast, Modifier.align(Alignment.BottomCenter))
                }
            }
        }
    }
}

@Composable
private fun TapHint(isLast: Boolean, modifier: Modifier) {
    Text(
        if (isLast) "Last card · tap to finish" else "Tap for next card",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
private fun FinishedPanel(vm: WorkoutViewModel) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Deck complete!", style = MaterialTheme.typography.headlineLarge)
        vm.finishedDurationMillis?.let {
            Spacer(Modifier.height(8.dp))
            Text("Time: ${formatDuration(it)}", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(24.dp))
        Button(onClick = vm::reshuffle, modifier = Modifier.fillMaxWidth(0.7f)) { Text("Reshuffle") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { vm.endWorkout(save = true) }, modifier = Modifier.fillMaxWidth(0.7f)) {
            Text("Back to setup")
        }
    }
}
