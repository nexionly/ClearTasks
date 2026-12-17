package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class NoteColor {
    DEFAULT,
    SAGE,
    SAND,
    APRICOT,
    MIST,
    LAVENDER
}

enum class AttachmentOwnerType {
    TASK,
    NOTE
}

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String = "",
    val content: String = "",
    val isChecklist: Boolean = false,
    val colorKey: String = NoteColor.DEFAULT.name,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val noteColor: NoteColor
        get() = NoteColor.entries.firstOrNull { it.name == colorKey } ?: NoteColor.DEFAULT
}

@Entity(
    tableName = "note_checklist_items",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["noteId"])]
)
data class NoteChecklistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val noteId: Long,
    val text: String,
    val isChecked: Boolean = false,
    val position: Int = 0
)

@Entity(
    tableName = "attachments",
    indices = [Index(value = ["ownerType", "ownerId"])]
)
data class AttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val ownerType: String,
    val ownerId: Long,
    val displayName: String,
    val mimeType: String,
    val localPath: String,
    val sizeBytes: Long = 0L,
    val isImage: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class NoteWithDetails(
    val note: NoteEntity,
    val checklistItems: List<NoteChecklistItemEntity> = emptyList(),
    val attachments: List<AttachmentEntity> = emptyList()
)
