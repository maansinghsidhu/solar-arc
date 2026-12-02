package io.appfactory.solararc.ui.viewmodel

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.solararc.AppContainer
import io.appfactory.solararc.data.model.ThemeMode
import io.appfactory.solararc.data.model.UserPreferences
import io.appfactory.solararc.domain.math.SolarEphemerisEngine
import io.appfactory.solararc.platform.AccountState
import io.appfactory.solararc.platform.AppTier
import io.appfactory.solararc.platform.DeleteAccountResult
import io.appfactory.solararc.platform.DistributionInfo
import io.appfactory.solararc.platform.EntitlementSource
import io.appfactory.solararc.platform.ShareExportHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class SettingsUiState(
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val isBillingLive: Boolean = false,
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

private data class SettingsAsyncFlags(
    val authBusy: Boolean = false,
    val syncBusy: Boolean = false,
    val pendingReauth: DeleteAccountResult.RequiresRecentLogin? = null,
    val deleteError: String? = null,
    val status: String? = null,
)

class SettingsViewModel(private val container: AppContainer, private val appContext: Context) : ViewModel() {
    private val asyncFlags = MutableStateFlow(SettingsAsyncFlags())

    val uiState: StateFlow<SettingsUiState> =
        combine(
            container.entitlementRepository.tier,
            container.entitlementRepository.source,
            container.userPreferences.preferences,
            container.accountAuthRepository.accountState,
            asyncFlags,
        ) { tier, source, prefs, account, flags ->
            SettingsUiState(
                tier = tier,
                entitlementSource = source,
                isBillingLive = container.entitlementRepository.isBillingLive,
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

    fun toggleProPreview(enabled: Boolean) {
        viewModelScope.launch {
            val nextTier = if (enabled) AppTier.PRO else AppTier.FREE
            container.entitlementRepository.setPreviewTier(nextTier)
            asyncFlags.value =
                asyncFlags.value.copy(
                    status = if (enabled) "SolarArc Pro unlocked — all tools active" else "Switched to Free tier",
                )
        }
    }

    fun restorePurchases() {
        viewModelScope.launch {
            container.entitlementRepository.refreshEntitlements()
            val msg =
                when {
                    container.entitlementRepository.tier.value == AppTier.PRO ->
                        "SolarArc Pro entitlement restored"
                    container.entitlementRepository.isBillingLive ->
                        "No active SolarArc Pro purchases found for this Google Play account"
                    else ->
                        "No prior Play Store purchases found. Try Pro Preview below to explore Pro tools."
                }
            asyncFlags.value = asyncFlags.value.copy(status = msg)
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

    fun exportDailyCsv() {
        viewModelScope.launch {
            val loc = container.locationRepository.activeLocation.firstOrNull()
            if (loc == null) {
                asyncFlags.value = asyncFlags.value.copy(status = "Select an active location first")
            } else {
                val zone = loc.resolveZoneId()
                val summary = SolarEphemerisEngine.calculateDay(LocalDate.now(zone), loc.toGeoCoordinate(), zone)
                val csv = container.backupRepository.exportDailyEphemerisCsv(summary)
                val ok =
                    ShareExportHelper.shareTextFile(
                        context = appContext,
                        fileName = "solararc_${loc.id}_${summary.date}.csv",
                        mimeType = "text/csv",
                        content = csv,
                        chooserTitle = "Export Solar Ephemeris CSV",
                    )
                val msg =
                    if (ok) "Exported ${loc.name} daily ephemeris CSV" else "Could not open share sheet for CSV export"
                asyncFlags.value = asyncFlags.value.copy(status = msg)
            }
        }
    }

    fun exportJsonBackup() {
        viewModelScope.launch {
            val json = container.backupRepository.exportBackupJson()
            val ok =
                ShareExportHelper.shareTextFile(
                    context = appContext,
                    fileName = "solararc_backup.json",
                    mimeType = "application/json",
                    content = json,
                    chooserTitle = "Export SolarArc JSON Backup",
                )
            val msg = if (ok) "Exported SolarArc JSON backup" else "Could not open share sheet for JSON backup"
            asyncFlags.value = asyncFlags.value.copy(status = msg)
        }
    }

    fun importJsonBackup(rawJson: String) {
        viewModelScope.launch {
            val res = container.backupRepository.importBackupJson(rawJson)
            val msg =
                res.fold(
                    onSuccess = { count -> "Imported $count saved items" },
                    onFailure = { "Invalid backup JSON format" },
                )
            asyncFlags.value = asyncFlags.value.copy(status = msg)
        }
    }

    fun clearExportCache() {
        viewModelScope.launch {
            val removed = ShareExportHelper.clearExportCache(appContext)
            val msg =
                if (removed > 0) {
                    "Cleared $removed cached export file(s)"
                } else {
                    "Export cache is already clean"
                }
            asyncFlags.value = asyncFlags.value.copy(status = msg)
        }
    }

    fun shareApp() {
        val shareText =
            "Check out SolarArc — 100% offline sun, moon & golden-hour ephemeris, astrolabe compass, " +
                "and shadow planner for Android: https://github.com/maansinghsidhu/solar-arc"
        val ok =
            ShareExportHelper.sharePlainText(
                context = appContext,
                subject = "SolarArc — Golden Hour & Sun Compass",
                text = shareText,
                chooserTitle = "Share SolarArc",
            )
        if (!ok) {
            asyncFlags.value = asyncFlags.value.copy(status = "Could not open share sheet")
        }
    }

    fun syncCloudNow() {
        viewModelScope.launch {
            asyncFlags.value = asyncFlags.value.copy(syncBusy = true)
            val payload = container.backupRepository.exportBackupPayload()
            val prefsMap = buildSyncPreferencesMap(uiState.value.preferences)
            val res = container.accountAuthRepository.syncCloudBackup(payload.json, payload.itemCount, prefsMap)
            res.onSuccess { syncResult ->
                container.userPreferences.setLastCloudSyncEpochMs(syncResult.syncedAtEpochMs)
                val label =
                    if (syncResult.isPreview) {
                        "Preview sync saved (${syncResult.itemCount} items)"
                    } else {
                        "Cloud backup synced (${syncResult.itemCount} items)"
                    }
                asyncFlags.value = asyncFlags.value.copy(syncBusy = false, status = label)
            }.onFailure { err ->
                asyncFlags.value =
                    asyncFlags.value.copy(
                        syncBusy = false,
                        status = err.message ?: "Cloud sync failed",
                    )
            }
        }
    }

    fun restoreFromCloud() {
        viewModelScope.launch {
            asyncFlags.value = asyncFlags.value.copy(syncBusy = true)
            val res = container.accountAuthRepository.restoreCloudBackup()
            val msg =
                res.fold(
                    onSuccess = { json ->
                        if (json.isNullOrBlank()) {
                            "No cloud backup found yet for this account"
                        } else {
                            container.backupRepository.importBackupJson(json).fold(
                                onSuccess = { count -> "Restored $count items from cloud backup" },
                                onFailure = { "Cloud backup format could not be read" },
                            )
                        }
                    },
                    onFailure = { it.message ?: "Could not restore cloud backup" },
                )
            asyncFlags.value = asyncFlags.value.copy(syncBusy = false, status = msg)
        }
    }

    fun signOut() {
        viewModelScope.launch {
            container.accountAuthRepository.signOut()
            container.userPreferences.setLastCloudSyncEpochMs(null)
            asyncFlags.value =
                asyncFlags.value.copy(
                    status = "Signed out. Your local locations and plans stay safe on this device.",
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
                    container.userPreferences.setLastCloudSyncEpochMs(null)
                    asyncFlags.value =
                        asyncFlags.value.copy(
                            authBusy = false,
                            pendingReauth = null,
                            deleteError = null,
                            status = "Account and cloud data deleted. Returned to offline mode.",
                        )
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

    fun dismissDeleteReauth() {
        asyncFlags.value = asyncFlags.value.copy(pendingReauth = null, deleteError = null)
    }

    fun clearStatusMessage() {
        asyncFlags.value = asyncFlags.value.copy(status = null)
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

    companion object {
        fun factory(container: AppContainer, context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    SettingsViewModel(container, context.applicationContext) as T
            }
    }
}
