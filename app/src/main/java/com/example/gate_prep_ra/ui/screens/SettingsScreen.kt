package com.example.gate_prep_ra.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.gate_prep_ra.data.PrepSettings
import com.example.gate_prep_ra.data.Subject
import com.example.gate_prep_ra.ui.AppViewModel
import com.example.gate_prep_ra.ui.components.AppCard
import com.example.gate_prep_ra.ui.components.AppTopBar
import com.example.gate_prep_ra.ui.components.RowDivider
import com.example.gate_prep_ra.ui.components.SectionLabel
import com.example.gate_prep_ra.ui.components.formatDay
import com.example.gate_prep_ra.ui.components.formatNumber
import com.example.gate_prep_ra.ui.components.listPadding
import java.time.LocalDate
import com.example.gate_prep_ra.data.Syllabus

private enum class DateField { EXAM, TARGET }

@Composable
fun SettingsScreen(
    settings: PrepSettings,
    subjects: List<Subject>,
    papers: List<Syllabus>,
    vm: AppViewModel,
    onBack: () -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf<DateField?>(null) }
    var choosingPaper by rememberSaveable { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf<Uri?>(null) }
    val listState = rememberLazyListState()

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) vm.exportBackup(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) confirmRestore = uri
    }

    Scaffold(
        topBar = { AppTopBar(title = "Settings", onBack = onBack, scrolled = listState.canScrollBackward) },
    ) { inner ->
        LazyColumn(
            state = listState,
            contentPadding = listPadding(inner),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SectionLabel("Exam paper") }
            item {
                val current = papers.firstOrNull { it.code == settings.paper }
                AppCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                current?.paper ?: "Not chosen",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                "Progress for each paper is kept separately.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (papers.size > 1) TextButton(onClick = { choosingPaper = true }) { Text("Change") }
                    }
                }
            }

            item { SectionLabel("Dates") }
            item {
                AppCard {
                    DateRow(
                        label = "Exam date",
                        value = settings.examDate,
                        hint = "Used for the countdown.",
                        onEdit = { editing = DateField.EXAM },
                        onClear = { vm.setExamDate(null) },
                    )
                    RowDivider()
                    DateRow(
                        label = "Finish syllabus by",
                        value = settings.targetDate,
                        hint = "Pace is measured against this date, or the exam date if it isn't set. " +
                            "Pick a date a few weeks before the exam to leave time for revision.",
                        onEdit = { editing = DateField.TARGET },
                        onClear = { vm.setTargetDate(null) },
                    )
                }
            }

            item { SectionLabel("Marks per subject") }
            item {
                Text(
                    "Roughly how many marks each subject is worth, from past papers. Leave a subject blank to " +
                        "leave it out of the marks-weighted score. General Aptitude is 15 marks in every GATE paper.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                AppCard {
                    subjects.forEachIndexed { i, subject ->
                        if (i > 0) RowDivider()
                        MarksRow(subject, settings.weights[subject.id], onChange = { vm.setMarks(subject.id, it) })
                    }
                    val total = settings.weights.filterKeys { id -> subjects.any { it.id == id } }.values.sum()
                    if (total > 0) {
                        RowDivider(inset = 0.dp)
                        Row(Modifier.padding(16.dp)) {
                            Text("Total", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Text(
                                "${formatNumber(total)} marks",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            item { SectionLabel("Sound") }
            item {
                AppCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = settings.tickSound,
                                role = Role.Switch,
                                onValueChange = { vm.setTickSound(it) },
                            )
                            .padding(16.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Tick sound", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "A swoosh when you tick a subtopic. Follows your phone's system volume and stays " +
                                    "quiet in silent mode.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(checked = settings.tickSound, onCheckedChange = null)
                    }
                }
            }

            item { SectionLabel("Backup") }
            item {
                AppCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            "Saves your ticks, revisions, notes, photos and PDFs in one .zip file. Keep a copy in " +
                                "Drive or on your computer so you don't lose progress when you change phones.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                exportLauncher.launch("gate-ra-backup-${LocalDate.now()}.zip")
                            }) { Text("Export backup") }
                            OutlinedButton(onClick = {
                                importLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"))
                            }) { Text("Restore") }
                        }
                    }
                }
            }
        }
    }

    if (choosingPaper) {
        PaperDialog(
            papers = papers,
            current = settings.paper,
            onDismiss = { choosingPaper = false },
            onChoose = {
                choosingPaper = false
                vm.setPaper(it)
            },
        )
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
                }) { Text("Replace and restore", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmRestore = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun DateRow(label: String, value: Long?, hint: String, onEdit: () -> Unit, onClear: () -> Unit) {
    Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    value?.let(::formatDay) ?: "Not set",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (value == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
            }
            if (value != null) TextButton(onClick = onClear) { Text("Clear", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            TextButton(onClick = onEdit) { Text(if (value == null) "Set" else "Change") }
        }
        Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 8.dp))
    }
}

@Composable
private fun MarksRow(subject: Subject, marks: Double?, onChange: (Double?) -> Unit) {
    var text by rememberSaveable(subject.id) { mutableStateOf(marks?.let(::formatNumber) ?: "") }
    // Follow changes made elsewhere (e.g. a restored backup), but not the user's own typing,
    // which already sends the same value.
    LaunchedEffect(marks) {
        if (text.toDoubleOrNull()?.takeIf { it > 0 } != marks) text = marks?.let(::formatNumber) ?: ""
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(subject.name, style = MaterialTheme.typography.bodyLarge)
            Text(subject.code, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        OutlinedTextField(
            value = text,
            onValueChange = { input ->
                val cleaned = input.filter { it.isDigit() || it == '.' }.take(5)
                // A second decimal point is ignored instead of silently clearing the marks.
                if (cleaned.count { it == '.' } <= 1) {
                    text = cleaned
                    onChange(cleaned.toDoubleOrNull())
                }
            },
            placeholder = { Text("–", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.width(84.dp),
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

@Composable
private fun PaperDialog(papers: List<Syllabus>, current: String?, onDismiss: () -> Unit, onChoose: (String) -> Unit) {
    var selected by rememberSaveable { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Exam paper") },
        text = {
            Column {
                Text(
                    "Your ticks, revisions, notes and files for each paper are kept, so you can switch back " +
                        "at any time. General Aptitude is shared by both papers.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Column(Modifier.selectableGroup()) {
                    papers.forEach { paper ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = selected == paper.code,
                                    role = Role.RadioButton,
                                    onClick = { selected = paper.code },
                                )
                                .padding(vertical = 8.dp),
                        ) {
                            RadioButton(selected = selected == paper.code, onClick = null)
                            Spacer(Modifier.width(12.dp))
                            Text(paper.paper, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { selected?.let(onChoose) },
                enabled = selected != null && selected != current,
            ) { Text("Switch") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
