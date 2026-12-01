package io.appfactory.solararc.domain.math

import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.sqrt

data class CompassOrientation(val magneticAzimuthDeg: Double, val pitchDeg: Double, val rollDeg: Double)

data class CompassReading(
    val magneticAzimuthDeg: Double,
    val trueAzimuthDeg: Double,
    val pitchDeg: Double,
    val rollDeg: Double,
    val declinationDeg: Double,
    val accuracyLevel: Int,
    val isSimulated: Boolean,
    val timestampMs: Long,
)

object CompassMath {
    private val cardinalDirections = listOf(
        "N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE",
        "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW",
    )

    fun smoothAzimuthDeg(previousDeg: Double, targetDeg: Double, alpha: Double): Double {
        val clampedAlpha = MathUtils.clamp(alpha, 0.0, 1.0)
        val delta = MathUtils.shortestSignedAngleDiff(previousDeg, targetDeg)
        return MathUtils.normalizeDegrees(previousDeg + clampedAlpha * delta)
    }

    fun applyDeclination(magneticAzimuthDeg: Double, declinationDeg: Double): Double =
        MathUtils.normalizeDegrees(magneticAzimuthDeg + declinationDeg)

    fun computeTiltCompensatedOrientation(accel: FloatArray, mag: FloatArray): CompassOrientation {
        require(accel.size >= 3 && mag.size >= 3) { "Accelerometer and magnetometer vectors require 3 components." }
        val ax = accel[0].toDouble()
        val ay = accel[1].toDouble()
        val az = accel[2].toDouble()
        val mx = mag[0].toDouble()
        val my = mag[1].toDouble()
        val mz = mag[2].toDouble()

        val aNorm = sqrt(ax * ax + ay * ay + az * az)
        val ux = if (aNorm >= 1e-3) ax / aNorm else 0.0
        val uy = if (aNorm >= 1e-3) ay / aNorm else 0.0
        val uz = if (aNorm >= 1e-3) az / aNorm else 0.0

        val ex = my * uz - mz * uy
        val ey = mz * ux - mx * uz
        val ez = mx * uy - my * ux
        val eNorm = sqrt(ex * ex + ey * ey + ez * ez)

        return if (aNorm < 1e-3 || eNorm < 1e-3) {
            CompassOrientation(0.0, 0.0, 0.0)
        } else {
            val eUnitX = ex / eNorm
            val eUnitY = ey / eNorm
            val eUnitZ = ez / eNorm
            val northY = uz * eUnitX - ux * eUnitZ
            val azimuthRad = atan2(eUnitY, northY)
            val pitchRad = asin(MathUtils.clamp(uy, -1.0, 1.0))
            val rollRad = atan2(-ux, uz)
            CompassOrientation(
                magneticAzimuthDeg = MathUtils.normalizeDegrees(MathUtils.radToDeg(azimuthRad)),
                pitchDeg = MathUtils.radToDeg(pitchRad),
                rollDeg = MathUtils.radToDeg(rollRad),
            )
        }
    }

    fun cardinalDirectionLabel(azimuthDeg: Double): String {
        val norm = MathUtils.normalizeDegrees(azimuthDeg)
        val idx = (((norm + 11.25) / 22.5).toInt()) % cardinalDirections.size
        return cardinalDirections[idx]
    }
}
