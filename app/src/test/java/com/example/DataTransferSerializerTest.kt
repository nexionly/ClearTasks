package com.example

import com.example.data.ClearTasksBackupPayload
import com.example.data.DataTransferSerializer
import com.example.data.ExportedChecklistItem
import com.example.data.ExportedNote
import com.example.data.ExportedTask
import com.example.data.ExportedTaskList
import com.example.data.NoteColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DataTransferSerializerTest {

    private val samplePayload = ClearTasksBackupPayload(
        taskLists = listOf(
            ExportedTaskList(
                name = "Groceries",
                tasks = listOf(
                    ExportedTask(
                        title = "Buy oat milk",
                        details = "Organic, unsweetened\n2 cartons",
                        isCompleted = false,
                        isStarred = true,
                        dueDateMillis = 1797465600000L // 2026-12-17 UTC
                    ),
                    ExportedTask(
                        title = "Sourdough bread",
                        isCompleted = true,
                        isStarred = false
                    )
                )
            )
        ),
        notes = listOf(
            ExportedNote(
                title = "Trip Packing",
                isChecklist = true,
                colorKey = NoteColor.SAGE.name,
                isPinned = true,
                checklistItems = listOf(
                    ExportedChecklistItem(text = "Passport", isChecked = true, position = 0),
                    ExportedChecklistItem(text = "Charger", isChecked = false, position = 1)
                )
            ),
            ExportedNote(
                title = "Book Notes",
                content = "Line one\nLine two, with \"quotes\"",
                isChecklist = false,
                colorKey = NoteColor.SAND.name,
                isArchived = true
            )
        )
    )

    @Test
    fun `json round trip preserves lists tasks notes and checklists`() {
        val json = DataTransferSerializer.toJsonString(samplePayload)
        val parsed = DataTransferSerializer.parseJson(json)

        assertEquals(1, parsed.taskLists.size)
        assertEquals("Groceries", parsed.taskLists[0].name)
        assertEquals(2, parsed.taskLists[0].tasks.size)
        assertEquals("Buy oat milk", parsed.taskLists[0].tasks[0].title)
        assertEquals("Organic, unsweetened\n2 cartons", parsed.taskLists[0].tasks[0].details)
        assertTrue(parsed.taskLists[0].tasks[0].isStarred)
        assertEquals(1797465600000L, parsed.taskLists[0].tasks[0].dueDateMillis)

        assertEquals(2, parsed.notes.size)
        assertEquals("Trip Packing", parsed.notes[0].title)
        assertTrue(parsed.notes[0].isChecklist)
        assertTrue(parsed.notes[0].isPinned)
        assertEquals(NoteColor.SAGE.name, parsed.notes[0].colorKey)
        assertEquals(2, parsed.notes[0].checklistItems.size)
        assertTrue(parsed.notes[1].isArchived)
    }

    @Test
    fun `markdown round trip preserves tasks due dates stars details and notes`() {
        val md = DataTransferSerializer.toMarkdown(samplePayload)
        val parsed = DataTransferSerializer.parseMarkdown(md, fallbackListName = "Fallback")

        assertEquals(1, parsed.taskLists.size)
        assertEquals("Groceries", parsed.taskLists[0].name)
        assertEquals(2, parsed.taskLists[0].tasks.size)
        assertEquals("Buy oat milk", parsed.taskLists[0].tasks[0].title)
        assertTrue(parsed.taskLists[0].tasks[0].isStarred)
        assertEquals("Organic, unsweetened\n2 cartons", parsed.taskLists[0].tasks[0].details)
        assertTrue(parsed.taskLists[0].tasks[1].isCompleted)

        assertEquals(2, parsed.notes.size)
        assertTrue(parsed.notes[0].isChecklist)
        assertEquals(2, parsed.notes[0].checklistItems.size)
        assertEquals(NoteColor.SAGE.name, parsed.notes[0].colorKey)
        assertTrue(parsed.notes[1].isArchived)
    }

    @Test
    fun `csv round trip preserves commas quotes multiline text and notes`() {
        val csv = DataTransferSerializer.toCsv(samplePayload)
        val parsed = DataTransferSerializer.parseCsv(csv, fallbackListName = "Fallback")

        assertEquals(1, parsed.taskLists.size)
        assertEquals("Groceries", parsed.taskLists[0].name)
        assertEquals("Organic, unsweetened\n2 cartons", parsed.taskLists[0].tasks[0].details)
        assertTrue(parsed.taskLists[0].tasks[0].isStarred)

        assertEquals(2, parsed.notes.size)
        assertTrue(parsed.notes[0].isChecklist)
        assertEquals(2, parsed.notes[0].checklistItems.size)
        assertEquals("Line one\nLine two, with \"quotes\"", parsed.notes[1].content)
    }
}
