package io.appfactory.solararc.data.repository

import io.appfactory.solararc.data.local.db.NotificationRuleDao
import io.appfactory.solararc.data.local.db.SavedLocationDao
import io.appfactory.solararc.data.local.db.ShootPlanDao
import io.appfactory.solararc.data.local.db.toDomain
import io.appfactory.solararc.data.local.db.toEntity
import io.appfactory.solararc.data.model.SolarArcBackup
import io.appfactory.solararc.domain.model.SolarDaySummary
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.format.DateTimeFormatter

class BackupRepository(
    private val locationDao: SavedLocationDao,
    private val shootPlanDao: ShootPlanDao,
    private val notificationRuleDao: NotificationRuleDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun exportBackupJson(): String = withContext(ioDispatcher) {
        val backup =
            SolarArcBackup(
                schemaVersion = 1,
                exportedAtEpochMs = System.currentTimeMillis(),
                locations = locationDao.getAllOnce().map { it.toDomain() },
                shootPlans = shootPlanDao.getAllOnce().map { it.toDomain() },
                notificationRules = notificationRuleDao.getAllOnce().map { it.toDomain() },
            )
        json.encodeToString(backup)
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> = withContext(ioDispatcher) {
        runCatching {
            val backup = json.decodeFromString<SolarArcBackup>(rawJson)
            if (backup.locations.isNotEmpty()) {
                locationDao.upsertAll(backup.locations.map { it.toEntity() })
            }
            if (backup.shootPlans.isNotEmpty()) {
                shootPlanDao.upsertAll(backup.shootPlans.map { it.toEntity() })
            }
            if (backup.notificationRules.isNotEmpty()) {
                notificationRuleDao.upsertAll(backup.notificationRules.map { it.toEntity() })
            }
            backup.locations.size + backup.shootPlans.size + backup.notificationRules.size
        }
    }

    fun exportDailyEphemerisCsv(summary: SolarDaySummary): String {
        val timeFmt = DateTimeFormatter.ISO_OFFSET_DATE_TIME
        return buildString {
            append("time,azimuth_deg,elevation_deg,phase\n")
            for (pt in summary.hourlyPath) {
                val az = "%.2f".format(pt.azimuthDeg)
                val el = "%.2f".format(pt.elevationDeg)
                append("${timeFmt.format(pt.time)},$az,$el,${pt.phase.name}\n")
            }
        }
    }
}
