package io.appfactory.solararc.ui.viewmodel

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.solararc.AppContainer
import io.appfactory.solararc.R
import io.appfactory.solararc.data.model.SavedLocation
import io.appfactory.solararc.data.model.UserPreferences
import io.appfactory.solararc.data.model.WorldCity
import io.appfactory.solararc.data.repository.EphemerisSnapshot
import io.appfactory.solararc.domain.math.CompassReading
import io.appfactory.solararc.domain.model.GeoCoordinate
import io.appfactory.solararc.platform.AppTier
import io.appfactory.solararc.platform.GpsLocationHelper
import io.appfactory.solararc.platform.ProFeature
import io.appfactory.solararc.platform.ProFeatureGate
import io.appfactory.solararc.platform.widget.SolarArcWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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

class ObservatoryViewModel(
    private val container: AppContainer,
    private val appContext: Context,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val selectedDate =
        savedStateHandle.getStateFlow(KEY_SELECTED_DATE, LocalDate.now().toString())
            .map { iso -> runCatching { LocalDate.parse(iso) }.getOrDefault(LocalDate.now()) }
    private val scrubMinute = savedStateHandle.getStateFlow(KEY_SCRUB_MINUTE, currentMinuteOfDay())
    private val isLiveNow = savedStateHandle.getStateFlow(KEY_IS_LIVE_NOW, true)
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

    private val citySearchResultsFlow =
        cityQuery
            .map { q -> container.worldCityCatalog.search(q, limit = 25) }
            .flowOn(Dispatchers.Default)
            .distinctUntilChanged()

    val uiState: StateFlow<ObservatoryUiState> =
        combine(
            snapshotState,
            coreSelection,
            container.locationRepository.locations,
            combine(cityQuery, citySearchResultsFlow) { query, cities -> query to cities },
            combine(
                container.compassSensorDataSource.readings,
                container.entitlementRepository.tier,
                container.userPreferences.preferences,
                statusBanner,
            ) { compass, tier, prefs, banner ->
                CompassPrefsBanner(compass, tier, prefs, banner)
            },
        ) { snapshot, sel, locations, cityPair, cpb ->
            val (query, cities) = cityPair
            val hasHardwareCompass = container.compassSensorDataSource.hasHardwareCompass
            val simActive = cpb.compass.isSimulated || cpb.preferences.simulatedCompassEnabled || !hasHardwareCompass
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
                compassReading = cpb.compass,
                isCompassSimulated = simActive,
                arOverlayUnlocked = ProFeatureGate.isUnlocked(cpb.tier, ProFeature.AR_SKY_OVERLAY),
                preferences = cpb.preferences,
                statusBanner = cpb.banner,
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
            savedStateHandle[KEY_SELECTED_DATE] = now.toLocalDate().toString()
            savedStateHandle[KEY_SCRUB_MINUTE] = now.hour * 60 + now.minute
            savedStateHandle[KEY_IS_LIVE_NOW] = true
        } else {
            date?.let {
                savedStateHandle[KEY_SELECTED_DATE] = it.toString()
                savedStateHandle[KEY_IS_LIVE_NOW] = false
            }
            minuteOfDay?.let {
                savedStateHandle[KEY_SCRUB_MINUTE] = it.coerceIn(0, 1439)
                savedStateHandle[KEY_IS_LIVE_NOW] = false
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
                    withContext(Dispatchers.Default) {
                        container.worldCityCatalog.findNearest(clampedLat, clampedLon, limit = 1)
                            .firstOrNull()
                            ?.timezoneId
                    } ?: ZoneId.systemDefault().id
                }
            container.locationRepository.addCustomLocation(
                name = name,
                coordinate = GeoCoordinate(clampedLat, clampedLon),
                timezoneId = resolvedTz,
                makeActive = true,
                subtitle = appContext.getString(R.string.loc_subtitle_custom),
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
                val nearest =
                    withContext(Dispatchers.Default) {
                        container.worldCityCatalog.findNearest(coord.latitudeDeg, coord.longitudeDeg, limit = 1)
                    }
                val tz = nearest.firstOrNull()?.timezoneId ?: ZoneId.systemDefault().id
                val nearestName =
                    nearest.firstOrNull()?.name ?: appContext.getString(R.string.gps_default_nearest_name)
                container.locationRepository.addCustomLocation(
                    name = appContext.getString(R.string.gps_location_name_fmt, nearestName),
                    coordinate = coord,
                    timezoneId = tz,
                    makeActive = true,
                    subtitle = appContext.getString(R.string.loc_subtitle_gps),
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

    private data class CompassPrefsBanner(
        val compass: CompassReading,
        val tier: AppTier,
        val preferences: UserPreferences,
        val banner: String?,
    )

    companion object {
        private const val KEY_SELECTED_DATE = "obs_selected_date"
        private const val KEY_SCRUB_MINUTE = "obs_scrub_minute"
        private const val KEY_IS_LIVE_NOW = "obs_is_live_now"

        private fun currentMinuteOfDay(): Int {
            val now = ZonedDateTime.now()
            return now.hour * 60 + now.minute
        }

        fun factory(container: AppContainer, context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T =
                    ObservatoryViewModel(
                        container = container,
                        appContext = context.applicationContext,
                        savedStateHandle = extras.createSavedStateHandle(),
                    ) as T

                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    ObservatoryViewModel(container, context.applicationContext) as T
            }
    }
}
