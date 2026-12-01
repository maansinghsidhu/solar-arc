package io.appfactory.solararc.domain.math

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompassAndArMathTest {
    @Test
    fun geomagneticDeclination_matchesRealWorldSignsAndMagnitudes() {
        val nycDecl = GeomagneticDeclinationEngine.declinationDegrees(40.7128, -74.0060, 2025.3)
        assertTrue("NYC declination should be between -17 and -8 deg, was $nycDecl", nycDecl in -17.0..-8.0)

        val sfDecl = GeomagneticDeclinationEngine.declinationDegrees(37.7749, -122.4194, 2025.3)
        assertTrue("SF declination should be between +9 and +17 deg, was $sfDecl", sfDecl in 9.0..17.0)
    }

    @Test
    fun circularAzimuthSmoothing_wrapsAcrossZeroCleanly() {
        val smoothed = CompassMath.smoothAzimuthDeg(previousDeg = 355.0, targetDeg = 5.0, alpha = 0.5)
        assertEquals(0.0, smoothed, 0.01)

        val smoothedReverse = CompassMath.smoothAzimuthDeg(previousDeg = 5.0, targetDeg = 355.0, alpha = 0.5)
        assertEquals(0.0, smoothedReverse, 0.01)
    }

    @Test
    fun applyDeclination_normalizesCorrectly() {
        assertEquals(0.0, CompassMath.applyDeclination(12.0, -12.0), 0.001)
        assertEquals(5.0, CompassMath.applyDeclination(350.0, 15.0), 0.001)
        assertEquals(350.0, CompassMath.applyDeclination(5.0, -15.0), 0.001)
    }

    @Test
    fun tiltCompensatedAzimuth_flatPhonePointingNorth_isZero() {
        val accel = floatArrayOf(0f, 0f, 9.81f)
        val magNorth = floatArrayOf(0f, 30f, -40f)
        val orientation = CompassMath.computeTiltCompensatedOrientation(accel, magNorth)
        assertTrue(
            "Expected azimuth near 0/360, was ${orientation.magneticAzimuthDeg}",
            orientation.magneticAzimuthDeg < 2.0 || orientation.magneticAzimuthDeg > 358.0,
        )
    }

    @Test
    fun arSkyProjection_centerAlignedTargetProjectsToHalfHalf() {
        val config = ArCameraConfig(hfovDeg = 60.0, vfovDeg = 45.0)
        val pose = ArCameraPose(headingDeg = 180.0, pitchDeg = 30.0, rollDeg = 0.0)
        val projected =
            ArSkyProjectionEngine.projectTarget(
                targetAzimuthDeg = 180.0,
                targetElevationDeg = 30.0,
                pose = pose,
                config = config,
            )
        assertTrue(projected.isInFront)
        assertTrue(projected.isVisibleInFrame)
        assertEquals(0.5, projected.xNorm, 0.02)
        assertEquals(0.5, projected.yNorm, 0.02)
    }

    @Test
    fun arSkyProjection_targetBehindCamera_notInFront() {
        val config = ArCameraConfig(hfovDeg = 60.0, vfovDeg = 45.0)
        val pose = ArCameraPose(headingDeg = 180.0, pitchDeg = 20.0, rollDeg = 0.0)
        val projected =
            ArSkyProjectionEngine.projectTarget(
                targetAzimuthDeg = 0.0,
                targetElevationDeg = 20.0,
                pose = pose,
                config = config,
            )
        assertFalse(projected.isInFront)
        assertFalse(projected.isVisibleInFrame)
    }

    @Test
    fun arSkyProjection_targetRightOfCenter_projectsRightOfHalf() {
        val config = ArCameraConfig(hfovDeg = 60.0, vfovDeg = 45.0)
        val pose = ArCameraPose(headingDeg = 180.0, pitchDeg = 20.0, rollDeg = 0.0)
        val projected =
            ArSkyProjectionEngine.projectTarget(
                targetAzimuthDeg = 195.0,
                targetElevationDeg = 20.0,
                pose = pose,
                config = config,
            )
        assertTrue(projected.isInFront)
        assertTrue(projected.isVisibleInFrame)
        assertTrue("Expected xNorm > 0.6, was ${projected.xNorm}", projected.xNorm > 0.6)
        assertEquals(0.5, projected.yNorm, 0.03)
    }
}
