package io.appfactory.solararc.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        SavedLocationEntity::class,
        ShootPlanEntity::class,
        NotificationRuleEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(SolarArcConverters::class)
abstract class SolarArcDatabase : RoomDatabase() {
    abstract fun savedLocationDao(): SavedLocationDao

    abstract fun shootPlanDao(): ShootPlanDao

    abstract fun notificationRuleDao(): NotificationRuleDao

    companion object {
        private const val DB_NAME = "solar_arc.db"

        fun create(context: Context): SolarArcDatabase = Room.databaseBuilder(
            context.applicationContext,
            SolarArcDatabase::class.java,
            DB_NAME,
        ).build()
    }
}
