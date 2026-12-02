package io.appfactory.solararc

import android.app.Activity
import io.appfactory.solararc.platform.AccountAuthRepository
import io.appfactory.solararc.platform.AccountState
import io.appfactory.solararc.platform.AuthMethod
import io.appfactory.solararc.platform.CloudSyncResult
import io.appfactory.solararc.platform.DeleteAccountResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeAccountAuthRepository(
    override val supportsCloudAccount: Boolean = true,
    override val isFirebaseConfigured: Boolean = true,
) : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    var requireRecentLoginOnDelete: Boolean = false
    var cloudBackupStored: String? = null
    var failNextError: String? = null
    var lastResetEmailSent: String? = null
    var cloudWipeCount: Int = 0

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> {
        failNextError?.let { msg ->
            failNextError = null
            return Result.failure(IllegalStateException(msg))
        }
        val user =
            AccountState.SignedIn(
                uid = "uid-google-1",
                displayName = "Ada Lovelace",
                email = "ada@observatory.dev",
                provider = "Google",
            )
        _accountState.value = user
        return Result.success(user)
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> {
        failNextError?.let { msg ->
            failNextError = null
            return Result.failure(IllegalStateException(msg))
        }
        val user =
            AccountState.SignedIn(
                uid = "uid-email-1",
                displayName = "Email User",
                email = email.trim(),
                provider = "Email",
            )
        _accountState.value = user
        return Result.success(user)
    }

    override suspend fun signUpWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        failNextError?.let { msg ->
            failNextError = null
            return Result.failure(IllegalStateException(msg))
        }
        val user =
            AccountState.SignedIn(
                uid = "uid-email-new",
                displayName = displayName.ifBlank { "Explorer" },
                email = email.trim(),
                provider = "Email",
            )
        _accountState.value = user
        return Result.success(user)
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        lastResetEmailSent = email.trim()
        return Result.success(Unit)
    }

    override suspend fun signOut() {
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun syncCloudBackup(
        backupJson: String,
        itemCount: Int,
        preferencesMap: Map<String, Any>,
    ): Result<CloudSyncResult> {
        cloudBackupStored = backupJson
        return Result.success(CloudSyncResult(syncedAtEpochMs = 1_750_000_000_000L, itemCount = itemCount))
    }

    override suspend fun restoreCloudBackup(): Result<String?> = Result.success(cloudBackupStored)

    override suspend fun deleteAccountAndCloudData(
        activity: Activity?,
        passwordForReauth: String?,
    ): DeleteAccountResult {
        val current = _accountState.value as? AccountState.SignedIn
        return when {
            current == null -> DeleteAccountResult.Deleted
            requireRecentLoginOnDelete && passwordForReauth.isNullOrBlank() ->
                DeleteAccountResult.RequiresRecentLogin(AuthMethod.EMAIL_PASSWORD, current.email)
            passwordForReauth == "wrongpass" ->
                DeleteAccountResult.Failure("Incorrect password.")
            else -> {
                cloudWipeCount++
                cloudBackupStored = null
                _accountState.value = AccountState.SignedOut
                DeleteAccountResult.Deleted
            }
        }
    }
}
