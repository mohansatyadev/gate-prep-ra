package com.example.gate_prep_ra.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gate_prep_ra.data.Attachment
import com.example.gate_prep_ra.data.AttachmentKind
import com.example.gate_prep_ra.data.ProgressState
import com.example.gate_prep_ra.domain.TopicProgress
import com.example.gate_prep_ra.ui.AppViewModel
import com.example.gate_prep_ra.ui.components.SectionTitle
import com.example.gate_prep_ra.ui.components.formatShortDay
import com.example.gate_prep_ra.ui.components.relativeDay
import com.example.gate_prep_ra.ui.components.rememberImage
import java.io.File
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicScreen(
    tp: TopicProgress,
    state: ProgressState,
    today: Long,
    vm: AppViewModel,
    onBack: () -> Unit,
    onOpenImage: (attachmentId: String) -> Unit,
) {
    val topicId = tp.topic.id
    val context = LocalContext.current
    val topicState = state.topic(topicId)
    val attachments = state.attachments.filter { it.topicId == topicId }
    val images = attachments.filter { it.kind == AttachmentKind.IMAGE }
    val pdfs = attachments.filter { it.kind == AttachmentKind.PDF }

    // Survives the activity being recreated while the camera app is open.
    var pendingPhoto by rememberSaveable { mutableStateOf<String?>(null) }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        pendingPhoto?.let { vm.onPhotoTaken(topicId, File(it), ok) }
        pendingPhoto = null
    }
    val pickImages = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(MAX_PICK)) { uris ->
        if (uris.isNotEmpty()) vm.addFiles(topicId, uris, AttachmentKind.IMAGE)
    }
    val pickPdfs = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) vm.addFiles(topicId, uris, AttachmentKind.PDF)
    }

    var showSyllabus by rememberSaveable { mutableStateOf(false) }
    var note by rememberSaveable(topicId) { mutableStateOf(topicState.note) }
    var toDelete by remember { mutableStateOf<Attachment?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(tp.topic.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            tp.subject.name,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { inner ->
        LazyColumn(
            contentPadding = com.example.gate_prep_ra.ui.components.listPadding(inner),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item(key = "status") {
                StatusCard(
                    tp = tp,
                    today = today,
                    revisedToday = today in topicState.revisions,
                    onToggleRevised = { vm.toggleRevisedToday(topicId) },
                    onToggleWeak = { vm.setWeak(topicId, !tp.weak) },
                )
            }

            item(key = "syllabus") {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                        .padding(top = 8.dp),
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showSyllabus = !showSyllabus }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Official syllabus text", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                        Icon(
                            if (showSyllabus) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                            contentDescription = if (showSyllabus) "Hide" else "Show",
                        )
                    }
                    if (showSyllabus) {
                        Text(
                            tp.topic.syllabus,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                }
            }

            item(key = "subtopics-title") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle("Subtopics", Modifier.weight(1f))
                    if (!tp.complete) {
                        TextButton(onClick = { vm.setTopicCovered(tp.topic, true) }) { Text("Tick all") }
                    }
                }
            }
            items(tp.topic.subtopics, key = { it.id }) { sub ->
                val coveredOn = state.covered[sub.id]
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { vm.setSubtopicCovered(sub.id, coveredOn == null) }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = coveredOn != null, onCheckedChange = { vm.setSubtopicCovered(sub.id, it) })
                    Column(Modifier.weight(1f)) {
                        Text(sub.name, style = MaterialTheme.typography.bodyLarge)
                        if (coveredOn != null) {
                            Text(
                                "Covered ${formatShortDay(coveredOn)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item(key = "notes") {
                Column {
                    SectionTitle("Notes")
                    OutlinedTextField(
                        value = note,
                        onValueChange = {
                            note = it
                            vm.setNote(topicId, it)
                        },
                        placeholder = { Text("Formulas, tricks, mistakes to avoid…") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp),
                    )
                }
            }

            item(key = "files-title") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("Photos and PDFs")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            val file = vm.newCameraFile()
                            pendingPhoto = file.path
                            try {
                                takePicture.launch(vm.uriFor(file))
                            } catch (e: ActivityNotFoundException) {
                                pendingPhoto = null
                                Toast.makeText(context, "No camera app found", Toast.LENGTH_SHORT).show()
                            }
                        }) { Text("Camera") }
                        OutlinedButton(onClick = {
                            pickImages.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }) { Text("Gallery") }
                        OutlinedButton(onClick = {
                            try {
                                pickPdfs.launch(arrayOf("application/pdf"))
                            } catch (e: ActivityNotFoundException) {
                                Toast.makeText(context, "No file picker found", Toast.LENGTH_SHORT).show()
                            }
                        }) { Text("PDF") }
                    }
                    if (attachments.isEmpty()) {
                        Text(
                            "Add photos of your notes or PDFs so everything for this topic is in one place when you revise.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            items(images.chunked(GRID_COLUMNS), key = { row -> "img-" + row.first().id }) { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 4.dp),
                ) {
                    row.forEach { att ->
                        Thumbnail(
                            file = vm.fileOf(att),
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenImage(att.id) },
                            onLongClick = { toDelete = att },
                        )
                    }
                    repeat(GRID_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            items(pdfs, key = { "pdf-" + it.id }) { att ->
                PdfRow(
                    attachment = att,
                    onOpen = { openPdf(context, vm.uriOf(att)) },
                    onDelete = { toDelete = att },
                )
            }
        }
    }

    toDelete?.let { att ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Delete this file?") },
            text = { Text("\"${att.displayName}\" will be removed from the app. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteAttachment(att.id)
                    toDelete = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun StatusCard(
    tp: TopicProgress,
    today: Long,
    revisedToday: Boolean,
    onToggleRevised: () -> Unit,
    onToggleWeak: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (tp.complete) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (tp.complete) "Covered" else "In progress",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text("${tp.done} / ${tp.total}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator(
                progress = { tp.fraction },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
            Text(
                when {
                    tp.revisions.isNotEmpty() ->
                        "Revised ${tp.revisions.size}×, last ${relativeDay(tp.lastRevised!!, today)}"
                    tp.complete -> "Not revised yet"
                    else -> "Tick every subtopic to mark this topic covered"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(onClick = onToggleRevised, enabled = tp.complete || revisedToday) {
                    Icon(
                        if (revisedToday) Icons.Filled.Check else Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (revisedToday) "Revised today" else "Mark revised")
                }
                FilterChip(
                    selected = tp.weak,
                    onClick = onToggleWeak,
                    label = { Text("Weak") },
                    leadingIcon = {
                        Icon(Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Thumbnail(file: File, modifier: Modifier, onClick: () -> Unit, onLongClick: () -> Unit) {
    val image = rememberImage(file, maxSize = THUMB_SIZE)
    Box(
        modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center,
    ) {
        if (image != null) {
            Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        }
    }
}

@Composable
private fun PdfRow(attachment: Attachment, onOpen: () -> Unit, onDelete: () -> Unit) {
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onOpen)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ) {
                Text(
                    "PDF",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(attachment.displayName, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val added = Instant.ofEpochMilli(attachment.addedAt).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
                Text(
                    "Added ${formatShortDay(added)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete ${attachment.displayName}")
            }
        }
        HorizontalDivider()
    }
}

private fun openPdf(context: Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, "application/pdf")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "No PDF viewer installed", Toast.LENGTH_SHORT).show()
    }
}

private const val GRID_COLUMNS = 3
private const val THUMB_SIZE = 360
private const val MAX_PICK = 20
