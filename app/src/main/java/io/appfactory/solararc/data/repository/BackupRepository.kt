package io.appfactory.solararc.data.repository

import androidx.room.withTransaction
import io.appfactory.solararc.data.local.db.NotificationRuleDao
import io.appfactory.solararc.data.local.db.SavedLocationDao
import io.appfactory.solararc.data.local.db.ShootPlanDao
import io.appfactory.solararc.data.local.db.SolarArcDatabase
import io.appfactory.solararc.data.local.db.toDomain
import io.appfactory.solararc.data.local.db.toEntity
import io.appfactory.solararc.data.model.NotificationRule
import io.appfactory.solararc.data.model.SavedLocation
import io.appfactory.solararc.data.model.ShootPlan
import io.appfactory.solararc.data.model.SolarArcBackup
import io.appfactory.solararc.domain.model.SolarDaySummary
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.format.DateTimeFormatter
import java.util.Locale

data class BackupPayload(val json: String, val itemCount: Int)

class BackupRepository(
    private val database: SolarArcDatabase,
    private val locationDao: SavedLocationDao,
    private val shootPlanDao: ShootPlanDao,
    private val notificationRuleDao: NotificationRuleDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun exportBackupPayload(): BackupPayload = withContext(ioDispatcher) {
        val locations = locationDao.getAllOnce().map { it.toDomain() }
        val plans = shootPlanDao.getAllOnce().map { it.toDomain() }
        val rules = notificationRuleDao.getAllOnce().map { it.toDomain() }
        val backup =
            SolarArcBackup(
                schemaVersion = SUPPORTED_SCHEMA_VERSION,
                exportedAtEpochMs = System.currentTimeMillis(),
                locations = locations,
                shootPlans = plans,
                notificationRules = rules,
            )
        BackupPayload(
            json = json.encodeToString(backup),
            itemCount = locations.size + plans.size + rules.size,
        )
    }

    suspend fun exportBackupJson(): String = exportBackupPayload().json

    suspend fun importBackupJson(rawJson: String): Result<Int> = withContext(ioDispatcher) {
        runCatching {
            require(rawJson.length <= MAX_BACKUP_JSON_CHARS) {
                "Backup JSON exceeds size limit"
            }
            val backup = json.decodeFromString<SolarArcBackup>(rawJson)
            require(backup.schemaVersion == SUPPORTED_SCHEMA_VERSION) {
                "Unsupported backup schemaVersion: ${backup.schemaVersion}"
            }
            require(backup.locations.size <= MAX_BACKUP_ITEMS) { "Too many locations in backup" }
            require(backup.shootPlans.size <= MAX_BACKUP_ITEMS) { "Too many shoot plans in backup" }
            require(backup.notificationRules.size <= MAX_BACKUP_ITEMS) { "Too many rules in backup" }
            val normalizedLocations = validateAndNormalizeLocations(backup.locations)
            val normalizedPlans = validateAndNormalizePlans(backup.shootPlans)
            val normalizedRules = validateAndNormalizeRules(backup.notificationRules)

            database.withTransaction {
                if (normalizedLocations.isNotEmpty()) {
                    if (normalizedLocations.any { it.isActive }) {
                        locationDao.clearAllActive()
                    }
                    locationDao.upsertAll(normalizedLocations.map { it.toEntity() })
                    val allAfter = locationDao.getAllOnce()
                    if (allAfter.isNotEmpty() && allAfter.none { it.isActive }) {
                        locationDao.markActive(allAfter.first().id)
                    }
                }
                if (normalizedPlans.isNotEmpty()) {
                    shootPlanDao.upsertAll(normalizedPlans.map { it.toEntity() })
                }
                if (normalizedRules.isNotEmpty()) {
                    notificationRuleDao.upsertAll(normalizedRules.map { it.toEntity() })
                }
            }
            normalizedLocations.size + normalizedPlans.size + normalizedRules.size
        }
    }

    fun exportDailyEphemerisCsv(summary: SolarDaySummary): String {
        val timeFmt = DateTimeFormatter.ISO_OFFSET_DATE_TIME
        return buildString {
            append("time,azimuth_deg,elevation_deg,phase\n")
            for (pt in summary.hourlyPath) {
                val timeCell = sanitizeCsvCell(timeFmt.format(pt.time))
                val az = "%.2f".format(Locale.US, pt.azimuthDeg)
                val el = "%.2f".format(Locale.US, pt.elevationDeg)
                val phaseCell = sanitizeCsvCell(pt.phase.name)
                append("$timeCell,$az,$el,$phaseCell\n")
            }
        }
    }

    internal fun sanitizeCsvCell(raw: String): String {
        val cleaned = raw.replace("\r", " ").replace("\n", " ")
        val needsFormulaPrefix =
            cleaned.isNotEmpty() && cleaned[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')
        val neutralized = if (needsFormulaPrefix) "'$cleaned" else cleaned
        val needsQuotes =
            neutralized.contains(',') || neutralized.contains('"') || neutralized != cleaned
        return if (needsQuotes) {
            "\"${neutralized.replace("\"", "\"\"")}\""
        } else {
            neutralized
        }
    }

    private fun validateAndNormalizeLocations(locations: List<SavedLocation>): List<SavedLocation> {
        var seenActive = false
        return locations.map { loc ->
            require(loc.id.isNotBlank()) { "SavedLocation id must not be blank" }
            require(loc.name.isNotBlank()) { "SavedLocation name must not be blank" }
            require(loc.latitudeDeg.isFinite() && loc.latitudeDeg in -90.0..90.0) {
                "Invalid location latitudeDeg: ${loc.latitudeDeg}"
            }
            require(loc.longitudeDeg.isFinite() && loc.longitudeDeg in -180.0..180.0) {
                "Invalid location longitudeDeg: ${loc.longitudeDeg}"
            }
            require(loc.elevationMeters.isFinite()) {
                "Invalid location elevationMeters: ${loc.elevationMeters}"
            }
            val active =
                if (loc.isActive && !seenActive) {
                    seenActive = true
                    true
                } else {
                    false
                }
            loc.copy(
                name = loc.name.trim().take(MAX_TEXT_LENGTH),
                subtitle = loc.subtitle.trim().take(MAX_TEXT_LENGTH),
                isActive = active,
            )
        }
    }

    private fun validateAndNormalizePlans(plans: List<ShootPlan>): List<ShootPlan> = plans.map { plan ->
        require(plan.id.isNotBlank()) { "ShootPlan id must not be blank" }
        require(plan.title.isNotBlank()) { "ShootPlan title must not be blank" }
        require(plan.locationId.isNotBlank()) { "ShootPlan locationId must not be blank" }
        require(plan.latitudeDeg.isFinite() && plan.latitudeDeg in -90.0..90.0) {
            "Invalid plan latitudeDeg: ${plan.latitudeDeg}"
        }
        require(plan.longitudeDeg.isFinite() && plan.longitudeDeg in -180.0..180.0) {
            "Invalid plan longitudeDeg: ${plan.longitudeDeg}"
        }
        require(plan.targetAzimuthDeg.isFinite() && plan.targetAzimuthDeg in 0.0..<360.0) {
            "Invalid plan targetAzimuthDeg: ${plan.targetAzimuthDeg}"
        }
        require(plan.toleranceDeg.isFinite() && plan.toleranceDeg in 0.0..90.0) {
            "Invalid plan toleranceDeg: ${plan.toleranceDeg}"
        }
        require(plan.minElevationDeg.isFinite() && plan.minElevationDeg in -90.0..90.0) {
            "Invalid plan minElevationDeg: ${plan.minElevationDeg}"
        }
        require(plan.maxElevationDeg.isFinite() && plan.maxElevationDeg in -90.0..90.0) {
            "Invalid plan maxElevationDeg: ${plan.maxElevationDeg}"
        }
        require(plan.minElevationDeg <= plan.maxElevationDeg) {
            "ShootPlan minElevationDeg must not exceed maxElevationDeg"
        }
        plan.copy(
            title = plan.title.trim().take(MAX_TEXT_LENGTH),
            locationName = plan.locationName.trim().take(MAX_TEXT_LENGTH),
            daysToSearch = plan.daysToSearch.coerceIn(1, MAX_DAYS_TO_SEARCH),
            minMoonIlluminationPercent = plan.minMoonIlluminationPercent.coerceIn(0, 100),
        )
    }

    private fun validateAndNormalizeRules(rules: List<NotificationRule>): List<NotificationRule> = rules.map { rule ->
        require(rule.id.isNotBlank()) { "NotificationRule id must not be blank" }
        require(rule.locationId.isNotBlank()) { "NotificationRule locationId must not be blank" }
        require(rule.latitudeDeg.isFinite() && rule.latitudeDeg in -90.0..90.0) {
            "Invalid rule latitudeDeg: ${rule.latitudeDeg}"
        }
        require(rule.longitudeDeg.isFinite() && rule.longitudeDeg in -180.0..180.0) {
            "Invalid rule longitudeDeg: ${rule.longitudeDeg}"
        }
        rule.copy(
            locationName = rule.locationName.trim().take(MAX_TEXT_LENGTH),
            leadMinutes = rule.leadMinutes.coerceIn(0, MAX_LEAD_MINUTES),
        )
    }

    private companion object {
        const val SUPPORTED_SCHEMA_VERSION = 1
        const val MAX_BACKUP_JSON_CHARS = 2 * 1024 * 1024
        const val MAX_BACKUP_ITEMS = 1_000
        const val MAX_TEXT_LENGTH = 200
        const val MAX_DAYS_TO_SEARCH = 366
        const val MAX_LEAD_MINUTES = 180
    }
}
