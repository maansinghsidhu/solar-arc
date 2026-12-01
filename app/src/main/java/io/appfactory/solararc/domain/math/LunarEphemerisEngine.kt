package io.appfactory.solararc.domain.math

import io.appfactory.solararc.domain.model.GeoCoordinate
import io.appfactory.solararc.domain.model.LunarDaySummary
import io.appfactory.solararc.domain.model.LunarPathPoint
import io.appfactory.solararc.domain.model.LunarPhaseType
import io.appfactory.solararc.domain.model.LunarPosition
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

private const val EARTH_RADIUS_KM = 6_378.14
private const val AU_IN_KM = 149_597_870.7
private const val SYNODIC_MONTH_DAYS = 29.530588853
private const val SUPERMOON_DISTANCE_KM = 360_000.0
private const val DAY_SCAN_STEPS = 144
private const val BISECTION_STEPS = 16
private const val GOLDEN_RATIO_INV = 0.6180339887498949

private data class LunarTerm(val d: Int, val m: Int, val mp: Int, val f: Int, val lCoeff: Double, val rCoeff: Double)

private data class LunarLatTerm(val d: Int, val m: Int, val mp: Int, val f: Int, val bCoeff: Double)

private data class GeocentricMoon(
    val lambdaDeg: Double,
    val betaDeg: Double,
    val distanceKm: Double,
    val rightAscensionDeg: Double,
    val declinationDeg: Double,
)

private data class PhaseComputation(
    val illuminationFraction: Double,
    val phaseAngleDeg: Double,
    val elongationDeg: Double,
    val ageDays: Double,
    val phaseType: LunarPhaseType,
)

private val longDistTerms = listOf(
    LunarTerm(0, 0, 1, 0, 6288774.0, -20905355.0),
    LunarTerm(2, 0, -1, 0, 1274027.0, -3699111.0),
    LunarTerm(2, 0, 0, 0, 658314.0, -2955968.0),
    LunarTerm(0, 0, 2, 0, 213618.0, -569925.0),
    LunarTerm(0, 1, 0, 0, -185116.0, 48888.0),
    LunarTerm(0, 0, 0, 2, -114332.0, -3149.0),
    LunarTerm(2, 0, -2, 0, 58793.0, 246158.0),
    LunarTerm(2, -1, -1, 0, 57066.0, -152138.0),
    LunarTerm(2, 0, 1, 0, 53322.0, -170733.0),
    LunarTerm(2, -1, 0, 0, 45758.0, -204586.0),
    LunarTerm(0, 1, -1, 0, -40923.0, -129620.0),
    LunarTerm(1, 0, 0, 0, -34720.0, 108743.0),
    LunarTerm(0, 1, 1, 0, -30383.0, 104755.0),
    LunarTerm(2, 0, 0, -2, 15327.0, 10321.0),
    LunarTerm(0, 0, 1, 2, -12528.0, 0.0),
    LunarTerm(0, 0, 1, -2, 10980.0, 79661.0),
    LunarTerm(4, 0, -1, 0, 10675.0, -34782.0),
    LunarTerm(0, 0, 3, 0, 10034.0, -23210.0),
    LunarTerm(4, 0, -2, 0, 8548.0, -21636.0),
    LunarTerm(2, 1, -1, 0, -7888.0, 24208.0),
    LunarTerm(2, 1, 0, 0, -6766.0, 30824.0),
    LunarTerm(1, 0, -1, 0, -5163.0, -8379.0),
    LunarTerm(1, 1, 0, 0, 4987.0, -16675.0),
    LunarTerm(2, -1, 1, 0, 4036.0, -12831.0),
    LunarTerm(2, 0, 2, 0, 3994.0, -10445.0),
)

private val latTerms = listOf(
    LunarLatTerm(0, 0, 0, 1, 5128122.0),
    LunarLatTerm(0, 0, 1, 1, 280602.0),
    LunarLatTerm(0, 0, 1, -1, 277693.0),
    LunarLatTerm(2, 0, 0, -1, 173237.0),
    LunarLatTerm(2, 0, -1, 1, 55413.0),
    LunarLatTerm(2, 0, -1, -1, 46271.0),
    LunarLatTerm(2, 0, 0, 1, 32573.0),
    LunarLatTerm(0, 0, 2, 1, 17198.0),
    LunarLatTerm(2, 0, 1, -1, 9266.0),
    LunarLatTerm(0, 0, 2, -1, 8822.0),
    LunarLatTerm(2, -1, 0, -1, 8216.0),
    LunarLatTerm(2, 0, -2, -1, 4324.0),
    LunarLatTerm(2, 0, 1, 1, 4200.0),
    LunarLatTerm(2, 1, 0, -1, -3359.0),
    LunarLatTerm(2, -1, -1, 1, 2463.0),
    LunarLatTerm(2, -1, 0, 1, 2211.0),
    LunarLatTerm(2, -1, -1, -1, 2065.0),
    LunarLatTerm(0, 1, -1, -1, -1870.0),
    LunarLatTerm(4, 0, -1, -1, 1828.0),
    LunarLatTerm(0, 1, 0, 1, -1794.0),
)

object LunarEphemerisEngine {
    fun calculatePosition(instant: Instant, coordinate: GeoCoordinate): LunarPosition {
        val jd = MathUtils.instantToJulianDay(instant)
        val sunGeom = SolarEphemerisEngine.computeSolarGeometry(jd)
        val moon = computeGeocentricMoon(jd, sunGeom.obliquityCorrectedDeg)

        val gmstDeg = greenwichMeanSiderealTimeDeg(jd)
        val localHaDeg = MathUtils.normalizeSignedDegrees(gmstDeg + coordinate.longitudeDeg - moon.rightAscensionDeg)
        val topo = applyTopocentricCorrection(moon, coordinate, localHaDeg)

        val latRad = MathUtils.degToRad(coordinate.latitudeDeg)
        val decRad = MathUtils.degToRad(topo.second)
        val haRad = MathUtils.degToRad(topo.third)

        val sinLat = sin(latRad)
        val cosLat = cos(latRad)
        val sinDec = sin(decRad)
        val cosDec = cos(decRad)

        val east = -cosDec * sin(haRad)
        val north = cosLat * sinDec - sinLat * cosDec * cos(haRad)
        val up = MathUtils.clamp(sinLat * sinDec + cosLat * cosDec * cos(haRad), -1.0, 1.0)
        val azimuthDeg = MathUtils.normalizeDegrees(MathUtils.radToDeg(atan2(east, north)))
        val trueElevationDeg = MathUtils.radToDeg(asin(up))
        val apparentElevationDeg = trueElevationDeg + SolarEphemerisEngine.atmosphericRefractionDeg(trueElevationDeg)

        val phase = computeIlluminationAndPhase(sunGeom, moon)
        return LunarPosition(
            instant = instant,
            azimuthDeg = azimuthDeg,
            elevationDeg = apparentElevationDeg,
            trueElevationDeg = trueElevationDeg,
            declinationDeg = topo.second,
            rightAscensionDeg = topo.first,
            distanceKm = moon.distanceKm,
            illuminationFraction = phase.illuminationFraction,
            phaseAngleDeg = phase.phaseAngleDeg,
            elongationDeg = phase.elongationDeg,
            lunarAgeDays = phase.ageDays,
            phaseType = phase.phaseType,
            isSupermoon = moon.distanceKm <= SUPERMOON_DISTANCE_KM && phase.illuminationFraction >= 0.94,
        )
    }

    fun calculateDay(date: LocalDate, coordinate: GeoCoordinate, zoneId: ZoneId): LunarDaySummary {
        val dayStart = date.atStartOfDay(zoneId)
        val dayStartInstant = dayStart.toInstant()
        val dayEnd = date.plusDays(1).atStartOfDay(zoneId)
        val totalMillis = Duration.between(dayStart, dayEnd).toMillis()
        val noonRef = dayStartInstant.plusMillis(totalMillis / 2L)
        val currentPos = calculatePosition(noonRef, coordinate)

        val samples =
            (0..DAY_SCAN_STEPS).map { step ->
                val t = dayStartInstant.plusMillis((totalMillis * step) / DAY_SCAN_STEPS)
                val pos = calculatePosition(t, coordinate)
                Triple(t, pos.trueElevationDeg, riseThresholdDeg(pos.distanceKm))
            }

        val riseInstant = findCrossing(samples, coordinate, rising = true)
        val setInstant = findCrossing(samples, coordinate, rising = false)
        val transitInstant = findTransit(samples, coordinate)
        val transitPos = transitInstant?.let { calculatePosition(it, coordinate) }

        val hourlyPath =
            (0..24).map { hour ->
                val candidate = dayStart.plusHours(hour.toLong())
                val time = if (candidate.isAfter(dayEnd)) dayEnd else candidate
                val pos = calculatePosition(time.toInstant(), coordinate)
                LunarPathPoint(time = time, azimuthDeg = pos.azimuthDeg, elevationDeg = pos.elevationDeg)
            }

        return LunarDaySummary(
            date = date,
            zoneId = zoneId,
            coordinate = coordinate,
            currentPosition = currentPos,
            moonrise = riseInstant?.atZone(zoneId),
            moonriseAzimuthDeg = riseInstant?.let { calculatePosition(it, coordinate).azimuthDeg },
            moonTransit = transitInstant?.atZone(zoneId),
            moonTransitElevationDeg = transitPos?.elevationDeg,
            moonset = setInstant?.atZone(zoneId),
            moonsetAzimuthDeg = setInstant?.let { calculatePosition(it, coordinate).azimuthDeg },
            hourlyPath = hourlyPath,
        )
    }
}

private fun computeGeocentricMoon(jd: Double, obliquityDeg: Double): GeocentricMoon {
    val t = MathUtils.julianCentury(jd)
    val t2 = t * t
    val t3 = t2 * t
    val t4 = t3 * t

    val lp = MathUtils.normalizeDegrees(
        218.3164477 + 481267.88123421 * t - 0.0015786 * t2 + t3 / 538841.0 - t4 / 65194000.0,
    )
    val d = MathUtils.normalizeDegrees(
        297.8501921 + 445267.1114034 * t - 0.0018819 * t2 + t3 / 545868.0 - t4 / 113065000.0,
    )
    val m = MathUtils.normalizeDegrees(
        357.5291092 + 35999.0502909 * t - 0.0001536 * t2 + t3 / 24490000.0,
    )
    val mp = MathUtils.normalizeDegrees(
        134.9633964 + 477198.8675055 * t + 0.0087414 * t2 + t3 / 69699.0 - t4 / 14712000.0,
    )
    val f = MathUtils.normalizeDegrees(
        93.2720950 + 483202.0175233 * t - 0.0036539 * t2 - t3 / 3526000.0 + t4 / 863310000.0,
    )

    val a1 = MathUtils.degToRad(119.75 + 131.849 * t)
    val a2 = MathUtils.degToRad(53.09 + 479264.290 * t)
    val a3 = MathUtils.degToRad(313.45 + 481266.484 * t)
    val eFactor = 1.0 - 0.002516 * t - 0.0000074 * t2

    var sumL = 0.0
    var sumR = 0.0
    for (term in longDistTerms) {
        val argRad = MathUtils.degToRad(term.d * d + term.m * m + term.mp * mp + term.f * f)
        val mult = eccentricityMultiplier(term.m, eFactor)
        sumL += term.lCoeff * mult * sin(argRad)
        sumR += term.rCoeff * mult * cos(argRad)
    }
    sumL += 3958.0 * sin(a1) + 1962.0 * sin(MathUtils.degToRad(lp - f)) + 318.0 * sin(a2)

    var sumB = 0.0
    for (term in latTerms) {
        val argRad = MathUtils.degToRad(term.d * d + term.m * m + term.mp * mp + term.f * f)
        val mult = eccentricityMultiplier(term.m, eFactor)
        sumB += term.bCoeff * mult * sin(argRad)
    }
    sumB +=
        -2235.0 * sin(MathUtils.degToRad(lp)) +
        382.0 * sin(a3) +
        175.0 * sin(a1 - MathUtils.degToRad(f)) +
        175.0 * sin(a1 + MathUtils.degToRad(f)) +
        127.0 * sin(MathUtils.degToRad(lp - mp)) -
        115.0 * sin(MathUtils.degToRad(lp + mp))

    val lambdaDeg = MathUtils.normalizeDegrees(lp + sumL / 1_000_000.0)
    val betaDeg = sumB / 1_000_000.0
    val distanceKm = 385_000.56 + sumR / 1000.0

    val lamRad = MathUtils.degToRad(lambdaDeg)
    val betRad = MathUtils.degToRad(betaDeg)
    val epsRad = MathUtils.degToRad(obliquityDeg)
    val raRad = atan2(sin(lamRad) * cos(epsRad) - tan(betRad) * sin(epsRad), cos(lamRad))
    val raDeg = MathUtils.normalizeDegrees(MathUtils.radToDeg(raRad))
    val sinDec = MathUtils.clamp(sin(betRad) * cos(epsRad) + cos(betRad) * sin(epsRad) * sin(lamRad), -1.0, 1.0)
    val decDeg = MathUtils.radToDeg(asin(sinDec))

    return GeocentricMoon(
        lambdaDeg = lambdaDeg,
        betaDeg = betaDeg,
        distanceKm = distanceKm,
        rightAscensionDeg = raDeg,
        declinationDeg = decDeg,
    )
}

private fun eccentricityMultiplier(mCount: Int, eFactor: Double): Double = when (abs(mCount)) {
    1 -> eFactor
    2 -> eFactor * eFactor
    else -> 1.0
}

private fun greenwichMeanSiderealTimeDeg(jd: Double): Double {
    val d = jd - 2_451_545.0
    val t = d / 36_525.0
    return MathUtils.normalizeDegrees(
        280.46061837 + 360.98564736629 * d + 0.000387933 * t * t - (t * t * t) / 38_710_000.0,
    )
}

private fun applyTopocentricCorrection(
    moon: GeocentricMoon,
    coordinate: GeoCoordinate,
    localHaDeg: Double,
): Triple<Double, Double, Double> {
    val latRad = MathUtils.degToRad(coordinate.latitudeDeg)
    val u = atan(0.99664719 * tan(latRad))
    val hOverA = coordinate.elevationMeters / 6_378_140.0
    val rhoSinPhi = 0.99664719 * sin(u) + hOverA * sin(latRad)
    val rhoCosPhi = cos(u) + hOverA * cos(latRad)
    val sinPi = EARTH_RADIUS_KM / moon.distanceKm

    val decRad = MathUtils.degToRad(moon.declinationDeg)
    val haRad = MathUtils.degToRad(localHaDeg)
    val cosDec = cos(decRad)
    val sinDec = sin(decRad)

    val deltaRaRad = atan2(-rhoCosPhi * sinPi * sin(haRad), cosDec - rhoCosPhi * sinPi * cos(haRad))
    val topoRaDeg = MathUtils.normalizeDegrees(moon.rightAscensionDeg + MathUtils.radToDeg(deltaRaRad))
    val topoDecRad =
        atan2(
            (sinDec - rhoSinPhi * sinPi) * cos(deltaRaRad),
            cosDec - rhoCosPhi * sinPi * cos(haRad),
        )
    val topoHaDeg = MathUtils.normalizeSignedDegrees(localHaDeg - MathUtils.radToDeg(deltaRaRad))
    return Triple(topoRaDeg, MathUtils.radToDeg(topoDecRad), topoHaDeg)
}

private fun computeIlluminationAndPhase(sunGeom: SolarGeometrySnapshot, moon: GeocentricMoon): PhaseComputation {
    val moonDecRad = MathUtils.degToRad(moon.declinationDeg)
    val sunDecRad = sunGeom.declinationRad
    val dRaRad = MathUtils.degToRad(sunGeom.rightAscensionDeg - moon.rightAscensionDeg)
    val cosPsi =
        MathUtils.clamp(
            sin(sunDecRad) * sin(moonDecRad) + cos(sunDecRad) * cos(moonDecRad) * cos(dRaRad),
            -1.0,
            1.0,
        )
    val psiRad = acos(cosPsi)
    val sunDistKm = sunGeom.radiusVectorAu * AU_IN_KM
    val phaseAngleRad = atan2(sunDistKm * sin(psiRad), moon.distanceKm - sunDistKm * cos(psiRad))
    val illumination = MathUtils.clamp((1.0 + cos(phaseAngleRad)) / 2.0, 0.0, 1.0)
    val elongationDeg = MathUtils.normalizeDegrees(moon.lambdaDeg - sunGeom.apparentLongitudeDeg)
    val ageDays = (elongationDeg / 360.0) * SYNODIC_MONTH_DAYS

    val phaseType =
        when {
            elongationDeg < 11.25 || elongationDeg >= 348.75 -> LunarPhaseType.NEW_MOON
            elongationDeg < 78.75 -> LunarPhaseType.WAXING_CRESCENT
            elongationDeg < 101.25 -> LunarPhaseType.FIRST_QUARTER
            elongationDeg < 168.75 -> LunarPhaseType.WAXING_GIBBOUS
            elongationDeg < 191.25 -> LunarPhaseType.FULL_MOON
            elongationDeg < 258.75 -> LunarPhaseType.WANING_GIBBOUS
            elongationDeg < 281.25 -> LunarPhaseType.LAST_QUARTER
            else -> LunarPhaseType.WANING_CRESCENT
        }

    return PhaseComputation(
        illuminationFraction = illumination,
        phaseAngleDeg = MathUtils.radToDeg(phaseAngleRad),
        elongationDeg = elongationDeg,
        ageDays = ageDays,
        phaseType = phaseType,
    )
}

private fun riseThresholdDeg(distanceKm: Double): Double {
    val parallaxDeg = MathUtils.radToDeg(asin(EARTH_RADIUS_KM / distanceKm))
    return -0.5667 - 0.2725 * parallaxDeg
}

private fun findCrossing(
    samples: List<Triple<Instant, Double, Double>>,
    coordinate: GeoCoordinate,
    rising: Boolean,
): Instant? {
    var found: Instant? = null
    for (i in 0 until samples.lastIndex) {
        val (t1, e1, th1) = samples[i]
        val (t2, e2, th2) = samples[i + 1]
        val d1 = e1 - th1
        val d2 = e2 - th2
        val crossed = if (rising) d1 < 0.0 && d2 >= 0.0 else d1 >= 0.0 && d2 < 0.0
        if (crossed) {
            found = bisectMoonCrossing(t1, t2, coordinate, rising)
            break
        }
    }
    return found
}

private fun bisectMoonCrossing(start: Instant, end: Instant, coordinate: GeoCoordinate, rising: Boolean): Instant {
    var lo = start.toEpochMilli()
    var hi = end.toEpochMilli()
    repeat(BISECTION_STEPS) {
        val mid = (lo + hi) / 2L
        val pos = LunarEphemerisEngine.calculatePosition(Instant.ofEpochMilli(mid), coordinate)
        val diff = pos.trueElevationDeg - riseThresholdDeg(pos.distanceKm)
        val moveRight = if (rising) diff < 0.0 else diff >= 0.0
        if (moveRight) lo = mid else hi = mid
    }
    return Instant.ofEpochMilli((lo + hi) / 2L)
}

private fun findTransit(samples: List<Triple<Instant, Double, Double>>, coordinate: GeoCoordinate): Instant? {
    val maxIdx = samples.indices.maxByOrNull { samples[it].second }
    return if (maxIdx == null || samples[maxIdx].second < -10.0) {
        null
    } else {
        val left = (maxIdx - 1).coerceAtLeast(0)
        val right = (maxIdx + 1).coerceAtMost(samples.lastIndex)
        var a = samples[left].first.toEpochMilli().toDouble()
        var b = samples[right].first.toEpochMilli().toDouble()
        repeat(18) {
            val span = b - a
            val x1 = b - GOLDEN_RATIO_INV * span
            val x2 = a + GOLDEN_RATIO_INV * span
            val t1 = Instant.ofEpochMilli(x1.toLong())
            val t2 = Instant.ofEpochMilli(x2.toLong())
            val e1 = LunarEphemerisEngine.calculatePosition(t1, coordinate).trueElevationDeg
            val e2 = LunarEphemerisEngine.calculatePosition(t2, coordinate).trueElevationDeg
            if (e1 > e2) b = x2 else a = x1
        }
        Instant.ofEpochMilli(((a + b) / 2.0).toLong())
    }
}
