package io.appfactory.solararc.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.solararc.AppContainer
import io.appfactory.solararc.R
import io.appfactory.solararc.data.model.SavedLocation
import io.appfactory.solararc.data.model.UserPreferences
import io.appfactory.solararc.data.model.WorldCity
import io.appfactory.solararc.data.repository.EphemerisSnapshot
import io.appfactory.solararc.domain.math.CompassReading
import io.appfactory.solararc.domain.model.GeoCoordinate
import io.appfactory.solararc.platform.GpsLocationHelper
import io.appfactory.solararc.platform.ProFeature
import io.appfactory.solararc.platform.ProFeatureGate
import io.appfactory.solararc.platform.widget.SolarArcWidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

data class ObservatoryUiState(
    val snapshot: EphemerisSnapshot? = null,
    val selectedDate: LocalDate = LocalDate.now(),
    val scrubMinuteOfDay: Int = ZonedDateTime.now().let { it.hour * 60 + it.minute },
    val isLiveNow: Boolean = true,
    val locations: List<SavedLocation> = emptyList(),
    val citySearchQuery: String = "",
    val citySearchResults: List<WorldCity> = emptyList(),
    val compassReading: CompassReading? = null,
    val isCompassSimulated: Boolean = false,
    val arOverlayUnlocked: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val statusBanner: String? = null,
)

class ObservatoryViewModel(private val container: AppContainer, private val appContext: Context) : ViewModel() {
    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val scrubMinute = MutableStateFlow(currentMinuteOfDay())
    private val isLiveNow = MutableStateFlow(true)
    private val cityQuery = MutableStateFlow("")
    private val statusBanner = MutableStateFlow<String?>(null)
    private val snapshotState = MutableStateFlow<EphemerisSnapshot?>(null)

    private val coreSelection =
        combine(
            container.locationRepository.activeLocation,
            selectedDate,
            scrubMinute,
            isLiveNow,
        ) { activeLoc, date, minute, live ->
            SelectionArgs(activeLoc, date, minute, live)
        }

    private val citySearchFlow =
        cityQuery
            .map { q -> q to container.worldCityCatalog.search(q, limit = 25) }
            .distinctUntilChanged()

    val uiState: StateFlow<ObservatoryUiState> =
        combine(
            snapshotState,
            coreSelection,
            container.locationRepository.locations,
            combine(citySearchFlow, container.compassSensorDataSource.readings, container.entitlementRepository.tier) {
                    cityPair,
                    c,
                    t,
                ->
                Triple(cityPair, c, t)
            },
            combine(container.userPreferences.preferences, statusBanner) { prefs, banner -> prefs to banner },
        ) { snapshot, sel, locations, qct, pb ->
            val (cityPair, compass, tier) = qct
            val (query, cities) = cityPair
            val (prefs, banner) = pb
            val hasHardwareCompass = container.compassSensorDataSource.hasHardwareCompass
            val simActive = compass.isSimulated || prefs.simulatedCompassEnabled || !hasHardwareCompass
            val effectiveMinute =
                if (sel.live && sel.activeLocation != null) {
                    val nowZdt = ZonedDateTime.now(sel.activeLocation.resolveZoneId())
                    nowZdt.hour * 60 + nowZdt.minute
                } else {
                    sel.minute
                }
            ObservatoryUiState(
                snapshot = snapshot,
                selectedDate = sel.date,
                scrubMinuteOfDay = effectiveMinute,
                isLiveNow = sel.live,
                locations = locations,
                citySearchQuery = query,
                citySearchResults = cities,
                compassReading = compass,
                isCompassSimulated = simActive,
                arOverlayUnlocked = ProFeatureGate.isUnlocked(tier, ProFeature.AR_SKY_OVERLAY),
                preferences = prefs,
                statusBanner = banner,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ObservatoryUiState(),
        )

    init {
        viewModelScope.launch {
            container.userPreferences.preferences
                .map { it.simulatedCompassEnabled }
                .distinctUntilChanged()
                .collect { simEnabled ->
                    container.compassSensorDataSource.setSimulationMode(simEnabled)
                }
        }
        viewModelScope.launch {
            container.locationRepository.ensureSeeded()
            coreSelection.collect { sel ->
                val loc = sel.activeLocation
                if (loc != null) {
                    val zone = loc.resolveZoneId()
                    val minute =
                        if (sel.live) {
                            val nowZdt = ZonedDateTime.now(zone)
                            nowZdt.hour * 60 + nowZdt.minute
                        } else {
                            sel.minute
                        }
                    val instant = sel.date.atStartOfDay(zone).plusMinutes(minute.toLong()).toInstant()
                    snapshotState.value =
                        container.ephemerisRepository.loadDaySnapshot(
                            location = loc,
                            date = sel.date,
                            activeInstant = instant,
                        )
                    container.compassSensorDataSource.updateCoordinates(loc.latitudeDeg, loc.longitudeDeg)
                }
            }
        }
    }

    fun updateTimeline(date: LocalDate? = null, minuteOfDay: Int? = null, jumpToNow: Boolean = false) {
        if (jumpToNow) {
            val zone = snapshotState.value?.location?.resolveZoneId() ?: ZoneId.systemDefault()
            val now = ZonedDateTime.now(zone)
            selectedDate.value = now.toLocalDate()
            scrubMinute.value = now.hour * 60 + now.minute
            isLiveNow.value = true
        } else {
            date?.let {
                selectedDate.value = it
                isLiveNow.value = false
            }
            minuteOfDay?.let {
                scrubMinute.value = it.coerceIn(0, 1439)
                isLiveNow.value = false
            }
        }
    }

    fun updateCitySearch(query: String) {
        cityQuery.value = query
    }

    fun pinAndActivateCity(city: WorldCity) {
        viewModelScope.launch {
            container.locationRepository.pinWorldCity(city, makeActive = true)
            SolarArcWidgetUpdater.requestUpdate(appContext)
            statusBanner.value = appContext.getString(R.string.status_active_location_set, city.name)
        }
    }

    fun manageSavedLocation(locationId: String, delete: Boolean = false) {
        viewModelScope.launch {
            if (delete) {
                container.locationRepository.deleteLocation(locationId)
            } else {
                container.locationRepository.setActiveLocation(locationId)
            }
            SolarArcWidgetUpdater.requestUpdate(appContext)
        }
    }

    fun addCustomPin(name: String, latDeg: Double, lonDeg: Double, timezoneId: String) {
        viewModelScope.launch {
            val clampedLat = latDeg.coerceIn(-90.0, 90.0)
            val clampedLon = lonDeg.coerceIn(-180.0, 180.0)
            val resolvedTz =
                timezoneId.trim().ifBlank {
                    container.worldCityCatalog.findNearest(clampedLat, clampedLon, limit = 1)
                        .firstOrNull()
                        ?.timezoneId ?: ZoneId.systemDefault().id
                }
            container.locationRepository.addCustomLocation(
                name = name,
                coordinate = GeoCoordinate(clampedLat, clampedLon),
                timezoneId = resolvedTz,
                makeActive = true,
            )
            SolarArcWidgetUpdater.requestUpdate(appContext)
            statusBanner.value = appContext.getString(R.string.status_pinned_custom)
        }
    }

    fun reportLocationPermissionDenied() {
        statusBanner.value = appContext.getString(R.string.status_location_perm_denied)
    }

    fun captureDeviceGpsLocation() {
        viewModelScope.launch {
            val coord = GpsLocationHelper.readBestLastKnownLocation(appContext)
            if (coord == null) {
                statusBanner.value = appContext.getString(R.string.status_no_gps_fix)
            } else {
                val nearest = container.worldCityCatalog.findNearest(coord.latitudeDeg, coord.longitudeDeg, limit = 1)
                val tz = nearest.firstOrNull()?.timezoneId ?: ZoneId.systemDefault().id
                val nearestName =
                    nearest.firstOrNull()?.name ?: appContext.getString(R.string.gps_default_nearest_name)
                container.locationRepository.addCustomLocation(
                    name = appContext.getString(R.string.gps_location_name_fmt, nearestName),
                    coordinate = coord,
                    timezoneId = tz,
                    makeActive = true,
                )
                SolarArcWidgetUpdater.requestUpdate(appContext)
                statusBanner.value = appContext.getString(R.string.status_gps_updated)
            }
        }
    }

    fun updateCompass(sensorsActive: Boolean? = null, simHeadingDeg: Double? = null, simPitchDeg: Double = 25.0) {
        sensorsActive?.let { active ->
            if (active) container.compassSensorDataSource.start() else container.compassSensorDataSource.stop()
        }
        simHeadingDeg?.let { container.compassSensorDataSource.setSimulatedPose(it, simPitchDeg) }
    }

    fun clearStatusBanner() {
        statusBanner.value = null
    }

    private data class SelectionArgs(
        val activeLocation: SavedLocation?,
        val date: LocalDate,
        val minute: Int,
        val live: Boolean,
    )

    companion object {
        private fun currentMinuteOfDay(): Int {
            val now = ZonedDateTime.now()
            return now.hour * 60 + now.minute
        }

        fun factory(container: AppContainer, context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    ObservatoryViewModel(container, context.applicationContext) as T
            }
    }
}
