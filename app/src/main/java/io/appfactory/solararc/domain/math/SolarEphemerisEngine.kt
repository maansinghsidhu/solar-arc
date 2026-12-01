package io.appfactory.solararc.domain.math

import io.appfactory.solararc.domain.model.GeoCoordinate
import io.appfactory.solararc.domain.model.PhotographicPhase
import io.appfactory.solararc.domain.model.SolarDaySummary
import io.appfactory.solararc.domain.model.SolarEventType
import io.appfactory.solararc.domain.model.SolarPathPoint
import io.appfactory.solararc.domain.model.SolarPosition
import io.appfactory.solararc.domain.model.TimeWindow
import io.appfactory.solararc.domain.model.UpcomingSolarEvent
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

private const val SUNRISE_ELEVATION_DEG = -0.833
private const val GOLDEN_UPPER_ELEVATION_DEG = 6.0
private const val GOLDEN_LOWER_ELEVATION_DEG = -4.0
private const val CIVIL_TWILIGHT_DEG = -6.0
private const val NAUTICAL_TWILIGHT_DEG = -12.0
private const val ASTRONOMICAL_TWILIGHT_DEG = -18.0
private const val GOLDEN_RATIO_INV = 0.6180339887498949
private const val DAY_SCAN_STEPS = 96
private const val BISECTION_STEPS = 18
private const val GOLDEN_SEARCH_STEPS = 24

internal data class SolarGeometrySnapshot(
    val apparentLongitudeDeg: Double,
    val obliquityCorrectedDeg: Double,
    val declinationRad: Double,
    val rightAscensionDeg: Double,
    val eqOfTimeMinutes: Double,
    val radiusVectorAu: Double,
)

private data class TwilightCrossings(
    val zoneId: ZoneId,
    val noon: ZonedDateTime,
    val civilDawn: ZonedDateTime?,
    val minus4Rise: ZonedDateTime?,
    val plus6Rise: ZonedDateTime?,
    val plus6Set: ZonedDateTime?,
    val minus4Set: ZonedDateTime?,
    val civilDusk: ZonedDateTime?,
)

private data class PhotographicWindows(
    val blueMorning: TimeWindow?,
    val goldenMorning: TimeWindow?,
    val goldenEvening: TimeWindow?,
    val blueEvening: TimeWindow?,
)

object SolarEphemerisEngine {
    fun calculatePosition(instant: Instant, coordinate: GeoCoordinate): SolarPosition {
        val jd = MathUtils.instantToJulianDay(instant)
        val geom = computeSolarGeometry(jd)
        val utcSec = Math.floorMod(instant.epochSecond, 86_400L)
        val utcMinutes = utcSec / 60.0 + instant.nano / 60_000_000_000.0
        val solarMin = positiveMod(utcMinutes + geom.eqOfTimeMinutes + 4.0 * coordinate.longitudeDeg, 1440.0)
        val hourAngleDeg = solarMin / 4.0 - 180.0
        val latRad = MathUtils.degToRad(coordinate.latitudeDeg)
        val haRad = MathUtils.degToRad(hourAngleDeg)
        val sinLat = sin(latRad)
        val cosLat = cos(latRad)
        val sinDec = sin(geom.declinationRad)
        val cosDec = cos(geom.declinationRad)

        val cosZenith = MathUtils.clamp(sinLat * sinDec + cosLat * cosDec * cos(haRad), -1.0, 1.0)
        val trueElevationDeg = 90.0 - MathUtils.radToDeg(acos(cosZenith))
        val apparentElevationDeg = trueElevationDeg + atmosphericRefractionDeg(trueElevationDeg)

        val east = -cosDec * sin(haRad)
        val north = cosLat * sinDec - sinLat * cosDec * cos(haRad)
        val azimuthDeg = MathUtils.normalizeDegrees(MathUtils.radToDeg(atan2(east, north)))

        return SolarPosition(
            instant = instant,
            azimuthDeg = azimuthDeg,
            elevationDeg = apparentElevationDeg,
            trueElevationDeg = trueElevationDeg,
            declinationDeg = MathUtils.radToDeg(geom.declinationRad),
            equationOfTimeMinutes = geom.eqOfTimeMinutes,
            hourAngleDeg = hourAngleDeg,
            solarDistanceAu = geom.radiusVectorAu,
        )
    }

    fun classifyPhase(trueElevationDeg: Double): PhotographicPhase = when {
        trueElevationDeg >= GOLDEN_UPPER_ELEVATION_DEG -> PhotographicPhase.DAYLIGHT
        trueElevationDeg >= GOLDEN_LOWER_ELEVATION_DEG -> PhotographicPhase.GOLDEN_HOUR
        trueElevationDeg >= CIVIL_TWILIGHT_DEG -> PhotographicPhase.BLUE_HOUR
        trueElevationDeg >= NAUTICAL_TWILIGHT_DEG -> PhotographicPhase.NAUTICAL_TWILIGHT
        trueElevationDeg >= ASTRONOMICAL_TWILIGHT_DEG -> PhotographicPhase.ASTRONOMICAL_TWILIGHT
        else -> PhotographicPhase.NIGHT
    }

    fun calculateDay(date: LocalDate, coordinate: GeoCoordinate, zoneId: ZoneId): SolarDaySummary {
        val dayStart = date.atStartOfDay(zoneId)
        val dayEnd = date.plusDays(1).atStartOfDay(zoneId)
        val totalMillis = Duration.between(dayStart, dayEnd).toMillis()
        val samples = sampleDay(dayStart.toInstant(), totalMillis, coordinate)

        val noonInstant = refineExtremum(samples, coordinate, findMax = true)
        val midnightInstant = refineExtremum(samples, coordinate, findMax = false)
        val noonPos = calculatePosition(noonInstant, coordinate)
        val midnightPos = calculatePosition(midnightInstant, coordinate)

        val sunriseInstant = findCrossing(samples, coordinate, SUNRISE_ELEVATION_DEG, rising = true)
        val sunsetInstant = findCrossing(samples, coordinate, SUNRISE_ELEVATION_DEG, rising = false)
        val astroDawn = findCrossing(samples, coordinate, ASTRONOMICAL_TWILIGHT_DEG, rising = true)
        val nauticalDawn = findCrossing(samples, coordinate, NAUTICAL_TWILIGHT_DEG, rising = true)
        val civilDawn = findCrossing(samples, coordinate, CIVIL_TWILIGHT_DEG, rising = true)
        val civilDusk = findCrossing(samples, coordinate, CIVIL_TWILIGHT_DEG, rising = false)
        val nauticalDusk = findCrossing(samples, coordinate, NAUTICAL_TWILIGHT_DEG, rising = false)
        val astroDusk = findCrossing(samples, coordinate, ASTRONOMICAL_TWILIGHT_DEG, rising = false)

        val noonZdt = noonInstant.atZone(zoneId)
        val windows =
            buildPhotographicWindows(
                TwilightCrossings(
                    zoneId = zoneId,
                    noon = noonZdt,
                    civilDawn = civilDawn?.atZone(zoneId),
                    minus4Rise = findCrossing(samples, coordinate, GOLDEN_LOWER_ELEVATION_DEG, true)?.atZone(zoneId),
                    plus6Rise = findCrossing(samples, coordinate, GOLDEN_UPPER_ELEVATION_DEG, true)?.atZone(zoneId),
                    plus6Set = findCrossing(samples, coordinate, GOLDEN_UPPER_ELEVATION_DEG, false)?.atZone(zoneId),
                    minus4Set = findCrossing(samples, coordinate, GOLDEN_LOWER_ELEVATION_DEG, false)?.atZone(zoneId),
                    civilDusk = civilDusk?.atZone(zoneId),
                ),
            )

        val dayLengthMinutes = estimateDaylightMinutes(dayStart.toInstant(), totalMillis, coordinate)
        val noRiseOrSet = sunriseInstant == null && sunsetInstant == null
        val isPolarDay = noRiseOrSet && noonPos.trueElevationDeg >= SUNRISE_ELEVATION_DEG
        val isPolarNight = noRiseOrSet && noonPos.trueElevationDeg < SUNRISE_ELEVATION_DEG

        return SolarDaySummary(
            date = date,
            zoneId = zoneId,
            coordinate = coordinate,
            astronomicalDawn = astroDawn?.atZone(zoneId),
            nauticalDawn = nauticalDawn?.atZone(zoneId),
            civilDawn = civilDawn?.atZone(zoneId),
            blueHourMorning = windows.blueMorning,
            goldenHourMorning = windows.goldenMorning,
            sunrise = sunriseInstant?.atZone(zoneId),
            sunriseAzimuthDeg = sunriseInstant?.let { calculatePosition(it, coordinate).azimuthDeg },
            solarNoon = noonZdt,
            solarNoonElevationDeg = noonPos.elevationDeg,
            solarNoonAzimuthDeg = noonPos.azimuthDeg,
            solarMidnight = midnightInstant.atZone(zoneId),
            solarMidnightElevationDeg = midnightPos.elevationDeg,
            sunset = sunsetInstant?.atZone(zoneId),
            sunsetAzimuthDeg = sunsetInstant?.let { calculatePosition(it, coordinate).azimuthDeg },
            goldenHourEvening = windows.goldenEvening,
            blueHourEvening = windows.blueEvening,
            civilDusk = civilDusk?.atZone(zoneId),
            nauticalDusk = nauticalDusk?.atZone(zoneId),
            astronomicalDusk = astroDusk?.atZone(zoneId),
            dayLengthMinutes = dayLengthMinutes,
            isPolarDay = isPolarDay,
            isPolarNight = isPolarNight,
            hourlyPath = buildHourlyPath(dayStart, dayEnd, coordinate),
        )
    }

    fun nextPhotographicWindow(now: ZonedDateTime, coordinate: GeoCoordinate): UpcomingSolarEvent? {
        val today = calculateDay(now.toLocalDate(), coordinate, now.zone)
        val tomorrow = calculateDay(now.toLocalDate().plusDays(1), coordinate, now.zone)
        val candidates = collectUpcomingCandidates(today) + collectUpcomingCandidates(tomorrow)
        val next = candidates.filter { it.second.isAfter(now) }.minByOrNull { it.second }
        return next?.let { (type, time) ->
            UpcomingSolarEvent(
                eventType = type,
                time = time,
                label = type.label,
                countdownSeconds = Duration.between(now, time).seconds.coerceAtLeast(0L),
            )
        }
    }

    internal fun computeSolarGeometry(jd: Double): SolarGeometrySnapshot {
        val t = MathUtils.julianCentury(jd)
        val l0 = MathUtils.normalizeDegrees(280.46646 + t * (36000.76983 + t * 0.0003032))
        val mDeg = 357.52911 + t * (35999.05029 - 0.0001537 * t)
        val mRad = MathUtils.degToRad(mDeg)
        val e = 0.016708634 - t * (0.000042037 + 0.0000001267 * t)

        val eqCenter =
            sin(mRad) * (1.914602 - t * (0.004817 + 0.000014 * t)) +
                sin(2.0 * mRad) * (0.019993 - 0.000101 * t) +
                sin(3.0 * mRad) * 0.000289
        val sunTrueLong = l0 + eqCenter
        val sunTrueAnom = mDeg + eqCenter
        val radVector = (1.000001018 * (1.0 - e * e)) / (1.0 + e * cos(MathUtils.degToRad(sunTrueAnom)))
        val omega = 125.04 - 1934.136 * t
        val sunAppLong = sunTrueLong - 0.00569 - 0.00478 * sin(MathUtils.degToRad(omega))

        val obliqBase = 21.448 - t * (46.8150 + t * (0.00059 - t * 0.001813))
        val meanObliq = 23.0 + (26.0 + obliqBase / 60.0) / 60.0
        val obliqCorr = meanObliq + 0.00256 * cos(MathUtils.degToRad(omega))
        val obliqRad = MathUtils.degToRad(obliqCorr)
        val appLongRad = MathUtils.degToRad(sunAppLong)

        val declRad = asin(MathUtils.clamp(sin(obliqRad) * sin(appLongRad), -1.0, 1.0))
        val raRad = atan2(cos(obliqRad) * sin(appLongRad), cos(appLongRad))
        val raDeg = MathUtils.normalizeDegrees(MathUtils.radToDeg(raRad))

        val tanHalfObliq = tan(obliqRad / 2.0)
        val varY = tanHalfObliq * tanHalfObliq
        val l0Rad = MathUtils.degToRad(l0)
        val eotRad =
            varY * sin(2.0 * l0Rad) -
                2.0 * e * sin(mRad) +
                4.0 * e * varY * sin(mRad) * cos(2.0 * l0Rad) -
                0.5 * varY * varY * sin(4.0 * l0Rad) -
                1.25 * e * e * sin(2.0 * mRad)

        return SolarGeometrySnapshot(
            apparentLongitudeDeg = sunAppLong,
            obliquityCorrectedDeg = obliqCorr,
            declinationRad = declRad,
            rightAscensionDeg = raDeg,
            eqOfTimeMinutes = 4.0 * MathUtils.radToDeg(eotRad),
            radiusVectorAu = radVector,
        )
    }

    internal fun atmosphericRefractionDeg(trueElevationDeg: Double): Double {
        val tanVal = tan(MathUtils.degToRad(trueElevationDeg))
        val arcSeconds =
            when {
                trueElevationDeg > 85.0 -> 0.0
                trueElevationDeg > 5.0 -> {
                    val tan3 = tanVal * tanVal * tanVal
                    58.1 / tanVal - 0.07 / tan3 + 0.000086 / (tan3 * tanVal * tanVal)
                }
                trueElevationDeg > -0.575 -> {
                    val e = trueElevationDeg
                    1735.0 + e * (-518.2 + e * (103.4 + e * (-12.79 + e * 0.711)))
                }
                else -> -20.774 / tanVal
            }
        return arcSeconds / 3600.0
    }
}

private fun sampleDay(dayStart: Instant, totalMillis: Long, coordinate: GeoCoordinate): List<Pair<Instant, Double>> =
    (0..DAY_SCAN_STEPS).map { step ->
        val t = dayStart.plusMillis((totalMillis * step) / DAY_SCAN_STEPS)
        t to SolarEphemerisEngine.calculatePosition(t, coordinate).trueElevationDeg
    }

private fun findCrossing(
    samples: List<Pair<Instant, Double>>,
    coordinate: GeoCoordinate,
    thresholdDeg: Double,
    rising: Boolean,
): Instant? {
    var result: Instant? = null
    for (i in 0 until samples.lastIndex) {
        val (t1, e1) = samples[i]
        val (t2, e2) = samples[i + 1]
        val crossed = if (rising) e1 < thresholdDeg && e2 >= thresholdDeg else e1 >= thresholdDeg && e2 < thresholdDeg
        if (crossed) {
            result = bisectCrossing(t1, t2, coordinate, thresholdDeg, rising)
            break
        }
    }
    return result
}

private fun bisectCrossing(
    start: Instant,
    end: Instant,
    coordinate: GeoCoordinate,
    thresholdDeg: Double,
    rising: Boolean,
): Instant {
    var lo = start.toEpochMilli()
    var hi = end.toEpochMilli()
    repeat(BISECTION_STEPS) {
        val mid = (lo + hi) / 2L
        val elev = SolarEphemerisEngine.calculatePosition(Instant.ofEpochMilli(mid), coordinate).trueElevationDeg
        val moveRight = if (rising) elev < thresholdDeg else elev >= thresholdDeg
        if (moveRight) lo = mid else hi = mid
    }
    return Instant.ofEpochMilli((lo + hi) / 2L)
}

private fun refineExtremum(
    samples: List<Pair<Instant, Double>>,
    coordinate: GeoCoordinate,
    findMax: Boolean,
): Instant {
    val targetIdx =
        if (findMax) {
            samples.indices.maxByOrNull { samples[it].second } ?: 0
        } else {
            samples.indices.minByOrNull { samples[it].second } ?: 0
        }
    val leftIdx = (targetIdx - 1).coerceAtLeast(0)
    val rightIdx = (targetIdx + 1).coerceAtMost(samples.lastIndex)
    var a = samples[leftIdx].first.toEpochMilli().toDouble()
    var b = samples[rightIdx].first.toEpochMilli().toDouble()

    repeat(GOLDEN_SEARCH_STEPS) {
        val span = b - a
        val x1 = b - GOLDEN_RATIO_INV * span
        val x2 = a + GOLDEN_RATIO_INV * span
        val f1 = SolarEphemerisEngine.calculatePosition(Instant.ofEpochMilli(x1.toLong()), coordinate).trueElevationDeg
        val f2 = SolarEphemerisEngine.calculatePosition(Instant.ofEpochMilli(x2.toLong()), coordinate).trueElevationDeg
        val chooseLeft = if (findMax) f1 > f2 else f1 < f2
        if (chooseLeft) b = x2 else a = x1
    }
    return Instant.ofEpochMilli(((a + b) / 2.0).toLong())
}

private fun buildPhotographicWindows(crossings: TwilightCrossings): PhotographicWindows {
    val blueMorningEnd = crossings.minus4Rise ?: crossings.civilDusk
    val blueMorning = orderedWindow(crossings.civilDawn, blueMorningEnd, crossings.zoneId)

    val goldenMorningEnd = orderedAfter(crossings.plus6Rise, crossings.minus4Rise) ?: crossings.noon
    val goldenMorning = orderedWindow(crossings.minus4Rise, goldenMorningEnd, crossings.zoneId)

    val goldenEveningStart = orderedBefore(crossings.plus6Set, crossings.minus4Set) ?: crossings.noon
    val goldenEvening = orderedWindow(goldenEveningStart, crossings.minus4Set, crossings.zoneId)

    val blueEvening = orderedWindow(crossings.minus4Set, crossings.civilDusk, crossings.zoneId)
    return PhotographicWindows(blueMorning, goldenMorning, goldenEvening, blueEvening)
}

private fun orderedAfter(candidate: ZonedDateTime?, anchor: ZonedDateTime?): ZonedDateTime? =
    if (candidate != null && anchor != null && candidate.isAfter(anchor)) candidate else null

private fun orderedBefore(candidate: ZonedDateTime?, anchor: ZonedDateTime?): ZonedDateTime? =
    if (candidate != null && anchor != null && anchor.isAfter(candidate)) candidate else null

private fun orderedWindow(start: ZonedDateTime?, end: ZonedDateTime?, zoneId: ZoneId): TimeWindow? =
    if (start != null && end != null && end.isAfter(start)) {
        TimeWindow(start.withZoneSameInstant(zoneId), end.withZoneSameInstant(zoneId))
    } else {
        null
    }

private fun estimateDaylightMinutes(dayStart: Instant, totalMillis: Long, coordinate: GeoCoordinate): Long {
    val slices = 288
    var litSlices = 0
    for (i in 0 until slices) {
        val midMillis = (totalMillis * (2L * i + 1L)) / (2L * slices)
        val pos = SolarEphemerisEngine.calculatePosition(dayStart.plusMillis(midMillis), coordinate)
        if (pos.trueElevationDeg >= SUNRISE_ELEVATION_DEG) {
            litSlices++
        }
    }
    val totalMinutes = totalMillis / 60_000.0
    return ((litSlices.toDouble() / slices) * totalMinutes).toLong()
}

private fun buildHourlyPath(
    dayStart: ZonedDateTime,
    dayEnd: ZonedDateTime,
    coordinate: GeoCoordinate,
): List<SolarPathPoint> = (0..24).map { hour ->
    val candidate = dayStart.plusHours(hour.toLong())
    val time = if (candidate.isAfter(dayEnd)) dayEnd else candidate
    val pos = SolarEphemerisEngine.calculatePosition(time.toInstant(), coordinate)
    SolarPathPoint(
        time = time,
        azimuthDeg = pos.azimuthDeg,
        elevationDeg = pos.elevationDeg,
        phase = SolarEphemerisEngine.classifyPhase(pos.trueElevationDeg),
    )
}

private fun collectUpcomingCandidates(day: SolarDaySummary): List<Pair<SolarEventType, ZonedDateTime>> = buildList {
    day.blueHourMorning?.let { add(SolarEventType.BLUE_HOUR_MORNING_START to it.start) }
    day.goldenHourMorning?.let { add(SolarEventType.GOLDEN_HOUR_MORNING_START to it.start) }
    day.sunrise?.let { add(SolarEventType.SUNRISE to it) }
    day.goldenHourEvening?.let { add(SolarEventType.GOLDEN_HOUR_EVENING_START to it.start) }
    day.sunset?.let { add(SolarEventType.SUNSET to it) }
    day.blueHourEvening?.let { add(SolarEventType.BLUE_HOUR_EVENING_START to it.start) }
}

private fun positiveMod(value: Double, modulus: Double): Double {
    val rem = value % modulus
    return if (rem < 0.0) rem + modulus else rem
}
