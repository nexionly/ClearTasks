package com.example.data

import java.io.File

enum class ExportFormat(
    val extension: String,
    val mimeType: String
) {
    ZIP("zip", "application/zip"),
    JSON("json", "application/json"),
    MARKDOWN("md", "text/markdown"),
    CSV("csv", "text/csv")
}

enum class ImportConflictStrategy {
    MERGE_SKIP_DUPLICATES,
    IMPORT_AS_NEW,
    REPLACE_EXISTING
}

data class ExportRequest(
    val format: ExportFormat,
    val includeTasks: Boolean,
    val includeNotes: Boolean,
    val singleListId: Long? = null,
    val singleListName: String? = null
)

data class ExportStats(
    val fileName: String,
    val taskListCount: Int,
    val taskCount: Int,
    val noteCount: Int,
    val attachmentCount: Int
)

data class ExportedAttachment(
    val archiveEntryName: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val isImage: Boolean,
    val createdAt: Long
)

data class ExportedTask(
    val title: String,
    val details: String = "",
    val isCompleted: Boolean = false,
    val isStarred: Boolean = false,
    val dueDateMillis: Long? = null,
    val position: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val starredAt: Long? = null,
    val attachments: List<ExportedAttachment> = emptyList()
)

data class ExportedTaskList(
    val name: String,
    val sortOrder: String = TaskSortOrder.MY_ORDER.name,
    val position: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val tasks: List<ExportedTask> = emptyList()
)

data class ExportedChecklistItem(
    val text: String,
    val isChecked: Boolean = false,
    val position: Int = 0
)

data class ExportedNote(
    val title: String = "",
    val content: String = "",
    val isChecklist: Boolean = false,
    val colorKey: String = NoteColor.DEFAULT.name,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val checklistItems: List<ExportedChecklistItem> = emptyList(),
    val attachments: List<ExportedAttachment> = emptyList()
)

data class ClearTasksBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val taskLists: List<ExportedTaskList> = emptyList(),
    val notes: List<ExportedNote> = emptyList()
) {
    val totalTaskCount: Int get() = taskLists.sumOf { it.tasks.size }
    val totalAttachmentCount: Int
        get() = taskLists.sumOf { list -> list.tasks.sumOf { it.attachments.size } } +
            notes.sumOf { it.attachments.size }
}

data class ParsedImportBundle(
    val sourceFileName: String,
    val detectedFormat: ExportFormat,
    val payload: ClearTasksBackupPayload,
    val extractedAttachmentFiles: Map<String, File> = emptyMap(),
    val tempDirectory: File? = null
) {
    val taskListCount: Int get() = payload.taskLists.size
    val taskCount: Int get() = payload.totalTaskCount
    val noteCount: Int get() = payload.notes.size
    val attachmentCount: Int get() = extractedAttachmentFiles.size
    val hasTasks: Boolean get() = payload.taskLists.isNotEmpty()
    val hasNotes: Boolean get() = payload.notes.isNotEmpty()
}

data class ImportSummary(
    val listsImported: Int,
    val tasksImported: Int,
    val notesImported: Int,
    val attachmentsImported: Int,
    val skippedDuplicates: Int
)
