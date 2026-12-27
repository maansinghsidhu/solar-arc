package io.appfactory.solararc.ui.viewmodel

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.solararc.AppContainer
import io.appfactory.solararc.R
import io.appfactory.solararc.data.model.ThemeMode
import io.appfactory.solararc.data.model.UserPreferences
import io.appfactory.solararc.domain.math.SolarEphemerisEngine
import io.appfactory.solararc.platform.AccountState
import io.appfactory.solararc.platform.AppTier
import io.appfactory.solararc.platform.BillingCatalogState
import io.appfactory.solararc.platform.BillingPlanOption
import io.appfactory.solararc.platform.DeleteAccountResult
import io.appfactory.solararc.platform.DistributionInfo
import io.appfactory.solararc.platform.EntitlementSource
import io.appfactory.solararc.platform.ShareExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.time.LocalDate

enum class SettingsDataAction {
    EXPORT_DAILY_CSV,
    EXPORT_JSON_BACKUP,
    CLEAR_EXPORT_CACHE,
    SHARE_APP,
}

data class SettingsUiState(
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val isBillingLive: Boolean = false,
    val selectedBillingPlan: BillingPlanOption = BillingPlanOption.YEARLY,
    val billingCatalog: BillingCatalogState = BillingCatalogState(),
    val preferences: UserPreferences = UserPreferences(),
    val accountState: AccountState = AccountState.SignedOut,
    val supportsCloudAccount: Boolean = true,
    val isFirebaseConfigured: Boolean = false,
    val distributionChannel: String = DistributionInfo.CHANNEL,
    val isFossBuild: Boolean = DistributionInfo.IS_FOSS,
    val isAuthBusy: Boolean = false,
    val isSyncBusy: Boolean = false,
    val pendingDeleteReauth: DeleteAccountResult.RequiresRecentLogin? = null,
    val deleteErrorMessage: String? = null,
    val statusMessage: String? = null,
)

private data class EntitlementSnapshot(
    val tier: AppTier,
    val source: EntitlementSource,
    val selectedPlan: BillingPlanOption,
    val billingCatalog: BillingCatalogState,
)

private data class SettingsAsyncFlags(
    val authBusy: Boolean = false,
    val syncBusy: Boolean = false,
    val pendingReauth: DeleteAccountResult.RequiresRecentLogin? = null,
    val deleteError: String? = null,
    val status: String? = null,
)

// ViewModel coordinates preferences, account auth, backups, and Play Billing actions.
@Suppress("TooManyFunctions")
class SettingsViewModel(private val container: AppContainer, private val appContext: Context) : ViewModel() {
    private val asyncFlags = MutableStateFlow(SettingsAsyncFlags())

    private val entitlementFlow =
        combine(
            container.entitlementRepository.tier,
            container.entitlementRepository.source,
            container.entitlementRepository.selectedPlan,
            container.entitlementRepository.billingCatalog,
        ) { tier, source, selectedPlan, billingCatalog ->
            EntitlementSnapshot(tier, source, selectedPlan, billingCatalog)
        }

    val uiState: StateFlow<SettingsUiState> =
        combine(
            entitlementFlow,
            container.userPreferences.preferences,
            container.accountAuthRepository.accountState,
            asyncFlags,
        ) { entitlement, prefs, account, flags ->
            SettingsUiState(
                tier = entitlement.tier,
                entitlementSource = entitlement.source,
                isBillingLive = container.entitlementRepository.isBillingLive,
                selectedBillingPlan = entitlement.selectedPlan,
                billingCatalog = entitlement.billingCatalog,
                preferences = prefs,
                accountState = account,
                supportsCloudAccount = container.accountAuthRepository.supportsCloudAccount,
                isFirebaseConfigured = container.accountAuthRepository.isFirebaseConfigured,
                isAuthBusy = flags.authBusy,
                isSyncBusy = flags.syncBusy,
                pendingDeleteReauth = flags.pendingReauth,
                deleteErrorMessage = flags.deleteError,
                statusMessage = flags.status,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue =
            SettingsUiState(
                supportsCloudAccount = container.accountAuthRepository.supportsCloudAccount,
                isFirebaseConfigured = container.accountAuthRepository.isFirebaseConfigured,
            ),
        )

    fun selectBillingPlan(plan: BillingPlanOption) {
        viewModelScope.launch {
            container.entitlementRepository.selectPlan(plan)
        }
    }

    fun purchasePlan(plan: BillingPlanOption, activity: Activity?) {
        viewModelScope.launch {
            container.entitlementRepository
                .purchaseOrPreviewUpgrade(plan, activity)
                .onSuccess { newTier ->
                    if (newTier == AppTier.PRO) {
                        asyncFlags.value =
                            asyncFlags.value.copy(
                                status = appContext.getString(R.string.status_pro_unlocked_all),
                            )
                    }
                }.onFailure { err ->
                    asyncFlags.value =
                        asyncFlags.value.copy(
                            status = err.message ?: appContext.getString(R.string.status_no_active_purchases),
                        )
                }
        }
    }

    fun refreshEntitlements() {
        viewModelScope.launch {
            container.entitlementRepository.refreshEntitlements()
        }
    }

    fun toggleProPreview(enabled: Boolean) {
        viewModelScope.launch {
            val nextTier = if (enabled) AppTier.PRO else AppTier.FREE
            container.entitlementRepository.setPreviewTier(nextTier)
            asyncFlags.value =
                asyncFlags.value.copy(
                    status =
                    appContext.getString(
                        if (enabled) R.string.status_pro_unlocked_all else R.string.status_switched_free,
                    ),
                )
        }
    }

    fun restorePurchases() {
        viewModelScope.launch {
            val result = container.entitlementRepository.restorePurchases()
            val statusMsg =
                result.fold(
                    onSuccess = { restoredTier ->
                        val msgRes =
                            when {
                                restoredTier == AppTier.PRO -> R.string.status_pro_restored
                                container.entitlementRepository.isBillingLive -> R.string.status_no_active_purchases
                                else -> R.string.status_no_prior_purchases
                            }
                        appContext.getString(msgRes)
                    },
                    onFailure = { err ->
                        err.message ?: appContext.getString(R.string.status_no_active_purchases)
                    },
                )
            asyncFlags.value = asyncFlags.value.copy(status = statusMsg)
        }
    }

    fun updateDisplaySettings(
        themeMode: ThemeMode? = null,
        dynamicColor: Boolean? = null,
        metricUnits: Boolean? = null,
        use24Hour: Boolean? = null,
        hapticsEnabled: Boolean? = null,
    ) {
        viewModelScope.launch {
            themeMode?.let { container.userPreferences.setThemeMode(it) }
            dynamicColor?.let { container.userPreferences.setDynamicColor(it) }
            metricUnits?.let { container.userPreferences.setMetricUnits(it) }
            use24Hour?.let { container.userPreferences.set24HourTime(it) }
            hapticsEnabled?.let { container.userPreferences.setHapticsEnabled(it) }
        }
    }

    fun updateSensorSettings(
        simulatedCompass: Boolean? = null,
        autoDeclination: Boolean? = null,
        manualDeclinationDeg: Double? = null,
        arFovDegrees: Double? = null,
    ) {
        viewModelScope.launch {
            simulatedCompass?.let {
                container.userPreferences.setSimulatedCompass(it)
                container.compassSensorDataSource.setSimulationMode(it)
            }
            arFovDegrees?.let { container.userPreferences.setArFovDegrees(it) }
            if (autoDeclination != null || manualDeclinationDeg != null) {
                val current = uiState.value.preferences
                val nextAuto = autoDeclination ?: current.autoDeclinationEnabled
                val nextManual = manualDeclinationDeg ?: current.manualDeclinationDeg
                container.userPreferences.setDeclinationMode(autoEnabled = nextAuto, manualDegrees = nextManual)
                container.compassSensorDataSource.setDeclinationOverride(if (nextAuto) null else nextManual)
            }
        }
    }

    fun performDataAction(action: SettingsDataAction) {
        viewModelScope.launch {
            val msg =
                when (action) {
                    SettingsDataAction.EXPORT_DAILY_CSV -> runCsvExport(container, appContext)
                    SettingsDataAction.EXPORT_JSON_BACKUP -> runJsonBackupExport(container, appContext)
                    SettingsDataAction.CLEAR_EXPORT_CACHE ->
                        withContext(Dispatchers.IO) { runClearCache(appContext) }
                    SettingsDataAction.SHARE_APP -> runShareApp(appContext)
                }
            if (msg != null) asyncFlags.value = asyncFlags.value.copy(status = msg)
        }
    }

    fun importJsonBackup(rawJson: String? = null, uri: Uri? = null) {
        viewModelScope.launch {
            val resolvedJson =
                when {
                    rawJson != null -> rawJson
                    uri != null ->
                        when (val readResult = withContext(Dispatchers.IO) { readBoundedUriText(appContext, uri) }) {
                            is BackupUriReadResult.Success -> readResult.text
                            BackupUriReadResult.Empty -> {
                                asyncFlags.value =
                                    asyncFlags.value.copy(status = appContext.getString(R.string.status_backup_empty))
                                return@launch
                            }
                            BackupUriReadResult.TooLarge -> {
                                asyncFlags.value =
                                    asyncFlags.value.copy(
                                        status = appContext.getString(R.string.status_backup_too_large),
                                    )
                                return@launch
                            }
                            BackupUriReadResult.ReadError -> {
                                asyncFlags.value =
                                    asyncFlags.value.copy(
                                        status = appContext.getString(R.string.status_backup_read_failed),
                                    )
                                return@launch
                            }
                        }
                    else -> return@launch
                }
            val res = container.backupRepository.importBackupJson(resolvedJson)
            val msg =
                res.fold(
                    onSuccess = { count -> appContext.getString(R.string.status_imported_items, count) },
                    onFailure = { appContext.getString(R.string.status_invalid_backup_json) },
                )
            asyncFlags.value = asyncFlags.value.copy(status = msg)
        }
    }

    fun syncCloud(restore: Boolean = false) {
        viewModelScope.launch {
            asyncFlags.value = asyncFlags.value.copy(syncBusy = true)
            val msg =
                if (restore) {
                    performCloudRestore(container, appContext)
                } else {
                    performCloudPush(container, uiState.value.preferences, appContext)
                }
            asyncFlags.value = asyncFlags.value.copy(syncBusy = false, status = msg)
        }
    }

    fun signOut() {
        viewModelScope.launch {
            container.accountAuthRepository.signOut()
            container.userPreferences.setLastCloudSyncEpochMs(null)
            asyncFlags.value =
                asyncFlags.value.copy(
                    status = appContext.getString(R.string.status_signed_out),
                )
        }
    }

    fun requestDeleteAccount(activity: Activity?, passwordForReauth: String? = null) {
        viewModelScope.launch {
            asyncFlags.value = asyncFlags.value.copy(authBusy = true, deleteError = null)
            when (
                val result =
                    container.accountAuthRepository.deleteAccountAndCloudData(
                        activity = activity,
                        passwordForReauth = passwordForReauth,
                    )
            ) {
                is DeleteAccountResult.Deleted -> {
                    asyncFlags.value =
                        asyncFlags.value.copy(
                            authBusy = false,
                            pendingReauth = null,
                            deleteError = null,
                            status = appContext.getString(R.string.status_account_deleted),
                        )
                    container.userPreferences.setLastCloudSyncEpochMs(null)
                }
                is DeleteAccountResult.RequiresRecentLogin -> {
                    asyncFlags.value =
                        asyncFlags.value.copy(
                            authBusy = false,
                            pendingReauth = result,
                            deleteError = null,
                        )
                }
                is DeleteAccountResult.Failure -> {
                    asyncFlags.value =
                        asyncFlags.value.copy(
                            authBusy = false,
                            deleteError = result.message,
                        )
                }
            }
        }
    }

    fun clearTransientState(
        clearStatus: Boolean = false,
        dismissReauth: Boolean = false,
        statusMessage: String? = null,
    ) {
        asyncFlags.value =
            asyncFlags.value.copy(
                status =
                when {
                    statusMessage != null -> statusMessage
                    clearStatus -> null
                    else -> asyncFlags.value.status
                },
                pendingReauth = if (dismissReauth) null else asyncFlags.value.pendingReauth,
                deleteError = if (dismissReauth) null else asyncFlags.value.deleteError,
            )
    }

    companion object {
        fun factory(container: AppContainer, context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    SettingsViewModel(container, context.applicationContext) as T
            }
    }
}

private suspend fun runCsvExport(container: AppContainer, appContext: Context): String {
    val loc = container.locationRepository.activeLocation.firstOrNull()
        ?: return appContext.getString(R.string.status_select_location_first)
    val prepared =
        withContext(Dispatchers.IO) {
            val zone = loc.resolveZoneId()
            val summary = SolarEphemerisEngine.calculateDay(LocalDate.now(zone), loc.toGeoCoordinate(), zone)
            val csv = container.backupRepository.exportDailyEphemerisCsv(summary)
            val fileUri =
                ShareExportHelper.prepareTextFile(
                    context = appContext,
                    fileName = "solararc_${loc.id}_${summary.date}.csv",
                    content = csv,
                )
            csv to fileUri
        }
    val (csv, fileUri) = prepared
    val ok =
        fileUri != null &&
            ShareExportHelper.launchFileShareChooser(
                context = appContext,
                uri = fileUri,
                mimeType = "text/csv",
                previewText = csv,
                chooserTitle = appContext.getString(R.string.chooser_export_csv),
            )
    return if (ok) {
        appContext.getString(R.string.status_csv_exported, loc.name)
    } else {
        appContext.getString(R.string.status_csv_failed)
    }
}

private suspend fun runJsonBackupExport(container: AppContainer, appContext: Context): String {
    val json = container.backupRepository.exportBackupJson()
    val fileUri =
        withContext(Dispatchers.IO) {
            ShareExportHelper.prepareTextFile(
                context = appContext,
                fileName = "solararc_backup.json",
                content = json,
            )
        }
    val ok =
        fileUri != null &&
            ShareExportHelper.launchFileShareChooser(
                context = appContext,
                uri = fileUri,
                mimeType = "application/json",
                previewText = json,
                chooserTitle = appContext.getString(R.string.chooser_export_json),
            )
    return appContext.getString(if (ok) R.string.status_json_exported else R.string.status_json_failed)
}

internal sealed interface BackupUriReadResult {
    data class Success(val text: String) : BackupUriReadResult
    data object Empty : BackupUriReadResult
    data object TooLarge : BackupUriReadResult
    data object ReadError : BackupUriReadResult
}

internal fun readBoundedUriText(
    context: Context,
    uri: Uri,
    maxBytes: Int = MAX_BACKUP_IMPORT_BYTES,
): BackupUriReadResult = runCatching {
    val stream = context.contentResolver.openInputStream(uri) ?: return@runCatching BackupUriReadResult.ReadError
    stream.use { input ->
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        val out = ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) return@runCatching BackupUriReadResult.TooLarge
            out.write(buffer, 0, read)
        }
        val text = out.toString(Charsets.UTF_8.name())
        if (text.isBlank()) BackupUriReadResult.Empty else BackupUriReadResult.Success(text)
    }
}.getOrElse { BackupUriReadResult.ReadError }

private const val MAX_BACKUP_IMPORT_BYTES = 2 * 1024 * 1024

private fun runClearCache(appContext: Context): String {
    val removed = ShareExportHelper.clearExportCache(appContext)
    return if (removed > 0) {
        appContext.getString(R.string.status_cache_cleared, removed)
    } else {
        appContext.getString(R.string.status_cache_clean)
    }
}

private fun runShareApp(appContext: Context): String? {
    val shareText = appContext.getString(R.string.share_app_text)
    val ok =
        ShareExportHelper.sharePlainText(
            context = appContext,
            subject = appContext.getString(R.string.share_app_subject),
            text = shareText,
            chooserTitle = appContext.getString(R.string.chooser_share_app),
        )
    return if (ok) null else appContext.getString(R.string.status_share_failed)
}

private suspend fun performCloudPush(container: AppContainer, prefs: UserPreferences, appContext: Context): String {
    val payload = container.backupRepository.exportBackupPayload()
    val prefsMap = buildSyncPreferencesMap(prefs)
    val res = container.accountAuthRepository.syncCloudBackup(payload.json, payload.itemCount, prefsMap)
    return res.fold(
        onSuccess = { syncResult ->
            container.userPreferences.setLastCloudSyncEpochMs(syncResult.syncedAtEpochMs)
            if (syncResult.isPreview) {
                appContext.getString(R.string.status_preview_sync_saved, syncResult.itemCount)
            } else {
                appContext.getString(R.string.status_cloud_sync_saved, syncResult.itemCount)
            }
        },
        onFailure = { it.message ?: appContext.getString(R.string.status_cloud_sync_failed) },
    )
}

private suspend fun performCloudRestore(container: AppContainer, appContext: Context): String {
    val res = container.accountAuthRepository.restoreCloudBackup()
    return res.fold(
        onSuccess = { json ->
            if (json.isNullOrBlank()) {
                appContext.getString(R.string.status_cloud_no_backup)
            } else {
                container.backupRepository.importBackupJson(json).fold(
                    onSuccess = { count -> appContext.getString(R.string.status_cloud_restored, count) },
                    onFailure = { appContext.getString(R.string.status_cloud_bad_format) },
                )
            }
        },
        onFailure = { it.message ?: appContext.getString(R.string.status_cloud_restore_failed) },
    )
}

private fun buildSyncPreferencesMap(prefs: UserPreferences): Map<String, Any> = mapOf(
    "useMetricUnits" to prefs.useMetricUnits,
    "use24HourTime" to prefs.use24HourTime,
    "dynamicColorEnabled" to prefs.dynamicColorEnabled,
    "themeMode" to prefs.themeMode.name,
    "hapticsEnabled" to prefs.hapticsEnabled,
    "defaultObjectHeightMeters" to prefs.defaultObjectHeightMeters,
    "simulatedCompassEnabled" to prefs.simulatedCompassEnabled,
    "autoDeclinationEnabled" to prefs.autoDeclinationEnabled,
    "manualDeclinationDeg" to prefs.manualDeclinationDeg,
    "arFovDegrees" to prefs.arFovDegrees,
)
