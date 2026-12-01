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
    val distributionChannel: String = DistributionInfo.CHANNEL,
    val isFossBuild: Boolean = DistributionInfo.IS_FOSS,
    val statusMessage: String? = null,
)

class SettingsViewModel(private val container: AppContainer, private val appContext: Context) : ViewModel() {
    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> =
        combine(
            container.entitlementRepository.tier,
            container.entitlementRepository.source,
            container.userPreferences.preferences,
            container.accountAuthRepository.accountState,
            statusMessage,
        ) { tier, source, prefs, account, msg ->
            SettingsUiState(
                tier = tier,
                entitlementSource = source,
                isBillingLive = container.entitlementRepository.isBillingLive,
                preferences = prefs,
                accountState = account,
                statusMessage = msg,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState(),
        )

    fun toggleProPreview(enabled: Boolean) {
        viewModelScope.launch {
            val nextTier = if (enabled) AppTier.PRO else AppTier.FREE
            container.entitlementRepository.setPreviewTier(nextTier)
            statusMessage.value =
                if (enabled) "Pro Preview enabled — all tools unlocked" else "Switched back to Free tier"
        }
    }

    fun updateDisplaySettings(
        themeMode: ThemeMode? = null,
        dynamicColor: Boolean? = null,
        metricUnits: Boolean? = null,
        use24Hour: Boolean? = null,
    ) {
        viewModelScope.launch {
            themeMode?.let { container.userPreferences.setThemeMode(it) }
            dynamicColor?.let { container.userPreferences.setDynamicColor(it) }
            metricUnits?.let { container.userPreferences.setMetricUnits(it) }
            use24Hour?.let { container.userPreferences.set24HourTime(it) }
        }
    }

    fun updateSensorSettings(
        simulatedCompass: Boolean? = null,
        autoDeclination: Boolean? = null,
        manualDeclinationDeg: Double? = null,
    ) {
        viewModelScope.launch {
            simulatedCompass?.let { container.userPreferences.setSimulatedCompass(it) }
            if (autoDeclination != null || manualDeclinationDeg != null) {
                val current = uiState.value.preferences
                container.userPreferences.setDeclinationMode(
                    autoEnabled = autoDeclination ?: current.autoDeclinationEnabled,
                    manualDegrees = manualDeclinationDeg ?: current.manualDeclinationDeg,
                )
                val overrideVal =
                    if (autoDeclination ?: current.autoDeclinationEnabled) {
                        null
                    } else {
                        manualDeclinationDeg ?: current.manualDeclinationDeg
                    }
                container.compassSensorDataSource.setDeclinationOverride(overrideVal)
            }
        }
    }

    fun exportDailyCsv() {
        viewModelScope.launch {
            val loc = container.locationRepository.activeLocation.firstOrNull()
            if (loc == null) {
                statusMessage.value = "Select an active location first"
            } else {
                val zone = loc.resolveZoneId()
                val summary = SolarEphemerisEngine.calculateDay(LocalDate.now(zone), loc.toGeoCoordinate(), zone)
                val csv = container.backupRepository.exportDailyEphemerisCsv(summary)
                ShareExportHelper.shareTextFile(
                    context = appContext,
                    fileName = "solararc_${loc.id}_${summary.date}.csv",
                    mimeType = "text/csv",
                    content = csv,
                    chooserTitle = "Export Solar Ephemeris CSV",
                )
                statusMessage.value = "Exported ${loc.name} daily ephemeris CSV"
            }
        }
    }

    fun exportJsonBackup() {
        viewModelScope.launch {
            val json = container.backupRepository.exportBackupJson()
            ShareExportHelper.shareTextFile(
                context = appContext,
                fileName = "solararc_backup.json",
                mimeType = "application/json",
                content = json,
                chooserTitle = "Export SolarArc JSON Backup",
            )
            statusMessage.value = "Exported SolarArc JSON backup"
        }
    }

    fun importJsonBackup(rawJson: String) {
        viewModelScope.launch {
            val res = container.backupRepository.importBackupJson(rawJson)
            statusMessage.value =
                res.fold(
                    onSuccess = { count -> "Imported $count saved items" },
                    onFailure = { "Invalid backup JSON format" },
                )
        }
    }

    fun toggleAccountSignIn(activity: Activity?) {
        viewModelScope.launch {
            when (uiState.value.accountState) {
                is AccountState.SignedOut -> {
                    container.accountAuthRepository.signIn(activity).onFailure {
                        statusMessage.value = it.message ?: "Sign-in cancelled"
                    }
                }
                is AccountState.SignedIn -> {
                    container.accountAuthRepository.signOut()
                    statusMessage.value = "Signed out"
                }
            }
        }
    }

    fun clearStatusMessage() {
        statusMessage.value = null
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
