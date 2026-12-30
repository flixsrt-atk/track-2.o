package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppTextScale
import com.example.model.ColorSource
import com.example.model.FinanceSettings
import com.example.model.GoogleDriveBackupState
import com.example.model.ThemeBrightnessMode
import com.example.model.ThemeSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "takatrack_settings")

data class StoredSettingsSnapshot(
    val hasOnboarded: Boolean,
    val settings: FinanceSettings,
    val googleDrive: GoogleDriveBackupState = GoogleDriveBackupState(),
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val HAS_ONBOARDED = booleanPreferencesKey("has_onboarded")
        val MONTHLY_BUDGET = doublePreferencesKey("monthly_budget")
        val MONTHLY_SAVINGS_TARGET = doublePreferencesKey("monthly_savings_target")
        val MANUAL_DAILY_BUDGET = doublePreferencesKey("manual_daily_budget")
        val AUTO_DAILY_BUDGET = booleanPreferencesKey("auto_daily_budget")
        val CARD_LINKED_ACCOUNT_ID = stringPreferencesKey("card_linked_account_id")
        val PHOTO_OPACITY = floatPreferencesKey("photo_opacity")
        val PHOTO_BLUR_DP = floatPreferencesKey("photo_blur_dp")
        val AUDIO_VOLUME = floatPreferencesKey("audio_volume")
        val AUDIO_AUTO_RESUME = booleanPreferencesKey("audio_auto_resume")
        val SOUND_EFFECTS_ENABLED = booleanPreferencesKey("sound_effects_enabled")
        val LEGACY_THEME_MODE = stringPreferencesKey("theme_mode")
        val BRIGHTNESS_MODE = stringPreferencesKey("brightness_mode")
        val COLOR_SOURCE_WIRE = stringPreferencesKey("color_source_wire")
        val TEXT_SCALE = stringPreferencesKey("text_scale")
        val MORE_COLOR_OPTIONS_EXPANDED = booleanPreferencesKey("more_color_options_expanded")
        val PHOTO_PATH = stringPreferencesKey("photo_path")
        val PHOTO_NAME = stringPreferencesKey("photo_name")
        val AUDIO_PATH = stringPreferencesKey("audio_path")
        val AUDIO_NAME = stringPreferencesKey("audio_name")

        // Non-sensitive Google Drive backup metadata (OAuth access tokens are never saved to disk)
        val DRIVE_SIGNED_IN = booleanPreferencesKey("drive_signed_in")
        val DRIVE_EMAIL = stringPreferencesKey("drive_email")
        val DRIVE_DISPLAY_NAME = stringPreferencesKey("drive_display_name")
        val DRIVE_PHOTO_URL = stringPreferencesKey("drive_photo_url")
        val DRIVE_DAILY_BACKUP_ENABLED = booleanPreferencesKey("drive_daily_backup_enabled")
        val DRIVE_FOLDER_ID = stringPreferencesKey("drive_folder_id")
        val DRIVE_FILE_ID = stringPreferencesKey("drive_file_id")
        val DRIVE_LAST_BACKUP_EPOCH = longPreferencesKey("drive_last_backup_epoch")
        val DRIVE_LAST_BACKUP_ISO = stringPreferencesKey("drive_last_backup_iso")
        val DRIVE_LAST_BACKUP_SIZE = longPreferencesKey("drive_last_backup_size")
        val DRIVE_LAST_ERROR = stringPreferencesKey("drive_last_error")
    }

    val snapshotFlow: Flow<StoredSettingsSnapshot> = context.settingsDataStore.data.map { prefs ->
        val rawBrightness = prefs[Keys.BRIGHTNESS_MODE] ?: prefs[Keys.LEGACY_THEME_MODE]
        val theme = ThemeSettings(
            photoOpacity = (prefs[Keys.PHOTO_OPACITY] ?: 0.22f).coerceIn(0.05f, 0.65f),
            photoBlurDp = (prefs[Keys.PHOTO_BLUR_DP] ?: 4f).coerceIn(0f, 20f),
            audioVolume = (prefs[Keys.AUDIO_VOLUME] ?: 0.45f).coerceIn(0f, 1f),
            audioAutoResume = prefs[Keys.AUDIO_AUTO_RESUME] ?: true,
            soundEffectsEnabled = prefs[Keys.SOUND_EFFECTS_ENABLED] ?: true,
            brightnessMode = ThemeBrightnessMode.fromKey(rawBrightness),
            colorSource = ColorSource.deserialize(prefs[Keys.COLOR_SOURCE_WIRE]),
            textScale = AppTextScale.fromKey(prefs[Keys.TEXT_SCALE]),
            moreColorOptionsExpanded = prefs[Keys.MORE_COLOR_OPTIONS_EXPANDED] ?: false,
            photoPath = prefs[Keys.PHOTO_PATH]?.takeIf { it.isNotBlank() },
            photoName = prefs[Keys.PHOTO_NAME]?.takeIf { it.isNotBlank() },
            audioPath = prefs[Keys.AUDIO_PATH]?.takeIf { it.isNotBlank() },
            audioName = prefs[Keys.AUDIO_NAME]?.takeIf { it.isNotBlank() },
        )
        val driveState = GoogleDriveBackupState(
            isSignedIn = prefs[Keys.DRIVE_SIGNED_IN] ?: false,
            email = prefs[Keys.DRIVE_EMAIL]?.takeIf { it.isNotBlank() },
            displayName = prefs[Keys.DRIVE_DISPLAY_NAME]?.takeIf { it.isNotBlank() },
            photoUrl = prefs[Keys.DRIVE_PHOTO_URL]?.takeIf { it.isNotBlank() },
            dailyBackupEnabled = prefs[Keys.DRIVE_DAILY_BACKUP_ENABLED] ?: true,
            driveFolderId = prefs[Keys.DRIVE_FOLDER_ID]?.takeIf { it.isNotBlank() },
            driveFileId = prefs[Keys.DRIVE_FILE_ID]?.takeIf { it.isNotBlank() },
            lastBackupEpochMs = prefs[Keys.DRIVE_LAST_BACKUP_EPOCH],
            lastBackupIso = prefs[Keys.DRIVE_LAST_BACKUP_ISO]?.takeIf { it.isNotBlank() },
            lastBackupSizeBytes = prefs[Keys.DRIVE_LAST_BACKUP_SIZE],
            lastError = prefs[Keys.DRIVE_LAST_ERROR]?.takeIf { it.isNotBlank() },
        )
        StoredSettingsSnapshot(
            hasOnboarded = prefs[Keys.HAS_ONBOARDED] ?: false,
            settings = FinanceSettings(
                monthlyBudget = prefs[Keys.MONTHLY_BUDGET] ?: 35000.0,
                monthlySavingsTarget = prefs[Keys.MONTHLY_SAVINGS_TARGET] ?: 8000.0,
                manualDailyBudget = prefs[Keys.MANUAL_DAILY_BUDGET] ?: 900.0,
                autoDailyBudget = prefs[Keys.AUTO_DAILY_BUDGET] ?: true,
                cardLinkedToAccountId = prefs[Keys.CARD_LINKED_ACCOUNT_ID] ?: "bank",
                theme = theme,
            ),
            googleDrive = driveState,
        )
    }

    suspend fun setHasOnboarded(value: Boolean) {
        context.settingsDataStore.edit { it[Keys.HAS_ONBOARDED] = value }
    }

    suspend fun updateBudgetSettings(
        monthlyBudget: Double? = null,
        monthlySavingsTarget: Double? = null,
        manualDailyBudget: Double? = null,
        autoDailyBudget: Boolean? = null,
        cardLinkedToAccountId: String? = null,
    ) {
        context.settingsDataStore.edit { prefs ->
            monthlyBudget?.let { prefs[Keys.MONTHLY_BUDGET] = it.coerceAtLeast(0.0) }
            monthlySavingsTarget?.let { prefs[Keys.MONTHLY_SAVINGS_TARGET] = it.coerceAtLeast(0.0) }
            manualDailyBudget?.let { prefs[Keys.MANUAL_DAILY_BUDGET] = it.coerceAtLeast(0.0) }
            autoDailyBudget?.let { prefs[Keys.AUTO_DAILY_BUDGET] = it }
            cardLinkedToAccountId?.let { prefs[Keys.CARD_LINKED_ACCOUNT_ID] = it }
        }
    }

    suspend fun updateTheme(
        photoOpacity: Float? = null,
        photoBlurDp: Float? = null,
        audioVolume: Float? = null,
        audioAutoResume: Boolean? = null,
        soundEffectsEnabled: Boolean? = null,
        brightnessMode: ThemeBrightnessMode? = null,
        colorSource: ColorSource? = null,
        textScale: AppTextScale? = null,
        moreColorOptionsExpanded: Boolean? = null,
    ) {
        context.settingsDataStore.edit { prefs ->
            photoOpacity?.let { prefs[Keys.PHOTO_OPACITY] = it.coerceIn(0.05f, 0.65f) }
            photoBlurDp?.let { prefs[Keys.PHOTO_BLUR_DP] = it.coerceIn(0f, 20f) }
            audioVolume?.let { prefs[Keys.AUDIO_VOLUME] = it.coerceIn(0f, 1f) }
            audioAutoResume?.let { prefs[Keys.AUDIO_AUTO_RESUME] = it }
            soundEffectsEnabled?.let { prefs[Keys.SOUND_EFFECTS_ENABLED] = it }
            brightnessMode?.let {
                prefs[Keys.BRIGHTNESS_MODE] = it.key
                prefs[Keys.LEGACY_THEME_MODE] = it.key
            }
            colorSource?.let { prefs[Keys.COLOR_SOURCE_WIRE] = it.serialize() }
            textScale?.let { prefs[Keys.TEXT_SCALE] = it.key }
            moreColorOptionsExpanded?.let { prefs[Keys.MORE_COLOR_OPTIONS_EXPANDED] = it }
        }
    }

    suspend fun setPhotoMedia(path: String?, name: String?) {
        context.settingsDataStore.edit { prefs ->
            if (path.isNullOrBlank()) {
                prefs.remove(Keys.PHOTO_PATH)
                prefs.remove(Keys.PHOTO_NAME)
            } else {
                prefs[Keys.PHOTO_PATH] = path
                prefs[Keys.PHOTO_NAME] = name ?: "background.jpg"
            }
        }
    }

    suspend fun setAudioMedia(path: String?, name: String?) {
        context.settingsDataStore.edit { prefs ->
            if (path.isNullOrBlank()) {
                prefs.remove(Keys.AUDIO_PATH)
                prefs.remove(Keys.AUDIO_NAME)
            } else {
                prefs[Keys.AUDIO_PATH] = path
                prefs[Keys.AUDIO_NAME] = name ?: "ambient.mp3"
            }
        }
    }

    suspend fun saveGoogleAccount(
        email: String?,
        displayName: String?,
        photoUrl: String?,
    ) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.DRIVE_SIGNED_IN] = true
            if (!email.isNullOrBlank()) prefs[Keys.DRIVE_EMAIL] = email
            if (!displayName.isNullOrBlank()) prefs[Keys.DRIVE_DISPLAY_NAME] = displayName
            if (!photoUrl.isNullOrBlank()) prefs[Keys.DRIVE_PHOTO_URL] = photoUrl
            prefs.remove(Keys.DRIVE_LAST_ERROR)
        }
    }

    suspend fun setDailyBackupEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.DRIVE_DAILY_BACKUP_ENABLED] = enabled
        }
    }

    suspend fun saveDriveBackupResult(
        folderId: String,
        fileId: String,
        epochMs: Long,
        iso: String,
        sizeBytes: Long,
    ) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.DRIVE_FOLDER_ID] = folderId
            prefs[Keys.DRIVE_FILE_ID] = fileId
            prefs[Keys.DRIVE_LAST_BACKUP_EPOCH] = epochMs
            prefs[Keys.DRIVE_LAST_BACKUP_ISO] = iso
            prefs[Keys.DRIVE_LAST_BACKUP_SIZE] = sizeBytes
            prefs.remove(Keys.DRIVE_LAST_ERROR)
        }
    }

    suspend fun setDriveLastError(message: String?) {
        context.settingsDataStore.edit { prefs ->
            if (message.isNullOrBlank()) prefs.remove(Keys.DRIVE_LAST_ERROR)
            else prefs[Keys.DRIVE_LAST_ERROR] = message
        }
    }

    suspend fun clearGoogleDriveAccount() {
        context.settingsDataStore.edit { prefs ->
            prefs.remove(Keys.DRIVE_SIGNED_IN)
            prefs.remove(Keys.DRIVE_EMAIL)
            prefs.remove(Keys.DRIVE_DISPLAY_NAME)
            prefs.remove(Keys.DRIVE_PHOTO_URL)
            prefs.remove(Keys.DRIVE_FOLDER_ID)
            prefs.remove(Keys.DRIVE_FILE_ID)
            prefs.remove(Keys.DRIVE_LAST_BACKUP_EPOCH)
            prefs.remove(Keys.DRIVE_LAST_BACKUP_ISO)
            prefs.remove(Keys.DRIVE_LAST_BACKUP_SIZE)
            prefs.remove(Keys.DRIVE_LAST_ERROR)
        }
    }

    suspend fun resetAll() {
        context.settingsDataStore.edit { it.clear() }
    }
}
