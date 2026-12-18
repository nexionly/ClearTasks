package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AttachmentEntity
import com.example.data.AttachmentOwnerType
import com.example.data.NoteChecklistItemEntity
import com.example.data.NoteEntity
import com.example.data.NoteRepository
import com.example.data.NoteWithDetails
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface NoteSnackbarMessage {
    data class NoteArchived(val noteId: Long) : NoteSnackbarMessage
    data class NoteDeleted(val details: NoteWithDetails) : NoteSnackbarMessage
    data object AttachmentOpenError : NoteSnackbarMessage
}

data class NotesUiState(
    val allNotes: List<NoteWithDetails> = emptyList(),
    val pinnedNotes: List<NoteWithDetails> = emptyList(),
    val otherNotes: List<NoteWithDetails> = emptyList(),
    val archivedNotes: List<NoteWithDetails> = emptyList(),
    val showArchived: Boolean = false,
    val editingNote: NoteWithDetails? = null
)

class NotesViewModel(
    private val repository: NoteRepository
) : ViewModel() {

    private val _showArchived = MutableStateFlow(false)
    private val _editingNoteId = MutableStateFlow<Long?>(null)
    private val _openNotesWorkspacePending = MutableStateFlow(false)
    val openNotesWorkspacePending: StateFlow<Boolean> = _openNotesWorkspacePending.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<NoteSnackbarMessage>(extraBufferCapacity = 4)
    val snackbarMessages: SharedFlow<NoteSnackbarMessage> = _snackbarMessages.asSharedFlow()

    val taskAttachments: StateFlow<Map<Long, List<AttachmentEntity>>> = repository.allTaskAttachments
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyMap()
        )

    val uiState: StateFlow<NotesUiState> = combine(
        repository.allNotesWithDetails,
        _showArchived,
        _editingNoteId
    ) { all, showArchived, editingId ->
        val active = all.filter { !it.note.isArchived }
        val archived = all.filter { it.note.isArchived }
        val pinned = active.filter { it.note.isPinned }
        val others = active.filter { !it.note.isPinned }
        val editing = editingId?.let { id -> all.firstOrNull { it.note.id == id } }

        NotesUiState(
            allNotes = all,
            pinnedNotes = pinned,
            otherNotes = others,
            archivedNotes = archived,
            showArchived = showArchived,
            editingNote = editing
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = NotesUiState()
    )

    fun setShowArchived(show: Boolean) {
        _showArchived.value = show
    }

    fun createAndOpenNote(isChecklist: Boolean) {
        viewModelScope.launch {
            val id = repository.createNote(isChecklist = isChecklist)
            _editingNoteId.value = id
        }
    }

    fun openNote(noteId: Long) {
        _editingNoteId.value = noteId
    }

    fun closeNoteEditor() {
        _editingNoteId.value = null
    }

    fun consumeOpenNotesWorkspace() {
        _openNotesWorkspacePending.value = false
    }

    fun handleWidgetLaunch(
        openNotesWorkspace: Boolean,
        createNote: Boolean,
        noteId: Long?
    ) {
        if (openNotesWorkspace || createNote || noteId != null) {
            _openNotesWorkspacePending.value = true
            _showArchived.value = false
        }
        when {
            createNote -> createAndOpenNote(isChecklist = false)
            noteId != null -> openNote(noteId)
            openNotesWorkspace -> _editingNoteId.value = null
        }
    }

    fun saveAndCloseNote(
        note: NoteEntity,
        checklistItems: List<NoteChecklistItemEntity>,
        hasAttachments: Boolean
    ) {
        _editingNoteId.value = null
        viewModelScope.launch {
            val hasChecklistText = note.isChecklist && checklistItems.any { it.text.isNotBlank() }
            val isEmpty = note.title.isBlank() &&
                note.content.isBlank() &&
                !hasChecklistText &&
                !hasAttachments

            if (isEmpty) {
                repository.deleteNote(note.id)
            } else {
                repository.saveNote(note, checklistItems)
            }
        }
    }

    fun saveNoteDraft(
        note: NoteEntity,
        checklistItems: List<NoteChecklistItemEntity>
    ) {
        viewModelScope.launch {
            repository.saveNote(note, checklistItems)
        }
    }

    fun toggleNotePinned(noteId: Long, pinned: Boolean) {
        viewModelScope.launch {
            repository.toggleNotePinned(noteId, pinned)
        }
    }

    fun toggleNoteArchived(noteId: Long, archived: Boolean) {
        if (_editingNoteId.value == noteId) {
            _editingNoteId.value = null
        }
        viewModelScope.launch {
            repository.setNoteArchived(noteId, archived)
            if (archived) {
                _snackbarMessages.tryEmit(NoteSnackbarMessage.NoteArchived(noteId))
            }
        }
    }

    fun undoArchive(noteId: Long) {
        viewModelScope.launch {
            repository.setNoteArchived(noteId, false)
        }
    }

    fun deleteNote(details: NoteWithDetails) {
        if (_editingNoteId.value == details.note.id) {
            _editingNoteId.value = null
        }
        viewModelScope.launch {
            repository.deleteNote(details.note.id)
            _snackbarMessages.tryEmit(NoteSnackbarMessage.NoteDeleted(details))
        }
    }

    fun restoreDeletedNote(details: NoteWithDetails) {
        viewModelScope.launch {
            repository.restoreNote(details)
        }
    }

    fun toggleChecklistItem(itemId: Long, checked: Boolean) {
        viewModelScope.launch {
            repository.toggleChecklistItem(itemId, checked)
        }
    }

    fun addNoteAttachment(noteId: Long, uri: Uri) {
        viewModelScope.launch {
            repository.addAttachment(AttachmentOwnerType.NOTE, noteId, uri)
        }
    }

    fun addTaskAttachment(taskId: Long, uri: Uri) {
        viewModelScope.launch {
            repository.addAttachment(AttachmentOwnerType.TASK, taskId, uri)
        }
    }

    fun removeAttachment(attachment: AttachmentEntity) {
        viewModelScope.launch {
            repository.removeAttachment(attachment)
        }
    }

    fun deleteAttachmentsForTask(taskId: Long) {
        viewModelScope.launch {
            repository.deleteAttachmentsForTask(taskId)
        }
    }

    fun notifyAttachmentOpenFailed() {
        _snackbarMessages.tryEmit(NoteSnackbarMessage.AttachmentOpenError)
    }

    class Factory(private val repository: NoteRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NotesViewModel(repository) as T
        }
    }
}
