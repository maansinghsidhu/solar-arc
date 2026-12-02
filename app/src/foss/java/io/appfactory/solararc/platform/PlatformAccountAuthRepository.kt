package io.appfactory.solararc.platform

import android.app.Activity
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-GMS, 100% FOSS local account repository for F-Droid and GitHub Releases.
 * Contains zero Firebase, Google Sign-In, or network dependencies.
 */
class PlatformAccountAuthRepository() : AccountAuthRepository {
    @Suppress("UNUSED_PARAMETER")
    constructor(context: Context) : this()

    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val isFirebaseConfigured: Boolean = false
    override val supportsCloudAccount: Boolean = false

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> =
        Result.failure(UnsupportedOperationException("Cloud accounts are unavailable in the offline FOSS edition."))

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> =
        Result.failure(UnsupportedOperationException("Cloud accounts are unavailable in the offline FOSS edition."))

    override suspend fun signUpWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> =
        Result.failure(UnsupportedOperationException("Cloud accounts are unavailable in the offline FOSS edition."))

    override suspend fun sendPasswordReset(email: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("Cloud accounts are unavailable in the offline FOSS edition."))

    override suspend fun signOut() {
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun syncCloudBackup(
        backupJson: String,
        itemCount: Int,
        preferencesMap: Map<String, Any>,
    ): Result<CloudSyncResult> =
        Result.failure(UnsupportedOperationException("Use local JSON backup in the offline FOSS edition."))

    override suspend fun restoreCloudBackup(): Result<String?> =
        Result.failure(UnsupportedOperationException("Use local JSON restore in the offline FOSS edition."))

    override suspend fun deleteAccountAndCloudData(
        activity: Activity?,
        passwordForReauth: String?,
    ): DeleteAccountResult {
        _accountState.value = AccountState.SignedOut
        return DeleteAccountResult.Deleted
    }
}
