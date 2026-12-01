package io.appfactory.solararc.domain.math

import io.appfactory.solararc.domain.model.GeoCoordinate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs

class SolarEphemerisEngineTest {
    @Test
    fun equinoxAtEquator_declinationNearZeroAndNoonNearZenith() {
        val equator = GeoCoordinate(0.0, 0.0)
        val utc = ZoneId.of("UTC")
        val date = LocalDate.of(2025, 3, 20)
        val summary = SolarEphemerisEngine.calculateDay(date, equator, utc)

        val noonPos = SolarEphemerisEngine.calculatePosition(summary.solarNoon.toInstant(), equator)
        assertTrue(
            "Declination on equinox should be near 0, was ${noonPos.declinationDeg}",
            abs(noonPos.declinationDeg) < 0.6,
        )
        assertTrue(
            "Noon elevation at equator on equinox > 88 deg, was ${summary.solarNoonElevationDeg}",
            summary.solarNoonElevationDeg > 88.0,
        )

        assertNotNull(summary.sunrise)
        assertNotNull(summary.sunset)
        assertNotNull(summary.sunriseAzimuthDeg)
        assertNotNull(summary.sunsetAzimuthDeg)
        assertEquals(90.0, summary.sunriseAzimuthDeg!!, 2.5)
        assertEquals(270.0, summary.sunsetAzimuthDeg!!, 2.5)
        assertFalse(summary.isPolarDay)
        assertFalse(summary.isPolarNight)
    }

    @Test
    fun londonSummerSolstice_matchesExpectedSunriseSunsetAndNoon() {
        val london = GeoCoordinate(51.5074, -0.1278)
        val zone = ZoneId.of("Europe/London")
        val date = LocalDate.of(2025, 6, 21)
        val summary = SolarEphemerisEngine.calculateDay(date, london, zone)

        val sunrise = summary.sunrise!!
        val sunset = summary.sunset!!
        // Expected London solstice sunrise ~04:43 BST, sunset ~21:21 BST
        assertEquals(4, sunrise.hour)
        assertTrue("Sunrise minute ${sunrise.minute}", sunrise.minute in 38..49)
        assertEquals(21, sunset.hour)
        assertTrue("Sunset minute ${sunset.minute}", sunset.minute in 16..26)
        assertEquals(61.9, summary.solarNoonElevationDeg, 0.6)
        assertTrue("Day length > 16h", summary.dayLengthMinutes in 990..1008)
    }

    @Test
    fun sydneyWinterSolstice_southernHemisphereNoonIsNorth() {
        val sydney = GeoCoordinate(-33.8688, 151.2093)
        val zone = ZoneId.of("Australia/Sydney")
        val date = LocalDate.of(2025, 12, 21)
        val summary = SolarEphemerisEngine.calculateDay(date, sydney, zone)

        // Dec 21 is Sydney's summer solstice: sun is north (~0/360) and ~79.6 deg high
        assertEquals(79.6, summary.solarNoonElevationDeg, 0.6)
        val noonAz = summary.solarNoonAzimuthDeg
        assertTrue(
            "Noon azimuth in southern hemisphere should be near North (0/360), was $noonAz",
            noonAz < 5.0 || noonAz > 355.0,
        )
        assertTrue("Sydney Dec 21 day length > 14h", summary.dayLengthMinutes > 840)
    }

    @Test
    fun tromsoSummerSolstice_isPolarDayWithValidNoonAndMidnight() {
        val tromso = GeoCoordinate(69.6492, 18.9553)
        val zone = ZoneId.of("Europe/Oslo")
        val date = LocalDate.of(2025, 6, 21)
        val summary = SolarEphemerisEngine.calculateDay(date, tromso, zone)

        assertTrue(summary.isPolarDay)
        assertFalse(summary.isPolarNight)
        assertNull(summary.sunrise)
        assertNull(summary.sunset)
        assertTrue(summary.solarNoonElevationDeg > 40.0)
        assertTrue(summary.solarMidnightElevationDeg > 2.0)
        assertEquals(1440L, summary.dayLengthMinutes)
    }

    @Test
    fun tromsoWinterSolstice_isPolarNightWithCivilTwilightStillPresent() {
        val tromso = GeoCoordinate(69.6492, 18.9553)
        val zone = ZoneId.of("Europe/Oslo")
        val date = LocalDate.of(2025, 12, 21)
        val summary = SolarEphemerisEngine.calculateDay(date, tromso, zone)

        assertTrue(summary.isPolarNight)
        assertFalse(summary.isPolarDay)
        assertNull(summary.sunrise)
        assertNull(summary.sunset)
        assertTrue(summary.solarNoonElevationDeg < -1.0)
        assertNotNull(summary.civilDawn)
        assertNotNull(summary.civilDusk)
        assertEquals(0L, summary.dayLengthMinutes)
    }

    @Test
    fun normalDayTimeline_eventsStrictlyOrdered() {
        val tokyo = GeoCoordinate(35.6762, 139.6503)
        val zone = ZoneId.of("Asia/Tokyo")
        val summary = SolarEphemerisEngine.calculateDay(LocalDate.of(2025, 10, 15), tokyo, zone)

        val instants =
            listOfNotNull(
                summary.astronomicalDawn,
                summary.nauticalDawn,
                summary.blueHourMorning?.start,
                summary.blueHourMorning?.end,
                summary.sunrise,
                summary.goldenHourMorning?.end,
                summary.solarNoon,
                summary.goldenHourEvening?.start,
                summary.sunset,
                summary.blueHourEvening?.start,
                summary.blueHourEvening?.end,
                summary.nauticalDusk,
                summary.astronomicalDusk,
            )
        assertEquals(13, instants.size)
        for (i in 0 until instants.lastIndex) {
            assertTrue(
                "Event $i (${instants[i]}) should precede ${instants[i + 1]}",
                !instants[i].isAfter(instants[i + 1]),
            )
        }
        assertEquals(25, summary.hourlyPath.size)
    }

    @Test
    fun boundaryYears1900And2100_produceFiniteValidData() {
        val paris = GeoCoordinate(48.8566, 2.3522)
        val zone = ZoneId.of("Europe/Paris")
        val d1900 = SolarEphemerisEngine.calculateDay(LocalDate.of(1900, 6, 21), paris, zone)
        val d2100 = SolarEphemerisEngine.calculateDay(LocalDate.of(2100, 6, 21), paris, zone)

        assertNotNull(d1900.sunrise)
        assertNotNull(d2100.sunrise)
        assertTrue(d1900.solarNoonElevationDeg.isFinite())
        assertTrue(d2100.solarNoonElevationDeg.isFinite())
    }

    @Test
    fun nextPhotographicWindow_resolvesFutureGoldenOrBlueHour() {
        val nyc = GeoCoordinate(40.7128, -74.0060)
        val zone = ZoneId.of("America/New_York")
        val midday = ZonedDateTime.of(2025, 5, 10, 12, 0, 0, 0, zone)
        val upcomingFromMidday = SolarEphemerisEngine.nextPhotographicWindow(midday, nyc)
        assertNotNull(upcomingFromMidday)
        assertTrue(upcomingFromMidday!!.time.isAfter(midday))
        assertTrue(Duration.between(midday, upcomingFromMidday.time).toHours() in 4..10)

        val lateNight = ZonedDateTime.of(2025, 5, 10, 23, 30, 0, 0, zone)
        val upcomingFromNight = SolarEphemerisEngine.nextPhotographicWindow(lateNight, nyc)
        assertNotNull(upcomingFromNight)
        assertTrue(upcomingFromNight!!.time.isAfter(lateNight))
        assertEquals(11, upcomingFromNight.time.dayOfMonth)
    }
}
