package io.appfactory.solararc.domain.math

import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

data class ArCameraConfig(val hfovDeg: Double = 60.0, val vfovDeg: Double = 45.0)

data class ArCameraPose(val headingDeg: Double, val pitchDeg: Double, val rollDeg: Double = 0.0)

data class ArProjectedPoint(
    val xNorm: Double,
    val yNorm: Double,
    val isInFront: Boolean,
    val isVisibleInFrame: Boolean,
    val angularDeltaDeg: Double,
)

data class ArCompassMarker(val label: String, val azimuthDeg: Double, val point: ArProjectedPoint)

object ArSkyProjectionEngine {
    fun projectTarget(
        targetAzimuthDeg: Double,
        targetElevationDeg: Double,
        pose: ArCameraPose,
        config: ArCameraConfig = ArCameraConfig(),
    ): ArProjectedPoint {
        val targetEnu = azElToEnu(targetAzimuthDeg, targetElevationDeg)
        val forward = azElToEnu(pose.headingDeg, pose.pitchDeg)

        val headRad = MathUtils.degToRad(pose.headingDeg)
        val pitchRad = MathUtils.degToRad(pose.pitchDeg)
        val baseRight = doubleArrayOf(cos(headRad), -sin(headRad), 0.0)
        val baseUp = doubleArrayOf(
            -sin(pitchRad) * sin(headRad),
            -sin(pitchRad) * cos(headRad),
            cos(pitchRad),
        )

        val rollRad = MathUtils.degToRad(pose.rollDeg)
        val cosR = cos(rollRad)
        val sinR = sin(rollRad)
        val camRight = doubleArrayOf(
            baseRight[0] * cosR - baseUp[0] * sinR,
            baseRight[1] * cosR - baseUp[1] * sinR,
            baseRight[2] * cosR - baseUp[2] * sinR,
        )
        val camUp = doubleArrayOf(
            baseRight[0] * sinR + baseUp[0] * cosR,
            baseRight[1] * sinR + baseUp[1] * cosR,
            baseRight[2] * sinR + baseUp[2] * cosR,
        )

        val z = dot(targetEnu, forward)
        val xCam = dot(targetEnu, camRight)
        val yCam = dot(targetEnu, camUp)
        val angularDeltaDeg = MathUtils.radToDeg(acos(MathUtils.clamp(z, -1.0, 1.0)))

        return if (z <= 0.05) {
            ArProjectedPoint(
                xNorm = 0.5,
                yNorm = 0.5,
                isInFront = false,
                isVisibleInFrame = false,
                angularDeltaDeg = angularDeltaDeg,
            )
        } else {
            val halfTanH = tan(MathUtils.degToRad(config.hfovDeg / 2.0)).coerceAtLeast(1e-3)
            val halfTanV = tan(MathUtils.degToRad(config.vfovDeg / 2.0)).coerceAtLeast(1e-3)
            val xNorm = 0.5 + (xCam / z) / (2.0 * halfTanH)
            val yNorm = 0.5 - (yCam / z) / (2.0 * halfTanV)
            ArProjectedPoint(
                xNorm = xNorm,
                yNorm = yNorm,
                isInFront = true,
                isVisibleInFrame = xNorm in -0.05..1.05 && yNorm in -0.05..1.05,
                angularDeltaDeg = angularDeltaDeg,
            )
        }
    }

    fun projectHorizonRing(
        pose: ArCameraPose,
        config: ArCameraConfig = ArCameraConfig(),
        stepDeg: Int = 10,
    ): List<Pair<Double, ArProjectedPoint>> = (0 until 360 step stepDeg).map { az ->
        az.toDouble() to projectTarget(
            targetAzimuthDeg = az.toDouble(),
            targetElevationDeg = 0.0,
            pose = pose,
            config = config,
        )
    }

    fun projectCardinalMarkers(pose: ArCameraPose, config: ArCameraConfig = ArCameraConfig()): List<ArCompassMarker> {
        val cardinals = listOf(
            "N" to 0.0,
            "NE" to 45.0,
            "E" to 90.0,
            "SE" to 135.0,
            "S" to 180.0,
            "SW" to 225.0,
            "W" to 270.0,
            "NW" to 315.0,
        )
        return cardinals.map { (label, az) ->
            ArCompassMarker(
                label = label,
                azimuthDeg = az,
                point = projectTarget(az, 0.0, pose, config),
            )
        }
    }
}

private fun azElToEnu(azimuthDeg: Double, elevationDeg: Double): DoubleArray {
    val azRad = MathUtils.degToRad(azimuthDeg)
    val elRad = MathUtils.degToRad(elevationDeg)
    val cosEl = cos(elRad)
    return doubleArrayOf(
        cosEl * sin(azRad),
        cosEl * cos(azRad),
        sin(elRad),
    )
}

private fun dot(a: DoubleArray, b: DoubleArray): Double = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
