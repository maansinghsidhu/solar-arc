package io.appfactory.solararc.ui.screens.tools

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SolarPower
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.appfactory.solararc.R
import io.appfactory.solararc.data.model.ShootPlan
import io.appfactory.solararc.data.repository.ScheduledAlertPreview
import io.appfactory.solararc.domain.math.CelestialBodyFilter
import io.appfactory.solararc.domain.math.SeasonalShadowComparison
import io.appfactory.solararc.domain.math.SolarPanelRecommendation
import io.appfactory.solararc.domain.model.SolarEventType
import io.appfactory.solararc.platform.AppTier
import io.appfactory.solararc.platform.ProFeature
import io.appfactory.solararc.ui.components.Formatters
import io.appfactory.solararc.ui.components.ShadowVectorCanvas
import io.appfactory.solararc.ui.theme.TabularMetricStyle
import io.appfactory.solararc.ui.viewmodel.ToolsSubTab
import io.appfactory.solararc.ui.viewmodel.ToolsUiState
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ToolsStudioScreen(
    state: ToolsUiState,
    onSelectSubTab: (ToolsSubTab) -> Unit,
    onUpdateShadow: (Double?, Int?) -> Unit,
    onUpdateAlignment: (String?, String?, CelestialBodyFilter?) -> Unit,
    onRunAlignmentSearch: (Boolean) -> Unit,
    onExportIcs: (ShootPlan?) -> Unit,
    onDeletePlan: (String) -> Unit,
    onConfigureAlert: (SolarEventType?, Int?) -> Unit,
    onSaveAlert: () -> Unit,
    onAlertPermissionDenied: () -> Unit,
    onToggleOrDeleteAlert: (String, Boolean?) -> Unit,
    onEnableProPreview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPro = state.tier == AppTier.PRO
    LazyColumn(
        modifier = modifier.fillMaxSize().imePadding().testTag("tools_lazy_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ToolsSubTabRow(activeTab = state.activeSubTab, onSelect = onSelectSubTab) }
        if (!isPro) {
            item { ProStudioBanner(subTab = state.activeSubTab, onEnablePro = onEnableProPreview) }
        }
        when (state.activeSubTab) {
            ToolsSubTab.SHADOW_PANEL ->
                item { ShadowAndPanelSection(state = state, isPro = isPro, onUpdateShadow = onUpdateShadow) }
            ToolsSubTab.ALIGNMENT -> {
                item {
                    AlignmentPlannerSection(
                        state = state,
                        isPro = isPro,
                        onUpdateAlignment = onUpdateAlignment,
                        onSearch = onRunAlignmentSearch,
                        onExportIcs = { onExportIcs(null) },
                    )
                }
                if (isPro && state.savedPlans.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.tools_section_saved_plans),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    items(state.savedPlans, key = { it.id }) { plan ->
                        SavedPlanRow(
                            plan = plan,
                            onExport = { onExportIcs(plan) },
                            onDelete = { onDeletePlan(plan.id) },
                        )
                    }
                }
            }
            ToolsSubTab.ALERTS ->
                item {
                    AlertsSection(
                        state = state,
                        isPro = isPro,
                        onConfigureAlert = onConfigureAlert,
                        onSaveAlert = onSaveAlert,
                        onAlertPermissionDenied = onAlertPermissionDenied,
                        onToggleOrDeleteAlert = onToggleOrDeleteAlert,
                    )
                }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ToolsSubTabRow(activeTab: ToolsSubTab, onSelect: (ToolsSubTab) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ToolsSubTab.entries.forEach { tab ->
            val tag =
                when (tab) {
                    ToolsSubTab.SHADOW_PANEL -> "subtab_shadow_panel"
                    ToolsSubTab.ALIGNMENT -> "subtab_alignment"
                    ToolsSubTab.ALERTS -> "subtab_alerts"
                }
            FilterChip(
                selected = activeTab == tab,
                onClick = { onSelect(tab) },
                label = { Text(stringResource(tab.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag(tag),
            )
        }
    }
}

@Composable
private fun SavedPlanRow(plan: ShootPlan, onExport: () -> Unit, onDelete: () -> Unit) {
    val safeAzimuthDeg = plan.targetAzimuthDeg.takeIf { it.isFinite() }?.coerceIn(0.0, 359.9) ?: 0.0
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(plan.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${plan.locationName} · ${safeAzimuthDeg.roundToInt()}° · ${plan.nextMatchSummary}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onExport,
                modifier = Modifier.testTag("btn_export_plan_ics_${plan.id}"),
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = stringResource(R.string.tools_cd_export_ics))
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("btn_delete_plan_${plan.id}"),
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.tools_cd_delete_plan))
            }
        }
    }
}

@Composable
private fun ProStudioBanner(subTab: ToolsSubTab, onEnablePro: () -> Unit) {
    val feature =
        when (subTab) {
            ToolsSubTab.SHADOW_PANEL -> ProFeature.SHADOW_OPTIMIZER
            ToolsSubTab.ALIGNMENT -> ProFeature.ALIGNMENT_PLANNER
            ToolsSubTab.ALERTS -> ProFeature.CUSTOM_ALERTS
        }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(feature.titleRes), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(feature.summaryRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onEnablePro, modifier = Modifier.testTag("btn_tools_enable_pro")) {
                Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.tools_btn_unlock_pro))
            }
        }
    }
}

@Composable
private fun ShadowAndPanelSection(state: ToolsUiState, isPro: Boolean, onUpdateShadow: (Double?, Int?) -> Unit) {
    val useMetric = state.preferences.useMetricUnits
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ShadowSimulatorCard(state = state, isPro = isPro, useMetric = useMetric, onUpdateShadow = onUpdateShadow)
        val panel = state.panelRecommendation
        if (isPro && panel != null) {
            PanelOptimizerCard(panel = panel)
        }
        if (isPro && state.seasonalComparisons.isNotEmpty()) {
            SeasonalShadowCard(rows = state.seasonalComparisons, useMetric = useMetric)
        }
    }
}

@Composable
private fun ShadowSimulatorCard(
    state: ToolsUiState,
    isPro: Boolean,
    useMetric: Boolean,
    onUpdateShadow: (Double?, Int?) -> Unit,
) {
    val displayHeight = if (useMetric) state.objectHeightMeters else state.objectHeightMeters * 3.28084
    var heightText by rememberSaveable(useMetric) {
        mutableStateOf(String.format(Locale.US, "%.1f", displayHeight))
    }
    val parsedHeightMeters = parseValidObjectHeightMeters(heightText, useMetric)
    val isHeightInvalid = parsedHeightMeters == null
    val evalTime = Formatters.formatMinuteOfDay(state.shadowMinuteOfDay, state.preferences.use24HourTime)
    val shadow = state.shadowResult

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val shadowTimeCd = stringResource(R.string.tools_cd_shadow_time)
            Text(stringResource(R.string.tools_shadow_title), style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = heightText,
                onValueChange = { raw ->
                    heightText = raw
                    parseValidObjectHeightMeters(raw, useMetric)?.let { onUpdateShadow(it, null) }
                },
                label = {
                    Text(
                        stringResource(
                            if (useMetric) R.string.tools_shadow_height_meters else R.string.tools_shadow_height_feet,
                        ),
                    )
                },
                isError = isPro && isHeightInvalid,
                supportingText =
                if (isPro && isHeightInvalid) {
                    { Text(stringResource(R.string.tools_shadow_height_error)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                enabled = isPro,
                modifier = Modifier.fillMaxWidth().testTag("input_object_height"),
            )
            Text(
                text = stringResource(R.string.tools_shadow_eval_time, evalTime),
                style = MaterialTheme.typography.labelLarge,
            )
            Slider(
                value = state.shadowMinuteOfDay.toFloat(),
                onValueChange = { if (isPro) onUpdateShadow(null, it.roundToInt()) },
                valueRange = 0f..1439f,
                enabled = isPro,
                modifier =
                Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = shadowTimeCd
                        stateDescription = evalTime
                    }
                    .testTag("slider_shadow_time"),
            )
            if (shadow != null) {
                ShadowVectorCanvas(
                    objectHeightMeters = shadow.objectHeightMeters,
                    shadowLengthMeters = shadow.shadowLengthMeters,
                    shadowBearingDeg = shadow.shadowBearingDeg,
                )
                ShadowMetricsFooter(
                    shadowLengthMeters = shadow.shadowLengthMeters,
                    shadowBearingDeg = shadow.shadowBearingDeg,
                    isPro = isPro,
                    useMetric = useMetric,
                )
            }
        }
    }
}

@Composable
private fun ShadowMetricsFooter(
    shadowLengthMeters: Double?,
    shadowBearingDeg: Double,
    isPro: Boolean,
    useMetric: Boolean,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Column {
            Text(
                text = stringResource(R.string.tools_metric_shadow_length),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val shadowVal =
                if (isPro) {
                    Formatters.formatLength(shadowLengthMeters, useMetric)
                } else {
                    stringResource(R.string.tools_pro_preview_placeholder)
                }
            Text(text = shadowVal, style = TabularMetricStyle)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = stringResource(R.string.tools_metric_shadow_bearing),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(text = Formatters.formatAzimuth(shadowBearingDeg), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun PanelOptimizerCard(panel: SolarPanelRecommendation) {
    val seasonalStr = "${panel.optimalSummerTiltDeg.roundToInt()}° / ${panel.optimalWinterTiltDeg.roundToInt()}°"
    val facingLabel =
        stringResource(
            if (panel.recommendedAzimuthDeg >= 90.0) R.string.panel_facing_south else R.string.panel_facing_north,
        )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SolarPower, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.tools_panel_title), style = MaterialTheme.typography.titleMedium)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ToolKeyValue(stringResource(R.string.tools_panel_facing), facingLabel)
            ToolKeyValue(
                stringResource(R.string.tools_panel_annual_tilt),
                "${panel.optimalAnnualTiltDeg.roundToInt()}°",
            )
            ToolKeyValue(
                stringResource(R.string.tools_panel_today_tilt),
                "${panel.optimalTodayNoonTiltDeg.roundToInt()}°",
            )
            ToolKeyValue(stringResource(R.string.tools_panel_summer_winter), seasonalStr)
            ToolKeyValue(
                stringResource(R.string.tools_panel_clear_sky_yield),
                stringResource(R.string.tools_panel_yield_unit, "%.1f".format(panel.estimatedDailyClearSkyKwhPerSqM)),
            )
        }
    }
}

@Composable
private fun SeasonalShadowCard(rows: List<SeasonalShadowComparison>, useMetric: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.tools_seasonal_title), style = MaterialTheme.typography.titleMedium)
            rows.forEach { row ->
                ToolKeyValue(
                    label = "${stringResource(row.seasonType.labelRes)} (${Formatters.formatShortDate(row.date)})",
                    value = Formatters.formatLength(row.solarNoonShadowMeters, useMetric),
                )
            }
        }
    }
}

@Composable
private fun AlignmentPlannerSection(
    state: ToolsUiState,
    isPro: Boolean,
    onUpdateAlignment: (String?, String?, CelestialBodyFilter?) -> Unit,
    onSearch: (Boolean) -> Unit,
    onExportIcs: () -> Unit,
) {
    val parsedAz = state.targetAzimuthInput.trim().replace(',', '.').toDoubleOrNull()
    val azimuthInvalid = parsedAz == null || !parsedAz.isFinite() || parsedAz !in 0.0..<360.0

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.tools_alignment_title), style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = state.targetTitleInput,
                onValueChange = { onUpdateAlignment(null, it, null) },
                label = { Text(stringResource(R.string.tools_alignment_shoot_name)) },
                singleLine = true,
                enabled = isPro,
                modifier = Modifier.fillMaxWidth().testTag("input_shoot_name"),
            )
            OutlinedTextField(
                value = state.targetAzimuthInput,
                onValueChange = { onUpdateAlignment(it, null, null) },
                label = { Text(stringResource(R.string.tools_alignment_target_az)) },
                isError = isPro && azimuthInvalid,
                supportingText =
                if (isPro && azimuthInvalid) {
                    { Text(stringResource(R.string.tools_alignment_target_az_error)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                enabled = isPro,
                modifier = Modifier.fillMaxWidth().testTag("input_target_azimuth"),
            )
            AlignmentChipsGroup(state = state, isPro = isPro, onUpdateAlignment = onUpdateAlignment)
            AlignmentActionsRow(
                isPro = isPro,
                azimuthInvalid = azimuthInvalid,
                hasResults = state.alignmentResults.isNotEmpty(),
                onSearch = { onSearch(isPro) },
                onExportIcs = onExportIcs,
            )
            state.alignmentResults.take(8).forEach { match ->
                val tStr = Formatters.formatTime(match.exactTime, state.preferences.use24HourTime)
                ToolKeyValue(
                    label = "${stringResource(match.body.labelRes)} · ${Formatters.formatShortDate(match.date)}",
                    value = "$tStr (${match.azimuthDeg.roundToInt()}°)",
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlignmentChipsGroup(
    state: ToolsUiState,
    isPro: Boolean,
    onUpdateAlignment: (String?, String?, CelestialBodyFilter?) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val presets =
            listOf(
                Triple(R.string.tools_preset_east, "90", "chip_preset_east"),
                Triple(R.string.tools_preset_west, "270", "chip_preset_west"),
                Triple(R.string.tools_preset_nyc, "299", "chip_preset_nyc"),
            )
        presets.forEach { (labelRes, az, tag) ->
            FilterChip(
                selected = state.targetAzimuthInput == az,
                onClick = { onUpdateAlignment(az, null, null) },
                enabled = isPro,
                label = { Text(stringResource(labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag(tag),
            )
        }
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        CelestialBodyFilter.entries.forEach { filter ->
            FilterChip(
                selected = state.bodyFilter == filter,
                onClick = { onUpdateAlignment(null, null, filter) },
                enabled = isPro,
                label = { Text(stringResource(filter.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("chip_body_${filter.name.lowercase()}"),
            )
        }
    }
}

@Composable
private fun AlignmentActionsRow(
    isPro: Boolean,
    azimuthInvalid: Boolean,
    hasResults: Boolean,
    onSearch: () -> Unit,
    onExportIcs: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onSearch,
            enabled = isPro && !azimuthInvalid,
            modifier = Modifier.weight(1f).testTag("btn_find_alignments"),
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.tools_btn_find_save), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onExportIcs,
            enabled = isPro && hasResults,
            modifier = Modifier.testTag("btn_export_ics"),
        ) {
            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.tools_btn_ics))
        }
    }
}

@Composable
private fun AlertsSection(
    state: ToolsUiState,
    isPro: Boolean,
    onConfigureAlert: (SolarEventType?, Int?) -> Unit,
    onSaveAlert: () -> Unit,
    onAlertPermissionDenied: () -> Unit,
    onToggleOrDeleteAlert: (String, Boolean?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AlertConfiguratorCard(
            state = state,
            isPro = isPro,
            onConfigureAlert = onConfigureAlert,
            onSaveAlert = onSaveAlert,
            onAlertPermissionDenied = onAlertPermissionDenied,
        )
        state.alertPreviews.forEach { preview ->
            AlertRuleRow(
                preview = preview,
                use24h = state.preferences.use24HourTime,
                onToggle = { onToggleOrDeleteAlert(preview.rule.id, it) },
                onDelete = { onToggleOrDeleteAlert(preview.rule.id, null) },
            )
        }
    }
}

private val ALERT_CHIP_EVENTS =
    listOf(
        SolarEventType.GOLDEN_HOUR_EVENING_START,
        SolarEventType.GOLDEN_HOUR_MORNING_START,
        SolarEventType.BLUE_HOUR_EVENING_START,
        SolarEventType.SUNRISE,
        SolarEventType.SUNSET,
        SolarEventType.MOONRISE,
    )

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlertConfiguratorCard(
    state: ToolsUiState,
    isPro: Boolean,
    onConfigureAlert: (SolarEventType?, Int?) -> Unit,
    onSaveAlert: () -> Unit,
    onAlertPermissionDenied: () -> Unit,
) {
    val context = LocalContext.current
    val notifLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) onSaveAlert() else onAlertPermissionDenied()
        }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.tools_alerts_title), style = MaterialTheme.typography.titleLarge)
            val vGap = Arrangement.spacedBy(4.dp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = vGap) {
                ALERT_CHIP_EVENTS.forEach { ev ->
                    FilterChip(
                        selected = state.selectedAlertEvent == ev,
                        onClick = { onConfigureAlert(ev, null) },
                        enabled = isPro,
                        label = {
                            Text(
                                stringResource(ev.shortChipLabelRes),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier.testTag("chip_alert_event_${ev.name.lowercase()}"),
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = vGap) {
                listOf(10, 20, 30, 45).forEach { mins ->
                    FilterChip(
                        selected = state.selectedLeadMinutes == mins,
                        onClick = { onConfigureAlert(null, mins) },
                        enabled = isPro,
                        label = {
                            Text(
                                stringResource(R.string.tools_alert_lead_chip, mins),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier.testTag("chip_alert_lead_$mins"),
                    )
                }
            }
            Button(
                onClick = {
                    val needsPerm =
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                            PackageManager.PERMISSION_GRANTED
                    if (needsPerm) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) else onSaveAlert()
                },
                enabled = isPro,
                modifier = Modifier.fillMaxWidth().testTag("btn_save_alert"),
            ) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text =
                    stringResource(
                        R.string.tools_alert_schedule_btn,
                        state.activeLocation?.name ?: stringResource(R.string.tools_alert_default_loc),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AlertRuleRow(
    preview: ScheduledAlertPreview,
    use24h: Boolean,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    val nextStr = Formatters.formatTime(preview.nextFireTime, use24h)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text =
                    stringResource(
                        R.string.tools_alert_rule_title,
                        stringResource(preview.rule.eventType.labelRes),
                        preview.rule.leadMinutes,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.tools_alert_rule_next, preview.rule.locationName, nextStr),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = preview.rule.enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("switch_alert_${preview.rule.id}"),
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("btn_delete_alert_${preview.rule.id}"),
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.tools_cd_delete_alert))
            }
        }
    }
}

@Composable
private fun ToolKeyValue(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(text = value, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

private fun parseValidObjectHeightMeters(raw: String, useMetric: Boolean): Double? =
    raw.trim().replace(',', '.').toDoubleOrNull()
        ?.takeIf { it.isFinite() && it > 0.0 && it <= 5000.0 }
        ?.let { if (useMetric) it else it / 3.28084 }
