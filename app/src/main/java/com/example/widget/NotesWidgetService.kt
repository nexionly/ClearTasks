package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import androidx.core.content.ContextCompat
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

private sealed interface WidgetNoteListRow {
    data class NoteCard(
        val note: NoteEntity,
        val checklistItems: List<NoteChecklistItemEntity>,
        val attachmentCount: Int,
        val firstAttachmentName: String?
    ) : WidgetNoteListRow

    data class SingleBody(
        val noteId: Long,
        val content: String
    ) : WidgetNoteListRow

    data class SingleChecklistItem(
        val noteId: Long,
        val item: NoteChecklistItemEntity
    ) : WidgetNoteListRow
}

private class NotesRemoteViewsFactory(
    private val context: Context,
    private val appWidgetId: Int
) : RemoteViewsService.RemoteViewsFactory {

    private var rows: List<WidgetNoteListRow> = emptyList()

    override fun onCreate() {
        // Initial load happens in onDataSetChanged
    }

    override fun onDataSetChanged() {
        val db = ClearTasksDatabase.getInstance(context)
        val noteDao = db.noteDao()
        val attachmentDao = db.attachmentDao()
        val config = NotesWidgetPrefs.getConfig(context, appWidgetId)

        rows = when (config.mode) {
            NotesWidgetMode.SINGLE_NOTE -> {
                val note = noteDao.getNoteByIdBlocking(config.noteId)
                if (note == null || note.isArchived) {
                    emptyList()
                } else if (note.isChecklist) {
                    noteDao.getChecklistItemsForNoteBlocking(note.id).map { item ->
                        WidgetNoteListRow.SingleChecklistItem(
                            noteId = note.id,
                            item = item
                        )
                    }
                } else {
                    val body = note.content.trim()
                    if (body.isNotEmpty()) {
                        listOf(WidgetNoteListRow.SingleBody(noteId = note.id, content = body))
                    } else {
                        emptyList()
                    }
                }
            }

            NotesWidgetMode.ALL_NOTES,
            NotesWidgetMode.PINNED_NOTES -> {
                val notes = if (config.mode == NotesWidgetMode.PINNED_NOTES) {
                    noteDao.getPinnedNotesBlocking()
                } else {
                    noteDao.getActiveNotesBlocking()
                }
                val checklistByNote = noteDao.getAllChecklistItemsBlocking().groupBy { it.noteId }
                val attachmentsByNote = attachmentDao.getNoteAttachmentsBlocking().groupBy { it.ownerId }

                notes.map { note ->
                    val attachments = attachmentsByNote[note.id].orEmpty()
                    WidgetNoteListRow.NoteCard(
                        note = note,
                        checklistItems = checklistByNote[note.id].orEmpty(),
                        attachmentCount = attachments.size,
                        firstAttachmentName = attachments.firstOrNull()?.displayName
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        rows = emptyList()
    }

    override fun getCount(): Int = rows.size

    override fun getViewAt(position: Int): RemoteViews {
        if (position !in rows.indices) {
            return RemoteViews(context.packageName, R.layout.widget_note_item)
        }

        return when (val row = rows[position]) {
            is WidgetNoteListRow.NoteCard -> buildNoteCardView(row)
            is WidgetNoteListRow.SingleBody -> buildSingleBodyView(row)
            is WidgetNoteListRow.SingleChecklistItem -> buildSingleChecklistView(row)
        }
    }

    private fun buildNoteCardView(row: WidgetNoteListRow.NoteCard): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_note_item)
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
            putExtra(NotesWidgetProvider.EXTRA_ITEM_ACTION, NotesWidgetProvider.ITEM_ACTION_OPEN_NOTE)
            putExtra(NotesWidgetProvider.EXTRA_NOTE_ID, note.id)
        }
        views.setOnClickFillInIntent(R.id.widget_note_card_root, openFillIn)

        return views
    }

    private fun buildSingleBodyView(row: WidgetNoteListRow.SingleBody): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_note_body_item)
        views.setTextViewText(R.id.widget_body_item_text, row.content)

        val openFillIn = Intent().apply {
            putExtra(NotesWidgetProvider.EXTRA_ITEM_ACTION, NotesWidgetProvider.ITEM_ACTION_OPEN_NOTE)
            putExtra(NotesWidgetProvider.EXTRA_NOTE_ID, row.noteId)
        }
        views.setOnClickFillInIntent(R.id.widget_body_item_root, openFillIn)

        return views
    }

    private fun buildSingleChecklistView(row: WidgetNoteListRow.SingleChecklistItem): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_note_checklist_item)
        val item = row.item

        views.setImageViewResource(
            R.id.widget_checklist_icon,
            if (item.isChecked) R.drawable.ic_widget_checked_box else R.drawable.ic_widget_check_circle
        )
        views.setTextViewText(R.id.widget_checklist_text, item.text)

        val textColor = ContextCompat.getColor(
            context,
            if (item.isChecked) R.color.widget_text_secondary else R.color.widget_text_primary
        )
        views.setTextColor(R.id.widget_checklist_text, textColor)

        val paintFlags = if (item.isChecked) {
            Paint.ANTI_ALIAS_FLAG or Paint.STRIKE_THRU_TEXT_FLAG
        } else {
            Paint.ANTI_ALIAS_FLAG
        }
        views.setInt(R.id.widget_checklist_text, "setPaintFlags", paintFlags)

        val toggleFillIn = Intent().apply {
            putExtra(
                NotesWidgetProvider.EXTRA_ITEM_ACTION,
                NotesWidgetProvider.ITEM_ACTION_TOGGLE_CHECKLIST
            )
            putExtra(NotesWidgetProvider.EXTRA_CHECKLIST_ITEM_ID, item.id)
            putExtra(NotesWidgetProvider.EXTRA_CHECKLIST_NEW_CHECKED, !item.isChecked)
        }
        views.setOnClickFillInIntent(R.id.widget_checklist_checkbox, toggleFillIn)

        val openFillIn = Intent().apply {
            putExtra(NotesWidgetProvider.EXTRA_ITEM_ACTION, NotesWidgetProvider.ITEM_ACTION_OPEN_NOTE)
            putExtra(NotesWidgetProvider.EXTRA_NOTE_ID, row.noteId)
        }
        views.setOnClickFillInIntent(R.id.widget_checklist_text, openFillIn)

        return views
    }

    private fun buildTitleAndPreview(row: WidgetNoteListRow.NoteCard): Pair<String, String> {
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

    override fun getViewTypeCount(): Int = 3

    override fun getItemId(position: Int): Long = when (val row = rows.getOrNull(position)) {
        is WidgetNoteListRow.NoteCard -> row.note.id
        is WidgetNoteListRow.SingleBody -> 1_000_000L + row.noteId
        is WidgetNoteListRow.SingleChecklistItem -> 2_000_000L + row.item.id
        null -> position.toLong()
    }

    override fun hasStableIds(): Boolean = true
}
