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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

class AppViewModel(private val repo: PrepRepository) : ViewModel() {

    val syllabus: Syllabus = repo.syllabus
    val state: StateFlow<ProgressState> = repo.state

    private val today = MutableStateFlow(LocalDate.now().toEpochDay())

    val overview: StateFlow<Overview> = combine(repo.state, today) { s, day -> Stats.compute(syllabus, s, day) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Stats.compute(syllabus, repo.state.value, today.value))

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    /** One-off messages for the user (shown as toasts). */
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    /** Called on resume so "today" is right after midnight. */
    fun refreshToday() {
        today.value = LocalDate.now().toEpochDay()
    }

    fun setSubtopicCovered(subtopicId: String, covered: Boolean) =
        repo.setCovered(subtopicId, covered, today.value)

    fun setTopicCovered(topic: Topic, covered: Boolean) =
        repo.setTopicCovered(topic, covered, today.value)

    fun toggleRevisedToday(topicId: String) = repo.toggleRevisedToday(topicId, today.value)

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
            if (failed > 0) _messages.tryEmit("Couldn't add $failed file(s)")
        }
    }

    fun onPhotoTaken(topicId: String, photo: File, success: Boolean) {
        if (!success) {
            repo.discardCapture(photo)
            return
        }
        viewModelScope.launch {
            if (!repo.addCapturedPhoto(topicId, photo)) _messages.tryEmit("Photo wasn't saved")
        }
    }

    fun deleteAttachment(id: String) = repo.deleteAttachment(id)

    // ---- Backup ----

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            runCatching { repo.exportBackup(uri) }
                .onSuccess { _messages.tryEmit("Backup saved with $it file(s)") }
                .onFailure { _messages.tryEmit("Backup failed: ${it.message}") }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            runCatching { repo.importBackup(uri) }
                .onSuccess { _messages.tryEmit("Backup restored") }
                .onFailure { _messages.tryEmit("Restore failed: ${it.message}") }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                AppViewModel((this[APPLICATION_KEY] as PrepApplication).repository)
            }
        }
    }
}
