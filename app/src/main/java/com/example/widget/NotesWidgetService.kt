package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.R
import com.example.data.ClearTasksDatabase
import com.example.data.NoteChecklistItemEntity
import com.example.data.NoteColor
import com.example.data.NoteEntity

class NotesWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        return NotesRemoteViewsFactory(applicationContext, appWidgetId)
    }
}

private data class WidgetNoteRow(
    val note: NoteEntity,
    val checklistItems: List<NoteChecklistItemEntity>,
    val attachmentCount: Int,
    val firstAttachmentName: String?
)

private class NotesRemoteViewsFactory(
    private val context: Context,
    private val appWidgetId: Int
) : RemoteViewsService.RemoteViewsFactory {

    private var rows: List<WidgetNoteRow> = emptyList()

    override fun onCreate() {
        // Initial load happens in onDataSetChanged
    }

    override fun onDataSetChanged() {
        val db = ClearTasksDatabase.getInstance(context)
        val noteDao = db.noteDao()
        val attachmentDao = db.attachmentDao()
        val pinnedOnly = NotesWidgetPrefs.isPinnedOnly(context, appWidgetId)

        val notes = if (pinnedOnly) {
            noteDao.getPinnedNotesBlocking()
        } else {
            noteDao.getActiveNotesBlocking()
        }
        val checklistByNote = noteDao.getAllChecklistItemsBlocking().groupBy { it.noteId }
        val attachmentsByNote = attachmentDao.getNoteAttachmentsBlocking().groupBy { it.ownerId }

        rows = notes.map { note ->
            val attachments = attachmentsByNote[note.id].orEmpty()
            WidgetNoteRow(
                note = note,
                checklistItems = checklistByNote[note.id].orEmpty(),
                attachmentCount = attachments.size,
                firstAttachmentName = attachments.firstOrNull()?.displayName
            )
        }
    }

    override fun onDestroy() {
        rows = emptyList()
    }

    override fun getCount(): Int = rows.size

    override fun getViewAt(position: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_note_item)
        if (position !in rows.indices) return views

        val row = rows[position]
        val note = row.note

        val bgRes = when (note.noteColor) {
            NoteColor.DEFAULT -> R.drawable.bg_widget_note_default
            NoteColor.SAGE -> R.drawable.bg_widget_note_sage
            NoteColor.SAND -> R.drawable.bg_widget_note_sand
            NoteColor.APRICOT -> R.drawable.bg_widget_note_apricot
            NoteColor.MIST -> R.drawable.bg_widget_note_mist
            NoteColor.LAVENDER -> R.drawable.bg_widget_note_lavender
        }
        views.setInt(R.id.widget_note_card_root, "setBackgroundResource", bgRes)

        views.setViewVisibility(
            R.id.widget_note_pin_icon,
            if (note.isPinned) View.VISIBLE else View.GONE
        )

        val (displayTitle, previewText) = buildTitleAndPreview(row)
        views.setTextViewText(R.id.widget_note_title, displayTitle)

        if (previewText.isNotBlank()) {
            views.setViewVisibility(R.id.widget_note_preview, View.VISIBLE)
            views.setTextViewText(R.id.widget_note_preview, previewText)
        } else {
            views.setViewVisibility(R.id.widget_note_preview, View.GONE)
        }

        if (row.attachmentCount > 0) {
            views.setViewVisibility(R.id.widget_note_meta, View.VISIBLE)
            views.setTextViewText(
                R.id.widget_note_meta,
                context.getString(R.string.widget_note_attachments_format, row.attachmentCount)
            )
        } else {
            views.setViewVisibility(R.id.widget_note_meta, View.GONE)
        }

        val openFillIn = Intent().apply {
            putExtra(NotesWidgetProvider.EXTRA_NOTE_ID, note.id)
        }
        views.setOnClickFillInIntent(R.id.widget_note_card_root, openFillIn)

        return views
    }

    private fun buildTitleAndPreview(row: WidgetNoteRow): Pair<String, String> {
        val note = row.note
        val checklistLines = row.checklistItems.map { item ->
            val box = if (item.isChecked) "\u2611" else "\u2610"
            "$box ${item.text}"
        }

        if (note.title.isNotBlank()) {
            val preview = if (note.isChecklist) {
                checklistLines.take(3).joinToString("\n")
            } else {
                note.content.trim()
            }
            return note.title to preview
        }

        if (note.isChecklist && checklistLines.isNotEmpty()) {
            val title = checklistLines.first()
            val preview = checklistLines.drop(1).take(3).joinToString("\n")
            return title to preview
        }

        val contentLines = note.content
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
        if (contentLines.isNotEmpty()) {
            val title = contentLines.first()
            val preview = contentLines.drop(1).take(3).joinToString("\n")
            return title to preview
        }

        val fallbackTitle = row.firstAttachmentName ?: context.getString(R.string.workspace_notes)
        return fallbackTitle to ""
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long =
        rows.getOrNull(position)?.note?.id ?: position.toLong()

    override fun hasStableIds(): Boolean = true
}
