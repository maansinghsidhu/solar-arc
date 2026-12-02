package io.appfactory.solararc.ui.components

import io.appfactory.solararc.domain.math.CompassMath
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val time24Formatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    private val time12Formatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    private val dateHeaderFormatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.US)
    private val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)

    fun formatTime(time: ZonedDateTime?, use24Hour: Boolean): String = if (time == null) {
        "--:--"
    } else {
        val fmt = if (use24Hour) time24Formatter else time12Formatter
        fmt.format(time)
    }

    fun formatMinuteOfDay(minuteOfDay: Int, use24Hour: Boolean): String {
        val clamped = minuteOfDay.coerceIn(0, 1439)
        val h = clamped / 60
        val m = clamped % 60
        return if (use24Hour) {
            "%02d:%02d".format(Locale.US, h, m)
        } else {
            val amPm = if (h < 12) "AM" else "PM"
            val hour12 = when {
                h == 0 -> 12
                h > 12 -> h - 12
                else -> h
            }
            "%d:%02d %s".format(Locale.US, hour12, m, amPm)
        }
    }

    fun formatDate(date: java.time.LocalDate): String = dateHeaderFormatter.format(date)

    fun formatShortDate(date: java.time.LocalDate): String = shortDateFormatter.format(date)

    fun formatAzimuth(azimuthDeg: Double): String {
        val dir = CompassMath.cardinalDirectionLabel(azimuthDeg)
        return "%.1f° %s".format(Locale.US, azimuthDeg, dir)
    }

    fun formatElevation(elevationDeg: Double): String {
        val sign = if (elevationDeg >= 0.0) "+" else ""
        return "%s%.1f°".format(Locale.US, sign, elevationDeg)
    }

    fun formatLength(meters: Double?, useMetric: Boolean): String = if (meters == null) {
        "—"
    } else if (useMetric) {
        "%.2f m".format(Locale.US, meters)
    } else {
        "%.2f ft".format(Locale.US, meters * 3.28084)
    }

    fun formatCoordinatePair(latDeg: Double, lonDeg: Double): String {
        val latDir = if (latDeg >= 0.0) "N" else "S"
        val lonDir = if (lonDeg >= 0.0) "E" else "W"
        return "%.3f°%s · %.3f°%s".format(Locale.US, abs(latDeg), latDir, abs(lonDeg), lonDir)
    }

    fun formatCountdown(seconds: Long): String {
        if (seconds in 1..59) return "< 1m"
        val mins = (seconds / 60L).coerceAtLeast(0L)
        val hrs = mins / 60L
        val rem = mins % 60L
        return if (hrs > 0) "${hrs}h ${rem}m" else "${rem}m"
    }

    fun formatDurationMinutes(minutes: Long): String {
        val hrs = minutes / 60L
        val rem = minutes % 60L
        return "${hrs}h ${rem}m"
    }
}
