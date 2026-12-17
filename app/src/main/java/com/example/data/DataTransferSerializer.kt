package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DataTransferSerializer {

    private const val APP_IDENTIFIER = "ClearTasks"
    private const val CURRENT_SCHEMA_VERSION = 1

    fun toJsonString(payload: ClearTasksBackupPayload): String {
        val root = JSONObject().apply {
            put("app", APP_IDENTIFIER)
            put("schemaVersion", payload.schemaVersion)
            put("exportedAt", payload.exportedAt)

            val listsArray = JSONArray()
            payload.taskLists.forEach { list ->
                val tasksArray = JSONArray()
                list.tasks.forEach { task ->
                    tasksArray.put(
                        JSONObject().apply {
                            put("title", task.title)
                            put("details", task.details)
                            put("isCompleted", task.isCompleted)
                            put("isStarred", task.isStarred)
                            if (task.dueDateMillis != null) put("dueDateMillis", task.dueDateMillis)
                            put("position", task.position)
                            put("createdAt", task.createdAt)
                            if (task.completedAt != null) put("completedAt", task.completedAt)
                            if (task.starredAt != null) put("starredAt", task.starredAt)
                            if (task.attachments.isNotEmpty()) {
                                put("attachments", serializeAttachments(task.attachments))
                            }
                        }
                    )
                }
                listsArray.put(
                    JSONObject().apply {
                        put("name", list.name)
                        put("sortOrder", list.sortOrder)
                        put("position", list.position)
                        put("createdAt", list.createdAt)
                        put("tasks", tasksArray)
                    }
                )
            }
            put("taskLists", listsArray)

            val notesArray = JSONArray()
            payload.notes.forEach { note ->
                val checklistArray = JSONArray()
                note.checklistItems.forEach { item ->
                    checklistArray.put(
                        JSONObject().apply {
                            put("text", item.text)
                            put("isChecked", item.isChecked)
                            put("position", item.position)
                        }
                    )
                }
                notesArray.put(
                    JSONObject().apply {
                        put("title", note.title)
                        put("content", note.content)
                        put("isChecklist", note.isChecklist)
                        put("colorKey", note.colorKey)
                        put("isPinned", note.isPinned)
                        put("isArchived", note.isArchived)
                        put("createdAt", note.createdAt)
                        put("updatedAt", note.updatedAt)
                        if (note.checklistItems.isNotEmpty()) {
                            put("checklistItems", checklistArray)
                        }
                        if (note.attachments.isNotEmpty()) {
                            put("attachments", serializeAttachments(note.attachments))
                        }
                    }
                )
            }
            put("notes", notesArray)
        }
        return root.toString(2)
    }

    private fun serializeAttachments(attachments: List<ExportedAttachment>): JSONArray {
        val arr = JSONArray()
        attachments.forEach { att ->
            arr.put(
                JSONObject().apply {
                    put("archiveEntryName", att.archiveEntryName)
                    put("displayName", att.displayName)
                    put("mimeType", att.mimeType)
                    put("sizeBytes", att.sizeBytes)
                    put("isImage", att.isImage)
                    put("createdAt", att.createdAt)
                }
            )
        }
        return arr
    }

    fun parseJson(jsonText: String): ClearTasksBackupPayload {
        val root = JSONObject(jsonText)
        val schemaVersion = root.optInt("schemaVersion", CURRENT_SCHEMA_VERSION)
        val exportedAt = root.optLong("exportedAt", System.currentTimeMillis())

        val taskLists = mutableListOf<ExportedTaskList>()
        val listsArray = root.optJSONArray("taskLists")
        if (listsArray != null) {
            for (i in 0 until listsArray.length()) {
                val listObj = listsArray.optJSONObject(i) ?: continue
                val listName = listObj.optString("name", "").trim()
                if (listName.isEmpty()) continue
                val tasks = mutableListOf<ExportedTask>()
                val tasksArray = listObj.optJSONArray("tasks")
                if (tasksArray != null) {
                    for (j in 0 until tasksArray.length()) {
                        val taskObj = tasksArray.optJSONObject(j) ?: continue
                        val title = taskObj.optString("title", "").trim()
                        if (title.isEmpty()) continue
                        tasks.add(
                            ExportedTask(
                                title = title,
                                details = taskObj.optString("details", ""),
                                isCompleted = taskObj.optBoolean("isCompleted", false),
                                isStarred = taskObj.optBoolean("isStarred", false),
                                dueDateMillis = taskObj.optLongOrNull("dueDateMillis"),
                                position = taskObj.optInt("position", j),
                                createdAt = taskObj.optLong("createdAt", System.currentTimeMillis()),
                                completedAt = taskObj.optLongOrNull("completedAt"),
                                starredAt = taskObj.optLongOrNull("starredAt"),
                                attachments = parseAttachments(taskObj.optJSONArray("attachments"))
                            )
                        )
                    }
                }
                taskLists.add(
                    ExportedTaskList(
                        name = listName,
                        sortOrder = listObj.optString("sortOrder", TaskSortOrder.MY_ORDER.name),
                        position = listObj.optInt("position", i),
                        createdAt = listObj.optLong("createdAt", System.currentTimeMillis()),
                        tasks = tasks
                    )
                )
            }
        }

        val notes = mutableListOf<ExportedNote>()
        val notesArray = root.optJSONArray("notes")
        if (notesArray != null) {
            for (i in 0 until notesArray.length()) {
                val noteObj = notesArray.optJSONObject(i) ?: continue
                val checklist = mutableListOf<ExportedChecklistItem>()
                val checklistArray = noteObj.optJSONArray("checklistItems")
                if (checklistArray != null) {
                    for (j in 0 until checklistArray.length()) {
                        val itemObj = checklistArray.optJSONObject(j) ?: continue
                        val text = itemObj.optString("text", "")
                        if (text.isNotBlank()) {
                            checklist.add(
                                ExportedChecklistItem(
                                    text = text,
                                    isChecked = itemObj.optBoolean("isChecked", false),
                                    position = itemObj.optInt("position", j)
                                )
                            )
                        }
                    }
                }
                notes.add(
                    ExportedNote(
                        title = noteObj.optString("title", ""),
                        content = noteObj.optString("content", ""),
                        isChecklist = noteObj.optBoolean("isChecklist", checklist.isNotEmpty()),
                        colorKey = noteObj.optString("colorKey", NoteColor.DEFAULT.name),
                        isPinned = noteObj.optBoolean("isPinned", false),
                        isArchived = noteObj.optBoolean("isArchived", false),
                        createdAt = noteObj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = noteObj.optLong("updatedAt", System.currentTimeMillis()),
                        checklistItems = checklist,
                        attachments = parseAttachments(noteObj.optJSONArray("attachments"))
                    )
                )
            }
        }

        return ClearTasksBackupPayload(
            schemaVersion = schemaVersion,
            exportedAt = exportedAt,
            taskLists = taskLists,
            notes = notes
        )
    }

    private fun parseAttachments(array: JSONArray?): List<ExportedAttachment> {
        if (array == null) return emptyList()
        val result = mutableListOf<ExportedAttachment>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val entryName = obj.optString("archiveEntryName", "")
            val displayName = obj.optString("displayName", "Attachment")
            if (entryName.isNotBlank()) {
                result.add(
                    ExportedAttachment(
                        archiveEntryName = entryName,
                        displayName = displayName,
                        mimeType = obj.optString("mimeType", "application/octet-stream"),
                        sizeBytes = obj.optLong("sizeBytes", 0L),
                        isImage = obj.optBoolean("isImage", false),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }
        return result
    }

    fun toMarkdown(payload: ClearTasksBackupPayload): String {
        val sb = StringBuilder()
        sb.appendLine("# ClearTasks Export")
        sb.appendLine()

        payload.taskLists.forEach { list ->
            sb.appendLine("## List: ${list.name}")
            if (list.tasks.isEmpty()) {
                sb.appendLine("_No tasks_")
            } else {
                list.tasks.forEach { task ->
                    val check = if (task.isCompleted) "x" else " "
                    val dueSuffix = task.dueDateMillis?.let { " (due: ${formatIsoDate(it)})" } ?: ""
                    val starSuffix = if (task.isStarred) " ★" else ""
                    sb.appendLine("- [$check] ${task.title}$dueSuffix$starSuffix")
                    if (task.details.isNotBlank()) {
                        task.details.lines().forEach { line ->
                            sb.appendLine("  > $line")
                        }
                    }
                }
            }
            sb.appendLine()
        }

        payload.notes.forEach { note ->
            val headingTitle = note.title.ifBlank { "Untitled Note" }
            val metaTags = buildList {
                if (note.isPinned) add("pinned")
                if (note.isArchived) add("archived")
                if (note.colorKey != NoteColor.DEFAULT.name) add("color:${note.colorKey.lowercase()}")
            }
            val metaSuffix = if (metaTags.isNotEmpty()) " [${metaTags.joinToString(", ")}]" else ""
            sb.appendLine("## Note: $headingTitle$metaSuffix")
            if (note.isChecklist && note.checklistItems.isNotEmpty()) {
                note.checklistItems.forEach { item ->
                    val check = if (item.isChecked) "x" else " "
                    sb.appendLine("- [$check] ${item.text}")
                }
            } else if (note.content.isNotBlank()) {
                sb.appendLine(note.content)
            }
            sb.appendLine()
        }

        return sb.toString().trimEnd() + "\n"
    }

    fun parseMarkdown(markdownText: String, fallbackListName: String): ClearTasksBackupPayload {
        val taskLists = mutableListOf<ExportedTaskList>()
        val notes = mutableListOf<ExportedNote>()

        var currentSectionIsNote = false
        var currentTitle = fallbackListName
        var currentNotePinned = false
        var currentNoteArchived = false
        var currentNoteColor = NoteColor.DEFAULT.name
        val currentTasks = mutableListOf<ExportedTask>()
        val currentNoteLines = mutableListOf<String>()
        val currentNoteChecklist = mutableListOf<ExportedChecklistItem>()
        var sectionStarted = false

        val checkboxRegex = Regex("^[-*]\\s+\\[([ xX])]\\s+(.+)$")
        val bulletRegex = Regex("^[-*]\\s+(.+)$")
        val dueRegex = Regex("\\(due:\\s*(\\d{4}-\\d{2}-\\d{2})\\)")
        val noteMetaRegex = Regex("\\s+\\[([^\\]]+)]\\s*$")

        fun flushSection() {
            if (!sectionStarted) return
            if (currentSectionIsNote) {
                val hasChecklist = currentNoteChecklist.isNotEmpty() && currentNoteLines.all { it.isBlank() }
                notes.add(
                    ExportedNote(
                        title = if (currentTitle == "Untitled Note") "" else currentTitle,
                        content = if (hasChecklist) "" else currentNoteLines.joinToString("\n").trim(),
                        isChecklist = hasChecklist,
                        colorKey = currentNoteColor,
                        isPinned = currentNotePinned,
                        isArchived = currentNoteArchived,
                        checklistItems = if (hasChecklist) currentNoteChecklist.toList() else emptyList()
                    )
                )
            } else if (currentTasks.isNotEmpty()) {
                taskLists.add(
                    ExportedTaskList(
                        name = currentTitle.ifBlank { fallbackListName },
                        tasks = currentTasks.toList()
                    )
                )
            }
            currentTasks.clear()
            currentNoteLines.clear()
            currentNoteChecklist.clear()
            currentNotePinned = false
            currentNoteArchived = false
            currentNoteColor = NoteColor.DEFAULT.name
        }

        markdownText.lines().forEach { rawLine ->
            val trimmed = rawLine.trim()
            when {
                trimmed.startsWith("# ") && !trimmed.startsWith("## ") -> {
                    if (!trimmed.equals("# ClearTasks Export", ignoreCase = true) && !sectionStarted) {
                        currentTitle = trimmed.removePrefix("# ").trim().ifBlank { fallbackListName }
                    }
                }
                trimmed.startsWith("## ") -> {
                    flushSection()
                    sectionStarted = true
                    val heading = trimmed.removePrefix("## ").trim()
                    if (heading.startsWith("Note:", ignoreCase = true)) {
                        currentSectionIsNote = true
                        var noteName = heading.substringAfter(":").trim()
                        val metaMatch = noteMetaRegex.find(noteName)
                        if (metaMatch != null) {
                            noteName = noteName.removeRange(metaMatch.range).trim()
                            metaMatch.groupValues[1].split(",").map { it.trim().lowercase() }.forEach { tag ->
                                when {
                                    tag == "pinned" -> currentNotePinned = true
                                    tag == "archived" -> currentNoteArchived = true
                                    tag.startsWith("color:") -> {
                                        val key = tag.removePrefix("color:").uppercase()
                                        if (NoteColor.entries.any { it.name == key }) {
                                            currentNoteColor = key
                                        }
                                    }
                                }
                            }
                        }
                        currentTitle = noteName
                    } else {
                        currentSectionIsNote = false
                        currentTitle = if (heading.startsWith("List:", ignoreCase = true)) {
                            heading.substringAfter(":").trim()
                        } else {
                            heading
                        }.ifBlank { fallbackListName }
                    }
                }
                currentSectionIsNote -> {
                    val cbMatch = checkboxRegex.matchEntire(trimmed)
                    if (cbMatch != null) {
                        currentNoteChecklist.add(
                            ExportedChecklistItem(
                                text = cbMatch.groupValues[2].trim(),
                                isChecked = cbMatch.groupValues[1].equals("x", ignoreCase = true),
                                position = currentNoteChecklist.size
                            )
                        )
                    } else if (trimmed.isNotEmpty() || currentNoteLines.isNotEmpty()) {
                        currentNoteLines.add(rawLine)
                    }
                }
                else -> {
                    val cbMatch = checkboxRegex.matchEntire(trimmed)
                    val bulletMatch = if (cbMatch == null) bulletRegex.matchEntire(trimmed) else null
                    when {
                        cbMatch != null || bulletMatch != null -> {
                            sectionStarted = true
                            val isChecked = cbMatch?.groupValues?.get(1)?.equals("x", ignoreCase = true) == true
                            var text = (cbMatch?.groupValues?.get(2) ?: bulletMatch!!.groupValues[1]).trim()
                            val isStarred = text.endsWith("★") || text.endsWith("⭐")
                            if (isStarred) {
                                text = text.removeSuffix("★").removeSuffix("⭐").trim()
                            }
                            var dueMillis: Long? = null
                            val dueMatch = dueRegex.find(text)
                            if (dueMatch != null) {
                                dueMillis = parseIsoDate(dueMatch.groupValues[1])
                                text = text.removeRange(dueMatch.range).trim()
                            }
                            if (text.isNotEmpty()) {
                                currentTasks.add(
                                    ExportedTask(
                                        title = text,
                                        isCompleted = isChecked,
                                        isStarred = isStarred,
                                        dueDateMillis = dueMillis,
                                        position = currentTasks.size
                                    )
                                )
                            }
                        }
                        trimmed.startsWith(">") && currentTasks.isNotEmpty() -> {
                            val detailLine = trimmed.removePrefix(">").trim()
                            val last = currentTasks.removeAt(currentTasks.lastIndex)
                            val merged = if (last.details.isBlank()) detailLine else "${last.details}\n$detailLine"
                            currentTasks.add(last.copy(details = merged))
                        }
                    }
                }
            }
        }
        flushSection()

        return ClearTasksBackupPayload(
            taskLists = taskLists,
            notes = notes
        )
    }

    fun toCsv(payload: ClearTasksBackupPayload): String {
        val sb = StringBuilder()
        sb.appendLine("Type,List,Title,Details,DueDate,Starred,Completed,Color,Pinned,Archived")
        payload.taskLists.forEach { list ->
            list.tasks.forEach { task ->
                sb.appendLine(
                    listOf(
                        "task",
                        list.name,
                        task.title,
                        task.details,
                        task.dueDateMillis?.let { formatIsoDate(it) } ?: "",
                        task.isStarred.toString(),
                        task.isCompleted.toString(),
                        "",
                        "",
                        ""
                    ).joinToString(",") { escapeCsv(it) }
                )
            }
        }
        payload.notes.forEach { note ->
            val body = if (note.isChecklist && note.checklistItems.isNotEmpty()) {
                note.checklistItems.joinToString("\n") { item ->
                    val mark = if (item.isChecked) "[x]" else "[ ]"
                    "$mark ${item.text}"
                }
            } else {
                note.content
            }
            sb.appendLine(
                listOf(
                    "note",
                    if (note.isChecklist) "checklist" else "note",
                    note.title,
                    body,
                    "",
                    "",
                    "",
                    note.colorKey,
                    note.isPinned.toString(),
                    note.isArchived.toString()
                ).joinToString(",") { escapeCsv(it) }
            )
        }
        return sb.toString()
    }

    fun parseCsv(csvText: String, fallbackListName: String): ClearTasksBackupPayload {
        val rows = parseCsvRows(csvText).filter { row -> row.any { it.isNotBlank() } }
        if (rows.isEmpty()) return ClearTasksBackupPayload()

        val header = rows.first().map { it.trim().lowercase() }
        val hasHeader = header.any { it in setOf("title", "task", "name", "type", "list") }
        val dataRows = if (hasHeader) rows.drop(1) else rows

        fun colIndex(vararg names: String): Int {
            if (!hasHeader) return -1
            return names.firstNotNullOfOrNull { name ->
                header.indexOf(name).takeIf { it >= 0 }
            } ?: -1
        }

        val typeIdx = colIndex("type")
        val listIdx = colIndex("list", "listname", "category")
        val titleIdx = colIndex("title", "task", "name")
        val detailsIdx = colIndex("details", "notes", "description", "body", "content")
        val dueIdx = colIndex("duedate", "due", "date")
        val starredIdx = colIndex("starred", "important")
        val completedIdx = colIndex("completed", "done", "checked")
        val colorIdx = colIndex("color", "colorkey")
        val pinnedIdx = colIndex("pinned")
        val archivedIdx = colIndex("archived")

        val tasksByList = linkedMapOf<String, MutableList<ExportedTask>>()
        val notes = mutableListOf<ExportedNote>()

        dataRows.forEach { row ->
            fun cell(idx: Int, fallbackIndex: Int = -1): String {
                val resolved = if (idx >= 0) idx else fallbackIndex
                return if (resolved in row.indices) row[resolved].trim() else ""
            }

            val rowType = cell(typeIdx).lowercase()
            if (rowType == "note") {
                val subType = cell(listIdx).lowercase()
                val title = cell(titleIdx)
                val body = cell(detailsIdx)
                val colorRaw = cell(colorIdx).uppercase()
                val color = if (NoteColor.entries.any { it.name == colorRaw }) colorRaw else NoteColor.DEFAULT.name
                val isChecklist = subType == "checklist"
                val checklistItems = if (isChecklist) {
                    body.lines().mapNotNull { line ->
                        val t = line.trim()
                        when {
                            t.startsWith("[x]", ignoreCase = true) -> ExportedChecklistItem(
                                text = t.substring(3).trim(),
                                isChecked = true
                            )
                            t.startsWith("[ ]") -> ExportedChecklistItem(
                                text = t.substring(3).trim(),
                                isChecked = false
                            )
                            t.isNotEmpty() -> ExportedChecklistItem(text = t, isChecked = false)
                            else -> null
                        }
                    }.mapIndexed { i, item -> item.copy(position = i) }
                } else {
                    emptyList()
                }
                notes.add(
                    ExportedNote(
                        title = title,
                        content = if (isChecklist) "" else body,
                        isChecklist = isChecklist,
                        colorKey = color,
                        isPinned = cell(pinnedIdx).equals("true", ignoreCase = true),
                        isArchived = cell(archivedIdx).equals("true", ignoreCase = true),
                        checklistItems = checklistItems
                    )
                )
            } else {
                val listName = cell(listIdx).ifBlank { fallbackListName }
                val title = if (hasHeader) cell(titleIdx, 0) else cell(-1, 0)
                if (title.isBlank()) return@forEach
                val details = if (hasHeader) cell(detailsIdx) else cell(-1, 1)
                val dueMillis = parseIsoDate(cell(dueIdx))
                val isStarred = cell(starredIdx).equals("true", ignoreCase = true)
                val isCompleted = cell(completedIdx).equals("true", ignoreCase = true)
                val bucket = tasksByList.getOrPut(listName) { mutableListOf() }
                bucket.add(
                    ExportedTask(
                        title = title,
                        details = details,
                        isCompleted = isCompleted,
                        isStarred = isStarred,
                        dueDateMillis = dueMillis,
                        position = bucket.size
                    )
                )
            }
        }

        return ClearTasksBackupPayload(
            taskLists = tasksByList.entries.mapIndexed { idx, (name, tasks) ->
                ExportedTaskList(name = name, position = idx, tasks = tasks)
            },
            notes = notes
        )
    }

    private fun escapeCsv(value: String): String {
        return if (value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun parseCsvRows(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < text.length) {
            val c = text[i]
            when {
                inQuotes -> {
                    if (c == '"') {
                        if (i + 1 < text.length && text[i + 1] == '"') {
                            currentField.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        currentField.append(c)
                    }
                }
                c == '"' -> inQuotes = true
                c == ',' -> {
                    currentRow.add(currentField.toString())
                    currentField.clear()
                }
                c == '\r' -> {
                    if (i + 1 < text.length && text[i + 1] == '\n') i++
                    currentRow.add(currentField.toString())
                    currentField.clear()
                    rows.add(currentRow.toList())
                    currentRow.clear()
                }
                c == '\n' -> {
                    currentRow.add(currentField.toString())
                    currentField.clear()
                    rows.add(currentRow.toList())
                    currentRow.clear()
                }
                else -> currentField.append(c)
            }
            i++
        }
        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString())
            rows.add(currentRow.toList())
        }
        return rows
    }

    private fun formatIsoDate(millis: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date(millis))
    }

    private fun parseIsoDate(dateStr: String): Long? {
        if (dateStr.isBlank()) return null
        return runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            fmt.parse(dateStr.trim())?.time
        }.getOrNull()
    }

    private fun JSONObject.optLongOrNull(key: String): Long? {
        return if (has(key) && !isNull(key)) optLong(key) else null
    }
}
