package com.example.data

import android.content.Context
import android.net.Uri
import com.example.widget.NotesWidgetUpdater
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class NoteRepository(
    private val context: Context,
    private val noteDao: NoteDao,
    private val attachmentDao: AttachmentDao
) {
    val allNotesWithDetails: Flow<List<NoteWithDetails>> = combine(
        noteDao.observeAllNotes(),
        noteDao.observeAllChecklistItems(),
        attachmentDao.observeAllAttachments()
    ) { notes, checklistItems, attachments ->
        val itemsByNote = checklistItems.groupBy { it.noteId }
        val attachmentsByNote = attachments
            .filter { it.ownerType == AttachmentOwnerType.NOTE.name }
            .groupBy { it.ownerId }

        notes.map { note ->
            NoteWithDetails(
                note = note,
                checklistItems = itemsByNote[note.id].orEmpty(),
                attachments = attachmentsByNote[note.id].orEmpty()
            )
        }
    }

    val allTaskAttachments: Flow<Map<Long, List<AttachmentEntity>>> = combine(
        attachmentDao.observeAllAttachments(),
        noteDao.observeAllNotes()
    ) { attachments, _ ->
        attachments
            .filter { it.ownerType == AttachmentOwnerType.TASK.name }
            .groupBy { it.ownerId }
    }

    fun observeTaskAttachments(taskId: Long): Flow<List<AttachmentEntity>> =
        attachmentDao.observeAttachmentsForOwner(AttachmentOwnerType.TASK.name, taskId)

    suspend fun createNote(
        title: String = "",
        content: String = "",
        isChecklist: Boolean = false,
        color: NoteColor = NoteColor.DEFAULT,
        isPinned: Boolean = false
    ): Long {
        val now = System.currentTimeMillis()
        val id = noteDao.insertNote(
            NoteEntity(
                title = title.trim(),
                content = content.trim(),
                isChecklist = isChecklist,
                colorKey = color.name,
                isPinned = isPinned,
                isArchived = false,
                createdAt = now,
                updatedAt = now
            )
        )
        NotesWidgetUpdater.notifyAllWidgets(context)
        return id
    }

    suspend fun saveNote(
        note: NoteEntity,
        checklistItems: List<NoteChecklistItemEntity>
    ) {
        val updated = note.copy(
            title = note.title.trim(),
            content = note.content.trim(),
            updatedAt = System.currentTimeMillis()
        )
        noteDao.updateNote(updated)
        noteDao.deleteChecklistItemsForNote(note.id)
        if (updated.isChecklist && checklistItems.isNotEmpty()) {
            val cleaned = checklistItems.mapIndexedNotNull { idx, item ->
                val text = item.text.trim()
                if (text.isEmpty()) null
                else NoteChecklistItemEntity(
                    noteId = note.id,
                    text = text,
                    isChecked = item.isChecked,
                    position = idx
                )
            }
            if (cleaned.isNotEmpty()) {
                noteDao.insertChecklistItems(cleaned)
            }
        }
        NotesWidgetUpdater.notifyAllWidgets(context)
    }

    suspend fun toggleNotePinned(noteId: Long, pinned: Boolean) {
        noteDao.setNotePinned(noteId, pinned, System.currentTimeMillis())
        NotesWidgetUpdater.notifyAllWidgets(context)
    }

    suspend fun setNoteArchived(noteId: Long, archived: Boolean) {
        noteDao.setNoteArchived(noteId, archived, System.currentTimeMillis())
        NotesWidgetUpdater.notifyAllWidgets(context)
    }

    suspend fun toggleChecklistItem(itemId: Long, checked: Boolean) {
        noteDao.setChecklistItemChecked(itemId, checked)
        NotesWidgetUpdater.notifyAllWidgets(context)
    }

    suspend fun deleteNote(noteId: Long) {
        val attachments = attachmentDao.getAttachmentsForOwner(AttachmentOwnerType.NOTE.name, noteId)
        attachments.forEach { AttachmentStorage.deleteFile(it.localPath) }
        attachmentDao.deleteAttachmentsForOwner(AttachmentOwnerType.NOTE.name, noteId)
        noteDao.deleteNoteById(noteId)
        NotesWidgetUpdater.notifyAllWidgets(context)
    }

    suspend fun restoreNote(details: NoteWithDetails) {
        val newNoteId = noteDao.insertNote(
            details.note.copy(
                id = 0L,
                updatedAt = System.currentTimeMillis()
            )
        )
        if (details.checklistItems.isNotEmpty()) {
            noteDao.insertChecklistItems(
                details.checklistItems.mapIndexed { idx, item ->
                    item.copy(id = 0L, noteId = newNoteId, position = idx)
                }
            )
        }
        NotesWidgetUpdater.notifyAllWidgets(context)
    }

    suspend fun addAttachment(
        ownerType: AttachmentOwnerType,
        ownerId: Long,
        uri: Uri
    ): AttachmentEntity? {
        val saved = AttachmentStorage.importUri(context, uri) ?: return null
        val entity = AttachmentEntity(
            ownerType = ownerType.name,
            ownerId = ownerId,
            displayName = saved.displayName,
            mimeType = saved.mimeType,
            localPath = saved.localPath,
            sizeBytes = saved.sizeBytes,
            isImage = saved.isImage
        )
        val id = attachmentDao.insertAttachment(entity)
        if (ownerType == AttachmentOwnerType.NOTE) {
            NotesWidgetUpdater.notifyAllWidgets(context)
        }
        return entity.copy(id = id)
    }

    suspend fun removeAttachment(attachment: AttachmentEntity) {
        AttachmentStorage.deleteFile(attachment.localPath)
        attachmentDao.deleteAttachmentById(attachment.id)
        if (attachment.ownerType == AttachmentOwnerType.NOTE.name) {
            NotesWidgetUpdater.notifyAllWidgets(context)
        }
    }

    suspend fun deleteAttachmentsForTask(taskId: Long) {
        val attachments = attachmentDao.getAttachmentsForOwner(AttachmentOwnerType.TASK.name, taskId)
        attachments.forEach { AttachmentStorage.deleteFile(it.localPath) }
        attachmentDao.deleteAttachmentsForOwner(AttachmentOwnerType.TASK.name, taskId)
    }
}
