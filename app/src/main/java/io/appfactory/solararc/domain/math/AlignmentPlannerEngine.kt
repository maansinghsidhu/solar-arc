package io.appfactory.solararc.domain.math

import androidx.annotation.StringRes
import io.appfactory.solararc.R
import io.appfactory.solararc.domain.model.GeoCoordinate
import io.appfactory.solararc.domain.model.SolarDaySummary
import io.appfactory.solararc.domain.model.SolarEventType
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private const val COARSE_STEP_MINUTES = 10L
private const val REFINE_MINUTES = 1L

@Serializable
enum class CelestialBody {
    SUN,
    MOON,
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            SUN -> R.string.body_sun
            MOON -> R.string.body_moon
        }
}

@Serializable
enum class CelestialBodyFilter {
    SUN,
    MOON,
    BOTH,
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            SUN -> R.string.body_sun
            MOON -> R.string.body_moon
            BOTH -> R.string.body_both
        }
}

data class AlignmentQuery(
    val coordinate: GeoCoordinate,
    val zoneId: ZoneId,
    val targetAzimuthDeg: Double,
    val azimuthToleranceDeg: Double = 2.0,
    val minElevationDeg: Double = 0.0,
    val maxElevationDeg: Double = 10.0,
    val bodyFilter: CelestialBodyFilter = CelestialBodyFilter.SUN,
    val startDate: LocalDate,
    val daysToSearch: Int = 90,
    val minMoonIlluminationPercent: Int = 0,
)

data class AlignmentMatch(
    val date: LocalDate,
    val exactTime: ZonedDateTime,
    val windowStart: ZonedDateTime,
    val windowEnd: ZonedDateTime,
    val body: CelestialBody,
    val azimuthDeg: Double,
    val elevationDeg: Double,
    val azimuthErrorDeg: Double,
    val moonIlluminationPercent: Int?,
)

private data class BodySample(val azimuthDeg: Double, val elevationDeg: Double, val moonIllum: Int?)

private data class IcsEventSpec(
    val uid: String,
    val dtStamp: String,
    val dtStart: String,
    val dtEnd: String,
    val summary: String,
    val description: String,
    val location: String,
    val coordinate: GeoCoordinate,
    val reminderMinutes: Int,
)

object AlignmentPlannerEngine {
    fun findAlignments(query: AlignmentQuery): List<AlignmentMatch> {
        val safeDays = query.daysToSearch.coerceIn(1, 366)
        val matches = mutableListOf<AlignmentMatch>()
        for (offset in 0 until safeDays) {
            val date = query.startDate.plusDays(offset.toLong())
            if (query.bodyFilter != CelestialBodyFilter.MOON) {
                scanBodyForDate(date, query, CelestialBody.SUN)?.let { matches.add(it) }
            }
            if (query.bodyFilter != CelestialBodyFilter.SUN) {
                scanBodyForDate(date, query, CelestialBody.MOON)?.let { matches.add(it) }
            }
        }
        return matches.sortedBy { it.exactTime }
    }
}

private fun scanBodyForDate(date: LocalDate, query: AlignmentQuery, body: CelestialBody): AlignmentMatch? {
    val dayStart = date.atStartOfDay(query.zoneId)
    val dayEnd = date.plusDays(1).atStartOfDay(query.zoneId)
    val candidates = collectCoarseCandidates(dayStart, dayEnd, query, body)
    return if (candidates.isEmpty()) {
        null
    } else {
        val scanFrom = laterTime(candidates.first().minusMinutes(COARSE_STEP_MINUTES), dayStart)
        val scanUntil = earlierTime(candidates.last().plusMinutes(COARSE_STEP_MINUTES), dayEnd)
        refineBestMatch(date, scanFrom, scanUntil, query, body)
    }
}

private fun collectCoarseCandidates(
    dayStart: ZonedDateTime,
    dayEnd: ZonedDateTime,
    query: AlignmentQuery,
    body: CelestialBody,
): List<ZonedDateTime> {
    val candidates = mutableListOf<ZonedDateTime>()
    var cursor = dayStart
    while (!cursor.isAfter(dayEnd)) {
        val sample = evaluateBody(cursor.toInstant(), query.coordinate, body)
        val err = abs(MathUtils.shortestSignedAngleDiff(sample.azimuthDeg, query.targetAzimuthDeg))
        val nearElev = sample.elevationDeg in (query.minElevationDeg - 2.5)..(query.maxElevationDeg + 2.5)
        if (err <= query.azimuthToleranceDeg + 3.0 && nearElev) {
            candidates.add(cursor)
        }
        cursor = cursor.plusMinutes(COARSE_STEP_MINUTES)
    }
    return candidates
}

private fun refineBestMatch(
    date: LocalDate,
    scanFrom: ZonedDateTime,
    scanUntil: ZonedDateTime,
    query: AlignmentQuery,
    body: CelestialBody,
): AlignmentMatch? {
    var bestMatch: AlignmentMatch? = null
    var firstInWindow: ZonedDateTime? = null
    var lastInWindow: ZonedDateTime? = null
    var minuteCursor = scanFrom

    while (!minuteCursor.isAfter(scanUntil)) {
        val sample = evaluateBody(minuteCursor.toInstant(), query.coordinate, body)
        val err = abs(MathUtils.shortestSignedAngleDiff(sample.azimuthDeg, query.targetAzimuthDeg))
        if (matchesQuery(sample, err, query)) {
            if (firstInWindow == null) firstInWindow = minuteCursor
            lastInWindow = minuteCursor
            if (bestMatch == null || err < bestMatch.azimuthErrorDeg) {
                bestMatch =
                    AlignmentMatch(
                        date = date,
                        exactTime = minuteCursor,
                        windowStart = minuteCursor,
                        windowEnd = minuteCursor,
                        body = body,
                        azimuthDeg = sample.azimuthDeg,
                        elevationDeg = sample.elevationDeg,
                        azimuthErrorDeg = err,
                        moonIlluminationPercent = sample.moonIllum,
                    )
            }
        }
        minuteCursor = minuteCursor.plusMinutes(REFINE_MINUTES)
    }

    return bestMatch?.copy(
        windowStart = firstInWindow ?: bestMatch.exactTime,
        windowEnd = lastInWindow ?: bestMatch.exactTime,
    )
}

private fun matchesQuery(sample: BodySample, azimuthErrorDeg: Double, query: AlignmentQuery): Boolean {
    val moonOk = sample.moonIllum == null || sample.moonIllum >= query.minMoonIlluminationPercent
    val inElevRange = sample.elevationDeg in query.minElevationDeg..query.maxElevationDeg
    return azimuthErrorDeg <= query.azimuthToleranceDeg && inElevRange && moonOk
}

private fun evaluateBody(instant: Instant, coordinate: GeoCoordinate, body: CelestialBody): BodySample = when (body) {
    CelestialBody.SUN -> {
        val pos = SolarEphemerisEngine.calculatePosition(instant, coordinate)
        BodySample(pos.azimuthDeg, pos.elevationDeg, null)
    }
    CelestialBody.MOON -> {
        val pos = LunarEphemerisEngine.calculatePosition(instant, coordinate)
        BodySample(pos.azimuthDeg, pos.elevationDeg, pos.illuminationPercent)
    }
}

private fun laterTime(a: ZonedDateTime, b: ZonedDateTime): ZonedDateTime = if (a.isBefore(b)) b else a

private fun earlierTime(a: ZonedDateTime, b: ZonedDateTime): ZonedDateTime = if (a.isAfter(b)) b else a

object IcsExporter {
    private val utcFormat = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)

    fun exportAlignmentMatches(
        title: String,
        locationName: String,
        coordinate: GeoCoordinate,
        matches: List<AlignmentMatch>,
        reminderMinutesBefore: Int = 30,
    ): String {
        val sb = StringBuilder()
        appendCalendarHeader(sb, title)
        val stamp = utcFormat.format(Instant.now())

        matches.forEachIndexed { idx, match ->
            val start = match.windowStart
            val end = if (match.windowEnd.isAfter(start)) match.windowEnd else start.plusMinutes(10)
            val azInt = match.azimuthDeg.toInt()
            val elInt = match.elevationDeg.toInt()
            val summary = "$title (${match.body.name}: $azInt° az, $elInt° el)"
            val desc = buildEventDescription(match)
            appendEvent(
                sb = sb,
                spec =
                IcsEventSpec(
                    uid = "solararc-align-${match.date}-${match.body.name}-$idx@appfactory.io",
                    dtStamp = stamp,
                    dtStart = utcFormat.format(start.toInstant()),
                    dtEnd = utcFormat.format(end.toInstant()),
                    summary = summary,
                    description = desc,
                    location = locationName,
                    coordinate = coordinate,
                    reminderMinutes = reminderMinutesBefore,
                ),
            )
        }
        sb.append("END:VCALENDAR\r\n")
        return sb.toString()
    }
}

private fun buildEventDescription(match: AlignmentMatch): String = buildString {
    append("SolarArc Shoot Alignment\\n")
    append("Body: ${match.body.name}\\n")
    val azStr = "%.1f".format(Locale.US, match.azimuthDeg)
    val elStr = "%.1f".format(Locale.US, match.elevationDeg)
    append("Azimuth: $azStr° | Elevation: $elStr°")
    match.moonIlluminationPercent?.let { append("\\nMoon Illumination: $it%") }
}

private fun appendCalendarHeader(sb: StringBuilder, calName: String) {
    sb.append("BEGIN:VCALENDAR\r\n")
    sb.append("VERSION:2.0\r\n")
    sb.append("PRODID:-//App Factory//SolarArc//EN\r\n")
    sb.append("CALSCALE:GREGORIAN\r\n")
    sb.append("X-WR-CALNAME:${escapeIcsText(calName)}\r\n")
}

private fun appendEvent(sb: StringBuilder, spec: IcsEventSpec) {
    sb.append("BEGIN:VEVENT\r\n")
    sb.append("UID:${spec.uid}\r\n")
    sb.append("DTSTAMP:${spec.dtStamp}\r\n")
    sb.append("DTSTART:${spec.dtStart}\r\n")
    sb.append("DTEND:${spec.dtEnd}\r\n")
    sb.append("SUMMARY:${escapeIcsText(spec.summary)}\r\n")
    sb.append("DESCRIPTION:${spec.description}\r\n")
    sb.append("LOCATION:${escapeIcsText(spec.location)}\r\n")
    sb.append("GEO:${spec.coordinate.latitudeDeg};${spec.coordinate.longitudeDeg}\r\n")
    if (spec.reminderMinutes > 0) {
        sb.append("BEGIN:VALARM\r\n")
        sb.append("TRIGGER:-PT${spec.reminderMinutes}M\r\n")
        sb.append("ACTION:DISPLAY\r\n")
        sb.append("DESCRIPTION:${escapeIcsText(spec.summary)}\r\n")
        sb.append("END:VALARM\r\n")
    }
    sb.append("END:VEVENT\r\n")
}

private fun escapeIcsText(text: String): String =
    text.replace("\\", "\\\\").replace(",", "\\,").replace(";", "\\;").replace("\n", "\\n")

object AlertTriggerCalculator {
    private val solarEventExtractors: Map<SolarEventType, (SolarDaySummary) -> ZonedDateTime?> = mapOf(
        SolarEventType.ASTRONOMICAL_DAWN to { it.astronomicalDawn },
        SolarEventType.NAUTICAL_DAWN to { it.nauticalDawn },
        SolarEventType.CIVIL_DAWN to { it.civilDawn },
        SolarEventType.BLUE_HOUR_MORNING_START to { it.blueHourMorning?.start },
        SolarEventType.GOLDEN_HOUR_MORNING_START to { it.goldenHourMorning?.start },
        SolarEventType.SUNRISE to { it.sunrise },
        SolarEventType.GOLDEN_HOUR_MORNING_END to { it.goldenHourMorning?.end },
        SolarEventType.SOLAR_NOON to { it.solarNoon },
        SolarEventType.GOLDEN_HOUR_EVENING_START to { it.goldenHourEvening?.start },
        SolarEventType.SUNSET to { it.sunset },
        SolarEventType.BLUE_HOUR_EVENING_START to { it.blueHourEvening?.start },
        SolarEventType.CIVIL_DUSK to { it.civilDusk },
        SolarEventType.NAUTICAL_DUSK to { it.nauticalDusk },
        SolarEventType.ASTRONOMICAL_DUSK to { it.astronomicalDusk },
    )

    fun nextTriggerTime(
        eventType: SolarEventType,
        leadMinutes: Int,
        coordinate: GeoCoordinate,
        zoneId: ZoneId,
        now: ZonedDateTime,
    ): ZonedDateTime? {
        val safeLead = leadMinutes.coerceIn(0, 180).toLong()
        var found: ZonedDateTime? = null
        for (dayOffset in 0..3L) {
            val date = now.toLocalDate().plusDays(dayOffset)
            val eventTime = resolveEventTime(eventType, date, coordinate, zoneId)
            val fireAt = eventTime?.minusMinutes(safeLead)
            if (fireAt != null && fireAt.isAfter(now)) {
                found = fireAt
                break
            }
        }
        return found
    }

    private fun resolveEventTime(
        eventType: SolarEventType,
        date: LocalDate,
        coordinate: GeoCoordinate,
        zoneId: ZoneId,
    ): ZonedDateTime? {
        val isLunar = eventType == SolarEventType.MOONRISE || eventType == SolarEventType.MOONSET
        return if (isLunar) {
            val lunar = LunarEphemerisEngine.calculateDay(date, coordinate, zoneId)
            if (eventType == SolarEventType.MOONRISE) lunar.moonrise else lunar.moonset
        } else {
            val solar = SolarEphemerisEngine.calculateDay(date, coordinate, zoneId)
            solarEventExtractors[eventType]?.invoke(solar)
        }
    }
}
