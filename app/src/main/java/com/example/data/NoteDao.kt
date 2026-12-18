package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY isPinned DESC, updatedAt DESC")
    fun observeAllNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes ORDER BY isPinned DESC, updatedAt DESC")
    suspend fun getAllNotesSuspend(): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE isArchived = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun getActiveNotesBlocking(): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE isArchived = 0 AND isPinned = 1 ORDER BY updatedAt DESC")
    fun getPinnedNotesBlocking(): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE id = :noteId LIMIT 1")
    suspend fun getNoteById(noteId: Long): NoteEntity?

    @Query("SELECT * FROM notes WHERE id = :noteId LIMIT 1")
    fun getNoteByIdBlocking(noteId: Long): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :noteId")
    suspend fun deleteNoteById(noteId: Long)

    @Query("DELETE FROM notes")
    suspend fun deleteAllNotes()

    @Query("UPDATE notes SET isPinned = :pinned, updatedAt = :updatedAt WHERE id = :noteId")
    suspend fun setNotePinned(noteId: Long, pinned: Boolean, updatedAt: Long)

    @Query("UPDATE notes SET isArchived = :archived, isPinned = CASE WHEN :archived = 1 THEN 0 ELSE isPinned END, updatedAt = :updatedAt WHERE id = :noteId")
    suspend fun setNoteArchived(noteId: Long, archived: Boolean, updatedAt: Long)

    @Query("SELECT * FROM note_checklist_items ORDER BY position ASC, id ASC")
    fun observeAllChecklistItems(): Flow<List<NoteChecklistItemEntity>>

    @Query("SELECT * FROM note_checklist_items ORDER BY position ASC, id ASC")
    suspend fun getAllChecklistItemsSuspend(): List<NoteChecklistItemEntity>

    @Query("SELECT * FROM note_checklist_items ORDER BY position ASC, id ASC")
    fun getAllChecklistItemsBlocking(): List<NoteChecklistItemEntity>

    @Query("SELECT * FROM note_checklist_items WHERE noteId = :noteId ORDER BY position ASC, id ASC")
    suspend fun getChecklistItemsForNote(noteId: Long): List<NoteChecklistItemEntity>

    @Query("SELECT * FROM note_checklist_items WHERE noteId = :noteId ORDER BY position ASC, id ASC")
    fun getChecklistItemsForNoteBlocking(noteId: Long): List<NoteChecklistItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecklistItem(item: NoteChecklistItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecklistItems(items: List<NoteChecklistItemEntity>)

    @Update
    suspend fun updateChecklistItem(item: NoteChecklistItemEntity)

    @Query("DELETE FROM note_checklist_items WHERE id = :itemId")
    suspend fun deleteChecklistItemById(itemId: Long)

    @Query("DELETE FROM note_checklist_items WHERE noteId = :noteId")
    suspend fun deleteChecklistItemsForNote(noteId: Long)

    @Query("UPDATE note_checklist_items SET isChecked = :checked WHERE id = :itemId")
    suspend fun setChecklistItemChecked(itemId: Long, checked: Boolean)
}

@Dao
interface AttachmentDao {
    @Query("SELECT * FROM attachments ORDER BY createdAt DESC")
    fun observeAllAttachments(): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments ORDER BY createdAt DESC")
    suspend fun getAllAttachmentsSuspend(): List<AttachmentEntity>

    @Query("SELECT * FROM attachments WHERE ownerType = :ownerType")
    suspend fun getAttachmentsByOwnerType(ownerType: String): List<AttachmentEntity>

    @Query("SELECT * FROM attachments WHERE ownerType = 'NOTE'")
    fun getNoteAttachmentsBlocking(): List<AttachmentEntity>

    @Query("SELECT * FROM attachments WHERE ownerType = :ownerType AND ownerId = :ownerId ORDER BY createdAt DESC")
    fun observeAttachmentsForOwner(ownerType: String, ownerId: Long): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments WHERE ownerType = :ownerType AND ownerId = :ownerId")
    suspend fun getAttachmentsForOwner(ownerType: String, ownerId: Long): List<AttachmentEntity>

    @Query("SELECT * FROM attachments WHERE ownerType = :ownerType AND ownerId = :ownerId")
    fun getAttachmentsForOwnerBlocking(ownerType: String, ownerId: Long): List<AttachmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachment(attachment: AttachmentEntity): Long

    @Query("DELETE FROM attachments WHERE id = :attachmentId")
    suspend fun deleteAttachmentById(attachmentId: Long)

    @Query("DELETE FROM attachments WHERE ownerType = :ownerType AND ownerId = :ownerId")
    suspend fun deleteAttachmentsForOwner(ownerType: String, ownerId: Long)

    @Query("DELETE FROM attachments WHERE ownerType = :ownerType")
    suspend fun deleteAttachmentsByOwnerType(ownerType: String)
}
