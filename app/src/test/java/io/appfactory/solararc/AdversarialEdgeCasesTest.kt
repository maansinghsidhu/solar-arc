package io.appfactory.solararc

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.appfactory.solararc.data.local.db.SolarArcDatabase
import io.appfactory.solararc.data.repository.BackupRepository
import io.appfactory.solararc.domain.math.ArCameraConfig
import io.appfactory.solararc.domain.math.ArCameraPose
import io.appfactory.solararc.domain.math.ArSkyProjectionEngine
import io.appfactory.solararc.domain.math.CompassMath
import io.appfactory.solararc.domain.math.GeomagneticDeclinationEngine
import io.appfactory.solararc.domain.math.LunarEphemerisEngine
import io.appfactory.solararc.domain.math.ShadowAndPanelCalculator
import io.appfactory.solararc.domain.math.SolarEphemerisEngine
import io.appfactory.solararc.domain.model.GeoCoordinate
import io.appfactory.solararc.ui.components.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
class AdversarialEdgeCasesTest {
    @Test
    fun extremePolarAndDateLineCoordinates_neverProduceNanOrCrash() {
        val extremePoints =
            listOf(
                GeoCoordinate(89.5, 0.0) to ZoneId.of("UTC"),
                GeoCoordinate(-89.5, 180.0) to ZoneId.of("Antarctica/McMurdo"),
                GeoCoordinate(0.0, -180.0) to ZoneId.of("Pacific/Apia"),
                GeoCoordinate(0.0, 180.0) to ZoneId.of("Pacific/Fiji"),
            )
        val dates = listOf(LocalDate.of(2024, 2, 29), LocalDate.of(1900, 1, 1), LocalDate.of(2100, 12, 31))

        for ((coord, zone) in extremePoints) {
            for (date in dates) {
                val solar = SolarEphemerisEngine.calculateDay(date, coord, zone)
                val lunar = LunarEphemerisEngine.calculateDay(date, coord, zone)
                assertTrue(solar.solarNoonElevationDeg.isFinite())
                assertTrue(lunar.currentPosition.elevationDeg.isFinite())
                assertTrue(lunar.currentPosition.illuminationFraction in 0.0..1.0)
                val decl = GeomagneticDeclinationEngine.declinationDegrees(coord.latitudeDeg, coord.longitudeDeg)
                assertTrue(decl.isFinite())
            }
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun geoCoordinate_rejectsOutOfRangeLatitude() {
        GeoCoordinate(95.0, 0.0)
    }

    @Test
    fun grazingHorizonAndZeroHeightShadows_areFiniteAndSafe() {
        val grazing = ShadowAndPanelCalculator.calculateShadow(2.0, 0.05, 90.0)
        assertTrue(grazing.isSunAboveHorizon)
        assertTrue(grazing.isGrazingHorizon)
        assertNotNull(grazing.shadowLengthMeters)
        assertTrue(grazing.shadowLengthMeters!!.isFinite())

        val zeroHeight = ShadowAndPanelCalculator.calculateShadow(0.0, 45.0, 180.0)
        assertTrue(zeroHeight.shadowLengthMeters!!.isFinite())
        assertEquals(0.0, zeroHeight.shadowLengthMeters!!, 0.001)
    }

    @Test
    fun zeroVectorSensorsAndExtremeRoll_handleGracefully() {
        val zeroVec = floatArrayOf(0f, 0f, 0f)
        val zeroOrient = CompassMath.computeTiltCompensatedOrientation(zeroVec, zeroVec)
        assertEquals(0.0, zeroOrient.magneticAzimuthDeg, 0.01)

        val projected =
            ArSkyProjectionEngine.projectTarget(
                targetAzimuthDeg = 180.0,
                targetElevationDeg = 45.0,
                pose = ArCameraPose(headingDeg = 180.0, pitchDeg = 45.0, rollDeg = 90.0),
                config = ArCameraConfig(hfovDeg = 60.0, vfovDeg = 45.0),
            )
        assertTrue(projected.isInFront)
        assertEquals(0.5, projected.xNorm, 0.02)
        assertEquals(0.5, projected.yNorm, 0.02)
    }

    @Test
    fun corruptedBackupJson_returnsFailureWithoutCrashing() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db =
            Room.inMemoryDatabaseBuilder(context, SolarArcDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        try {
            val repo =
                BackupRepository(
                    locationDao = db.savedLocationDao(),
                    shootPlanDao = db.shootPlanDao(),
                    notificationRuleDao = db.notificationRuleDao(),
                    ioDispatcher = Dispatchers.Unconfined,
                )
            val res = repo.importBackupJson("{corrupted json")
            assertTrue(res.isFailure)
        } finally {
            db.close()
        }
    }

    @Test
    fun formatters_handleMidnightNoonMetricImperialAndNulls() {
        assertEquals("12:00 AM", Formatters.formatMinuteOfDay(0, use24Hour = false))
        assertEquals("00:00", Formatters.formatMinuteOfDay(0, use24Hour = true))
        assertEquals("12:00 PM", Formatters.formatMinuteOfDay(720, use24Hour = false))
        assertEquals("12:00", Formatters.formatMinuteOfDay(720, use24Hour = true))
        assertEquals("--:--", Formatters.formatTime(null, use24Hour = true))
        assertEquals("—", Formatters.formatLength(null, useMetric = true))
        assertEquals("10.00 m", Formatters.formatLength(10.0, useMetric = true))
        assertTrue(Formatters.formatLength(10.0, useMetric = false).endsWith(" ft"))
        assertFalse(Formatters.formatCountdown(3700L).isBlank())
    }
}
