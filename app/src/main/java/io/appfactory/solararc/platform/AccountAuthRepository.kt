package io.appfactory.solararc.platform

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

sealed interface AccountState {
    data object SignedOut : AccountState

    data class SignedIn(
        val uid: String,
        val displayName: String,
        val email: String,
        val provider: String,
        val isPreviewSession: Boolean = false,
    ) : AccountState
}

enum class AuthMethod {
    GOOGLE,
    EMAIL_PASSWORD,
}

sealed interface DeleteAccountResult {
    data object Deleted : DeleteAccountResult

    data class RequiresRecentLogin(val method: AuthMethod, val email: String) : DeleteAccountResult

    data class Failure(val message: String) : DeleteAccountResult
}

data class CloudSyncResult(
    val syncedAtEpochMs: Long,
    val itemCount: Int,
    val isPreview: Boolean = false,
)

/**
 * Optional Google OAuth + Email/Password + Cloud Sync abstraction.
 * Never blocks offline-first launch; `foss` uses local-only profile storage and
 * `play` uses Credential Manager + isolated Firebase Auth Tenant + Named Firestore DB
 * (with Local Preview fallback when `google-services.json` is absent in CI).
 */
interface AccountAuthRepository {
    val accountState: StateFlow<AccountState>
    val isFirebaseConfigured: Boolean
    val supportsCloudAccount: Boolean

    suspend fun signInWithGoogle(activity: Activity? = null): Result<AccountState.SignedIn>

    suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn>

    suspend fun signUpWithEmail(displayName: String, email: String, password: String): Result<AccountState.SignedIn>

    suspend fun sendPasswordReset(email: String): Result<Unit>

    suspend fun signOut()

    suspend fun syncCloudBackup(
        backupJson: String,
        itemCount: Int,
        preferencesMap: Map<String, Any>,
    ): Result<CloudSyncResult>

    suspend fun restoreCloudBackup(): Result<String?>

    suspend fun deleteAccountAndCloudData(
        activity: Activity? = null,
        passwordForReauth: String? = null,
    ): DeleteAccountResult
}
