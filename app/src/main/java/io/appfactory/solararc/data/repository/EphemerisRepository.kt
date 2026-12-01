package io.appfactory.solararc.data.repository

import io.appfactory.solararc.data.model.SavedLocation
import io.appfactory.solararc.domain.math.AlignmentMatch
import io.appfactory.solararc.domain.math.AlignmentPlannerEngine
import io.appfactory.solararc.domain.math.AlignmentQuery
import io.appfactory.solararc.domain.math.LunarEphemerisEngine
import io.appfactory.solararc.domain.math.SeasonalShadowComparison
import io.appfactory.solararc.domain.math.ShadowAndPanelCalculator
import io.appfactory.solararc.domain.math.ShadowResult
import io.appfactory.solararc.domain.math.SolarEphemerisEngine
import io.appfactory.solararc.domain.math.SolarPanelRecommendation
import io.appfactory.solararc.domain.model.LunarDaySummary
import io.appfactory.solararc.domain.model.LunarPosition
import io.appfactory.solararc.domain.model.SolarDaySummary
import io.appfactory.solararc.domain.model.SolarPosition
import io.appfactory.solararc.domain.model.UpcomingSolarEvent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime

data class EphemerisSnapshot(
    val location: SavedLocation,
    val selectedDate: LocalDate,
    val solarDay: SolarDaySummary,
    val lunarDay: LunarDaySummary,
    val activeSolarPosition: SolarPosition,
    val activeLunarPosition: LunarPosition,
    val nextPhotographicEvent: UpcomingSolarEvent?,
)

class EphemerisRepository(private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default) {
    suspend fun loadDaySnapshot(
        location: SavedLocation,
        date: LocalDate,
        activeInstant: Instant,
        now: ZonedDateTime = ZonedDateTime.now(location.resolveZoneId()),
    ): EphemerisSnapshot = withContext(computeDispatcher) {
        val coord = location.toGeoCoordinate()
        val zone = location.resolveZoneId()
        val solarDay = SolarEphemerisEngine.calculateDay(date, coord, zone)
        val lunarDay = LunarEphemerisEngine.calculateDay(date, coord, zone)
        val solarPos = SolarEphemerisEngine.calculatePosition(activeInstant, coord)
        val lunarPos = LunarEphemerisEngine.calculatePosition(activeInstant, coord)
        val upcoming = SolarEphemerisEngine.nextPhotographicWindow(now.withZoneSameInstant(zone), coord)

        EphemerisSnapshot(
            location = location,
            selectedDate = date,
            solarDay = solarDay,
            lunarDay = lunarDay,
            activeSolarPosition = solarPos,
            activeLunarPosition = lunarPos,
            nextPhotographicEvent = upcoming,
        )
    }

    suspend fun calculateShadowSnapshot(
        objectHeightMeters: Double,
        location: SavedLocation,
        date: LocalDate,
        instant: Instant,
    ): Triple<ShadowResult, List<SeasonalShadowComparison>, SolarPanelRecommendation> = withContext(computeDispatcher) {
        val coord = location.toGeoCoordinate()
        val zone = location.resolveZoneId()
        val sunPos = SolarEphemerisEngine.calculatePosition(instant, coord)
        val shadow = ShadowAndPanelCalculator.calculateShadow(
            objectHeightMeters = objectHeightMeters,
            sunElevationDeg = sunPos.elevationDeg,
            sunAzimuthDeg = sunPos.azimuthDeg,
        )
        val seasons = ShadowAndPanelCalculator.compareSeasons(objectHeightMeters, coord, date, zone)
        val panel = ShadowAndPanelCalculator.optimizePanel(coord, date, zone)
        Triple(shadow, seasons, panel)
    }

    suspend fun searchAlignments(query: AlignmentQuery): List<AlignmentMatch> = withContext(computeDispatcher) {
        AlignmentPlannerEngine.findAlignments(query)
    }
}
