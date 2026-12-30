package com.example.cloud

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.BuildConfig
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class GoogleUserProfile(
    val email: String?,
    val displayName: String?,
    val photoUrl: String?,
)

sealed interface DriveAuthResult {
    data class Authorized(val accessToken: String) : DriveAuthResult
    data class NeedsConsent(val pendingIntent: PendingIntent) : DriveAuthResult
    data class Error(val message: String) : DriveAuthResult
}

/**
 * Handles Google Sign-In via Jetpack Credential Manager and least-privilege Google Drive
 * authorization (`drive.file`) via Play Services Identity AuthorizationClient.
 * Access tokens are kept strictly in memory and never persisted to disk or logs.
 */
object GoogleAuthManager {

    const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"

    private val requestedScopes = listOf(
        Scope("openid"),
        Scope("email"),
        Scope("profile"),
        Scope(DRIVE_FILE_SCOPE),
    )

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    /**
     * Attempts Credential Manager Sign-In with Google when GOOGLE_WEB_CLIENT_ID is configured.
     * Returns null profile if the Web Client ID isn't configured yet so the caller can proceed
     * directly to AuthorizationClient (which grants both identity and Drive access).
     */
    suspend fun signInWithCredentialManager(activity: Activity): Result<GoogleUserProfile?> {
        val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        if (webClientId.isBlank() || webClientId == "MY_GOOGLE_WEB_CLIENT_ID") {
            return Result.success(null)
        }
        return try {
            val credentialManager = CredentialManager.create(activity)
            val option = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val response = credentialManager.getCredential(activity, request)
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleId = GoogleIdTokenCredential.createFrom(credential.data)
                Result.success(
                    GoogleUserProfile(
                        email = googleId.id,
                        displayName = googleId.displayName,
                        photoUrl = googleId.profilePictureUri?.toString(),
                    )
                )
            } else {
                Result.failure(IllegalStateException("Unexpected Google credential type."))
            }
        } catch (_: GetCredentialCancellationException) {
            Result.failure(IllegalStateException("Google Sign-In was cancelled."))
        } catch (e: GetCredentialException) {
            Result.failure(IllegalStateException(e.errorMessage?.toString() ?: "Google Sign-In failed."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Requests an OAuth2 access token with least-privilege `drive.file` scope.
     * When the user already granted consent, returns immediately without showing UI —
     * making it safe for background daily backups via WorkManager.
     */
    suspend fun authorizeDriveAccess(context: Context): DriveAuthResult {
        val authRequest = AuthorizationRequest.builder()
            .setRequestedScopes(requestedScopes)
            .build()

        return try {
            val result = suspendCancellableCoroutine { cont ->
                Identity.getAuthorizationClient(context)
                    .authorize(authRequest)
                    .addOnSuccessListener { res ->
                        if (cont.isActive) cont.resume(res)
                    }
                    .addOnFailureListener { err ->
                        if (cont.isActive) cont.resumeWithException(err)
                    }
            }
            when {
                result.hasResolution() && result.pendingIntent != null ->
                    DriveAuthResult.NeedsConsent(result.pendingIntent!!)
                !result.accessToken.isNullOrBlank() ->
                    DriveAuthResult.Authorized(result.accessToken!!)
                else ->
                    DriveAuthResult.Error("Google Drive permission was not granted.")
            }
        } catch (e: Exception) {
            DriveAuthResult.Error(e.localizedMessage ?: "Unable to connect to Google Drive.")
        }
    }

    fun extractAccessTokenFromIntent(context: Context, data: Intent?): Result<String> {
        if (data == null) {
            return Result.failure(IllegalStateException("Google Drive authorization was cancelled."))
        }
        return try {
            val result = Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (!token.isNullOrBlank()) {
                Result.success(token)
            } else {
                Result.failure(IllegalStateException("No access token returned by Google."))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Authorization failed."))
        }
    }

    suspend fun fetchUserProfile(accessToken: String): GoogleUserProfile? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("https://www.googleapis.com/oauth2/v3/userinfo")
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string() ?: return@withContext null
                val json = JSONObject(body)
                GoogleUserProfile(
                    email = json.optString("email").takeIf { it.isNotBlank() },
                    displayName = json.optString("name").takeIf { it.isNotBlank() },
                    photoUrl = json.optString("picture").takeIf { it.isNotBlank() },
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun clearCredentialState(context: Context) {
        try {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        } catch (_: Exception) {
        }
    }
}
