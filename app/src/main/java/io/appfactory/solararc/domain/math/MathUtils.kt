package io.appfactory.solararc.domain.math

import java.time.Instant
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

internal object MathUtils {
    private const val MILLIS_PER_DAY = 86_400_000.0
    private const val UNIX_EPOCH_JULIAN_DAY = 2_440_587.5
    private const val J2000_JULIAN_DAY = 2_451_545.0
    private const val DAYS_PER_JULIAN_CENTURY = 36_525.0
    private const val EARTH_MEAN_RADIUS_KM = 6_371.0

    fun normalizeDegrees(deg: Double): Double {
        val mod = deg % 360.0
        return if (mod < 0.0) mod + 360.0 else mod
    }

    fun normalizeSignedDegrees(deg: Double): Double {
        val norm = normalizeDegrees(deg)
        return if (norm >= 180.0) norm - 360.0 else norm
    }

    fun shortestSignedAngleDiff(fromDeg: Double, toDeg: Double): Double = normalizeSignedDegrees(toDeg - fromDeg)

    fun degToRad(deg: Double): Double = deg * (PI / 180.0)

    fun radToDeg(rad: Double): Double = rad * (180.0 / PI)

    fun clamp(value: Double, min: Double, max: Double): Double = value.coerceIn(min, max)

    fun instantToJulianDay(instant: Instant): Double =
        instant.toEpochMilli().toDouble() / MILLIS_PER_DAY + UNIX_EPOCH_JULIAN_DAY

    fun julianCentury(jd: Double): Double = (jd - J2000_JULIAN_DAY) / DAYS_PER_JULIAN_CENTURY

    fun haversineDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = degToRad(lat2 - lat1)
        val dLon = degToRad(lon2 - lon1)
        val rLat1 = degToRad(lat1)
        val rLat2 = degToRad(lat2)
        val sinDLat = sin(dLat / 2.0)
        val sinDLon = sin(dLon / 2.0)
        val a = sinDLat * sinDLat + cos(rLat1) * cos(rLat2) * sinDLon * sinDLon
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return EARTH_MEAN_RADIUS_KM * c
    }
}
