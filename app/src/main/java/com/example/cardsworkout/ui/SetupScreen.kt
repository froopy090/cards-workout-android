package com.example.cardsworkout.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.cardsworkout.model.DeckConfig

@Composable
fun SetupScreen(vm: WorkoutViewModel, modifier: Modifier = Modifier) {
    val config = vm.config
    var showAddDialog by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { SectionTitle("Exercises") }
            if (config.exercises.isEmpty()) {
                item {
                    Text(
                        "No exercises yet. Each exercise you add puts 13 cards in the deck.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            itemsIndexed(config.exercises) { index, name ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${DeckConfig.CARDS_PER_SET} cards",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = { vm.removeExercise(index) }) { Text("Remove") }
                    }
                }
            }
            item {
                OutlinedButton(onClick = { showAddDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("+ Add exercise")
                }
            }

            item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
            item { SectionTitle("Options") }
            item {
                NumberField(
                    label = "Ace reps",
                    value = config.aceValue,
                    onValueChange = vm::setAceValue,
                )
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Jokers (rest cards)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Rest as long as you like when one is drawn",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = config.jokersEnabled, onCheckedChange = vm::setJokersEnabled)
                }
            }
            if (config.jokersEnabled) {
                item {
                    NumberField(
                        label = "Number of jokers",
                        value = config.jokerCount,
                        onValueChange = vm::setJokerCount,
                    )
                }
            }

            item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
            item { SectionTitle("Presets") }
            if (vm.presets.isEmpty()) {
                item {
                    Text(
                        "No saved presets.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            itemsIndexed(vm.presets, key = { _, p -> p.name }) { _, preset ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(preset.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                presetSummary(preset.config),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = { vm.loadPreset(preset) }) { Text("Load") }
                        TextButton(onClick = { vm.deletePreset(preset) }) { Text("Delete") }
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = { showSavePresetDialog = true },
                    enabled = config.exercises.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Save current deck as preset") }
            }
        }

        Column(Modifier.padding(16.dp)) {
            Text(
                "Deck: ${config.totalCards} cards",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = vm::startDeck,
                enabled = config.exercises.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text("Start deck", style = MaterialTheme.typography.titleMedium) }
        }
    }

    if (showAddDialog) {
        TextInputDialog(
            title = "Add exercise",
            label = "Exercise name",
            confirmText = "Add",
            onConfirm = { vm.addExercise(it); showAddDialog = false },
            onDismiss = { showAddDialog = false },
        )
    }
    if (showSavePresetDialog) {
        TextInputDialog(
            title = "Save preset",
            label = "Preset name",
            confirmText = "Save",
            onConfirm = { vm.savePreset(it); showSavePresetDialog = false },
            onDismiss = { showSavePresetDialog = false },
        )
    }
}

private fun presetSummary(config: DeckConfig): String {
    val counts = config.exercises.groupingBy { it }.eachCount()
        .entries.joinToString(", ") { (name, n) -> if (n > 1) "$name ×$n" else name }
    val jokers = if (config.jokersEnabled) " · ${config.jokerCount} jokers" else ""
    return "$counts · ${config.totalCards} cards · Ace ${config.aceValue}$jokers"
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge)
}

/** Integer field that lets the user clear it while typing; only valid numbers are committed. */
@Composable
private fun NumberField(label: String, value: Int, onValueChange: (Int) -> Unit) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = { input ->
            val digits = input.filter(Char::isDigit).take(3)
            text = digits
            digits.toIntOrNull()?.let(onValueChange)
        },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.width(200.dp),
    )
}

@Composable
private fun TextInputDialog(
    title: String,
    label: String,
    confirmText: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(label) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }, enabled = text.isNotBlank()) { Text(confirmText) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
