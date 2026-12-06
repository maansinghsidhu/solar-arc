package io.appfactory.solararc.data.repository

import android.content.Context
import io.appfactory.solararc.R
import io.appfactory.solararc.data.local.db.NotificationRuleDao
import io.appfactory.solararc.data.local.db.ShootPlanDao
import io.appfactory.solararc.data.local.db.toDomain
import io.appfactory.solararc.data.local.db.toEntity
import io.appfactory.solararc.data.model.NotificationRule
import io.appfactory.solararc.data.model.SavedLocation
import io.appfactory.solararc.data.model.ShootPlan
import io.appfactory.solararc.domain.math.AlertTriggerCalculator
import io.appfactory.solararc.domain.math.AlignmentMatch
import io.appfactory.solararc.domain.math.AlignmentQuery
import io.appfactory.solararc.domain.math.CelestialBodyFilter
import io.appfactory.solararc.domain.math.IcsExporter
import io.appfactory.solararc.domain.model.SolarEventType
import io.appfactory.solararc.platform.EntitlementRepository
import io.appfactory.solararc.platform.ProFeature
import io.appfactory.solararc.platform.ProFeatureGate
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

class ProEntitlementRequiredException(val feature: ProFeature) :
    IllegalStateException("${feature.title} requires SolarArc Pro.")

data class ShootPlanInput(
    val title: String,
    val location: SavedLocation,
    val targetAzimuthDeg: Double,
    val toleranceDeg: Double = 2.0,
    val minElevationDeg: Double = 0.0,
    val maxElevationDeg: Double = 8.0,
    val bodyFilter: CelestialBodyFilter = CelestialBodyFilter.SUN,
    val startDate: LocalDate = LocalDate.now(),
    val daysToSearch: Int = 90,
    val minMoonIlluminationPercent: Int = 0,
)

class ShootPlanRepository(
    private val dao: ShootPlanDao,
    private val entitlements: EntitlementRepository,
    private val ephemerisRepository: EphemerisRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val appContext: Context? = null,
) {
    val plans: Flow<List<ShootPlan>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun createShootPlan(
        input: ShootPlanInput,
        precomputedMatches: List<AlignmentMatch>? = null,
    ): Result<ShootPlan> = withContext(ioDispatcher) {
        if (!ProFeatureGate.isUnlocked(entitlements.tier.value, ProFeature.ALIGNMENT_PLANNER)) {
            Result.failure(ProEntitlementRequiredException(ProFeature.ALIGNMENT_PLANNER))
        } else {
            val matches = precomputedMatches ?: findMatchesForInput(input)
            val summary = formatMatchSummary(matches, input.daysToSearch)
            val defaultTitle =
                appContext?.getString(R.string.tools_default_target_alignment) ?: "Target Alignment"
            val plan =
                ShootPlan(
                    id = "plan-${UUID.randomUUID()}",
                    title = input.title.trim().ifBlank { defaultTitle },
                    locationId = input.location.id,
                    locationName = input.location.name,
                    latitudeDeg = input.location.latitudeDeg,
                    longitudeDeg = input.location.longitudeDeg,
                    timezoneId = input.location.timezoneId,
                    targetAzimuthDeg = input.targetAzimuthDeg,
                    toleranceDeg = input.toleranceDeg,
                    minElevationDeg = input.minElevationDeg,
                    maxElevationDeg = input.maxElevationDeg,
                    bodyFilter = input.bodyFilter,
                    startDateIso = input.startDate.toString(),
                    daysToSearch = input.daysToSearch,
                    minMoonIlluminationPercent = input.minMoonIlluminationPercent,
                    nextMatchSummary = summary,
                    createdAtEpochMs = System.currentTimeMillis(),
                )
            dao.upsert(plan.toEntity())
            Result.success(plan)
        }
    }

    suspend fun findMatches(plan: ShootPlan): List<AlignmentMatch> = withContext(ioDispatcher) {
        val startDate = runCatching { LocalDate.parse(plan.startDateIso) }.getOrDefault(LocalDate.now())
        ephemerisRepository.searchAlignments(
            AlignmentQuery(
                coordinate = plan.toGeoCoordinate(),
                zoneId = plan.resolveZoneId(),
                targetAzimuthDeg = plan.targetAzimuthDeg,
                azimuthToleranceDeg = plan.toleranceDeg,
                minElevationDeg = plan.minElevationDeg,
                maxElevationDeg = plan.maxElevationDeg,
                bodyFilter = plan.bodyFilter,
                startDate = startDate,
                daysToSearch = plan.daysToSearch,
                minMoonIlluminationPercent = plan.minMoonIlluminationPercent,
            ),
        )
    }

    suspend fun exportPlanToIcs(plan: ShootPlan, reminderMinutesBefore: Int = 30): String {
        val matches = findMatches(plan)
        return IcsExporter.exportAlignmentMatches(
            title = plan.title,
            locationName = plan.locationName,
            coordinate = plan.toGeoCoordinate(),
            matches = matches,
            reminderMinutesBefore = reminderMinutesBefore,
        )
    }

    suspend fun deletePlan(planId: String) {
        withContext(ioDispatcher) {
            dao.deleteById(planId)
        }
    }

    private suspend fun findMatchesForInput(input: ShootPlanInput): List<AlignmentMatch> =
        ephemerisRepository.searchAlignments(
            AlignmentQuery(
                coordinate = input.location.toGeoCoordinate(),
                zoneId = input.location.resolveZoneId(),
                targetAzimuthDeg = input.targetAzimuthDeg,
                azimuthToleranceDeg = input.toleranceDeg,
                minElevationDeg = input.minElevationDeg,
                maxElevationDeg = input.maxElevationDeg,
                bodyFilter = input.bodyFilter,
                startDate = input.startDate,
                daysToSearch = input.daysToSearch,
                minMoonIlluminationPercent = input.minMoonIlluminationPercent,
            ),
        )

    private fun formatMatchSummary(matches: List<AlignmentMatch>, daysToSearch: Int): String {
        val first = matches.firstOrNull()
        return if (first == null) {
            appContext?.getString(R.string.tools_plan_no_window, daysToSearch)
                ?: "No window found in ${daysToSearch}d range"
        } else {
            val fmt = DateTimeFormatter.ofPattern("MMM d · HH:mm", Locale.getDefault())
            val formattedTime = fmt.format(first.exactTime)
            appContext?.getString(R.string.tools_plan_windows_next, matches.size, formattedTime)
                ?: "${matches.size} windows · Next $formattedTime"
        }
    }
}

data class ScheduledAlertPreview(val rule: NotificationRule, val nextFireTime: ZonedDateTime?)

class NotificationRuleRepository(
    private val dao: NotificationRuleDao,
    private val entitlements: EntitlementRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    val rules: Flow<List<NotificationRule>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun createRule(
        location: SavedLocation,
        eventType: SolarEventType,
        leadMinutes: Int,
    ): Result<NotificationRule> = withContext(ioDispatcher) {
        if (!ProFeatureGate.isUnlocked(entitlements.tier.value, ProFeature.CUSTOM_ALERTS)) {
            Result.failure(ProEntitlementRequiredException(ProFeature.CUSTOM_ALERTS))
        } else {
            val rule =
                NotificationRule(
                    id = "rule-${UUID.randomUUID()}",
                    locationId = location.id,
                    locationName = location.name,
                    latitudeDeg = location.latitudeDeg,
                    longitudeDeg = location.longitudeDeg,
                    timezoneId = location.timezoneId,
                    eventType = eventType,
                    leadMinutes = leadMinutes.coerceIn(0, 180),
                    enabled = true,
                    createdAtEpochMs = System.currentTimeMillis(),
                )
            dao.upsert(rule.toEntity())
            Result.success(rule)
        }
    }

    suspend fun setRuleEnabled(ruleId: String, enabled: Boolean) {
        withContext(ioDispatcher) {
            dao.setEnabled(ruleId, enabled)
        }
    }

    suspend fun deleteRule(ruleId: String) {
        withContext(ioDispatcher) {
            dao.deleteById(ruleId)
        }
    }

    fun computeAlertPreview(
        rule: NotificationRule,
        now: ZonedDateTime = ZonedDateTime.now(rule.resolveZoneId()),
    ): ScheduledAlertPreview = ScheduledAlertPreview(
        rule = rule,
        nextFireTime =
        AlertTriggerCalculator.nextTriggerTime(
            eventType = rule.eventType,
            leadMinutes = rule.leadMinutes,
            coordinate = rule.toGeoCoordinate(),
            zoneId = rule.resolveZoneId(),
            now = now,
        ),
    )
}
