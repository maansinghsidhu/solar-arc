package io.appfactory.solararc.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import io.appfactory.solararc.data.model.NotificationRule
import io.appfactory.solararc.data.model.SavedLocation
import io.appfactory.solararc.data.model.ShootPlan
import io.appfactory.solararc.domain.math.CelestialBodyFilter
import io.appfactory.solararc.domain.model.SolarEventType

@Entity(tableName = "saved_locations")
data class SavedLocationEntity(
    @PrimaryKey val id: String,
    val name: String,
    val subtitle: String,
    val latitudeDeg: Double,
    val longitudeDeg: Double,
    val elevationMeters: Double,
    val timezoneId: String,
    val isActive: Boolean,
    val isDefaultSeed: Boolean,
    val notes: String,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "shoot_plans")
data class ShootPlanEntity(
    @PrimaryKey val id: String,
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
)

@Entity(tableName = "notification_rules")
data class NotificationRuleEntity(
    @PrimaryKey val id: String,
    val locationId: String,
    val locationName: String,
    val latitudeDeg: Double,
    val longitudeDeg: Double,
    val timezoneId: String,
    val eventType: SolarEventType,
    val leadMinutes: Int,
    val enabled: Boolean,
    val createdAtEpochMs: Long,
)

fun SavedLocationEntity.toDomain(): SavedLocation = SavedLocation(
    id = id,
    name = name,
    subtitle = subtitle,
    latitudeDeg = latitudeDeg,
    longitudeDeg = longitudeDeg,
    elevationMeters = elevationMeters,
    timezoneId = timezoneId,
    isActive = isActive,
    isDefaultSeed = isDefaultSeed,
    notes = notes,
    createdAtEpochMs = createdAtEpochMs,
)

fun SavedLocation.toEntity(): SavedLocationEntity = SavedLocationEntity(
    id = id,
    name = name,
    subtitle = subtitle,
    latitudeDeg = latitudeDeg,
    longitudeDeg = longitudeDeg,
    elevationMeters = elevationMeters,
    timezoneId = timezoneId,
    isActive = isActive,
    isDefaultSeed = isDefaultSeed,
    notes = notes,
    createdAtEpochMs = createdAtEpochMs,
)

fun ShootPlanEntity.toDomain(): ShootPlan = ShootPlan(
    id = id,
    title = title,
    locationId = locationId,
    locationName = locationName,
    latitudeDeg = latitudeDeg,
    longitudeDeg = longitudeDeg,
    timezoneId = timezoneId,
    targetAzimuthDeg = targetAzimuthDeg.takeIf { it.isFinite() }?.coerceIn(0.0, 359.9) ?: 0.0,
    toleranceDeg = toleranceDeg,
    minElevationDeg = minElevationDeg,
    maxElevationDeg = maxElevationDeg,
    bodyFilter = bodyFilter,
    startDateIso = startDateIso,
    daysToSearch = daysToSearch,
    minMoonIlluminationPercent = minMoonIlluminationPercent,
    nextMatchSummary = nextMatchSummary,
    createdAtEpochMs = createdAtEpochMs,
)

fun ShootPlan.toEntity(): ShootPlanEntity = ShootPlanEntity(
    id = id,
    title = title,
    locationId = locationId,
    locationName = locationName,
    latitudeDeg = latitudeDeg,
    longitudeDeg = longitudeDeg,
    timezoneId = timezoneId,
    targetAzimuthDeg = targetAzimuthDeg,
    toleranceDeg = toleranceDeg,
    minElevationDeg = minElevationDeg,
    maxElevationDeg = maxElevationDeg,
    bodyFilter = bodyFilter,
    startDateIso = startDateIso,
    daysToSearch = daysToSearch,
    minMoonIlluminationPercent = minMoonIlluminationPercent,
    nextMatchSummary = nextMatchSummary,
    createdAtEpochMs = createdAtEpochMs,
)

fun NotificationRuleEntity.toDomain(): NotificationRule = NotificationRule(
    id = id,
    locationId = locationId,
    locationName = locationName,
    latitudeDeg = latitudeDeg,
    longitudeDeg = longitudeDeg,
    timezoneId = timezoneId,
    eventType = eventType,
    leadMinutes = leadMinutes,
    enabled = enabled,
    createdAtEpochMs = createdAtEpochMs,
)

fun NotificationRule.toEntity(): NotificationRuleEntity = NotificationRuleEntity(
    id = id,
    locationId = locationId,
    locationName = locationName,
    latitudeDeg = latitudeDeg,
    longitudeDeg = longitudeDeg,
    timezoneId = timezoneId,
    eventType = eventType,
    leadMinutes = leadMinutes,
    enabled = enabled,
    createdAtEpochMs = createdAtEpochMs,
)
