package com.example.gate_prep_ra.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.AtomicFile
import android.util.Log
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Single source of truth: the bundled syllabus plus the user's progress.
 * Changes update [state] at once and are written to disk shortly after.
 */
class PrepRepository(private val context: Context, private val scope: CoroutineScope) {

    /** Every bundled paper's syllabus, in the order they are offered. */
    val papers: List<Syllabus> = Syllabus.ASSETS.map { Syllabus.load(context, it) }

    /** The syllabus for a paper code, falling back to the first paper. */
    fun syllabus(code: String?): Syllabus = papers.firstOrNull { it.code == code } ?: papers.first()

    private val stateFile = AtomicFile(File(context.filesDir, STATE_FILE))
    private val attachmentsDir = File(context.filesDir, ATTACHMENTS_DIR).apply { mkdirs() }
    private val cameraDir = File(context.filesDir, CAMERA_DIR).apply { mkdirs() }

    private val oldAttachmentsDir = File(context.filesDir, "$ATTACHMENTS_DIR-old")

    /** True when progress.json existed but could not be read this launch. */
    private var loadFailed = false

    private val _state = MutableStateFlow(readState())
    val state: StateFlow<ProgressState> = _state.asStateFlow()

    private val writeMutex = Mutex()
    private var saveJob: Job? = null

    init {
        scope.launch(Dispatchers.IO) { cleanUpFiles() }
    }

    // ---- Progress -------------------------------------------------------------------------

    fun setCovered(subtopicId: String, covered: Boolean, today: Long) = update { s ->
        s.copy(covered = if (covered) s.covered + (subtopicId to today) else s.covered - subtopicId)
    }

    fun setTopicCovered(topic: Topic, covered: Boolean, today: Long) = update { s ->
        val ids = topic.subtopics.map { it.id }
        s.copy(
            covered = if (covered) {
                s.covered + ids.filterNot { it in s.covered }.associateWith { today }
            } else {
                s.covered - ids.toSet()
            }
        )
    }

    /** Records a revision today, or removes today's revision if there already is one. */
    fun toggleRevisedToday(topicId: String, today: Long) = updateTopic(topicId) { t ->
        if (today in t.revisions) t.copy(revisions = t.revisions - today)
        else t.copy(revisions = (t.revisions + today).sorted())
    }

    fun setWeak(topicId: String, weak: Boolean) = updateTopic(topicId) { it.copy(weak = weak) }

    fun setNote(topicId: String, note: String) = updateTopic(topicId) { it.copy(note = note) }

    // ---- Settings -------------------------------------------------------------------------

    fun setExamDate(day: Long?) = update { it.copy(settings = it.settings.copy(examDate = day)) }

    fun setTargetDate(day: Long?) = update { it.copy(settings = it.settings.copy(targetDate = day)) }

    fun setPaper(code: String) = update { it.copy(settings = it.settings.copy(paper = code)) }

    fun setTickSound(on: Boolean) = update { it.copy(settings = it.settings.copy(tickSound = on)) }

    fun setWeight(subjectId: String, marks: Double?) = update { s ->
        val weights = if (marks == null || marks <= 0.0) s.settings.weights - subjectId
        else s.settings.weights + (subjectId to marks)
        s.copy(settings = s.settings.copy(weights = weights))
    }

    // ---- Attachments ----------------------------------------------------------------------

    fun fileOf(attachment: Attachment): File = File(attachmentsDir, attachment.fileName)

    fun uriFor(file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.files", file)

    /** Copies picked files into app storage. Returns how many were added. */
    suspend fun importFiles(topicId: String, uris: List<Uri>, kind: AttachmentKind): Int =
        withContext(Dispatchers.IO) {
            val added = uris.mapNotNull { uri ->
                runCatching { copyIn(topicId, uri, kind) }
                    .onFailure { Log.w(TAG, "Could not import $uri", it) }
                    .getOrNull()
            }
            if (added.isNotEmpty()) update { it.copy(attachments = it.attachments + added) }
            added.size
        }

    /** A fresh file for the camera to write into; kept apart until the photo is confirmed. */
    fun newCameraFile(): File = File(cameraDir, "${UUID.randomUUID()}.jpg")

    suspend fun addCapturedPhoto(topicId: String, photo: File): Boolean = withContext(Dispatchers.IO) {
        if (!photo.exists() || photo.length() == 0L) {
            photo.delete()
            return@withContext false
        }
        val id = UUID.randomUUID().toString()
        val target = File(attachmentsDir, "$id.jpg")
        if (!photo.renameTo(target)) {
            photo.copyTo(target, overwrite = true)
            photo.delete()
        }
        val name = "Photo " + LocalDate.now().format(DateTimeFormatter.ofPattern("d MMM yyyy"))
        val attachment = Attachment(id, topicId, AttachmentKind.IMAGE, target.name, name, System.currentTimeMillis())
        update { it.copy(attachments = it.attachments + attachment) }
        true
    }

    fun discardCapture(photo: File) {
        scope.launch(Dispatchers.IO) { photo.delete() }
    }

    fun deleteAttachment(id: String) {
        val attachment = _state.value.attachments.find { it.id == id } ?: return
        update { s -> s.copy(attachments = s.attachments.filterNot { it.id == id }) }
        scope.launch(Dispatchers.IO) { fileOf(attachment).delete() }
    }

    private fun copyIn(topicId: String, uri: Uri, kind: AttachmentKind): Attachment {
        val resolver = context.contentResolver
        val ext = when (kind) {
            AttachmentKind.PDF -> "pdf"
            AttachmentKind.IMAGE -> resolver.getType(uri)
                ?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
                ?: "jpg"
        }
        val id = UUID.randomUUID().toString()
        val target = File(attachmentsDir, "$id.$ext")
        val input = resolver.openInputStream(uri) ?: throw IOException("Cannot open $uri")
        try {
            input.use { src -> target.outputStream().use { src.copyTo(it) } }
        } catch (e: IOException) {
            target.delete()
            throw e
        }
        val name = displayName(uri) ?: if (kind == AttachmentKind.PDF) "Document.pdf" else "Image"
        return Attachment(id, topicId, kind, target.name, name, System.currentTimeMillis())
    }

    private fun displayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    }.getOrNull()

    // ---- Backup ---------------------------------------------------------------------------

    /** Writes progress and all files into one zip. Returns the number of files included. */
    suspend fun exportBackup(uri: Uri): Int = withContext(Dispatchers.IO) {
        flush()
        val snapshot = _state.value
        var files = 0
        val out = context.contentResolver.openOutputStream(uri) ?: throw IOException("Cannot write the backup")
        ZipOutputStream(BufferedOutputStream(out)).use { zip ->
            zip.putNextEntry(ZipEntry(STATE_FILE))
            zip.write(ProgressJson.encode(snapshot).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            snapshot.attachments.forEach { a ->
                val f = fileOf(a)
                if (f.exists()) {
                    zip.putNextEntry(ZipEntry("$ATTACHMENTS_DIR/${a.fileName}"))
                    f.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                    files++
                }
            }
        }
        files
    }

    /** Replaces all progress and files with the contents of a backup zip. */
    suspend fun importBackup(uri: Uri): Unit = withContext(Dispatchers.IO) {
        val staging = File(context.cacheDir, "restore").apply { deleteRecursively(); mkdirs() }
        val stagedFiles = File(staging, ATTACHMENTS_DIR).apply { mkdirs() }
        try {
            var stateText: String? = null
            val input = context.contentResolver.openInputStream(uri) ?: throw IOException("Cannot read the backup")
            ZipInputStream(BufferedInputStream(input)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val name = entry.name
                    when {
                        entry.isDirectory -> Unit
                        name == STATE_FILE -> stateText = zip.readBytes().toString(Charsets.UTF_8)
                        name.startsWith("$ATTACHMENTS_DIR/") -> {
                            val fileName = name.removePrefix("$ATTACHMENTS_DIR/")
                            if (SAFE_FILE_NAME.matches(fileName) && fileName != "." && fileName != "..") {
                                File(stagedFiles, fileName).outputStream().use { zip.copyTo(it) }
                            }
                        }
                    }
                }
            }
            val restored = ProgressJson.decode(
                stateText ?: throw IOException("This file is not a GATE prep backup")
            )
            synchronized(this@PrepRepository) { saveJob?.cancel() }
            swapInAttachments(stagedFiles)
            _state.value = restored
            writeNow()
            oldAttachmentsDir.deleteRecursively()
        } finally {
            staging.deleteRecursively()
        }
    }

    /**
     * Replaces the attachments folder with [staged], keeping the previous folder at
     * [oldAttachmentsDir] until the caller has saved the restored progress. If anything fails
     * the previous folder is put back, so a failed restore never loses the files the app had.
     */
    private fun swapInAttachments(staged: File) {
        val old = oldAttachmentsDir.apply { deleteRecursively() }
        if (attachmentsDir.exists() && !attachmentsDir.renameTo(old)) {
            throw IOException("Could not move the current files aside")
        }
        try {
            if (!staged.renameTo(attachmentsDir)) {
                attachmentsDir.deleteRecursively()
                staged.copyRecursively(attachmentsDir, overwrite = true)
            }
        } catch (e: Exception) {
            attachmentsDir.deleteRecursively()
            old.renameTo(attachmentsDir)
            throw e
        }
        attachmentsDir.mkdirs()
    }

    // ---- Persistence ----------------------------------------------------------------------

    fun flushAsync() {
        scope.launch { flush() }
    }

    suspend fun flush() {
        synchronized(this) { saveJob?.cancel() }
        writeNow()
    }

    private fun update(transform: (ProgressState) -> ProgressState) {
        _state.update(transform)
        scheduleSave()
    }

    private fun updateTopic(topicId: String, transform: (TopicState) -> TopicState) = update { s ->
        s.copy(topics = s.topics + (topicId to transform(s.topic(topicId))))
    }

    @Synchronized
    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = scope.launch {
            delay(SAVE_DELAY_MS)
            writeNow()
        }
    }

    private suspend fun writeNow() = withContext(NonCancellable + Dispatchers.IO) {
        writeMutex.withLock {
            val bytes = ProgressJson.encode(_state.value).toByteArray(Charsets.UTF_8)
            val out = try {
                stateFile.startWrite()
            } catch (e: IOException) {
                Log.e(TAG, "Could not open progress file", e)
                return@withLock
            }
            try {
                out.write(bytes)
                stateFile.finishWrite(out)
            } catch (e: IOException) {
                stateFile.failWrite(out)
                Log.e(TAG, "Could not save progress", e)
            }
        }
    }

    private fun readState(): ProgressState {
        if (!stateFile.baseFile.exists()) return ProgressState()
        return try {
            ProgressJson.decode(String(stateFile.readFully(), Charsets.UTF_8))
        } catch (e: Exception) {
            // Keep the unreadable file instead of overwriting it on the next save.
            Log.e(TAG, "Progress file unreadable, starting fresh", e)
            loadFailed = true
            runCatching {
                stateFile.baseFile.copyTo(
                    File(context.filesDir, "$UNREADABLE_PREFIX${System.currentTimeMillis()}.json")
                )
            }
            ProgressState()
        }
    }

    private fun cleanUpFiles() {
        val now = System.currentTimeMillis()
        // Camera captures that were never confirmed.
        cameraDir.listFiles()?.filter { now - it.lastModified() > DAY_MS }?.forEach { it.delete() }
        // If progress was ever unreadable, its files can't be told apart from orphans: keep all.
        val unreadableKept = context.filesDir.listFiles()
            ?.any { it.name.startsWith(UNREADABLE_PREFIX) } == true
        if (loadFailed || unreadableKept) return
        val referenced = _state.value.attachments.mapTo(HashSet()) { it.fileName }
        // A restore that was interrupted: bring back any file the saved progress still uses.
        oldAttachmentsDir.listFiles()?.forEach { f ->
            val target = File(attachmentsDir, f.name)
            if (f.name in referenced && !target.exists() && !f.renameTo(target)) f.copyTo(target)
        }
        oldAttachmentsDir.deleteRecursively()
        // Files no attachment points to (e.g. the app stopped mid-import).
        attachmentsDir.listFiles()
            ?.filter { it.name !in referenced && now - it.lastModified() > HOUR_MS }
            ?.forEach { it.delete() }
    }

    private companion object {
        const val TAG = "PrepRepository"
        const val STATE_FILE = "progress.json"
        const val UNREADABLE_PREFIX = "progress-unreadable-"
        const val ATTACHMENTS_DIR = "attachments"
        const val CAMERA_DIR = "camera"
        const val SAVE_DELAY_MS = 400L
        const val HOUR_MS = 60L * 60 * 1000
        const val DAY_MS = 24 * HOUR_MS
        val SAFE_FILE_NAME = Regex("[A-Za-z0-9._-]+")
    }
}
