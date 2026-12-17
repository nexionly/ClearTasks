package com.example.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class SavedAttachmentFile(
    val displayName: String,
    val mimeType: String,
    val localPath: String,
    val sizeBytes: Long,
    val isImage: Boolean
)

object AttachmentStorage {
    private const val ATTACHMENTS_DIR = "attachments"

    suspend fun importUri(context: Context, uri: Uri): SavedAttachmentFile? = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val resolver = appContext.contentResolver
        val mimeType = resolver.getType(uri) ?: "application/octet-stream"
        val displayName = resolveDisplayName(appContext, uri, mimeType)
        val safeFileName = displayName
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(64)
            .ifBlank { "attachment" }

        val dir = File(appContext.filesDir, ATTACHMENTS_DIR).apply {
            if (!exists()) mkdirs()
        }
        val targetFile = File(dir, "${UUID.randomUUID()}_$safeFileName")

        try {
            resolver.openInputStream(uri)?.use { input ->
                targetFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null

            SavedAttachmentFile(
                displayName = displayName,
                mimeType = mimeType,
                localPath = targetFile.absolutePath,
                sizeBytes = targetFile.length(),
                isImage = mimeType.startsWith("image/", ignoreCase = true)
            )
        } catch (_: Exception) {
            if (targetFile.exists()) targetFile.delete()
            null
        }
    }

    suspend fun importLocalFile(
        context: Context,
        sourceFile: File,
        displayName: String,
        mimeType: String,
        isImage: Boolean
    ): SavedAttachmentFile? = withContext(Dispatchers.IO) {
        if (!sourceFile.exists()) return@withContext null
        val appContext = context.applicationContext
        val safeFileName = displayName
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(64)
            .ifBlank { "attachment" }

        val dir = File(appContext.filesDir, ATTACHMENTS_DIR).apply {
            if (!exists()) mkdirs()
        }
        val targetFile = File(dir, "${UUID.randomUUID()}_$safeFileName")

        try {
            sourceFile.inputStream().use { input ->
                targetFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            SavedAttachmentFile(
                displayName = displayName,
                mimeType = mimeType,
                localPath = targetFile.absolutePath,
                sizeBytes = targetFile.length(),
                isImage = isImage || mimeType.startsWith("image/", ignoreCase = true)
            )
        } catch (_: Exception) {
            if (targetFile.exists()) targetFile.delete()
            null
        }
    }

    fun deleteFile(localPath: String) {
        runCatching {
            val file = File(localPath)
            if (file.exists()) file.delete()
        }
    }

    fun openAttachment(context: Context, attachment: AttachmentEntity): Boolean {
        val file = File(attachment.localPath)
        if (!file.exists()) return false
        return try {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, attachment.mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
            else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri, mimeType: String): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        val ext = mimeType.substringAfter('/', "").substringBefore(';').takeIf { it.isNotBlank() && it != "*" }
        return if (ext != null) "file.$ext" else "Attachment"
    }
}
