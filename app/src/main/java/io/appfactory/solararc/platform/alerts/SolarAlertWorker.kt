package io.appfactory.solararc.platform.alerts

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.appfactory.solararc.MainActivity
import io.appfactory.solararc.R
import io.appfactory.solararc.SolarArcApplication
import io.appfactory.solararc.data.model.NotificationRule
import io.appfactory.solararc.domain.math.AlertTriggerCalculator
import io.appfactory.solararc.platform.widget.SolarArcWidgetUpdater
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class SolarAlertWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val locationName =
            inputData.getString(KEY_LOCATION_NAME)
                ?: applicationContext.getString(R.string.alert_default_location)
        val eventLabel =
            inputData.getString(KEY_EVENT_LABEL)
                ?: applicationContext.getString(R.string.alert_default_event)
        val leadMinutes = inputData.getInt(KEY_LEAD_MINUTES, 15)

        SolarAlertScheduler.ensureNotificationChannel(applicationContext)
        postNotificationIfPermitted(locationName, eventLabel, leadMinutes)
        SolarArcWidgetUpdater.requestUpdate(applicationContext)

        val app = applicationContext as? SolarArcApplication
        if (app != null) {
            val rules = app.container.database.notificationRuleDao().getAllOnce()
            val domainRules =
                rules.map {
                    NotificationRule(
                        id = it.id,
                        locationId = it.locationId,
                        locationName = it.locationName,
                        latitudeDeg = it.latitudeDeg,
                        longitudeDeg = it.longitudeDeg,
                        timezoneId = it.timezoneId,
                        eventType = it.eventType,
                        leadMinutes = it.leadMinutes,
                        enabled = it.enabled,
                        createdAtEpochMs = it.createdAtEpochMs,
                    )
                }
            SolarAlertScheduler.syncAlerts(applicationContext, domainRules)
        }
        return Result.success()
    }

    private fun postNotificationIfPermitted(locationName: String, eventLabel: String, leadMinutes: Int) {
        val hasPermission =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    applicationContext,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        if (!hasPermission) return

        val openIntent = Intent(applicationContext, MainActivity::class.java)
        val pendingIntent =
            PendingIntent.getActivity(
                applicationContext,
                201,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        val bodyText =
            if (leadMinutes > 0) {
                applicationContext.getString(R.string.alert_body_lead, eventLabel, locationName, leadMinutes)
            } else {
                applicationContext.getString(R.string.alert_body_now, eventLabel, locationName)
            }

        val notification =
            NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_shortcut_sun)
                .setContentTitle(applicationContext.getString(R.string.alert_notif_title, eventLabel))
                .setContentText(bodyText)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

        val notifId = NOTIFICATION_ID + (("$locationName|$eventLabel").hashCode() and 0x0FFF)
        NotificationManagerCompat.from(applicationContext).notify(notifId, notification)
    }

    companion object {
        const val CHANNEL_ID = "solar_arc_alerts"
        const val NOTIFICATION_ID = 4101
        const val KEY_LOCATION_NAME = "location_name"
        const val KEY_EVENT_LABEL = "event_label"
        const val KEY_LEAD_MINUTES = "lead_minutes"
    }
}

object SolarAlertScheduler {
    private const val UNIQUE_WORK_NAME = "solar_arc_next_celestial_alert"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val channel =
                NotificationChannel(
                    SolarAlertWorker.CHANNEL_ID,
                    context.getString(R.string.alert_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = context.getString(R.string.alert_channel_desc)
                }
            manager?.createNotificationChannel(channel)
        }
    }

    fun syncAlerts(context: Context, rules: List<NotificationRule>) {
        val workManager = runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull()
        val nextPair =
            if (workManager != null) {
                findEarliestAlert(rules.filter { it.enabled })
            } else {
                null
            }

        if (workManager != null && nextPair == null) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
        } else if (workManager != null && nextPair != null) {
            val (rule, _, delayMs) = nextPair
            val input =
                Data.Builder()
                    .putString(SolarAlertWorker.KEY_LOCATION_NAME, rule.locationName)
                    .putString(SolarAlertWorker.KEY_EVENT_LABEL, context.getString(rule.eventType.labelRes))
                    .putInt(SolarAlertWorker.KEY_LEAD_MINUTES, rule.leadMinutes)
                    .build()

            val request =
                OneTimeWorkRequestBuilder<SolarAlertWorker>()
                    .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                    .setInputData(input)
                    .build()

            workManager.enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
        }
    }

    private fun findEarliestAlert(enabled: List<NotificationRule>): Triple<NotificationRule, ZonedDateTime, Long>? =
        enabled
            .mapNotNull { rule ->
                val zone = rule.resolveZoneId()
                val now = ZonedDateTime.now(zone)
                val fireAt =
                    AlertTriggerCalculator.nextTriggerTime(
                        eventType = rule.eventType,
                        leadMinutes = rule.leadMinutes,
                        coordinate = rule.toGeoCoordinate(),
                        zoneId = zone,
                        now = now,
                    )
                fireAt?.let { Triple(rule, it, Duration.between(now, it).toMillis().coerceAtLeast(1_000L)) }
            }
            .minByOrNull { it.third }
}
