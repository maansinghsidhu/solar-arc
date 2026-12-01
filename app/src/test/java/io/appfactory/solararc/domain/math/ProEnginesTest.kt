package io.appfactory.solararc.domain.math

import io.appfactory.solararc.domain.model.GeoCoordinate
import io.appfactory.solararc.domain.model.SolarEventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class ProEnginesTest {
    @Test
    fun shadowCalculator_45DegElevation_equalsObjectHeightAndOppositeAzimuth() {
        val result =
            ShadowAndPanelCalculator.calculateShadow(
                objectHeightMeters = 10.0,
                sunElevationDeg = 45.0,
                sunAzimuthDeg = 180.0,
            )
        assertTrue(result.isSunAboveHorizon)
        assertFalse(result.isGrazingHorizon)
        assertEquals(10.0, result.shadowLengthMeters!!, 0.05)
        assertEquals(0.0, result.shadowBearingDeg, 0.05)
        assertEquals(1.0, result.ratioToHeight!!, 0.01)
    }

    @Test
    fun shadowCalculator_belowHorizon_returnsNullLengthNeverInfOrNan() {
        val result =
            ShadowAndPanelCalculator.calculateShadow(
                objectHeightMeters = 2.0,
                sunElevationDeg = -2.5,
                sunAzimuthDeg = 290.0,
            )
        assertFalse(result.isSunAboveHorizon)
        assertNull(result.shadowLengthMeters)
    }

    @Test
    fun solarPanelOptimizer_northernVsSouthernHemisphereAzimuthAndTilt() {
        val nycOpt =
            ShadowAndPanelCalculator.optimizePanel(
                coordinate = GeoCoordinate(40.7128, -74.0060),
                date = LocalDate.of(2025, 6, 21),
                zoneId = ZoneId.of("America/New_York"),
            )
        assertEquals(180.0, nycOpt.recommendedAzimuthDeg, 0.1)
        assertTrue(
            "NYC annual optimal tilt in 30..42, was ${nycOpt.optimalAnnualTiltDeg}",
            nycOpt.optimalAnnualTiltDeg in 30.0..42.0,
        )
        assertTrue(nycOpt.optimalWinterTiltDeg > nycOpt.optimalSummerTiltDeg)

        val sydneyOpt =
            ShadowAndPanelCalculator.optimizePanel(
                coordinate = GeoCoordinate(-33.8688, 151.2093),
                date = LocalDate.of(2025, 12, 21),
                zoneId = ZoneId.of("Australia/Sydney"),
            )
        assertEquals(0.0, sydneyOpt.recommendedAzimuthDeg, 0.1)
    }

    @Test
    fun alignmentPlanner_findsEquinoxEastSunriseAndManhattanhengeMatches() {
        val nyc = GeoCoordinate(40.7549, -73.9840)
        val zone = ZoneId.of("America/New_York")

        val equinoxQuery =
            AlignmentQuery(
                coordinate = nyc,
                zoneId = zone,
                targetAzimuthDeg = 90.0,
                azimuthToleranceDeg = 1.5,
                minElevationDeg = 0.0,
                maxElevationDeg = 5.0,
                bodyFilter = CelestialBodyFilter.SUN,
                startDate = LocalDate.of(2025, 3, 15),
                daysToSearch = 15,
            )
        val equinoxMatches = AlignmentPlannerEngine.findAlignments(equinoxQuery)
        assertTrue("Expected equinox alignment matches, found 0", equinoxMatches.isNotEmpty())
        assertTrue(equinoxMatches.any { it.date.monthValue == 3 && it.date.dayOfMonth in 18..23 })

        val manhattanQuery =
            AlignmentQuery(
                coordinate = nyc,
                zoneId = zone,
                targetAzimuthDeg = 299.0,
                azimuthToleranceDeg = 1.5,
                minElevationDeg = 0.0,
                maxElevationDeg = 4.0,
                bodyFilter = CelestialBodyFilter.SUN,
                startDate = LocalDate.of(2025, 5, 20),
                daysToSearch = 20,
            )
        val manhattanMatches = AlignmentPlannerEngine.findAlignments(manhattanQuery)
        assertTrue("Expected Manhattanhenge matches in late May", manhattanMatches.isNotEmpty())
    }

    @Test
    fun icsExporter_producesValidRfc5545Calendar() {
        val zone = ZoneId.of("America/New_York")
        val start = ZonedDateTime.of(2025, 5, 29, 20, 12, 0, 0, zone)
        val match =
            AlignmentMatch(
                date = start.toLocalDate(),
                exactTime = start,
                windowStart = start.minusMinutes(5),
                windowEnd = start.plusMinutes(5),
                body = CelestialBody.SUN,
                azimuthDeg = 299.1,
                elevationDeg = 1.4,
                azimuthErrorDeg = 0.1,
                moonIlluminationPercent = null,
            )
        val ics =
            IcsExporter.exportAlignmentMatches(
                title = "Manhattanhenge Shoot",
                locationName = "42nd Street, NYC",
                coordinate = GeoCoordinate(40.7549, -73.9840),
                matches = listOf(match),
                reminderMinutesBefore = 30,
            )
        assertTrue(ics.contains("BEGIN:VCALENDAR"))
        assertTrue(ics.contains("VERSION:2.0"))
        assertTrue(ics.contains("BEGIN:VEVENT"))
        assertTrue(ics.contains("DTSTART:"))
        assertTrue(ics.contains("DTEND:"))
        assertTrue(ics.contains("GEO:40.7549;-73.984"))
        assertTrue(ics.contains("BEGIN:VALARM"))
        assertTrue(ics.contains("END:VCALENDAR"))
    }

    @Test
    fun alertTriggerCalculator_computesFutureTriggerWithLeadTime() {
        val tokyo = GeoCoordinate(35.6762, 139.6503)
        val zone = ZoneId.of("Asia/Tokyo")
        val morning = ZonedDateTime.of(2025, 10, 15, 10, 0, 0, 0, zone)
        val trigger =
            AlertTriggerCalculator.nextTriggerTime(
                eventType = SolarEventType.GOLDEN_HOUR_EVENING_START,
                leadMinutes = 15,
                coordinate = tokyo,
                zoneId = zone,
                now = morning,
            )
        assertNotNull(trigger)
        assertTrue(trigger!!.isAfter(morning))
        assertTrue(trigger.hour in 15..17)
    }
}
