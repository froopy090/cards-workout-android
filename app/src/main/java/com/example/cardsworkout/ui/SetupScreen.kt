package com.example.cardsworkout.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.example.cardsworkout.model.DeckConfig
import com.example.cardsworkout.model.Preset
import java.time.LocalDate

@Composable
fun SetupScreen(vm: WorkoutViewModel, modifier: Modifier = Modifier) {
    val config = vm.config
    var showAddDialog by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<Preset?>(null) }
    var confirmingImport by remember { mutableStateOf(false) }
    var confirmingDelete by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let(vm::exportTo) }
    // Any type: file managers don't agree on a MIME type for .json, and the content is checked on import.
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(vm::importFrom) }

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Cards Workout",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(onClick = vm::showStats) { Text("Progress") }
                }
            }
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
                        PresetMenu(
                            onRename = { renaming = preset },
                            onDelete = { vm.deletePreset(preset) },
                        )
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

            item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
            item { SectionTitle("Data") }
            item {
                Text(
                    "Save your presets, deck setup and workout history to a file, or restore them from one. " +
                        "Importing replaces everything that's here now.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { exportLauncher.launch("cards-workout-backup-${LocalDate.now()}.json") },
                        modifier = Modifier.weight(1f),
                    ) { Text("Export data") }
                    OutlinedButton(
                        onClick = { confirmingImport = true },
                        modifier = Modifier.weight(1f),
                    ) { Text("Import data") }
                }
            }
            item {
                OutlinedButton(
                    onClick = { confirmingDelete = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Delete all data") }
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
    if (confirmingImport) {
        ConfirmDialog(
            title = "Import data?",
            text = "Your current presets, deck setup and workout history will be replaced by the ones in the " +
                "backup file. Export first if you want to keep them.",
            confirmText = "Choose file",
            onConfirm = { confirmingImport = false; importLauncher.launch(arrayOf("*/*")) },
            onDismiss = { confirmingImport = false },
        )
    }
    if (confirmingDelete) {
        ConfirmDialog(
            title = "Delete all data?",
            text = "This deletes your presets, deck setup and all workout history. It can't be undone.",
            confirmText = "Delete",
            destructive = true,
            onConfirm = { confirmingDelete = false; vm.deleteAllData() },
            onDismiss = { confirmingDelete = false },
        )
    }
    renaming?.let { preset ->
        TextInputDialog(
            title = "Rename preset",
            label = "Preset name",
            confirmText = "Rename",
            initialText = preset.name,
            error = { vm.presetRenameError(preset, it) },
            onConfirm = { vm.renamePreset(preset, it); renaming = null },
            onDismiss = { renaming = null },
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
private fun PresetMenu(onRename: () -> Unit, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Text("⋮", style = MaterialTheme.typography.titleLarge)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("Rename") }, onClick = { expanded = false; onRename() })
            DropdownMenuItem(text = { Text("Delete") }, onClick = { expanded = false; onDelete() })
        }
    }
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
private fun ConfirmDialog(
    title: String,
    text: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = if (destructive) {
                    ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                } else {
                    ButtonDefaults.textButtonColors()
                },
            ) { Text(confirmText) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun TextInputDialog(
    title: String,
    label: String,
    confirmText: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    initialText: String = "",
    /** Returns an error to show under the field, or null if the text is fine. */
    error: (String) -> String? = { null },
) {
    var text by remember { mutableStateOf(TextFieldValue(initialText, TextRange(initialText.length))) }
    val errorText = error(text.text)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(label) },
                singleLine = true,
                isError = errorText != null,
                supportingText = errorText?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done,
                ),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(text.text) },
                enabled = text.text.isNotBlank() && errorText == null,
            ) { Text(confirmText) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
