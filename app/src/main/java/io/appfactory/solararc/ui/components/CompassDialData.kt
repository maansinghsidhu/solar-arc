package io.appfactory.solararc.ui.components

import io.appfactory.solararc.domain.model.SolarPathPoint

data class CompassDialData(
    val trueHeadingDeg: Double,
    val sunAzimuthDeg: Double,
    val sunElevationDeg: Double,
    val moonAzimuthDeg: Double,
    val moonElevationDeg: Double,
    val sunriseAzimuthDeg: Double?,
    val sunsetAzimuthDeg: Double?,
    val solarPath: List<SolarPathPoint>,
    val pitchDeg: Double,
    val rollDeg: Double,
)
