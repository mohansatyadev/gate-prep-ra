package com.example.gate_prep_ra.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.gate_prep_ra.PrepApplication
import com.example.gate_prep_ra.data.Attachment
import com.example.gate_prep_ra.data.AttachmentKind
import com.example.gate_prep_ra.data.PrepRepository
import com.example.gate_prep_ra.data.ProgressState
import com.example.gate_prep_ra.data.Syllabus
import com.example.gate_prep_ra.data.Topic
import com.example.gate_prep_ra.domain.Overview
import com.example.gate_prep_ra.domain.Stats
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class AppViewModel(private val repo: PrepRepository, private val sounds: SoundEffects) : ViewModel() {

    val papers: List<Syllabus> = repo.papers
    val state: StateFlow<ProgressState> = repo.state

    private val today = MutableStateFlow(LocalDate.now().toEpochDay())

    /** Progress for the paper the user is preparing for (each paper's progress is kept apart). */
    val overview: StateFlow<Overview> = combine(repo.state, today) { s, day -> overviewOf(s, day) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, overviewOf(repo.state.value, today.value))

    private fun overviewOf(s: ProgressState, day: Long): Overview =
        Stats.compute(repo.syllabus(s.settings.paper), s, day)

    /** The syllabus of the chosen paper. */
    fun syllabusFor(s: ProgressState): Syllabus = repo.syllabus(s.settings.paper)

    fun setPaper(code: String) = repo.setPaper(code)

    // A channel holds messages until the screen collects them, so a result that arrives
    // while the activity is being recreated (rotation, theme change) still gets shown.
    private val _messages = Channel<String>(Channel.BUFFERED)
    /** One-off messages for the user (shown as toasts). */
    val messages: Flow<String> = _messages.receiveAsFlow()

    init {
        // Roll "today" over at midnight even if the app stays open on screen.
        viewModelScope.launch {
            while (true) {
                val midnight = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault())
                delay(Duration.between(ZonedDateTime.now(), midnight).toMillis().coerceAtLeast(0) + 1_000)
                refreshToday()
            }
        }
    }

    /** Called on resume and at midnight so "today" is always the current date. */
    fun refreshToday() {
        today.value = LocalDate.now().toEpochDay()
    }

    /** The current day, read fresh so a change is never dated to yesterday. */
    private fun currentDay(): Long {
        refreshToday()
        return today.value
    }

    fun setSubtopicCovered(subtopicId: String, covered: Boolean) {
        val newlyTicked = covered && subtopicId !in repo.state.value.covered
        repo.setCovered(subtopicId, covered, currentDay())
        if (newlyTicked) playTickSound()
    }

    fun setTopicCovered(topic: Topic, covered: Boolean) {
        val s = repo.state.value
        val newlyTicked = covered && topic.subtopics.any { it.id !in s.covered }
        repo.setTopicCovered(topic, covered, currentDay())
        if (newlyTicked) playTickSound()
    }

    private fun playTickSound() {
        if (repo.state.value.settings.tickSound) sounds.playSubtopicDone()
    }

    fun setTickSound(on: Boolean) {
        repo.setTickSound(on)
        if (on) sounds.playSubtopicDone() // let the user hear what they turned on
    }

    fun toggleRevisedToday(topicId: String) = repo.toggleRevisedToday(topicId, currentDay())

    fun setWeak(topicId: String, weak: Boolean) = repo.setWeak(topicId, weak)

    fun setNote(topicId: String, note: String) = repo.setNote(topicId, note)

    fun setExamDate(day: Long?) = repo.setExamDate(day)

    fun setTargetDate(day: Long?) = repo.setTargetDate(day)

    fun setMarks(subjectId: String, marks: Double?) = repo.setWeight(subjectId, marks)

    // ---- Files ----

    fun fileOf(attachment: Attachment): File = repo.fileOf(attachment)

    fun uriOf(attachment: Attachment): Uri = repo.uriFor(repo.fileOf(attachment))

    fun newCameraFile(): File = repo.newCameraFile()

    fun uriFor(file: File): Uri = repo.uriFor(file)

    fun addFiles(topicId: String, uris: List<Uri>, kind: AttachmentKind) {
        viewModelScope.launch {
            val added = repo.importFiles(topicId, uris, kind)
            val failed = uris.size - added
            if (failed > 0) _messages.trySend("Couldn't add $failed file(s)")
        }
    }

    fun onPhotoTaken(topicId: String, photo: File, success: Boolean) {
        if (!success) {
            repo.discardCapture(photo)
            return
        }
        viewModelScope.launch {
            if (!repo.addCapturedPhoto(topicId, photo)) _messages.trySend("Photo wasn't saved")
        }
    }

    fun deleteAttachment(id: String) = repo.deleteAttachment(id)

    // ---- Backup ----

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            runCatching { repo.exportBackup(uri) }
                .onSuccess { _messages.trySend("Backup saved with $it file(s)") }
                .onFailure { _messages.trySend("Backup failed: ${it.message}") }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            runCatching { repo.importBackup(uri) }
                .onSuccess { _messages.trySend("Backup restored") }
                .onFailure { _messages.trySend("Restore failed: ${it.message}") }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as PrepApplication
                AppViewModel(app.repository, app.sounds)
            }
        }
    }
}
