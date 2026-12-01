package io.appfactory.solararc.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.TypeConverter
import io.appfactory.solararc.domain.math.CelestialBodyFilter
import io.appfactory.solararc.domain.model.SolarEventType
import kotlinx.coroutines.flow.Flow

class SolarArcConverters {
    @TypeConverter
    fun fromSolarEventType(value: SolarEventType): String = value.name

    @TypeConverter
    fun toSolarEventType(raw: String): SolarEventType =
        runCatching { SolarEventType.valueOf(raw) }.getOrDefault(SolarEventType.GOLDEN_HOUR_EVENING_START)

    @TypeConverter
    fun fromBodyFilter(value: CelestialBodyFilter): String = value.name

    @TypeConverter
    fun toBodyFilter(raw: String): CelestialBodyFilter =
        runCatching { CelestialBodyFilter.valueOf(raw) }.getOrDefault(CelestialBodyFilter.SUN)
}

@Dao
interface SavedLocationDao {
    @Query("SELECT * FROM saved_locations ORDER BY isActive DESC, createdAtEpochMs ASC")
    fun observeAll(): Flow<List<SavedLocationEntity>>

    @Query("SELECT * FROM saved_locations WHERE isActive = 1 LIMIT 1")
    fun observeActive(): Flow<SavedLocationEntity?>

    @Query("SELECT * FROM saved_locations ORDER BY isActive DESC, createdAtEpochMs ASC")
    suspend fun getAllOnce(): List<SavedLocationEntity>

    @Query("SELECT COUNT(*) FROM saved_locations")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SavedLocationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<SavedLocationEntity>)

    @Query("UPDATE saved_locations SET isActive = 0")
    suspend fun clearAllActive()

    @Query("UPDATE saved_locations SET isActive = 1 WHERE id = :id")
    suspend fun markActive(id: String)

    @Transaction
    suspend fun setActiveLocation(id: String) {
        clearAllActive()
        markActive(id)
    }

    @Query("DELETE FROM saved_locations WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ShootPlanDao {
    @Query("SELECT * FROM shoot_plans ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<ShootPlanEntity>>

    @Query("SELECT * FROM shoot_plans ORDER BY createdAtEpochMs DESC")
    suspend fun getAllOnce(): List<ShootPlanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ShootPlanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<ShootPlanEntity>)

    @Query("DELETE FROM shoot_plans WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface NotificationRuleDao {
    @Query("SELECT * FROM notification_rules ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<NotificationRuleEntity>>

    @Query("SELECT * FROM notification_rules ORDER BY createdAtEpochMs DESC")
    suspend fun getAllOnce(): List<NotificationRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: NotificationRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<NotificationRuleEntity>)

    @Query("UPDATE notification_rules SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)

    @Query("DELETE FROM notification_rules WHERE id = :id")
    suspend fun deleteById(id: String)
}
