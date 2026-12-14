package com.example.gate_prep_ra.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.gate_prep_ra.data.PrepSettings
import com.example.gate_prep_ra.data.Subject
import com.example.gate_prep_ra.ui.AppViewModel
import com.example.gate_prep_ra.ui.components.SectionTitle
import com.example.gate_prep_ra.ui.components.formatDay
import com.example.gate_prep_ra.ui.components.formatNumber
import com.example.gate_prep_ra.ui.components.listPadding
import java.time.LocalDate

private enum class DateField { EXAM, TARGET }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: PrepSettings,
    subjects: List<Subject>,
    vm: AppViewModel,
    onBack: () -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf<DateField?>(null) }
    var confirmRestore by remember { mutableStateOf<android.net.Uri?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) vm.exportBackup(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) confirmRestore = uri
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { inner ->
        LazyColumn(
            contentPadding = listPadding(inner),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { SectionTitle("Dates") }
            item {
                DateRow(
                    label = "Exam date",
                    value = settings.examDate,
                    hint = "Used for the countdown.",
                    onEdit = { editing = DateField.EXAM },
                    onClear = { vm.setExamDate(null) },
                )
            }
            item {
                DateRow(
                    label = "Finish syllabus by",
                    value = settings.targetDate,
                    hint = "Your pace is measured against this date. If it isn't set, the exam date is used. " +
                        "Set it a few weeks before the exam to leave time for revision.",
                    onEdit = { editing = DateField.TARGET },
                    onClear = { vm.setTargetDate(null) },
                )
            }

            item { SectionTitle("Marks per subject") }
            item {
                Text(
                    "Roughly how many marks each subject is worth in your paper, from past papers. " +
                        "Leave a subject blank to leave it out of the marks-weighted score. " +
                        "General Aptitude is 15 marks in every GATE paper.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(subjects, key = { it.id }) { subject ->
                MarksRow(subject, settings.weights[subject.id], onChange = { vm.setMarks(subject.id, it) })
            }
            item {
                val total = settings.weights.filterKeys { id -> subjects.any { it.id == id } }.values.sum()
                if (total > 0) {
                    Text(
                        "Total: ${formatNumber(total)} marks",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }

            item { SectionTitle("Backup") }
            item {
                Text(
                    "Saves your ticks, revisions, notes, photos and PDFs into one .zip file. " +
                        "Keep a copy in Drive or on your computer so you don't lose progress when you change phones.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = {
                        exportLauncher.launch("gate-ra-backup-${LocalDate.now()}.zip")
                    }) { Text("Export backup") }
                    OutlinedButton(onClick = {
                        importLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"))
                    }) { Text("Restore") }
                }
            }
        }
    }

    editing?.let { field ->
        DatePickDialog(
            initialDay = when (field) {
                DateField.EXAM -> settings.examDate
                DateField.TARGET -> settings.targetDate ?: settings.examDate
            },
            onDismiss = { editing = null },
            onPick = { day ->
                when (field) {
                    DateField.EXAM -> vm.setExamDate(day)
                    DateField.TARGET -> vm.setTargetDate(day)
                }
            },
        )
    }

    confirmRestore?.let { uri ->
        AlertDialog(
            onDismissRequest = { confirmRestore = null },
            title = { Text("Restore this backup?") },
            text = { Text("All current ticks, revisions, notes and files on this phone will be replaced by the ones in the backup.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.importBackup(uri)
                    confirmRestore = null
                }) { Text("Replace and restore") }
            },
            dismissButton = { TextButton(onClick = { confirmRestore = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun DateRow(label: String, value: Long?, hint: String, onEdit: () -> Unit, onClear: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.labelLarge)
                    Text(
                        value?.let(::formatDay) ?: "Not set",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                if (value != null) TextButton(onClick = onClear) { Text("Clear") }
                TextButton(onClick = onEdit) { Text(if (value == null) "Set" else "Change") }
            }
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MarksRow(subject: Subject, marks: Double?, onChange: (Double?) -> Unit) {
    var text by rememberSaveable(subject.id) { mutableStateOf(marks?.let(::formatNumber) ?: "") }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(subject.name, style = MaterialTheme.typography.bodyLarge)
            Text(subject.code, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        OutlinedTextField(
            value = text,
            onValueChange = { input ->
                val cleaned = input.filter { it.isDigit() || it == '.' }.take(5)
                text = cleaned
                onChange(cleaned.toDoubleOrNull())
            },
            placeholder = { Text("–") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.width(96.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickDialog(initialDay: Long?, onDismiss: () -> Unit, onPick: (Long) -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = (initialDay ?: LocalDate.now().toEpochDay()) * MILLIS_PER_DAY,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    // The picker reports UTC midnight, so whole days divide out exactly.
                    state.selectedDateMillis?.let { onPick(Math.floorDiv(it, MILLIS_PER_DAY)) }
                    onDismiss()
                },
                enabled = state.selectedDateMillis != null,
            ) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) {
        DatePicker(state = state)
    }
}

private const val MILLIS_PER_DAY = 24L * 60 * 60 * 1000
