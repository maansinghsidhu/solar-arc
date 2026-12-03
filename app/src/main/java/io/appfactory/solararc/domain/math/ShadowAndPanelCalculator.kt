package io.appfactory.solararc.domain.math

import androidx.annotation.StringRes
import io.appfactory.solararc.R
import io.appfactory.solararc.domain.model.GeoCoordinate
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tan

data class ShadowResult(
    val objectHeightMeters: Double,
    val sunElevationDeg: Double,
    val sunAzimuthDeg: Double,
    val shadowLengthMeters: Double?,
    val shadowBearingDeg: Double,
    val shadowTipEastMeters: Double?,
    val shadowTipNorthMeters: Double?,
    val ratioToHeight: Double?,
    val isSunAboveHorizon: Boolean,
    val isGrazingHorizon: Boolean,
)

enum class SeasonReference {
    SELECTED_DATE,
    MARCH_EQUINOX,
    JUNE_SOLSTICE,
    DECEMBER_SOLSTICE,
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            SELECTED_DATE -> R.string.season_selected_date
            MARCH_EQUINOX -> R.string.season_march_equinox
            JUNE_SOLSTICE -> R.string.season_june_solstice
            DECEMBER_SOLSTICE -> R.string.season_december_solstice
        }
}

data class SeasonalShadowComparison(
    val seasonLabel: String,
    val date: LocalDate,
    val solarNoonElevationDeg: Double,
    val solarNoonShadowMeters: Double?,
    val morningShadowMeters: Double?,
    val afternoonShadowMeters: Double?,
    val seasonType: SeasonReference = SeasonReference.SELECTED_DATE,
)

data class SolarPanelRecommendation(
    val latitudeDeg: Double,
    val optimalAnnualTiltDeg: Double,
    val optimalSummerTiltDeg: Double,
    val optimalWinterTiltDeg: Double,
    val optimalTodayNoonTiltDeg: Double,
    val recommendedAzimuthDeg: Double,
    val cardinalDirectionLabel: String,
    val estimatedDailyClearSkyKwhPerSqM: Double,
    val annualPeakFactorPercent: Int,
)

object ShadowAndPanelCalculator {
    private const val MIN_ELEVATION_FOR_SHADOW_DEG = 0.5

    fun calculateShadow(objectHeightMeters: Double, sunElevationDeg: Double, sunAzimuthDeg: Double): ShadowResult {
        val safeHeight = objectHeightMeters.coerceAtLeast(0.0)
        val shadowBearing = MathUtils.normalizeDegrees(sunAzimuthDeg + 180.0)
        return if (sunElevationDeg <= 0.0) {
            ShadowResult(
                objectHeightMeters = safeHeight,
                sunElevationDeg = sunElevationDeg,
                sunAzimuthDeg = sunAzimuthDeg,
                shadowLengthMeters = null,
                shadowBearingDeg = shadowBearing,
                shadowTipEastMeters = null,
                shadowTipNorthMeters = null,
                ratioToHeight = null,
                isSunAboveHorizon = false,
                isGrazingHorizon = false,
            )
        } else {
            val effectiveElev = sunElevationDeg.coerceAtLeast(MIN_ELEVATION_FOR_SHADOW_DEG)
            val isGrazing = sunElevationDeg < MIN_ELEVATION_FOR_SHADOW_DEG
            val tanElev = tan(MathUtils.degToRad(effectiveElev))
            val length = safeHeight / tanElev
            val bearingRad = MathUtils.degToRad(shadowBearing)
            ShadowResult(
                objectHeightMeters = safeHeight,
                sunElevationDeg = sunElevationDeg,
                sunAzimuthDeg = sunAzimuthDeg,
                shadowLengthMeters = length,
                shadowBearingDeg = shadowBearing,
                shadowTipEastMeters = length * sin(bearingRad),
                shadowTipNorthMeters = length * cos(bearingRad),
                ratioToHeight = length / safeHeight.coerceAtLeast(1e-6),
                isSunAboveHorizon = true,
                isGrazingHorizon = isGrazing,
            )
        }
    }

    fun compareSeasons(
        objectHeightMeters: Double,
        coordinate: GeoCoordinate,
        referenceDate: LocalDate,
        zoneId: ZoneId,
    ): List<SeasonalShadowComparison> {
        val year = referenceDate.year
        val dates = listOf(
            Triple(SeasonReference.SELECTED_DATE, "Selected Date", referenceDate),
            Triple(SeasonReference.MARCH_EQUINOX, "March Equinox", LocalDate.of(year, 3, 20)),
            Triple(SeasonReference.JUNE_SOLSTICE, "June Solstice", LocalDate.of(year, 6, 21)),
            Triple(SeasonReference.DECEMBER_SOLSTICE, "December Solstice", LocalDate.of(year, 12, 21)),
        )
        return dates.map { (seasonType, label, date) ->
            val summary = SolarEphemerisEngine.calculateDay(date, coordinate, zoneId)
            val noonShadow =
                calculateShadow(
                    objectHeightMeters,
                    summary.solarNoonElevationDeg,
                    summary.solarNoonAzimuthDeg,
                )
            val nineAm = ZonedDateTime.of(date.year, date.monthValue, date.dayOfMonth, 9, 0, 0, 0, zoneId)
            val threePm = ZonedDateTime.of(date.year, date.monthValue, date.dayOfMonth, 15, 0, 0, 0, zoneId)
            val pos9 = SolarEphemerisEngine.calculatePosition(nineAm.toInstant(), coordinate)
            val pos15 = SolarEphemerisEngine.calculatePosition(threePm.toInstant(), coordinate)
            val morningLen = calculateShadow(objectHeightMeters, pos9.elevationDeg, pos9.azimuthDeg).shadowLengthMeters
            val afternoonLen =
                calculateShadow(objectHeightMeters, pos15.elevationDeg, pos15.azimuthDeg).shadowLengthMeters

            SeasonalShadowComparison(
                seasonLabel = label,
                date = date,
                solarNoonElevationDeg = summary.solarNoonElevationDeg,
                solarNoonShadowMeters = noonShadow.shadowLengthMeters,
                morningShadowMeters = morningLen,
                afternoonShadowMeters = afternoonLen,
                seasonType = seasonType,
            )
        }
    }

    fun optimizePanel(coordinate: GeoCoordinate, date: LocalDate, zoneId: ZoneId): SolarPanelRecommendation {
        val absLat = abs(coordinate.latitudeDeg)
        val recommendedAzimuth = if (coordinate.latitudeDeg >= 0.0) 180.0 else 0.0
        val directionLabel = if (coordinate.latitudeDeg >= 0.0) "Due South (180°)" else "Due North (0°)"
        val sampleDays = listOf(
            LocalDate.of(date.year, 1, 15),
            LocalDate.of(date.year, 3, 20),
            LocalDate.of(date.year, 5, 15),
            LocalDate.of(date.year, 6, 21),
            LocalDate.of(date.year, 8, 15),
            LocalDate.of(date.year, 9, 22),
            LocalDate.of(date.year, 11, 15),
            LocalDate.of(date.year, 12, 21),
        )
        val optimalAnnual = optimizeTiltAcrossSampleDays(coordinate, zoneId, recommendedAzimuth, sampleDays)
        val isNorth = coordinate.latitudeDeg >= 0.0
        val summerDate = LocalDate.of(date.year, if (isNorth) 6 else 12, 21)
        val winterDate = LocalDate.of(date.year, if (isNorth) 12 else 6, 21)
        val optimalSummer = (absLat - 15.0).coerceIn(5.0, 75.0)
        val optimalWinter = (absLat + 15.0).coerceIn(10.0, 82.0)

        val todaySummary = SolarEphemerisEngine.calculateDay(date, coordinate, zoneId)
        val todayNoonTilt = (90.0 - todaySummary.solarNoonElevationDeg).coerceIn(0.0, 85.0)
        val dailyKwh = estimateClearSkyYieldKwh(date, coordinate, zoneId, optimalAnnual, recommendedAzimuth)
        val peakFactor = ((dailyKwh / 8.5) * 100.0).toInt().coerceIn(5, 100)

        val adjustedSummer = minOf(optimalSummer, summerDateTilt(coordinate, zoneId, recommendedAzimuth, summerDate))
        val adjustedWinter = maxOf(optimalWinter, summerDateTilt(coordinate, zoneId, recommendedAzimuth, winterDate))

        return SolarPanelRecommendation(
            latitudeDeg = coordinate.latitudeDeg,
            optimalAnnualTiltDeg = optimalAnnual,
            optimalSummerTiltDeg = adjustedSummer,
            optimalWinterTiltDeg = adjustedWinter,
            optimalTodayNoonTiltDeg = todayNoonTilt,
            recommendedAzimuthDeg = recommendedAzimuth,
            cardinalDirectionLabel = directionLabel,
            estimatedDailyClearSkyKwhPerSqM = dailyKwh,
            annualPeakFactorPercent = peakFactor,
        )
    }

    private fun summerDateTilt(
        coordinate: GeoCoordinate,
        zoneId: ZoneId,
        azimuthDeg: Double,
        date: LocalDate,
    ): Double = optimizeTiltAcrossSampleDays(coordinate, zoneId, azimuthDeg, listOf(date))

    private fun optimizeTiltAcrossSampleDays(
        coordinate: GeoCoordinate,
        zoneId: ZoneId,
        azimuthDeg: Double,
        days: List<LocalDate>,
    ): Double {
        var bestTilt = abs(coordinate.latitudeDeg).coerceIn(5.0, 75.0)
        var bestYield = -1.0
        for (tilt in 0..85 step 1) {
            var total = 0.0
            for (day in days) {
                total += estimateClearSkyYieldKwh(day, coordinate, zoneId, tilt.toDouble(), azimuthDeg)
            }
            if (total > bestYield) {
                bestYield = total
                bestTilt = tilt.toDouble()
            }
        }
        return bestTilt
    }

    private fun estimateClearSkyYieldKwh(
        date: LocalDate,
        coordinate: GeoCoordinate,
        zoneId: ZoneId,
        panelTiltDeg: Double,
        panelAzimuthDeg: Double,
    ): Double {
        val dayStart = date.atStartOfDay(zoneId)
        val tiltRad = MathUtils.degToRad(panelTiltDeg)
        val pAzRad = MathUtils.degToRad(panelAzimuthDeg)
        var kwh = 0.0

        for (hour in 0..23) {
            val t = dayStart.plusHours(hour.toLong()).plusMinutes(30)
            val pos = SolarEphemerisEngine.calculatePosition(t.toInstant(), coordinate)
            if (pos.trueElevationDeg > 1.0) {
                val elRad = MathUtils.degToRad(pos.trueElevationDeg)
                val azRad = MathUtils.degToRad(pos.azimuthDeg)
                val cosIncidence =
                    sin(elRad) * cos(tiltRad) +
                        cos(elRad) * sin(tiltRad) * cos(azRad - pAzRad)
                if (cosIncidence > 0.0) {
                    val airMass = 1.0 / sin(elRad).coerceAtLeast(0.05)
                    val directIrradianceKw = 1.1 * exp(-0.14 * airMass)
                    kwh += directIrradianceKw * cosIncidence
                }
            }
        }
        return kwh
    }
}
