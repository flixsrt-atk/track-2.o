package com.example.cloud

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

data class DriveBackupMetadata(
    val folderId: String,
    val fileId: String,
    val fileName: String,
    val sizeBytes: Long,
    val modifiedTimeIso: String,
)

class DriveAuthExpiredException(message: String = "Google Drive access expired. Please reconnect.") :
    Exception(message)

/**
 * Lightweight HTTPS-only OkHttp client for Google Drive REST API v3.
 * Uses only app-owned files under the `drive.file` scope inside "TakaTrack Backups".
 */
object GoogleDriveBackupClient {

    private const val BACKUP_FOLDER_NAME = "TakaTrack Backups"
    private const val BACKUP_FILE_NAME = "takatrack-daily-backup.json"
    private const val FOLDER_MIME = "application/vnd.google-apps.folder"
    private const val JSON_MIME = "application/json"

    private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
    private const val DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun uploadOrUpdateDailyBackup(
        accessToken: String,
        jsonContent: String,
        existingFolderId: String?,
        existingFileId: String?,
    ): Result<DriveBackupMetadata> = withContext(Dispatchers.IO) {
        try {
            val folderId = ensureBackupFolder(accessToken, existingFolderId)
            val resolvedFileId = existingFileId?.takeIf { fileExists(accessToken, it) }
                ?: findFileInFolder(accessToken, folderId, BACKUP_FILE_NAME)?.fileId

            val jsonBytes = jsonContent.toByteArray(StandardCharsets.UTF_8)
            val metaJson = JSONObject().apply {
                put("name", BACKUP_FILE_NAME)
                put("mimeType", JSON_MIME)
                if (resolvedFileId == null) {
                    put("parents", org.json.JSONArray().put(folderId))
                }
            }.toString()

            val multipart = MultipartBody.Builder()
                .setType("multipart/related".toMediaType())
                .addPart(metaJson.toRequestBody("application/json; charset=UTF-8".toMediaType()))
                .addPart(jsonBytes.toRequestBody("application/json; charset=UTF-8".toMediaType()))
                .build()

            val request = if (resolvedFileId != null) {
                Request.Builder()
                    .url("$DRIVE_UPLOAD_URL/$resolvedFileId?uploadType=multipart&fields=id,name,size,modifiedTime")
                    .addHeader("Authorization", "Bearer $accessToken")
                    .patch(multipart)
                    .build()
            } else {
                Request.Builder()
                    .url("$DRIVE_UPLOAD_URL?uploadType=multipart&fields=id,name,size,modifiedTime")
                    .addHeader("Authorization", "Bearer $accessToken")
                    .post(multipart)
                    .build()
            }

            client.newCall(request).execute().use { response ->
                checkAuthOrThrow(response.code)
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Google Drive upload failed (HTTP ${response.code}).")
                    )
                }
                val obj = JSONObject(body)
                Result.success(
                    DriveBackupMetadata(
                        folderId = folderId,
                        fileId = obj.getString("id"),
                        fileName = obj.optString("name", BACKUP_FILE_NAME),
                        sizeBytes = obj.optString("size").toLongOrNull() ?: jsonBytes.size.toLong(),
                        modifiedTimeIso = obj.optString("modifiedTime", ""),
                    )
                )
            }
        } catch (e: DriveAuthExpiredException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to upload backup to Google Drive."))
        }
    }

    suspend fun findLatestBackup(
        accessToken: String,
        existingFolderId: String?,
        existingFileId: String?,
    ): Result<DriveBackupMetadata?> = withContext(Dispatchers.IO) {
        try {
            val folderId = existingFolderId?.takeIf { fileExists(accessToken, it) }
                ?: findFolderId(accessToken, BACKUP_FOLDER_NAME)
                ?: return@withContext Result.success(null)

            if (!existingFileId.isNullOrBlank()) {
                val direct = fetchFileMetadata(accessToken, existingFileId, folderId)
                if (direct != null) return@withContext Result.success(direct)
            }

            val found = findFileInFolder(accessToken, folderId, BACKUP_FILE_NAME)
            Result.success(found)
        } catch (e: DriveAuthExpiredException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Could not check Google Drive backups."))
        }
    }

    suspend fun downloadBackupJson(
        accessToken: String,
        fileId: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("$DRIVE_FILES_URL/$fileId?alt=media")
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                checkAuthOrThrow(response.code)
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Could not download backup (HTTP ${response.code}).")
                    )
                }
                Result.success(body)
            }
        } catch (e: DriveAuthExpiredException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to download backup."))
        }
    }

    private fun ensureBackupFolder(accessToken: String, existingFolderId: String?): String {
        if (!existingFolderId.isNullOrBlank() && fileExists(accessToken, existingFolderId)) {
            return existingFolderId
        }
        findFolderId(accessToken, BACKUP_FOLDER_NAME)?.let { return it }

        val payload = JSONObject().apply {
            put("name", BACKUP_FOLDER_NAME)
            put("mimeType", FOLDER_MIME)
        }.toString()

        val request = Request.Builder()
            .url("$DRIVE_FILES_URL?fields=id")
            .addHeader("Authorization", "Bearer $accessToken")
            .post(payload.toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .build()

        client.newCall(request).execute().use { response ->
            checkAuthOrThrow(response.code)
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Could not create Drive backup folder (HTTP ${response.code}).")
            }
            return JSONObject(body).getString("id")
        }
    }

    private fun findFolderId(accessToken: String, name: String): String? {
        val escapedName = name.replace("\\", "\\\\").replace("'", "\\'")
        val query = "name = '$escapedName' and mimeType = '$FOLDER_MIME' and trashed = false"
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        val request = Request.Builder()
            .url("$DRIVE_FILES_URL?q=$encoded&fields=files(id)&pageSize=1&spaces=drive")
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            checkAuthOrThrow(response.code)
            if (!response.isSuccessful) return null
            val files = JSONObject(response.body?.string().orEmpty()).optJSONArray("files")
            if (files != null && files.length() > 0) {
                return files.getJSONObject(0).getString("id")
            }
            return null
        }
    }

    private fun findFileInFolder(
        accessToken: String,
        folderId: String,
        fileName: String,
    ): DriveBackupMetadata? {
        val escapedName = fileName.replace("\\", "\\\\").replace("'", "\\'")
        val escapedFolder = folderId.replace("\\", "\\\\").replace("'", "\\'")
        val query = "name = '$escapedName' and '$escapedFolder' in parents and trashed = false"
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        val request = Request.Builder()
            .url("$DRIVE_FILES_URL?q=$encoded&fields=files(id,name,size,modifiedTime)&orderBy=modifiedTime%20desc&pageSize=1&spaces=drive")
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            checkAuthOrThrow(response.code)
            if (!response.isSuccessful) return null
            val files = JSONObject(response.body?.string().orEmpty()).optJSONArray("files")
            if (files != null && files.length() > 0) {
                val obj = files.getJSONObject(0)
                return DriveBackupMetadata(
                    folderId = folderId,
                    fileId = obj.getString("id"),
                    fileName = obj.optString("name", fileName),
                    sizeBytes = obj.optString("size").toLongOrNull() ?: 0L,
                    modifiedTimeIso = obj.optString("modifiedTime", ""),
                )
            }
            return null
        }
    }

    private fun fetchFileMetadata(
        accessToken: String,
        fileId: String,
        folderId: String,
    ): DriveBackupMetadata? {
        val request = Request.Builder()
            .url("$DRIVE_FILES_URL/$fileId?fields=id,name,size,modifiedTime,trashed")
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            checkAuthOrThrow(response.code)
            if (!response.isSuccessful) return null
            val obj = JSONObject(response.body?.string().orEmpty())
            if (obj.optBoolean("trashed", false)) return null
            return DriveBackupMetadata(
                folderId = folderId,
                fileId = obj.getString("id"),
                fileName = obj.optString("name", BACKUP_FILE_NAME),
                sizeBytes = obj.optString("size").toLongOrNull() ?: 0L,
                modifiedTimeIso = obj.optString("modifiedTime", ""),
            )
        }
    }

    private fun fileExists(accessToken: String, fileId: String): Boolean {
        val request = Request.Builder()
            .url("$DRIVE_FILES_URL/$fileId?fields=id,trashed")
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            checkAuthOrThrow(response.code)
            if (!response.isSuccessful) return false
            val obj = JSONObject(response.body?.string().orEmpty())
            return !obj.optBoolean("trashed", false)
        }
    }

    private fun checkAuthOrThrow(statusCode: Int) {
        if (statusCode == 401 || statusCode == 403) {
            throw DriveAuthExpiredException()
        }
    }
}
