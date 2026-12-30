package com.example.cloud

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.FinanceRepository
import com.example.data.local.SettingsStore
import com.example.data.local.TakaTrackDatabase
import com.example.util.getCurrentIsoTimestamp
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

object DailyDriveBackupScheduler {
    private const val UNIQUE_WORK_NAME = "takatrack_daily_drive_backup"

    fun schedule(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<DailyDriveBackupWorker>(24, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
    }
}

/**
 * Runs once every 24 hours when connected to a network to silently upload the latest
 * TakaTrack JSON backup to the user's Google Drive ("TakaTrack Backups" folder).
 */
class DailyDriveBackupWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settingsStore = SettingsStore(applicationContext)
        val snapshot = settingsStore.snapshotFlow.first()
        val driveState = snapshot.googleDrive
        if (!driveState.isSignedIn || !driveState.dailyBackupEnabled) {
            return Result.success()
        }

        val authResult = GoogleAuthManager.authorizeDriveAccess(applicationContext)
        val accessToken = when (authResult) {
            is DriveAuthResult.Authorized -> authResult.accessToken
            is DriveAuthResult.NeedsConsent -> {
                settingsStore.setDriveLastError("Reconnect Google Drive to resume daily backups.")
                return Result.failure()
            }
            is DriveAuthResult.Error -> {
                return if (runAttemptCount < 3) Result.retry() else {
                    settingsStore.setDriveLastError(authResult.message)
                    Result.failure()
                }
            }
        }

        val db = TakaTrackDatabase.getInstance(applicationContext)
        val repo = FinanceRepository(applicationContext, db.financeDao(), settingsStore)
        val json = repo.exportBackupJson()

        val uploadResult = GoogleDriveBackupClient.uploadOrUpdateDailyBackup(
            accessToken = accessToken,
            jsonContent = json,
            existingFolderId = driveState.driveFolderId,
            existingFileId = driveState.driveFileId,
        )

        return if (uploadResult.isSuccess) {
            val meta = uploadResult.getOrThrow()
            settingsStore.saveDriveBackupResult(
                folderId = meta.folderId,
                fileId = meta.fileId,
                epochMs = System.currentTimeMillis(),
                iso = meta.modifiedTimeIso.ifBlank { getCurrentIsoTimestamp() },
                sizeBytes = meta.sizeBytes,
            )
            Result.success()
        } else {
            val error = uploadResult.exceptionOrNull()
            if (error is DriveAuthExpiredException) {
                settingsStore.setDriveLastError(error.message)
                Result.failure()
            } else if (runAttemptCount < 3) {
                Result.retry()
            } else {
                settingsStore.setDriveLastError(error?.message ?: "Daily backup failed.")
                Result.failure()
            }
        }
    }
}
