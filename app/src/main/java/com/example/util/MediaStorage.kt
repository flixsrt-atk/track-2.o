package com.example.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

data class SavedMediaFile(
    val path: String,
    val displayName: String,
)

/**
 * Copies user-selected theme media from zero-permission Photo Picker or SAF
 * into app-private filesDir so it survives restarts with zero storage permissions.
 */
object MediaStorage {
    private const val MEDIA_DIR = "theme_media"
    private const val PHOTO_FILE_PREFIX = "bg_photo_"
    private const val AUDIO_FILE_PREFIX = "bg_audio_"

    private fun getMediaDir(context: Context): File =
        File(context.filesDir, MEDIA_DIR).apply { if (!exists()) mkdirs() }

    fun queryDisplayName(context: Context, uri: Uri, fallback: String): String {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx)?.takeIf { it.isNotBlank() } else null
                    } else null
                } ?: fallback
        } catch (_: Exception) {
            fallback
        }
    }

    fun copyPhotoToPrivateStorage(context: Context, uri: Uri): SavedMediaFile? {
        return try {
            val dir = getMediaDir(context)
            // Clear old photo files so storage stays lean
            dir.listFiles { f -> f.name.startsWith(PHOTO_FILE_PREFIX) }?.forEach { it.delete() }
            val name = queryDisplayName(context, uri, "background.jpg")
            val ext = name.substringAfterLast('.', "jpg").lowercase().take(4).ifBlank { "jpg" }
            val dest = File(dir, "$PHOTO_FILE_PREFIX${System.currentTimeMillis()}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            SavedMediaFile(path = dest.absolutePath, displayName = name)
        } catch (_: Exception) {
            null
        }
    }

    fun copyAudioToPrivateStorage(context: Context, uri: Uri): SavedMediaFile? {
        return try {
            val dir = getMediaDir(context)
            dir.listFiles { f -> f.name.startsWith(AUDIO_FILE_PREFIX) }?.forEach { it.delete() }
            val name = queryDisplayName(context, uri, "ambient.mp3")
            val ext = name.substringAfterLast('.', "mp3").lowercase().take(4).ifBlank { "mp3" }
            val dest = File(dir, "$AUDIO_FILE_PREFIX${System.currentTimeMillis()}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            SavedMediaFile(path = dest.absolutePath, displayName = name)
        } catch (_: Exception) {
            null
        }
    }

    fun deleteFileIfExists(path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val f = File(path)
            if (f.exists()) f.delete()
        } catch (_: Exception) {
        }
    }

    fun clearAllMedia(context: Context) {
        try {
            getMediaDir(context).listFiles()?.forEach { it.delete() }
        } catch (_: Exception) {
        }
    }

    fun computeAppStorageMB(context: Context): Double {
        var bytes = 0L
        fun sumDir(file: File?) {
            if (file == null || !file.exists()) return
            if (file.isFile) bytes += file.length()
            else file.listFiles()?.forEach { sumDir(it) }
        }
        sumDir(context.filesDir)
        sumDir(context.getDatabasePath("takatrack.db"))
        sumDir(context.getDatabasePath("takatrack.db-wal"))
        sumDir(context.getDatabasePath("takatrack.db-shm"))
        return kotlin.math.round((bytes / (1024.0 * 1024.0)) * 100.0) / 100.0
    }
}
