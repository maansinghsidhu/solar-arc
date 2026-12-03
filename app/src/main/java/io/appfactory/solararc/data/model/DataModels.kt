package io.appfactory.solararc.data.model

import androidx.annotation.StringRes
import io.appfactory.solararc.R
import io.appfactory.solararc.domain.math.CelestialBodyFilter
import io.appfactory.solararc.domain.model.GeoCoordinate
import io.appfactory.solararc.domain.model.SolarEventType
import kotlinx.serialization.Serializable
import java.time.ZoneId

@Serializable
data class WorldCity(
    val id: String,
    val name: String,
    val countryCode: String,
    val countryName: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneId: String,
    val elevationMeters: Int = 0,
)

@Serializable
data class SavedLocation(
    val id: String,
    val name: String,
    val subtitle: String,
    val latitudeDeg: Double,
    val longitudeDeg: Double,
    val elevationMeters: Double,
    val timezoneId: String,
    val isActive: Boolean,
    val isDefaultSeed: Boolean,
    val notes: String = "",
    val createdAtEpochMs: Long = 0L,
) {
    fun toGeoCoordinate(): GeoCoordinate = GeoCoordinate(
        latitudeDeg = latitudeDeg,
        longitudeDeg = longitudeDeg,
        elevationMeters = elevationMeters,
    )

    fun resolveZoneId(): ZoneId = runCatching { ZoneId.of(timezoneId) }.getOrDefault(ZoneId.systemDefault())
}

@Serializable
data class ShootPlan(
    val id: String,
    val title: String,
    val locationId: String,
    val locationName: String,
    val latitudeDeg: Double,
    val longitudeDeg: Double,
    val timezoneId: String,
    val targetAzimuthDeg: Double,
    val toleranceDeg: Double,
    val minElevationDeg: Double,
    val maxElevationDeg: Double,
    val bodyFilter: CelestialBodyFilter,
    val startDateIso: String,
    val daysToSearch: Int,
    val minMoonIlluminationPercent: Int,
    val nextMatchSummary: String,
    val createdAtEpochMs: Long,
) {
    fun toGeoCoordinate(): GeoCoordinate = GeoCoordinate(latitudeDeg, longitudeDeg)

    fun resolveZoneId(): ZoneId = runCatching { ZoneId.of(timezoneId) }.getOrDefault(ZoneId.systemDefault())
}

@Serializable
data class NotificationRule(
    val id: String,
    val locationId: String,
    val locationName: String,
    val latitudeDeg: Double,
    val longitudeDeg: Double,
    val timezoneId: String,
    val eventType: SolarEventType,
    val leadMinutes: Int,
    val enabled: Boolean,
    val createdAtEpochMs: Long,
) {
    fun toGeoCoordinate(): GeoCoordinate = GeoCoordinate(latitudeDeg, longitudeDeg)

    fun resolveZoneId(): ZoneId = runCatching { ZoneId.of(timezoneId) }.getOrDefault(ZoneId.systemDefault())
}

@Serializable
enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Observatory Dark"),
    LIGHT("Parchment Light"),
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            SYSTEM -> R.string.theme_system
            DARK -> R.string.theme_dark
            LIGHT -> R.string.theme_light
        }

    @get:StringRes
    val chipLabelRes: Int
        get() = when (this) {
            SYSTEM -> R.string.theme_chip_system
            DARK -> R.string.theme_chip_dark
            LIGHT -> R.string.theme_chip_light
        }
}

data class UserPreferences(
    val useMetricUnits: Boolean = true,
    val use24HourTime: Boolean = false,
    val dynamicColorEnabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val hapticsEnabled: Boolean = true,
    val defaultObjectHeightMeters: Double = 2.0,
    val simulatedCompassEnabled: Boolean = false,
    val autoDeclinationEnabled: Boolean = true,
    val manualDeclinationDeg: Double = 0.0,
    val arFovDegrees: Double = 60.0,
    val lastCloudSyncEpochMs: Long? = null,
)

@Serializable
data class SolarArcBackup(
    val schemaVersion: Int = 1,
    val exportedAtEpochMs: Long,
    val locations: List<SavedLocation>,
    val shootPlans: List<ShootPlan>,
    val notificationRules: List<NotificationRule>,
)
