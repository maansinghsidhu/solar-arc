package io.appfactory.solararc.platform

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import io.appfactory.solararc.BuildConfig
import io.appfactory.solararc.platform.PlatformAuthErrorMapper.friendlyAuthError
import io.appfactory.solararc.platform.PlatformAuthErrorMapper.friendlySyncError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/**
 * Play-flavor Google OAuth (Credential Manager) + Email/Password Firebase Auth (isolated tenant)
 * + Named Firestore Database (`solar-arc`) backup & safe account deletion.
 * Automatically falls back to a Local Preview session when `src/play/google-services.json` is absent.
 */
class PlatformAccountAuthRepository(private val context: Context) : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val supportsCloudAccount: Boolean = true

    private var previewCloudBackupJson: String? = null

    override val isFirebaseConfigured: Boolean
        get() = FirebaseApp.getApps(context).isNotEmpty()

    private fun resolveWebClientId(): String {
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) return BuildConfig.GOOGLE_WEB_CLIENT_ID
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (resId != 0) context.getString(resId) else ""
    }

    private fun tenantAuth(): FirebaseAuth = FirebaseAuth.getInstance().apply {
        val configuredTenantId = BuildConfig.FIREBASE_TENANT_ID.trim()
        if (configuredTenantId.isNotEmpty() && tenantId != configuredTenantId) {
            setTenantId(configuredTenantId)
        }
    }

    private fun firestore(): FirebaseFirestore {
        val dbId = BuildConfig.FIRESTORE_DATABASE_ID.trim().ifEmpty { "solar-arc" }
        return FirebaseFirestore.getInstance(FirebaseApp.getInstance(), dbId)
    }

    init {
        if (isFirebaseConfigured) {
            tenantAuth().currentUser?.let { user ->
                _accountState.value = user.toSignedInState()
            }
        }
    }

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> {
        val webClientId = resolveWebClientId()
        if (!isFirebaseConfigured || webClientId.isBlank() || activity == null) {
            val preview =
                AccountState.SignedIn(
                    uid = "preview-google-user",
                    displayName = "Google Preview User",
                    email = "preview@appfactory.local",
                    provider = "Google (Preview)",
                    isPreviewSession = true,
                )
            _accountState.value = preview
            return Result.success(preview)
        }

        return runCatching {
            val idToken = requestGoogleIdToken(activity, webClientId)
            val firebaseCred = GoogleAuthProvider.getCredential(idToken, null)
            val authResult = tenantAuth().signInWithCredential(firebaseCred).await()
            val user = checkNotNull(authResult.user) { "Could not complete Google Sign-In." }
            val signedIn = user.toSignedInState(fallbackProvider = "Google")
            _accountState.value = signedIn
            signedIn
        }.recoverCatching { throw IllegalStateException(friendlyAuthError(it), it) }
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> {
        val cleanEmail = email.trim()
        if (!isFirebaseConfigured) {
            val name = cleanEmail.substringBefore("@").ifBlank { "Observatory User" }
            val preview =
                AccountState.SignedIn(
                    uid = "preview-email-user",
                    displayName = name,
                    email = cleanEmail,
                    provider = "Email (Preview)",
                    isPreviewSession = true,
                )
            _accountState.value = preview
            return Result.success(preview)
        }

        return runCatching {
            val result = tenantAuth().signInWithEmailAndPassword(cleanEmail, password).await()
            val user = checkNotNull(result.user) { "Could not sign in right now." }
            val signedIn = user.toSignedInState(fallbackProvider = "Email")
            _accountState.value = signedIn
            signedIn
        }.recoverCatching { throw IllegalStateException(friendlyAuthError(it), it) }
    }

    override suspend fun signUpWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        val cleanEmail = email.trim()
        val cleanName = displayName.trim().ifBlank { cleanEmail.substringBefore("@") }
        if (!isFirebaseConfigured) {
            val preview =
                AccountState.SignedIn(
                    uid = "preview-email-user",
                    displayName = cleanName,
                    email = cleanEmail,
                    provider = "Email (Preview)",
                    isPreviewSession = true,
                )
            _accountState.value = preview
            return Result.success(preview)
        }

        return runCatching {
            val result = tenantAuth().createUserWithEmailAndPassword(cleanEmail, password).await()
            val user = checkNotNull(result.user) { "Could not create account right now." }
            if (cleanName.isNotBlank()) {
                val profileUpdate = UserProfileChangeRequest.Builder().setDisplayName(cleanName).build()
                runCatching { user.updateProfile(profileUpdate).await() }
            }
            val signedIn = user.toSignedInState(fallbackName = cleanName, fallbackProvider = "Email")
            _accountState.value = signedIn
            signedIn
        }.recoverCatching { throw IllegalStateException(friendlyAuthError(it), it) }
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your email address first."))
        }
        if (!isFirebaseConfigured) {
            return Result.success(Unit)
        }
        return runCatching {
            tenantAuth().sendPasswordResetEmail(cleanEmail).await()
            Unit
        }.recoverCatching { throw IllegalStateException(friendlyAuthError(it), it) }
    }

    override suspend fun signOut() {
        if (isFirebaseConfigured) {
            runCatching { tenantAuth().signOut() }
        }
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun syncCloudBackup(
        backupJson: String,
        itemCount: Int,
        preferencesMap: Map<String, Any>,
    ): Result<CloudSyncResult> {
        val current = _accountState.value as? AccountState.SignedIn
            ?: return Result.failure(IllegalStateException("Sign in first to sync your observatory."))

        val nowMs = System.currentTimeMillis()
        if (current.isPreviewSession || !isFirebaseConfigured) {
            previewCloudBackupJson = backupJson
            return Result.success(CloudSyncResult(syncedAtEpochMs = nowMs, itemCount = itemCount, isPreview = true))
        }

        val payloadBytes = backupJson.toByteArray(Charsets.UTF_8).size
        if (payloadBytes > MAX_FIRESTORE_BACKUP_BYTES) {
            return Result.failure(IllegalStateException("Backup exceeds the 512 KB cloud sync limit."))
        }

        return runCatching {
            val userDoc = firestore().collection("users").document(current.uid)
            val backupPayload =
                mapOf(
                    "updatedAtMs" to nowMs,
                    "payloadJson" to backupJson,
                    "itemCount" to itemCount.coerceIn(0, MAX_ITEM_COUNT),
                )
            userDoc.collection("backups").document("latest").set(backupPayload).await()

            val boundedPrefs =
                preferencesMap.entries
                    .take(MAX_PREF_KEYS - 1)
                    .associate { it.key to it.value }
                    .toMutableMap()
                    .apply { put("updatedAtMs", nowMs) }
            userDoc.collection("preferences").document("settings").set(boundedPrefs).await()

            CloudSyncResult(syncedAtEpochMs = nowMs, itemCount = itemCount, isPreview = false)
        }.recoverCatching { throw IllegalStateException(friendlySyncError(it), it) }
    }

    override suspend fun restoreCloudBackup(): Result<String?> {
        val current = _accountState.value as? AccountState.SignedIn
            ?: return Result.failure(IllegalStateException("Sign in first to restore from cloud."))
        if (current.isPreviewSession || !isFirebaseConfigured) {
            return Result.success(previewCloudBackupJson)
        }
        return runCatching {
            val snap =
                firestore()
                    .collection("users")
                    .document(current.uid)
                    .collection("backups")
                    .document("latest")
                    .get()
                    .await()
            snap.getString("payloadJson")
        }.recoverCatching { throw IllegalStateException(friendlySyncError(it), it) }
    }

    override suspend fun deleteAccountAndCloudData(
        activity: Activity?,
        passwordForReauth: String?,
    ): DeleteAccountResult {
        val current = _accountState.value as? AccountState.SignedIn
        val user = if (isFirebaseConfigured) tenantAuth().currentUser else null
        if (current == null || current.isPreviewSession || user == null) {
            previewCloudBackupJson = null
            _accountState.value = AccountState.SignedOut
            return DeleteAccountResult.Deleted
        }

        val method = resolveAuthMethod(user)
        val reauthFailure = reauthenticateIfNeeded(user, method, activity, passwordForReauth)
        return reauthFailure ?: wipeCloudDataAndDeleteUser(user, method)
    }

    private suspend fun reauthenticateIfNeeded(
        user: FirebaseUser,
        method: AuthMethod,
        activity: Activity?,
        passwordForReauth: String?,
    ): DeleteAccountResult? {
        val needsRecentAuth = isRecentLoginExpired(user)
        return when {
            !passwordForReauth.isNullOrBlank() ->
                performEmailReauth(user, passwordForReauth)
            method == AuthMethod.GOOGLE && activity != null && needsRecentAuth ->
                performGoogleReauth(user, activity)
            needsRecentAuth ->
                DeleteAccountResult.RequiresRecentLogin(method = method, email = user.email.orEmpty())
            else -> null
        }
    }

    private suspend fun performEmailReauth(user: FirebaseUser, password: String): DeleteAccountResult? = runCatching {
        val email = user.email.orEmpty()
        val cred = EmailAuthProvider.getCredential(email, password)
        user.reauthenticate(cred).await()
    }.exceptionOrNull()?.let { DeleteAccountResult.Failure(friendlyAuthError(it)) }

    private suspend fun performGoogleReauth(user: FirebaseUser, activity: Activity): DeleteAccountResult? {
        val webClientId = resolveWebClientId()
        return if (webClientId.isBlank()) {
            DeleteAccountResult.RequiresRecentLogin(AuthMethod.GOOGLE, user.email.orEmpty())
        } else {
            runCatching {
                val idToken = requestGoogleIdToken(activity, webClientId)
                val cred = GoogleAuthProvider.getCredential(idToken, null)
                user.reauthenticate(cred).await()
            }.exceptionOrNull()?.let { DeleteAccountResult.Failure(friendlyAuthError(it)) }
        }
    }

    private suspend fun wipeCloudDataAndDeleteUser(user: FirebaseUser, method: AuthMethod): DeleteAccountResult = try {
        val userDoc = firestore().collection("users").document(user.uid)
        deleteCollectionDocs(userDoc.collection("backups"))
        deleteCollectionDocs(userDoc.collection("preferences"))
        user.delete().await()
        runCatching { tenantAuth().signOut() }
        previewCloudBackupJson = null
        _accountState.value = AccountState.SignedOut
        DeleteAccountResult.Deleted
    } catch (_: FirebaseAuthRecentLoginRequiredException) {
        DeleteAccountResult.RequiresRecentLogin(method = method, email = user.email.orEmpty())
    } catch (err: Throwable) {
        DeleteAccountResult.Failure(friendlyAuthError(err))
    }

    private suspend fun deleteCollectionDocs(collection: CollectionReference) {
        val docs = collection.get().await().documents
        docs.forEach { it.reference.delete().await() }
    }

    private suspend fun requestGoogleIdToken(activity: Activity, webClientId: String): String {
        val googleIdOption =
            GetGoogleIdOption
                .Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
        val response = CredentialManager.create(activity).getCredential(activity, request)
        val googleCred = GoogleIdTokenCredential.createFrom(response.credential.data)
        return googleCred.idToken
    }

    private fun isRecentLoginExpired(user: FirebaseUser): Boolean {
        val lastSignIn = user.metadata?.lastSignInTimestamp ?: 0L
        if (lastSignIn <= 0L) return true
        return System.currentTimeMillis() - lastSignIn > RECENT_AUTH_WINDOW_MS
    }

    private fun resolveAuthMethod(user: FirebaseUser): AuthMethod {
        val providers = user.providerData.map { it.providerId }
        return if (EmailAuthProvider.PROVIDER_ID in providers) AuthMethod.EMAIL_PASSWORD else AuthMethod.GOOGLE
    }

    private fun FirebaseUser.toSignedInState(
        fallbackName: String = "SolarArc User",
        fallbackProvider: String = "Account",
    ): AccountState.SignedIn {
        val resolvedProvider =
            when {
                providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID } -> "Google"
                providerData.any { it.providerId == EmailAuthProvider.PROVIDER_ID } -> "Email"
                else -> fallbackProvider
            }
        return AccountState.SignedIn(
            uid = uid,
            displayName = displayName?.takeIf { it.isNotBlank() } ?: fallbackName,
            email = email.orEmpty(),
            provider = resolvedProvider,
            isPreviewSession = false,
        )
    }

    companion object {
        private const val RECENT_AUTH_WINDOW_MS = 4 * 60 * 1000L
        private const val MAX_FIRESTORE_BACKUP_BYTES = 524_288
        private const val MAX_ITEM_COUNT = 100_000
        private const val MAX_PREF_KEYS = 32
    }
}
