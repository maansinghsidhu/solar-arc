package io.appfactory.solararc.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.solararc.data.model.ThemeMode
import io.appfactory.solararc.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPrefsDataStore by preferencesDataStore(name = "solararc_user_prefs")

class UserPreferencesDataStore(private val dataStore: DataStore<Preferences>) {
    constructor(context: Context) : this(context.applicationContext.userPrefsDataStore)

    private object Keys {
        val USE_METRIC = booleanPreferencesKey("use_metric_units")
        val USE_24H = booleanPreferencesKey("use_24h_time")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val OBJECT_HEIGHT_M = doublePreferencesKey("default_object_height_m")
        val SIMULATED_COMPASS = booleanPreferencesKey("simulated_compass_enabled")
        val AUTO_DECLINATION = booleanPreferencesKey("auto_declination_enabled")
        val MANUAL_DECLINATION = doublePreferencesKey("manual_declination_deg")
        val AR_FOV = doublePreferencesKey("ar_fov_deg")
        val LAST_CLOUD_SYNC_MS = longPreferencesKey("last_cloud_sync_ms")
    }

    val preferences: Flow<UserPreferences> =
        dataStore.data.map { prefs ->
            val syncMs = prefs[Keys.LAST_CLOUD_SYNC_MS] ?: 0L
            UserPreferences(
                useMetricUnits = prefs[Keys.USE_METRIC] ?: true,
                use24HourTime = prefs[Keys.USE_24H] ?: false,
                dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR] ?: false,
                themeMode = parseThemeMode(prefs[Keys.THEME_MODE]),
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                defaultObjectHeightMeters = (prefs[Keys.OBJECT_HEIGHT_M] ?: 2.0).coerceIn(0.1, 1000.0),
                simulatedCompassEnabled = prefs[Keys.SIMULATED_COMPASS] ?: false,
                autoDeclinationEnabled = prefs[Keys.AUTO_DECLINATION] ?: true,
                manualDeclinationDeg = (prefs[Keys.MANUAL_DECLINATION] ?: 0.0).coerceIn(-45.0, 45.0),
                arFovDegrees = (prefs[Keys.AR_FOV] ?: 60.0).coerceIn(30.0, 110.0),
                lastCloudSyncEpochMs = syncMs.takeIf { it > 0L },
            )
        }

    suspend fun setMetricUnits(enabled: Boolean) {
        dataStore.edit { it[Keys.USE_METRIC] = enabled }
    }

    suspend fun set24HourTime(enabled: Boolean) {
        dataStore.edit { it[Keys.USE_24H] = enabled }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setLastCloudSyncEpochMs(epochMs: Long?) {
        dataStore.edit { prefs ->
            if (epochMs == null || epochMs <= 0L) {
                prefs.remove(Keys.LAST_CLOUD_SYNC_MS)
            } else {
                prefs[Keys.LAST_CLOUD_SYNC_MS] = epochMs
            }
        }
    }

    suspend fun setDefaultObjectHeightMeters(meters: Double) {
        dataStore.edit { it[Keys.OBJECT_HEIGHT_M] = meters.coerceIn(0.1, 1000.0) }
    }

    suspend fun setSimulatedCompass(enabled: Boolean) {
        dataStore.edit { it[Keys.SIMULATED_COMPASS] = enabled }
    }

    suspend fun setDeclinationMode(autoEnabled: Boolean, manualDegrees: Double) {
        dataStore.edit {
            it[Keys.AUTO_DECLINATION] = autoEnabled
            it[Keys.MANUAL_DECLINATION] = manualDegrees.coerceIn(-45.0, 45.0)
        }
    }

    suspend fun setArFovDegrees(fovDegrees: Double) {
        dataStore.edit { it[Keys.AR_FOV] = fovDegrees.coerceIn(30.0, 110.0) }
    }

    private fun parseThemeMode(raw: String?): ThemeMode =
        runCatching { ThemeMode.valueOf(raw ?: ThemeMode.SYSTEM.name) }.getOrDefault(ThemeMode.SYSTEM)
}
