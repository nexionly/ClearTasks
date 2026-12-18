package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.widget.NotesWidgetUpdater
import com.example.widget.TasksWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class DataTransferManager(
    private val context: Context,
    private val database: ClearTasksDatabase
) {
    private val appContext = context.applicationContext
    private val taskDao = database.taskDao()
    private val noteDao = database.noteDao()
    private val attachmentDao = database.attachmentDao()

    fun buildSuggestedFileName(request: ExportRequest): String {
        val dateStamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val baseLabel = when {
            request.singleListName != null -> {
                val safe = request.singleListName
                    .replace(Regex("[^A-Za-z0-9_-]"), "_")
                    .replace(Regex("_+"), "_")
                    .trim('_')
                    .take(28)
                    .ifBlank { "List" }
                "ClearTasks-$safe-$dateStamp"
            }
            request.includeTasks && request.includeNotes -> "ClearTasks-Backup-$dateStamp"
            request.includeTasks -> "ClearTasks-Tasks-$dateStamp"
            else -> "ClearTasks-Notes-$dateStamp"
        }
        return "$baseLabel.${request.format.extension}"
    }

    suspend fun exportToUri(uri: Uri, request: ExportRequest): Result<ExportStats> =
        withContext(Dispatchers.IO) {
            runCatching {
                val built = buildPayload(request)
                appContext.contentResolver.openOutputStream(uri)?.use { stream ->
                    writeExport(stream, request.format, built.payload, built.attachmentFiles)
                } ?: error("Could not open destination file for writing")

                ExportStats(
                    fileName = resolveFileName(uri) ?: buildSuggestedFileName(request),
                    taskListCount = built.payload.taskLists.size,
                    taskCount = built.payload.totalTaskCount,
                    noteCount = built.payload.notes.size,
                    attachmentCount = if (request.format == ExportFormat.ZIP) built.attachmentFiles.size else 0
                )
            }
        }

    suspend fun exportToShareableFile(request: ExportRequest): Result<Pair<File, ExportStats>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val built = buildPayload(request)
                val exportsDir = File(appContext.cacheDir, EXPORTS_CACHE_DIR).apply {
                    if (!exists()) mkdirs()
                    // Remove older temporary share files to keep cache tidy
                    listFiles()?.forEach { it.delete() }
                }
                val fileName = buildSuggestedFileName(request)
                val outFile = File(exportsDir, fileName)
                outFile.outputStream().use { stream ->
                    writeExport(stream, request.format, built.payload, built.attachmentFiles)
                }
                val stats = ExportStats(
                    fileName = fileName,
                    taskListCount = built.payload.taskLists.size,
                    taskCount = built.payload.totalTaskCount,
                    noteCount = built.payload.notes.size,
                    attachmentCount = if (request.format == ExportFormat.ZIP) built.attachmentFiles.size else 0
                )
                outFile to stats
            }
        }

    fun launchShareIntent(activityContext: Context, file: File, mimeType: String, title: String): Boolean {
        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                activityContext,
                "${activityContext.packageName}.fileprovider",
                file
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, file.name)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            activityContext.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    suspend fun inspectImportUri(uri: Uri): Result<ParsedImportBundle> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = resolveFileName(uri) ?: "Imported"
            val fallbackListName = fileName.substringBeforeLast('.').ifBlank { "Imported List" }

            val rawBytes = appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Could not read selected file")

            if (rawBytes.isEmpty()) error("The selected file is empty")

            val isZip = rawBytes.size >= 4 &&
                rawBytes[0] == 0x50.toByte() &&
                rawBytes[1] == 0x4B.toByte() &&
                (rawBytes[2] == 0x03.toByte() || rawBytes[2] == 0x05.toByte())

            if (isZip || fileName.endsWith(".zip", ignoreCase = true)) {
                return@runCatching parseZipBundle(rawBytes, fileName)
            }

            val text = rawBytes.toString(Charsets.UTF_8).trimStart('\uFEFF')
            val lowerName = fileName.lowercase(Locale.US)
            val trimmedText = text.trimStart()

            val (format, payload) = when {
                lowerName.endsWith(".json") || trimmedText.startsWith("{") -> {
                    ExportFormat.JSON to DataTransferSerializer.parseJson(text)
                }
                lowerName.endsWith(".csv") -> {
                    ExportFormat.CSV to DataTransferSerializer.parseCsv(text, fallbackListName)
                }
                lowerName.endsWith(".md") || lowerName.endsWith(".markdown") || lowerName.endsWith(".txt") -> {
                    ExportFormat.MARKDOWN to DataTransferSerializer.parseMarkdown(text, fallbackListName)
                }
                else -> {
                    // Best-effort auto-detection
                    runCatching { ExportFormat.JSON to DataTransferSerializer.parseJson(text) }
                        .getOrElse {
                            val firstLine = text.lineSequence().firstOrNull().orEmpty()
                            if (firstLine.contains(",") && !firstLine.trimStart().startsWith("-")) {
                                ExportFormat.CSV to DataTransferSerializer.parseCsv(text, fallbackListName)
                            } else {
                                ExportFormat.MARKDOWN to DataTransferSerializer.parseMarkdown(text, fallbackListName)
                            }
                        }
                }
            }

            if (payload.taskLists.isEmpty() && payload.notes.isEmpty()) {
                error("No tasks or notes were found in this file")
            }

            ParsedImportBundle(
                sourceFileName = fileName,
                detectedFormat = format,
                payload = payload
            )
        }
    }

    suspend fun executeImport(
        bundle: ParsedImportBundle,
        strategy: ImportConflictStrategy,
        importTasks: Boolean,
        importNotes: Boolean
    ): Result<ImportSummary> = withContext(Dispatchers.IO) {
        val result = runCatching {
            var listsImported = 0
            var tasksImported = 0
            var notesImported = 0
            var attachmentsImported = 0
            var skippedDuplicates = 0

            if (importTasks && bundle.payload.taskLists.isNotEmpty()) {
                if (strategy == ImportConflictStrategy.REPLACE_EXISTING) {
                    val existingTaskAtts = attachmentDao.getAttachmentsByOwnerType(AttachmentOwnerType.TASK.name)
                    existingTaskAtts.forEach { AttachmentStorage.deleteFile(it.localPath) }
                    attachmentDao.deleteAttachmentsByOwnerType(AttachmentOwnerType.TASK.name)
                    taskDao.deleteAllTaskLists()
                }

                val existingLists = taskDao.getTaskListsSuspend().toMutableList()
                val existingTasksByList = taskDao.getAllTasksSuspend()
                    .groupBy { it.listId }
                    .mapValues { it.value.toMutableList() }
                    .toMutableMap()

                bundle.payload.taskLists.forEach { importedList ->
                    val targetListId = when (strategy) {
                        ImportConflictStrategy.MERGE_SKIP_DUPLICATES -> {
                            val match = existingLists.firstOrNull {
                                it.name.trim().equals(importedList.name.trim(), ignoreCase = true)
                            }
                            if (match != null) {
                                match.id
                            } else {
                                val newList = TaskListEntity(
                                    name = importedList.name.trim(),
                                    sortOrder = importedList.sortOrder,
                                    position = existingLists.size,
                                    createdAt = importedList.createdAt
                                )
                                val newId = taskDao.insertTaskList(newList)
                                existingLists.add(newList.copy(id = newId))
                                listsImported++
                                newId
                            }
                        }
                        ImportConflictStrategy.IMPORT_AS_NEW -> {
                            val uniqueName = makeUniqueListName(
                                importedList.name.trim(),
                                existingLists.map { it.name }
                            )
                            val newList = TaskListEntity(
                                name = uniqueName,
                                sortOrder = importedList.sortOrder,
                                position = existingLists.size,
                                createdAt = importedList.createdAt
                            )
                            val newId = taskDao.insertTaskList(newList)
                            existingLists.add(newList.copy(id = newId))
                            listsImported++
                            newId
                        }
                        ImportConflictStrategy.REPLACE_EXISTING -> {
                            val newList = TaskListEntity(
                                name = importedList.name.trim(),
                                sortOrder = importedList.sortOrder,
                                position = existingLists.size,
                                createdAt = importedList.createdAt
                            )
                            val newId = taskDao.insertTaskList(newList)
                            existingLists.add(newList.copy(id = newId))
                            listsImported++
                            newId
                        }
                    }

                    val existingTasksInTarget = existingTasksByList.getOrPut(targetListId) { mutableListOf() }
                    importedList.tasks.forEach { importedTask ->
                        val isDuplicate = strategy == ImportConflictStrategy.MERGE_SKIP_DUPLICATES &&
                            existingTasksInTarget.any { existing ->
                                existing.title.trim().equals(importedTask.title.trim(), ignoreCase = true) &&
                                    existing.details.trim() == importedTask.details.trim() &&
                                    existing.dueDateMillis == importedTask.dueDateMillis
                            }

                        if (isDuplicate) {
                            skippedDuplicates++
                        } else {
                            val entity = TaskEntity(
                                listId = targetListId,
                                title = importedTask.title.trim(),
                                details = importedTask.details.trim(),
                                isCompleted = importedTask.isCompleted,
                                isStarred = importedTask.isStarred,
                                dueDateMillis = importedTask.dueDateMillis,
                                position = existingTasksInTarget.size,
                                createdAt = importedTask.createdAt,
                                completedAt = importedTask.completedAt,
                                starredAt = importedTask.starredAt
                            )
                            val insertedTaskId = taskDao.insertTask(entity)
                            existingTasksInTarget.add(entity.copy(id = insertedTaskId))
                            tasksImported++

                            importedTask.attachments.forEach { att ->
                                val restored = restoreAttachment(
                                    bundle = bundle,
                                    att = att,
                                    ownerType = AttachmentOwnerType.TASK,
                                    ownerId = insertedTaskId
                                )
                                if (restored) attachmentsImported++
                            }
                        }
                    }
                }
            }

            if (importNotes && bundle.payload.notes.isNotEmpty()) {
                if (strategy == ImportConflictStrategy.REPLACE_EXISTING) {
                    val existingNoteAtts = attachmentDao.getAttachmentsByOwnerType(AttachmentOwnerType.NOTE.name)
                    existingNoteAtts.forEach { AttachmentStorage.deleteFile(it.localPath) }
                    attachmentDao.deleteAttachmentsByOwnerType(AttachmentOwnerType.NOTE.name)
                    noteDao.deleteAllNotes()
                }

                val existingNotes = noteDao.getAllNotesSuspend().toMutableList()
                val existingChecklistByNote = noteDao.getAllChecklistItemsSuspend().groupBy { it.noteId }

                bundle.payload.notes.forEach { importedNote ->
                    val importedChecklistFingerprint = importedNote.checklistItems.joinToString("|") {
                        "${it.isChecked}:${it.text.trim()}"
                    }
                    val isDuplicate = strategy == ImportConflictStrategy.MERGE_SKIP_DUPLICATES &&
                        existingNotes.any { existing ->
                            val existingChecklist = existingChecklistByNote[existing.id]
                                .orEmpty()
                                .joinToString("|") { "${it.isChecked}:${it.text.trim()}" }
                            existing.title.trim().equals(importedNote.title.trim(), ignoreCase = true) &&
                                existing.content.trim() == importedNote.content.trim() &&
                                existing.isChecklist == importedNote.isChecklist &&
                                existingChecklist == importedChecklistFingerprint
                        }

                    if (isDuplicate) {
                        skippedDuplicates++
                    } else {
                        val validColor = if (NoteColor.entries.any { it.name == importedNote.colorKey }) {
                            importedNote.colorKey
                        } else {
                            NoteColor.DEFAULT.name
                        }
                        val noteEntity = NoteEntity(
                            title = importedNote.title.trim(),
                            content = importedNote.content.trim(),
                            isChecklist = importedNote.isChecklist,
                            colorKey = validColor,
                            isPinned = importedNote.isPinned,
                            isArchived = importedNote.isArchived,
                            createdAt = importedNote.createdAt,
                            updatedAt = importedNote.updatedAt
                        )
                        val insertedNoteId = noteDao.insertNote(noteEntity)
                        existingNotes.add(noteEntity.copy(id = insertedNoteId))
                        notesImported++

                        if (importedNote.checklistItems.isNotEmpty()) {
                            noteDao.insertChecklistItems(
                                importedNote.checklistItems.mapIndexed { idx, item ->
                                    NoteChecklistItemEntity(
                                        noteId = insertedNoteId,
                                        text = item.text.trim(),
                                        isChecked = item.isChecked,
                                        position = idx
                                    )
                                }
                            )
                        }

                        importedNote.attachments.forEach { att ->
                            val restored = restoreAttachment(
                                bundle = bundle,
                                att = att,
                                ownerType = AttachmentOwnerType.NOTE,
                                ownerId = insertedNoteId
                            )
                            if (restored) attachmentsImported++
                        }
                    }
                }
            }

            if (taskDao.getTaskListCount() == 0) {
                taskDao.insertTaskList(TaskListEntity(name = "My Tasks", position = 0))
            }

            TasksWidgetUpdater.notifyAllWidgets(appContext)
            NotesWidgetUpdater.notifyAllWidgets(appContext)

            ImportSummary(
                listsImported = listsImported,
                tasksImported = tasksImported,
                notesImported = notesImported,
                attachmentsImported = attachmentsImported,
                skippedDuplicates = skippedDuplicates
            )
        }
        cleanupBundle(bundle)
        result
    }

    fun cleanupBundle(bundle: ParsedImportBundle?) {
        runCatching {
            bundle?.tempDirectory?.deleteRecursively()
        }
    }

    private suspend fun restoreAttachment(
        bundle: ParsedImportBundle,
        att: ExportedAttachment,
        ownerType: AttachmentOwnerType,
        ownerId: Long
    ): Boolean {
        val extractedFile = bundle.extractedAttachmentFiles[att.archiveEntryName] ?: return false
        val saved = AttachmentStorage.importLocalFile(
            context = appContext,
            sourceFile = extractedFile,
            displayName = att.displayName,
            mimeType = att.mimeType,
            isImage = att.isImage
        ) ?: return false

        attachmentDao.insertAttachment(
            AttachmentEntity(
                ownerType = ownerType.name,
                ownerId = ownerId,
                displayName = saved.displayName,
                mimeType = saved.mimeType,
                localPath = saved.localPath,
                sizeBytes = saved.sizeBytes,
                isImage = saved.isImage,
                createdAt = att.createdAt
            )
        )
        return true
    }

    private data class BuiltExport(
        val payload: ClearTasksBackupPayload,
        val attachmentFiles: Map<String, File>
    )

    private suspend fun buildPayload(request: ExportRequest): BuiltExport {
        val includeAttachments = request.format == ExportFormat.ZIP
        val allAttachments = if (includeAttachments) attachmentDao.getAllAttachmentsSuspend() else emptyList()
        val taskAttachmentsMap = allAttachments
            .filter { it.ownerType == AttachmentOwnerType.TASK.name }
            .groupBy { it.ownerId }
        val noteAttachmentsMap = allAttachments
            .filter { it.ownerType == AttachmentOwnerType.NOTE.name }
            .groupBy { it.ownerId }

        val attachmentFiles = linkedMapOf<String, File>()

        fun registerAttachments(entities: List<AttachmentEntity>, prefix: String): List<ExportedAttachment> {
            if (!includeAttachments) return emptyList()
            return entities.mapIndexedNotNull { idx, att ->
                val file = File(att.localPath)
                if (!file.exists()) return@mapIndexedNotNull null
                val safeName = att.displayName
                    .replace(Regex("[^A-Za-z0-9._-]"), "_")
                    .take(48)
                    .ifBlank { "file" }
                val entryName = "attachments/${prefix}_${att.id}_${idx}_$safeName"
                attachmentFiles[entryName] = file
                ExportedAttachment(
                    archiveEntryName = entryName,
                    displayName = att.displayName,
                    mimeType = att.mimeType,
                    sizeBytes = att.sizeBytes,
                    isImage = att.isImage,
                    createdAt = att.createdAt
                )
            }
        }

        val exportedLists = if (request.includeTasks) {
            val lists = taskDao.getTaskListsSuspend().let { all ->
                if (request.singleListId != null) all.filter { it.id == request.singleListId } else all
            }
            val tasksByList = taskDao.getAllTasksSuspend().groupBy { it.listId }
            lists.map { list ->
                val tasks = tasksByList[list.id].orEmpty().map { task ->
                    ExportedTask(
                        title = task.title,
                        details = task.details,
                        isCompleted = task.isCompleted,
                        isStarred = task.isStarred,
                        dueDateMillis = task.dueDateMillis,
                        position = task.position,
                        createdAt = task.createdAt,
                        completedAt = task.completedAt,
                        starredAt = task.starredAt,
                        attachments = registerAttachments(taskAttachmentsMap[task.id].orEmpty(), "task_${task.id}")
                    )
                }
                ExportedTaskList(
                    name = list.name,
                    sortOrder = list.sortOrder,
                    position = list.position,
                    createdAt = list.createdAt,
                    tasks = tasks
                )
            }
        } else {
            emptyList()
        }

        val exportedNotes = if (request.includeNotes && request.singleListId == null) {
            val notes = noteDao.getAllNotesSuspend()
            val checklistByNote = noteDao.getAllChecklistItemsSuspend().groupBy { it.noteId }
            notes.map { note ->
                ExportedNote(
                    title = note.title,
                    content = note.content,
                    isChecklist = note.isChecklist,
                    colorKey = note.colorKey,
                    isPinned = note.isPinned,
                    isArchived = note.isArchived,
                    createdAt = note.createdAt,
                    updatedAt = note.updatedAt,
                    checklistItems = checklistByNote[note.id].orEmpty().map { item ->
                        ExportedChecklistItem(
                            text = item.text,
                            isChecked = item.isChecked,
                            position = item.position
                        )
                    },
                    attachments = registerAttachments(noteAttachmentsMap[note.id].orEmpty(), "note_${note.id}")
                )
            }
        } else {
            emptyList()
        }

        return BuiltExport(
            payload = ClearTasksBackupPayload(
                schemaVersion = 1,
                exportedAt = System.currentTimeMillis(),
                taskLists = exportedLists,
                notes = exportedNotes
            ),
            attachmentFiles = attachmentFiles
        )
    }

    private fun writeExport(
        outputStream: OutputStream,
        format: ExportFormat,
        payload: ClearTasksBackupPayload,
        attachmentFiles: Map<String, File>
    ) {
        when (format) {
            ExportFormat.JSON -> {
                outputStream.write(DataTransferSerializer.toJsonString(payload).toByteArray(Charsets.UTF_8))
            }
            ExportFormat.MARKDOWN -> {
                outputStream.write(DataTransferSerializer.toMarkdown(payload).toByteArray(Charsets.UTF_8))
            }
            ExportFormat.CSV -> {
                outputStream.write(DataTransferSerializer.toCsv(payload).toByteArray(Charsets.UTF_8))
            }
            ExportFormat.ZIP -> {
                ZipOutputStream(BufferedOutputStream(outputStream)).use { zip ->
                    zip.putNextEntry(ZipEntry(BACKUP_JSON_ENTRY))
                    zip.write(DataTransferSerializer.toJsonString(payload).toByteArray(Charsets.UTF_8))
                    zip.closeEntry()

                    attachmentFiles.forEach { (entryName, file) ->
                        if (file.exists()) {
                            zip.putNextEntry(ZipEntry(entryName))
                            file.inputStream().use { input ->
                                input.copyTo(zip)
                            }
                            zip.closeEntry()
                        }
                    }
                }
            }
        }
    }

    private fun parseZipBundle(rawBytes: ByteArray, fileName: String): ParsedImportBundle {
        val tempDir = File(appContext.cacheDir, "import_tmp_${UUID.randomUUID()}").apply { mkdirs() }
        val canonicalRoot = tempDir.canonicalPath
        var backupJsonText: String? = null
        val extractedAttachments = linkedMapOf<String, File>()

        try {
            ZipInputStream(BufferedInputStream(rawBytes.inputStream())).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    val normalizedName = entry.name.replace('\\', '/').trimStart('/')
                    if (!entry.isDirectory && normalizedName.isNotBlank() && !normalizedName.contains("..")) {
                        when {
                            normalizedName == BACKUP_JSON_ENTRY ||
                                (backupJsonText == null && normalizedName.endsWith(".json", ignoreCase = true) && !normalizedName.contains('/')) -> {
                                backupJsonText = zip.readBytes().toString(Charsets.UTF_8)
                            }
                            normalizedName.startsWith("attachments/") -> {
                                val safeLocalName = normalizedName.substringAfter("attachments/")
                                    .replace(Regex("[^A-Za-z0-9._-]"), "_")
                                    .ifBlank { "att_${extractedAttachments.size}" }
                                val outFile = File(tempDir, safeLocalName)
                                // Guard against Zip Slip path traversal
                                if (outFile.canonicalPath.startsWith(canonicalRoot + File.separator)) {
                                    outFile.outputStream().use { out ->
                                        zip.copyTo(out)
                                    }
                                    extractedAttachments[normalizedName] = outFile
                                }
                            }
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }

            val json = backupJsonText ?: error("No backup.json found inside ZIP archive")
            val payload = DataTransferSerializer.parseJson(json)
            if (payload.taskLists.isEmpty() && payload.notes.isEmpty()) {
                error("No tasks or notes were found in this backup")
            }

            return ParsedImportBundle(
                sourceFileName = fileName,
                detectedFormat = ExportFormat.ZIP,
                payload = payload,
                extractedAttachmentFiles = extractedAttachments,
                tempDirectory = tempDir
            )
        } catch (e: Exception) {
            tempDir.deleteRecursively()
            throw e
        }
    }

    private fun makeUniqueListName(baseName: String, existingNames: List<String>): String {
        val cleaned = baseName.ifBlank { "Imported List" }
        val lowerExisting = existingNames.map { it.trim().lowercase(Locale.US) }.toSet()
        if (cleaned.lowercase(Locale.US) !in lowerExisting) return cleaned

        val importedCandidate = "$cleaned (Imported)"
        if (importedCandidate.lowercase(Locale.US) !in lowerExisting) return importedCandidate

        var index = 2
        while (true) {
            val candidate = "$cleaned (Imported $index)"
            if (candidate.lowercase(Locale.US) !in lowerExisting) return candidate
            index++
        }
    }

    private fun resolveFileName(uri: Uri): String? {
        appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    companion object {
        private const val BACKUP_JSON_ENTRY = "backup.json"
        private const val EXPORTS_CACHE_DIR = "exports"
    }
}
