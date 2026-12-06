package io.appfactory.solararc.ui.screens.today

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.appfactory.solararc.R
import io.appfactory.solararc.data.repository.EphemerisSnapshot
import io.appfactory.solararc.domain.math.SolarEphemerisEngine
import io.appfactory.solararc.domain.model.LunarDaySummary
import io.appfactory.solararc.domain.model.SolarDaySummary
import io.appfactory.solararc.domain.model.TimeWindow
import io.appfactory.solararc.ui.components.Formatters
import io.appfactory.solararc.ui.components.MoonPhaseDiskCanvas
import io.appfactory.solararc.ui.components.SolarArcOrbitCanvas
import io.appfactory.solararc.ui.theme.LocalSolarArcExtras
import io.appfactory.solararc.ui.theme.TabularMetricStyle
import io.appfactory.solararc.ui.viewmodel.ObservatoryUiState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.roundToInt

@Composable
fun TodayObservatoryScreen(
    state: ObservatoryUiState,
    onSelectDate: (LocalDate) -> Unit,
    onScrubMinute: (Int) -> Unit,
    onJumpNow: () -> Unit,
    onOpenLocationPicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    val snapshot = state.snapshot
    val use24h = state.preferences.use24HourTime
    val hapticsEnabled = state.preferences.hapticsEnabled

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            ObservatoryHeader(
                snapshot = snapshot,
                selectedDate = state.selectedDate,
                onOpenLocations = onOpenLocationPicker,
                onPrevDay = { onSelectDate(state.selectedDate.minusDays(1)) },
                onNextDay = { onSelectDate(state.selectedDate.plusDays(1)) },
                onOpenDatePicker = { showDatePicker = true },
            )
        }
        if (snapshot == null) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Row(
                        modifier = Modifier.padding(24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Text(
                            stringResource(R.string.today_computing_ephemeris),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        } else {
            item {
                NextWindowHeroCard(snapshot = snapshot, use24h = use24h)
            }
            item {
                OrbitAndScrubCard(
                    snapshot = snapshot,
                    scrubMinuteOfDay = state.scrubMinuteOfDay,
                    isLiveNow = state.isLiveNow,
                    use24h = use24h,
                    hapticsEnabled = hapticsEnabled,
                    onScrubMinute = onScrubMinute,
                    onJumpNow = onJumpNow,
                )
            }
            item {
                SolarTimelineCard(solarDay = snapshot.solarDay, use24h = use24h)
            }
            item {
                LunarObservatoryCard(lunarDay = snapshot.lunarDay, use24h = use24h)
            }
        }
    }

    if (showDatePicker) {
        SolarDatePickerDialog(
            initialDate = state.selectedDate,
            onDateSelected = {
                onSelectDate(it)
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}

@Composable
private fun ObservatoryHeader(
    snapshot: EphemerisSnapshot?,
    selectedDate: LocalDate,
    onOpenLocations: () -> Unit,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onOpenDatePicker: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                onClick = onOpenLocations,
                modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp).testTag("btn_open_locations"),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = stringResource(R.string.today_cd_select_location),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = snapshot?.location?.name ?: stringResource(R.string.today_loading),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            snapshot?.location?.let { loc ->
                Text(
                    text = Formatters.formatCoordinatePair(loc.latitudeDeg, loc.longitudeDeg),
                    style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onPrevDay, modifier = Modifier.testTag("btn_prev_day")) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.today_cd_prev_day),
                )
            }
            AssistChip(
                onClick = onOpenDatePicker,
                label = { Text(Formatters.formatDate(selectedDate), style = MaterialTheme.typography.labelLarge) },
                modifier = Modifier.testTag("btn_date_picker"),
            )
            IconButton(onClick = onNextDay, modifier = Modifier.testTag("btn_next_day")) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.today_cd_next_day),
                )
            }
        }
    }
}

@Composable
private fun NextWindowHeroCard(snapshot: EphemerisSnapshot, use24h: Boolean) {
    val extras = LocalSolarArcExtras.current
    val next = snapshot.nextPhotographicEvent
    val phase = SolarEphemerisEngine.classifyPhase(snapshot.activeSolarPosition.trueElevationDeg)

    val eventLabel = next?.let { stringResource(it.eventType.labelRes) }
        ?: stringResource(R.string.today_solar_polar_cycle)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                ) {
                    Icon(Icons.Rounded.WbTwilight, null, tint = extras.solarGoldText, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = eventLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = extras.solarGoldText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(shape = MaterialTheme.shapes.extraSmall, color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        text = stringResource(phase.displayLabelRes).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                AnimatedContent(
                    targetState = next?.countdownSeconds ?: 0L,
                    label = "countdown",
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                ) { secs ->
                    val countdownText = if (next != null) {
                        stringResource(R.string.today_countdown_in, Formatters.formatCountdown(secs))
                    } else {
                        stringResource(R.string.today_no_horizon_cross)
                    }
                    Text(
                        text = countdownText,
                        style = MaterialTheme.typography.headlineLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = if (next != null) Formatters.formatTime(next.time, use24h) else "—",
                    style = TabularMetricStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun OrbitAndScrubCard(
    snapshot: EphemerisSnapshot,
    scrubMinuteOfDay: Int,
    isLiveNow: Boolean,
    use24h: Boolean,
    hapticsEnabled: Boolean,
    onScrubMinute: (Int) -> Unit,
    onJumpNow: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var lastHapticQuarter by remember { mutableIntStateOf(scrubMinuteOfDay / 15) }
    val sun = snapshot.activeSolarPosition
    val moon = snapshot.activeLunarPosition
    val scrubLabel = Formatters.formatMinuteOfDay(scrubMinuteOfDay, use24h)
    val scrubberCd = stringResource(R.string.today_cd_time_scrubber)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OrbitCardHeaderRow(scrubLabel = scrubLabel, isLiveNow = isLiveNow, onJumpNow = onJumpNow)
            // Keep the 00..24 chart and scrubber synchronized left-to-right even in RTL locales.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                SolarArcOrbitCanvas(
                    solarPath = snapshot.solarDay.hourlyPath,
                    lunarPath = snapshot.lunarDay.hourlyPath,
                    scrubMinuteOfDay = scrubMinuteOfDay,
                    solarElevationDeg = sun.elevationDeg,
                    lunarElevationDeg = moon.elevationDeg,
                )
                Slider(
                    value = scrubMinuteOfDay.toFloat(),
                    onValueChange = { raw ->
                        val min = raw.roundToInt().coerceIn(0, 1439)
                        val quarter = min / 15
                        if (quarter != lastHapticQuarter) {
                            lastHapticQuarter = quarter
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onScrubMinute(min)
                    },
                    valueRange = 0f..1439f,
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .semantics {
                            contentDescription = scrubberCd
                            stateDescription = scrubLabel
                        }
                        .testTag("slider_time_scrub"),
                    colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary),
                )
            }
            OrbitMetricsFooter(
                sunAzimuthDeg = sun.azimuthDeg,
                sunElevationDeg = sun.elevationDeg,
                dayLengthMinutes = snapshot.solarDay.dayLengthMinutes,
            )
        }
    }
}

@Composable
private fun OrbitCardHeaderRow(scrubLabel: String, isLiveNow: Boolean, onJumpNow: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = scrubLabel,
                style = TabularMetricStyle,
                modifier = Modifier.testTag("txt_scrub_time"),
            )
        }
        TextButton(onClick = onJumpNow, modifier = Modifier.testTag("btn_jump_now")) {
            Text(
                stringResource(if (isLiveNow) R.string.today_live else R.string.today_jump_to_now),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OrbitMetricsFooter(sunAzimuthDeg: Double, sunElevationDeg: Double, dayLengthMinutes: Long) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MetricCell(
            label = stringResource(R.string.today_metric_sun_azimuth),
            value = Formatters.formatAzimuth(sunAzimuthDeg),
            tag = "txt_solar_azimuth",
            modifier = Modifier.weight(1f),
        )
        MetricCell(
            label = stringResource(R.string.today_metric_sun_altitude),
            value = Formatters.formatElevation(sunElevationDeg),
            tag = "txt_solar_elevation",
            modifier = Modifier.weight(1f),
        )
        MetricCell(
            label = stringResource(R.string.today_metric_daylight),
            value = Formatters.formatDurationMinutes(dayLengthMinutes),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MetricCell(label: String, value: String, tag: String? = null, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Ltr),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = if (tag != null) Modifier.testTag(tag) else Modifier,
        )
    }
}

@Composable
private fun SolarTimelineCard(solarDay: SolarDaySummary, use24h: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.WbSunny,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.today_card_twilights), style = MaterialTheme.typography.titleMedium)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            TimelineRow(
                stringResource(R.string.event_astronomical_dawn),
                Formatters.formatTime(solarDay.astronomicalDawn, use24h),
            )
            TimelineRow(
                stringResource(R.string.event_nautical_dawn),
                Formatters.formatTime(solarDay.nauticalDawn, use24h),
            )
            TimelineRow(
                stringResource(R.string.event_blue_hour_morning),
                formatWindow(solarDay.blueHourMorning, use24h),
            )
            TimelineRow(
                stringResource(R.string.event_golden_hour_morning),
                formatWindow(solarDay.goldenHourMorning, use24h),
                highlight = true,
            )
            TimelineRow(
                stringResource(R.string.event_sunrise),
                formatTimeWithAzimuth(solarDay.sunrise, solarDay.sunriseAzimuthDeg, use24h),
            )
            val noonSummary =
                "${Formatters.formatTime(solarDay.solarNoon, use24h)} " +
                    "(${Formatters.formatElevation(solarDay.solarNoonElevationDeg)})"
            TimelineRow(stringResource(R.string.event_solar_noon), noonSummary)
            TimelineRow(
                stringResource(R.string.event_golden_hour_evening),
                formatWindow(solarDay.goldenHourEvening, use24h),
                highlight = true,
            )
            TimelineRow(
                stringResource(R.string.event_sunset),
                formatTimeWithAzimuth(solarDay.sunset, solarDay.sunsetAzimuthDeg, use24h),
            )
            TimelineRow(
                stringResource(R.string.event_blue_hour_evening),
                formatWindow(solarDay.blueHourEvening, use24h),
            )
            TimelineRow(
                stringResource(R.string.event_nautical_dusk),
                Formatters.formatTime(solarDay.nauticalDusk, use24h),
            )
            TimelineRow(
                stringResource(R.string.event_astronomical_dusk),
                Formatters.formatTime(solarDay.astronomicalDusk, use24h),
            )
        }
    }
}

@Composable
private fun LunarObservatoryCard(lunarDay: LunarDaySummary, use24h: Boolean) {
    val moon = lunarDay.currentPosition
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                MoonPhaseDiskCanvas(
                    illuminationFraction = moon.illuminationFraction,
                    elongationDeg = moon.elongationDeg,
                    modifier = Modifier.size(48.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(moon.phaseType.displayLabelRes), style = MaterialTheme.typography.titleLarge)
                    Text(
                        text =
                        stringResource(
                            R.string.today_lunar_illumination_day,
                            moon.illuminationPercent,
                            "%.1f".format(moon.lunarAgeDays),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (moon.isSupermoon) {
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = stringResource(R.string.today_supermoon_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            TimelineRow(
                stringResource(R.string.event_moonrise),
                formatTimeWithAzimuth(lunarDay.moonrise, lunarDay.moonriseAzimuthDeg, use24h),
            )
            TimelineRow(
                stringResource(R.string.event_moonset),
                formatTimeWithAzimuth(lunarDay.moonset, lunarDay.moonsetAzimuthDeg, use24h),
            )
            val moonPosStr =
                "${Formatters.formatAzimuth(moon.azimuthDeg)} · ${Formatters.formatElevation(moon.elevationDeg)}"
            TimelineRow(stringResource(R.string.today_moon_az_alt), moonPosStr)
        }
    }
}

@Composable
private fun TimelineRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(textDirection = TextDirection.Ltr),
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

private fun formatWindow(window: TimeWindow?, use24h: Boolean): String = if (window == null) {
    "—"
} else {
    "${Formatters.formatTime(window.start, use24h)} – ${Formatters.formatTime(window.end, use24h)}"
}

private fun formatTimeWithAzimuth(time: java.time.ZonedDateTime?, azimuthDeg: Double?, use24h: Boolean): String =
    if (time == null) {
        "—"
    } else {
        val tStr = Formatters.formatTime(time, use24h)
        val azStr = azimuthDeg?.let { " · ${it.roundToInt()}°" } ?: ""
        "$tStr$azStr"
    }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
private fun SolarDatePickerDialog(initialDate: LocalDate, onDateSelected: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val initialMillis = initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis ?: initialMillis
                    val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    onDateSelected(picked)
                },
                modifier = Modifier.testTag("btn_date_confirm"),
            ) { Text(stringResource(R.string.action_select)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("btn_date_cancel")) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    ) {
        DatePicker(state = state)
    }
}
