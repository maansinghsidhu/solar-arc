package io.appfactory.solararc.domain.model

import androidx.annotation.StringRes
import io.appfactory.solararc.R
import kotlinx.serialization.Serializable
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

@Serializable
data class GeoCoordinate(val latitudeDeg: Double, val longitudeDeg: Double, val elevationMeters: Double = 0.0) {
    init {
        require(latitudeDeg in -90.0..90.0) { "Latitude must be in [-90, 90]: $latitudeDeg" }
        require(longitudeDeg in -180.0..180.0) { "Longitude must be in [-180, 180]: $longitudeDeg" }
    }
}

enum class PhotographicPhase(val displayLabel: String) {
    NIGHT("Night"),
    ASTRONOMICAL_TWILIGHT("Astronomical Twilight"),
    NAUTICAL_TWILIGHT("Nautical Twilight"),
    BLUE_HOUR("Blue Hour"),
    GOLDEN_HOUR("Golden Hour"),
    DAYLIGHT("Daylight"),
    ;

    @get:StringRes
    val displayLabelRes: Int
        get() = when (this) {
            NIGHT -> R.string.phase_night
            ASTRONOMICAL_TWILIGHT -> R.string.phase_astronomical_twilight
            NAUTICAL_TWILIGHT -> R.string.phase_nautical_twilight
            BLUE_HOUR -> R.string.phase_blue_hour
            GOLDEN_HOUR -> R.string.phase_golden_hour
            DAYLIGHT -> R.string.phase_daylight
        }
}

@Serializable
enum class SolarEventType(val label: String) {
    ASTRONOMICAL_DAWN("Astronomical Dawn"),
    NAUTICAL_DAWN("Nautical Dawn"),
    CIVIL_DAWN("Civil Dawn"),
    BLUE_HOUR_MORNING_START("Morning Blue Hour"),
    GOLDEN_HOUR_MORNING_START("Morning Golden Hour"),
    SUNRISE("Sunrise"),
    GOLDEN_HOUR_MORNING_END("Golden Hour Ends"),
    SOLAR_NOON("Solar Noon"),
    GOLDEN_HOUR_EVENING_START("Evening Golden Hour"),
    SUNSET("Sunset"),
    BLUE_HOUR_EVENING_START("Evening Blue Hour"),
    CIVIL_DUSK("Civil Dusk"),
    NAUTICAL_DUSK("Nautical Dusk"),
    ASTRONOMICAL_DUSK("Astronomical Dusk"),
    MOONRISE("Moonrise"),
    MOONSET("Moonset"),
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            ASTRONOMICAL_DAWN -> R.string.event_astronomical_dawn
            NAUTICAL_DAWN -> R.string.event_nautical_dawn
            CIVIL_DAWN -> R.string.event_civil_dawn
            BLUE_HOUR_MORNING_START -> R.string.event_blue_hour_morning
            GOLDEN_HOUR_MORNING_START -> R.string.event_golden_hour_morning
            SUNRISE -> R.string.event_sunrise
            GOLDEN_HOUR_MORNING_END -> R.string.event_golden_hour_morning_end
            SOLAR_NOON -> R.string.event_solar_noon
            GOLDEN_HOUR_EVENING_START -> R.string.event_golden_hour_evening
            SUNSET -> R.string.event_sunset
            BLUE_HOUR_EVENING_START -> R.string.event_blue_hour_evening
            CIVIL_DUSK -> R.string.event_civil_dusk
            NAUTICAL_DUSK -> R.string.event_nautical_dusk
            ASTRONOMICAL_DUSK -> R.string.event_astronomical_dusk
            MOONRISE -> R.string.event_moonrise
            MOONSET -> R.string.event_moonset
        }

    @get:StringRes
    val shortChipLabelRes: Int
        get() = when (this) {
            GOLDEN_HOUR_EVENING_START -> R.string.event_chip_golden_evening
            GOLDEN_HOUR_MORNING_START -> R.string.event_chip_golden_morning
            BLUE_HOUR_EVENING_START -> R.string.event_chip_blue_evening
            else -> labelRes
        }
}

data class SolarPosition(
    val instant: Instant,
    val azimuthDeg: Double,
    val elevationDeg: Double,
    val trueElevationDeg: Double,
    val declinationDeg: Double,
    val equationOfTimeMinutes: Double,
    val hourAngleDeg: Double,
    val solarDistanceAu: Double,
) {
    val isAboveHorizon: Boolean get() = trueElevationDeg >= -0.833
}

data class TimeWindow(val start: ZonedDateTime, val end: ZonedDateTime) {
    val durationMinutes: Long get() = Duration.between(start, end).toMinutes().coerceAtLeast(0L)
}

data class SolarPathPoint(
    val time: ZonedDateTime,
    val azimuthDeg: Double,
    val elevationDeg: Double,
    val phase: PhotographicPhase,
)

data class UpcomingSolarEvent(
    val eventType: SolarEventType,
    val time: ZonedDateTime,
    val label: String,
    val countdownSeconds: Long,
)

data class SolarDaySummary(
    val date: LocalDate,
    val zoneId: ZoneId,
    val coordinate: GeoCoordinate,
    val astronomicalDawn: ZonedDateTime?,
    val nauticalDawn: ZonedDateTime?,
    val civilDawn: ZonedDateTime?,
    val blueHourMorning: TimeWindow?,
    val goldenHourMorning: TimeWindow?,
    val sunrise: ZonedDateTime?,
    val sunriseAzimuthDeg: Double?,
    val solarNoon: ZonedDateTime,
    val solarNoonElevationDeg: Double,
    val solarNoonAzimuthDeg: Double,
    val solarMidnight: ZonedDateTime,
    val solarMidnightElevationDeg: Double,
    val sunset: ZonedDateTime?,
    val sunsetAzimuthDeg: Double?,
    val goldenHourEvening: TimeWindow?,
    val blueHourEvening: TimeWindow?,
    val civilDusk: ZonedDateTime?,
    val nauticalDusk: ZonedDateTime?,
    val astronomicalDusk: ZonedDateTime?,
    val dayLengthMinutes: Long,
    val isPolarDay: Boolean,
    val isPolarNight: Boolean,
    val hourlyPath: List<SolarPathPoint>,
)

enum class LunarPhaseType(val displayLabel: String) {
    NEW_MOON("New Moon"),
    WAXING_CRESCENT("Waxing Crescent"),
    FIRST_QUARTER("First Quarter"),
    WAXING_GIBBOUS("Waxing Gibbous"),
    FULL_MOON("Full Moon"),
    WANING_GIBBOUS("Waning Gibbous"),
    LAST_QUARTER("Last Quarter"),
    WANING_CRESCENT("Waning Crescent"),
    ;

    @get:StringRes
    val displayLabelRes: Int
        get() = when (this) {
            NEW_MOON -> R.string.lunar_new_moon
            WAXING_CRESCENT -> R.string.lunar_waxing_crescent
            FIRST_QUARTER -> R.string.lunar_first_quarter
            WAXING_GIBBOUS -> R.string.lunar_waxing_gibbous
            FULL_MOON -> R.string.lunar_full_moon
            WANING_GIBBOUS -> R.string.lunar_waning_gibbous
            LAST_QUARTER -> R.string.lunar_last_quarter
            WANING_CRESCENT -> R.string.lunar_waning_crescent
        }
}

data class LunarPosition(
    val instant: Instant,
    val azimuthDeg: Double,
    val elevationDeg: Double,
    val trueElevationDeg: Double,
    val declinationDeg: Double,
    val rightAscensionDeg: Double,
    val distanceKm: Double,
    val illuminationFraction: Double,
    val phaseAngleDeg: Double,
    val elongationDeg: Double,
    val lunarAgeDays: Double,
    val phaseType: LunarPhaseType,
    val isSupermoon: Boolean,
) {
    val isAboveHorizon: Boolean get() = elevationDeg >= 0.0
    val illuminationPercent: Int get() = (illuminationFraction * 100.0).toInt().coerceIn(0, 100)
}

data class LunarPathPoint(val time: ZonedDateTime, val azimuthDeg: Double, val elevationDeg: Double)

data class LunarDaySummary(
    val date: LocalDate,
    val zoneId: ZoneId,
    val coordinate: GeoCoordinate,
    val currentPosition: LunarPosition,
    val moonrise: ZonedDateTime?,
    val moonriseAzimuthDeg: Double?,
    val moonTransit: ZonedDateTime?,
    val moonTransitElevationDeg: Double?,
    val moonset: ZonedDateTime?,
    val moonsetAzimuthDeg: Double?,
    val hourlyPath: List<LunarPathPoint>,
)
