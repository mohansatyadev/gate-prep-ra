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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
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
import com.example.gate_prep_ra.ui.components.AppCard
import com.example.gate_prep_ra.ui.components.AppProgressBar
import com.example.gate_prep_ra.ui.components.AppTopBar
import com.example.gate_prep_ra.ui.components.RowDivider
import com.example.gate_prep_ra.ui.components.SectionLabel
import com.example.gate_prep_ra.ui.components.Tag
import com.example.gate_prep_ra.ui.components.Tone
import com.example.gate_prep_ra.ui.components.formatShortDay
import com.example.gate_prep_ra.ui.components.listPadding
import com.example.gate_prep_ra.ui.components.relativeDay
import com.example.gate_prep_ra.ui.components.ImageLoad
import com.example.gate_prep_ra.ui.components.rememberImage
import java.io.File
import java.time.Instant
import java.time.ZoneId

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
    val listState = rememberLazyListState()

    Scaffold(
        topBar = {
            AppTopBar(
                title = tp.topic.name,
                subtitle = tp.subject.name,
                onBack = onBack,
                scrolled = listState.canScrollBackward,
            )
        },
    ) { inner ->
        LazyColumn(
            state = listState,
            contentPadding = listPadding(inner),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                AppCard(Modifier.animateContentSize()) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { showSyllabus = !showSyllabus }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Official syllabus text", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Icon(
                            if (showSyllabus) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                            contentDescription = if (showSyllabus) "Hide" else "Show",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (showSyllabus) {
                        Text(
                            tp.topic.syllabus,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        )
                    }
                }
            }

            item(key = "subtopics-title") {
                Row(verticalAlignment = Alignment.Bottom) {
                    SectionLabel("Subtopics · ${tp.done} of ${tp.total}", Modifier.weight(1f))
                    if (!tp.complete) {
                        TextButton(onClick = { vm.setTopicCovered(tp.topic, true) }) { Text("Tick all") }
                    }
                }
            }
            item(key = "subtopics") {
                AppCard {
                    tp.topic.subtopics.forEachIndexed { i, sub ->
                        if (i > 0) RowDivider(inset = 60.dp)
                        val coveredOn = state.covered[sub.id]
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { vm.setSubtopicCovered(sub.id, coveredOn == null) }
                                .padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = coveredOn != null, onCheckedChange = { vm.setSubtopicCovered(sub.id, it) })
                            Spacer(Modifier.width(6.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    sub.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (coveredOn != null) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.onSurface,
                                )
                                if (coveredOn != null) {
                                    Text(
                                        "Covered ${formatShortDay(coveredOn)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "notes-title") { SectionLabel("Notes") }
            item(key = "notes") {
                OutlinedTextField(
                    value = note,
                    onValueChange = {
                        note = it
                        vm.setNote(topicId, it)
                    },
                    placeholder = { Text("Formulas, tricks, mistakes to avoid…") },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp),
                )
            }

            item(key = "files-title") { SectionLabel("Photos and PDFs") }
            item(key = "files-actions") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AddButton("Camera", Modifier.weight(1f)) {
                            val file = vm.newCameraFile()
                            pendingPhoto = file.path
                            try {
                                takePicture.launch(vm.uriFor(file))
                            } catch (e: ActivityNotFoundException) {
                                pendingPhoto = null
                                Toast.makeText(context, "No camera app found", Toast.LENGTH_SHORT).show()
                            }
                        }
                        AddButton("Gallery", Modifier.weight(1f)) {
                            pickImages.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        AddButton("PDF", Modifier.weight(1f)) {
                            try {
                                pickPdfs.launch(arrayOf("application/pdf"))
                            } catch (e: ActivityNotFoundException) {
                                Toast.makeText(context, "No file picker found", Toast.LENGTH_SHORT).show()
                            }
                        }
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

            if (pdfs.isNotEmpty()) {
                item(key = "pdfs") {
                    AppCard {
                        pdfs.forEachIndexed { i, att ->
                            if (i > 0) RowDivider(inset = 68.dp)
                            PdfRow(
                                attachment = att,
                                onOpen = { openPdf(context, vm.uriOf(att)) },
                                onDelete = { toDelete = att },
                            )
                        }
                    }
                }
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
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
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
    AppCard {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (tp.complete) Tag("Covered", Tone.Positive) else Tag("In progress", Tone.Neutral)
                Spacer(Modifier.weight(1f))
                Text(
                    "${tp.done} / ${tp.total}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            AppProgressBar(tp.fraction)
            Text(
                when {
                    tp.revisions.isNotEmpty() ->
                        "Revised ${tp.revisions.size}×, last ${relativeDay(tp.lastRevised!!, today)}"
                    tp.complete -> "Covered. Mark a revision each time you go over it again."
                    else -> "Tick every subtopic to mark this topic covered."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (revisedToday) {
                    OutlinedButton(onClick = onToggleRevised) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Revised today")
                    }
                } else {
                    Button(onClick = onToggleRevised, enabled = tp.complete) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Mark revised")
                    }
                }
                FilterChip(
                    selected = tp.weak,
                    onClick = onToggleWeak,
                    label = { Text("Weak") },
                    leadingIcon = {
                        Icon(Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize))
                    },
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        iconColor = MaterialTheme.colorScheme.tertiary,
                        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.tertiary,
                    ),
                )
            }
        }
    }
}

@Composable
private fun AddButton(label: String, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(14.dp),
    ) {
        Text("+ $label", fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Thumbnail(file: File, modifier: Modifier, onClick: () -> Unit, onLongClick: () -> Unit) {
    val image = rememberImage(file, maxSize = THUMB_SIZE)
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center,
    ) {
        when (image) {
            is ImageLoad.Ready -> Image(
                image.bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            ImageLoad.Loading -> CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            ImageLoad.Failed -> Icon(
                Icons.Filled.Warning,
                contentDescription = "Image can't be opened",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PdfRow(attachment: Attachment, onOpen: () -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ) {
            Text(
                "PDF",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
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
            Icon(
                Icons.Filled.Delete,
                contentDescription = "Delete ${attachment.displayName}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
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
