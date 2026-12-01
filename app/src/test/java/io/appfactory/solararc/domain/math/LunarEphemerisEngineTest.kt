package io.appfactory.solararc.domain.math

import io.appfactory.solararc.domain.model.GeoCoordinate
import io.appfactory.solararc.domain.model.LunarPhaseType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class LunarEphemerisEngineTest {
    @Test
    fun knownFullMoonApril2025_reportsHighIlluminationAndFullPhase() {
        val nyc = GeoCoordinate(40.7128, -74.0060)
        val instant = Instant.parse("2025-04-13T00:22:00Z")
        val pos = LunarEphemerisEngine.calculatePosition(instant, nyc)

        assertTrue(
            "Full moon illumination >= 0.97, was ${pos.illuminationFraction}",
            pos.illuminationFraction >= 0.97,
        )
        assertEquals(LunarPhaseType.FULL_MOON, pos.phaseType)
        assertTrue(
            "Lunar distance realistic (350k..410k km), was ${pos.distanceKm}",
            pos.distanceKm in 350_000.0..410_000.0,
        )
    }

    @Test
    fun knownNewMoonMarch2025_reportsLowIlluminationAndNewPhase() {
        val london = GeoCoordinate(51.5074, -0.1278)
        val instant = Instant.parse("2025-03-29T10:58:00Z")
        val pos = LunarEphemerisEngine.calculatePosition(instant, london)

        assertTrue(
            "New moon illumination <= 0.03, was ${pos.illuminationFraction}",
            pos.illuminationFraction <= 0.03,
        )
        assertEquals(LunarPhaseType.NEW_MOON, pos.phaseType)
    }

    @Test
    fun knownFirstQuarterApril2025_reportsHalfIlluminationAndQuarterPhase() {
        val tokyo = GeoCoordinate(35.6762, 139.6503)
        val instant = Instant.parse("2025-04-05T02:15:00Z")
        val pos = LunarEphemerisEngine.calculatePosition(instant, tokyo)

        assertTrue(
            "First quarter illumination ~0.50, was ${pos.illuminationFraction}",
            pos.illuminationFraction in 0.43..0.58,
        )
        assertEquals(LunarPhaseType.FIRST_QUARTER, pos.phaseType)
        assertTrue("Lunar age around 7 days, was ${pos.lunarAgeDays}", pos.lunarAgeDays in 6.0..8.5)
    }

    @Test
    fun lunarDaySummary_32DaySweepHasFiniteCoordsAndValidRiseSet() {
        val sf = GeoCoordinate(37.7749, -122.4194)
        val zone = ZoneId.of("America/Los_Angeles")
        var riseCount = 0
        var setCount = 0
        val start = LocalDate.of(2025, 4, 1)

        for (dayOffset in 0 until 32) {
            val summary = LunarEphemerisEngine.calculateDay(start.plusDays(dayOffset.toLong()), sf, zone)
            assertTrue(summary.currentPosition.azimuthDeg in 0.0..360.0)
            assertTrue(summary.currentPosition.elevationDeg.isFinite())
            if (summary.moonrise != null) {
                riseCount++
                assertNotNull(summary.moonriseAzimuthDeg)
            }
            if (summary.moonset != null) {
                setCount++
                assertNotNull(summary.moonsetAzimuthDeg)
            }
        }
        assertTrue("Expected >= 29 moonrises in 32 days, got $riseCount", riseCount >= 29)
        assertTrue("Expected >= 29 moonsets in 32 days, got $setCount", setCount >= 29)
    }
}
