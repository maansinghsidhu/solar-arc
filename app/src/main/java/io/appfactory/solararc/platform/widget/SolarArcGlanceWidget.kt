package io.appfactory.solararc.platform.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.appfactory.solararc.MainActivity
import io.appfactory.solararc.R
import io.appfactory.solararc.SolarArcApplication
import io.appfactory.solararc.data.local.db.SolarArcDatabase
import io.appfactory.solararc.data.repository.LocationRepository
import io.appfactory.solararc.domain.math.SolarEphemerisEngine
import io.appfactory.solararc.domain.model.GeoCoordinate
import io.appfactory.solararc.domain.model.SolarDaySummary
import io.appfactory.solararc.domain.model.UpcomingSolarEvent
import kotlinx.coroutines.flow.firstOrNull
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class SolarWidgetSnapshot(
    val cityName: String,
    val nextEventLabel: String,
    val countdownLabel: String,
    val nextEventTimeLabel: String,
    val sunriseLabel: String,
    val sunsetLabel: String,
    val daylightProgress: Float,
)

class SolarArcGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = loadSnapshot(context)
        provideContent {
            SolarArcWidgetContent(snapshot)
        }
    }

    private suspend fun loadSnapshot(context: Context): SolarWidgetSnapshot {
        val app = context.applicationContext as? SolarArcApplication
        val locationRepo =
            app?.container?.locationRepository
                ?: LocationRepository(SolarArcDatabase.create(context).savedLocationDao())
        locationRepo.ensureSeeded()
        val active = locationRepo.activeLocation.firstOrNull()
        val coord = active?.toGeoCoordinate() ?: GeoCoordinate(37.7749, -122.4194)
        val zone = active?.resolveZoneId() ?: ZoneId.of("America/Los_Angeles")
        val cityName = active?.name ?: "San Francisco"

        val use24h = app?.container?.userPreferences?.preferences?.firstOrNull()?.use24HourTime ?: false
        val now = ZonedDateTime.now(zone)
        val today = SolarEphemerisEngine.calculateDay(now.toLocalDate(), coord, zone)
        val upcoming = SolarEphemerisEngine.nextPhotographicWindow(now, coord)
        val timeFmt = DateTimeFormatter.ofPattern(if (use24h) "HH:mm" else "h:mm a", Locale.US)

        return SolarWidgetSnapshot(
            cityName = cityName,
            nextEventLabel = upcoming?.let { context.getString(it.eventType.labelRes) }
                ?: context.getString(R.string.widget_solar_transit),
            countdownLabel = formatCountdownText(context, upcoming),
            nextEventTimeLabel = formatWidgetTime(timeFmt, upcoming?.time ?: today.solarNoon),
            sunriseLabel = context.getString(R.string.widget_rise, formatWidgetTime(timeFmt, today.sunrise)),
            sunsetLabel = context.getString(R.string.widget_set, formatWidgetTime(timeFmt, today.sunset)),
            daylightProgress = computeDaylightProgress(today, now),
        )
    }
}

private fun formatWidgetTime(formatter: DateTimeFormatter, time: ZonedDateTime?): String =
    time?.let(formatter::format) ?: "--:--"

private fun formatCountdownText(context: Context, upcoming: UpcomingSolarEvent?): String = if (upcoming == null) {
    context.getString(R.string.widget_polar_window)
} else {
    val mins = (upcoming.countdownSeconds / 60L).coerceAtLeast(0L)
    val hrs = mins / 60L
    val remMins = mins % 60L
    if (hrs > 0) {
        context.getString(R.string.widget_countdown_hm, hrs, remMins)
    } else {
        context.getString(R.string.widget_countdown_m, remMins)
    }
}

private fun computeDaylightProgress(today: SolarDaySummary, now: ZonedDateTime): Float {
    val sunrise = today.sunrise
    val sunset = today.sunset
    return when {
        sunrise != null && sunset != null && sunset.isAfter(sunrise) -> {
            val total = Duration.between(sunrise, sunset).toMinutes().coerceAtLeast(1L).toFloat()
            val elapsed = Duration.between(sunrise, now).toMinutes().toFloat()
            (elapsed / total).coerceIn(0f, 1f)
        }
        today.isPolarDay -> 1f
        else -> 0f
    }
}

@Composable
private fun SolarArcWidgetContent(state: SolarWidgetSnapshot) {
    val bg = Color(0xFF0B1020)
    val surfaceCard = Color(0xFF151D33)
    val gold = Color(0xFFF59E0B)
    val textPrimary = Color(0xFFF1F5F9)
    val textMuted = Color(0xFF94A3B8)

    Column(
        modifier =
        GlanceModifier
            .fillMaxSize()
            .background(bg)
            .cornerRadius(20.dp)
            .clickable(actionStartActivity<MainActivity>())
            .padding(14.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            Text(
                text = state.cityName.uppercase(),
                maxLines = 1,
                style = TextStyle(color = ColorProvider(gold), fontSize = 11.sp, fontWeight = FontWeight.Bold),
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = state.nextEventTimeLabel,
                maxLines = 1,
                style = TextStyle(color = ColorProvider(textMuted), fontSize = 11.sp, fontWeight = FontWeight.Medium),
            )
        }
        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
            text = state.nextEventLabel,
            maxLines = 1,
            style = TextStyle(color = ColorProvider(textPrimary), fontSize = 14.sp, fontWeight = FontWeight.Bold),
        )
        Text(
            text = state.countdownLabel,
            maxLines = 1,
            style = TextStyle(color = ColorProvider(gold), fontSize = 20.sp, fontWeight = FontWeight.Bold),
        )
        Spacer(modifier = GlanceModifier.height(8.dp))
        LinearProgressIndicator(
            progress = state.daylightProgress,
            modifier = GlanceModifier.fillMaxWidth().height(6.dp),
            color = ColorProvider(gold),
            backgroundColor = ColorProvider(surfaceCard),
        )
        Spacer(modifier = GlanceModifier.height(6.dp))
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Text(
                text = state.sunriseLabel,
                style = TextStyle(color = ColorProvider(textMuted), fontSize = 11.sp),
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = state.sunsetLabel,
                style = TextStyle(color = ColorProvider(textMuted), fontSize = 11.sp),
            )
        }
    }
}

class SolarArcGlanceReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SolarArcGlanceWidget()
}

object SolarArcWidgetUpdater {
    suspend fun requestUpdate(context: Context) {
        runCatching {
            SolarArcGlanceWidget().updateAll(context.applicationContext)
        }
    }
}
