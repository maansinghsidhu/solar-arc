package io.appfactory.solararc.ui.viewmodel

import android.content.Context
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.solararc.AppContainer
import io.appfactory.solararc.R
import io.appfactory.solararc.data.model.SavedLocation
import io.appfactory.solararc.data.model.ShootPlan
import io.appfactory.solararc.data.model.UserPreferences
import io.appfactory.solararc.data.repository.ProEntitlementRequiredException
import io.appfactory.solararc.data.repository.ScheduledAlertPreview
import io.appfactory.solararc.data.repository.ShootPlanInput
import io.appfactory.solararc.domain.math.AlignmentMatch
import io.appfactory.solararc.domain.math.AlignmentQuery
import io.appfactory.solararc.domain.math.CelestialBodyFilter
import io.appfactory.solararc.domain.math.IcsExporter
import io.appfactory.solararc.domain.math.SeasonalShadowComparison
import io.appfactory.solararc.domain.math.ShadowResult
import io.appfactory.solararc.domain.math.SolarPanelRecommendation
import io.appfactory.solararc.domain.model.SolarEventType
import io.appfactory.solararc.platform.AppTier
import io.appfactory.solararc.platform.ShareExportHelper
import io.appfactory.solararc.platform.alerts.SolarAlertScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

enum class ToolsSubTab(val label: String, @StringRes val labelRes: Int) {
    SHADOW_PANEL("Shadow & Tilt", R.string.tools_subtab_shadow),
    ALIGNMENT("Alignments", R.string.tools_subtab_alignment),
    ALERTS("Alerts", R.string.tools_subtab_alerts),
}

data class ToolsUiState(
    val activeSubTab: ToolsSubTab = ToolsSubTab.SHADOW_PANEL,
    val activeLocation: SavedLocation? = null,
    val tier: AppTier = AppTier.FREE,
    val objectHeightMeters: Double = 2.0,
    val shadowMinuteOfDay: Int = 720,
    val shadowResult: ShadowResult? = null,
    val seasonalComparisons: List<SeasonalShadowComparison> = emptyList(),
    val panelRecommendation: SolarPanelRecommendation? = null,
    val targetAzimuthInput: String = "299",
    val targetTitleInput: String = "Horizon Alignment",
    val bodyFilter: CelestialBodyFilter = CelestialBodyFilter.SUN,
    val alignmentResults: List<AlignmentMatch> = emptyList(),
    val savedPlans: List<ShootPlan> = emptyList(),
    val alertPreviews: List<ScheduledAlertPreview> = emptyList(),
    val selectedAlertEvent: SolarEventType = SolarEventType.GOLDEN_HOUR_EVENING_START,
    val selectedLeadMinutes: Int = 20,
    val preferences: UserPreferences = UserPreferences(),
    val statusMessage: String? = null,
)

class ToolsViewModel(
    private val container: AppContainer,
    private val appContext: Context,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val activeSubTab =
        savedStateHandle.getStateFlow(KEY_ACTIVE_SUB_TAB, ToolsSubTab.SHADOW_PANEL.name)
            .map { name -> runCatching { ToolsSubTab.valueOf(name) }.getOrDefault(ToolsSubTab.SHADOW_PANEL) }
    private val objectHeightMeters =
        savedStateHandle.getStateFlow(KEY_OBJECT_HEIGHT_METERS, 2.0)
            .map { h -> h.takeIf { it.isFinite() }?.coerceIn(0.1, 1000.0) ?: 2.0 }
    private val shadowMinute = MutableStateFlow(720)
    private val targetAzimuth = savedStateHandle.getStateFlow(KEY_TARGET_AZIMUTH, "299")
    private val targetTitle = MutableStateFlow(appContext.getString(R.string.tools_default_alignment_title))
    private val bodyFilter = MutableStateFlow(CelestialBodyFilter.SUN)
    private val alignmentMatches = MutableStateFlow<List<AlignmentMatch>>(emptyList())
    private val alertEvent = MutableStateFlow(SolarEventType.GOLDEN_HOUR_EVENING_START)
    private val leadMinutes = MutableStateFlow(20)
    private val statusMessage = MutableStateFlow<String?>(null)

    private val alertPreviewsFlow =
        container.notificationRuleRepository.rules
            .map { rules -> rules.map { container.notificationRuleRepository.computeAlertPreview(it) } }
            .flowOn(Dispatchers.Default)

    private val shadowResultsFlow =
        combine(
            container.locationRepository.activeLocation,
            objectHeightMeters,
            shadowMinute,
        ) { loc, height, minute ->
            if (loc == null) {
                Triple(null, emptyList(), null)
            } else {
                val zone = loc.resolveZoneId()
                val date = LocalDate.now(zone)
                val instant = date.atStartOfDay(zone).plusMinutes(minute.toLong()).toInstant()
                container.ephemerisRepository.calculateShadowSnapshot(height, loc, date, instant)
            }
        }

    val uiState: StateFlow<ToolsUiState> =
        combine(
            combine(activeSubTab, container.locationRepository.activeLocation, container.entitlementRepository.tier) {
                    tab,
                    loc,
                    tier,
                ->
                Triple(tab, loc, tier)
            },
            combine(objectHeightMeters, shadowMinute, shadowResultsFlow) { h, min, res -> Triple(h, min, res) },
            combine(targetAzimuth, targetTitle, bodyFilter, alignmentMatches) { az, title, body, matches ->
                AlignmentDraft(az, title, body, matches)
            },
            combine(
                container.shootPlanRepository.plans,
                alertPreviewsFlow,
                alertEvent,
                leadMinutes,
            ) { plans, previews, ev, lead ->
                AlertAndPlanBundle(plans, previews, ev, lead)
            },
            combine(container.userPreferences.preferences, statusMessage) { prefs, msg -> prefs to msg },
        ) { header, shadowData, draft, bundle, prefMsg ->
            val (tab, loc, tier) = header
            val (h, min, res) = shadowData
            val (prefs, msg) = prefMsg
            ToolsUiState(
                activeSubTab = tab,
                activeLocation = loc,
                tier = tier,
                objectHeightMeters = h,
                shadowMinuteOfDay = min,
                shadowResult = res.first,
                seasonalComparisons = res.second,
                panelRecommendation = res.third,
                targetAzimuthInput = draft.azimuth,
                targetTitleInput = draft.title,
                bodyFilter = draft.bodyFilter,
                alignmentResults = draft.matches,
                savedPlans = bundle.plans,
                alertPreviews = bundle.previews,
                selectedAlertEvent = bundle.event,
                selectedLeadMinutes = bundle.leadMinutes,
                preferences = prefs,
                statusMessage = msg,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ToolsUiState(),
        )

    fun selectSubTab(tab: ToolsSubTab) {
        savedStateHandle[KEY_ACTIVE_SUB_TAB] = tab.name
    }

    fun updateShadowInputs(heightMeters: Double? = null, minuteOfDay: Int? = null) {
        heightMeters?.takeIf { it.isFinite() }?.let {
            savedStateHandle[KEY_OBJECT_HEIGHT_METERS] = it.coerceIn(0.1, 1000.0)
        }
        minuteOfDay?.let { shadowMinute.value = it.coerceIn(0, 1439) }
    }

    fun updateAlignmentInputs(
        azimuthText: String? = null,
        titleText: String? = null,
        filter: CelestialBodyFilter? = null,
    ) {
        azimuthText?.let { savedStateHandle[KEY_TARGET_AZIMUTH] = it }
        titleText?.let { targetTitle.value = it }
        filter?.let { bodyFilter.value = it }
    }

    fun runAlignmentSearch(savePlan: Boolean) {
        viewModelScope.launch {
            val loc = uiState.value.activeLocation ?: return@launch
            val parsedAz =
                (
                    targetAzimuth.value.trim().replace(',', '.').toDoubleOrNull()
                        ?.takeIf { it.isFinite() } ?: 299.0
                    ).coerceIn(0.0, 359.9)
            val zone = loc.resolveZoneId()
            val startDate = LocalDate.now(zone)
            val matches =
                container.ephemerisRepository.searchAlignments(
                    AlignmentQuery(
                        coordinate = loc.toGeoCoordinate(),
                        zoneId = zone,
                        targetAzimuthDeg = parsedAz,
                        azimuthToleranceDeg = 2.0,
                        minElevationDeg = 0.0,
                        maxElevationDeg = 8.0,
                        bodyFilter = bodyFilter.value,
                        startDate = startDate,
                        daysToSearch = 180,
                    ),
                )
            alignmentMatches.value = matches
            if (savePlan) {
                val res =
                    container.shootPlanRepository.createShootPlan(
                        input =
                        ShootPlanInput(
                            title = targetTitle.value,
                            location = loc,
                            targetAzimuthDeg = parsedAz,
                            bodyFilter = bodyFilter.value,
                            startDate = startDate,
                            daysToSearch = 180,
                        ),
                        precomputedMatches = matches,
                    )
                statusMessage.value =
                    res.fold(
                        onSuccess = { appContext.getString(R.string.status_saved_shoot_plan, matches.size) },
                        onFailure = { err ->
                            if (err is ProEntitlementRequiredException) {
                                appContext.getString(R.string.status_pro_required_plans)
                            } else {
                                err.message ?: appContext.getString(R.string.status_pro_required_plans)
                            }
                        },
                    )
            } else {
                statusMessage.value = appContext.getString(R.string.status_found_alignments, matches.size)
            }
        }
    }

    fun exportMatchesOrPlanToIcs(plan: ShootPlan? = null) {
        viewModelScope.launch {
            val state = uiState.value
            val loc = state.activeLocation
            val prepared =
                withContext(Dispatchers.IO) {
                    val icsContent =
                        when {
                            plan != null -> container.shootPlanRepository.exportPlanToIcs(plan)
                            loc != null && state.alignmentResults.isNotEmpty() ->
                                IcsExporter.exportAlignmentMatches(
                                    title =
                                    state.targetTitleInput.ifBlank {
                                        appContext.getString(R.string.tools_default_ics_title)
                                    },
                                    locationName = loc.name,
                                    coordinate = loc.toGeoCoordinate(),
                                    matches = state.alignmentResults,
                                )
                            else -> null
                        }
                    if (icsContent == null) {
                        null
                    } else {
                        val fileUri =
                            ShareExportHelper.prepareTextFile(
                                context = appContext,
                                fileName = "solararc_alignment.ics",
                                content = icsContent,
                            )
                        icsContent to fileUri
                    }
                }
            if (prepared == null) {
                statusMessage.value = appContext.getString(R.string.status_ics_search_first)
            } else {
                val (icsContent, fileUri) = prepared
                val ok =
                    fileUri != null &&
                        ShareExportHelper.launchFileShareChooser(
                            context = appContext,
                            uri = fileUri,
                            mimeType = "text/calendar",
                            previewText = icsContent,
                            chooserTitle = appContext.getString(R.string.chooser_export_ics),
                        )
                statusMessage.value =
                    appContext.getString(
                        if (ok) R.string.status_ics_opened else R.string.status_ics_prepared,
                    )
            }
        }
    }

    fun deleteShootPlan(planId: String) {
        viewModelScope.launch { container.shootPlanRepository.deletePlan(planId) }
    }

    fun configureAlertDraft(eventType: SolarEventType? = null, leadMins: Int? = null) {
        eventType?.let { alertEvent.value = it }
        leadMins?.let { leadMinutes.value = it }
    }

    fun saveAndScheduleAlert() {
        viewModelScope.launch {
            val loc = uiState.value.activeLocation ?: return@launch
            val res =
                container.notificationRuleRepository.createRule(
                    location = loc,
                    eventType = alertEvent.value,
                    leadMinutes = leadMinutes.value,
                )
            res.onSuccess {
                val freshRules = container.notificationRuleRepository.rules.first()
                SolarAlertScheduler.syncAlerts(appContext, freshRules)
                val eventName = appContext.getString(it.eventType.labelRes)
                statusMessage.value =
                    appContext.getString(R.string.status_alert_scheduled, eventName, it.leadMinutes)
            }.onFailure { err ->
                statusMessage.value =
                    if (err is ProEntitlementRequiredException) {
                        appContext.getString(R.string.status_pro_required_alerts)
                    } else {
                        err.message ?: appContext.getString(R.string.status_pro_required_alerts)
                    }
            }
        }
    }

    fun toggleOrDeleteAlert(ruleId: String, enabled: Boolean?) {
        viewModelScope.launch {
            if (enabled != null) {
                container.notificationRuleRepository.setRuleEnabled(ruleId, enabled)
            } else {
                container.notificationRuleRepository.deleteRule(ruleId)
            }
            val freshRules = container.notificationRuleRepository.rules.first()
            SolarAlertScheduler.syncAlerts(appContext, freshRules)
        }
    }

    fun unlockOrStatus(unlockPro: Boolean = false, message: String? = null) {
        if (unlockPro) {
            viewModelScope.launch {
                container.entitlementRepository.setPreviewTier(AppTier.PRO)
                statusMessage.value = appContext.getString(R.string.status_pro_unlocked)
            }
        } else {
            statusMessage.value = message
        }
    }

    private data class AlignmentDraft(
        val azimuth: String,
        val title: String,
        val bodyFilter: CelestialBodyFilter,
        val matches: List<AlignmentMatch>,
    )

    private data class AlertAndPlanBundle(
        val plans: List<ShootPlan>,
        val previews: List<ScheduledAlertPreview>,
        val event: SolarEventType,
        val leadMinutes: Int,
    )

    companion object {
        private const val KEY_ACTIVE_SUB_TAB = "tools_active_sub_tab"
        private const val KEY_OBJECT_HEIGHT_METERS = "tools_object_height_meters"
        private const val KEY_TARGET_AZIMUTH = "tools_target_azimuth"

        fun factory(container: AppContainer, context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T = ToolsViewModel(
                    container = container,
                    appContext = context.applicationContext,
                    savedStateHandle = extras.createSavedStateHandle(),
                ) as T

                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    ToolsViewModel(container, context.applicationContext) as T
            }
    }
}
