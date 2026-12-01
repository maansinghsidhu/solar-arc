package io.appfactory.solararc.ui.screens.settings

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.appfactory.solararc.data.model.ThemeMode
import io.appfactory.solararc.platform.AccountState
import io.appfactory.solararc.platform.AppTier
import io.appfactory.solararc.platform.ProFeature
import io.appfactory.solararc.ui.viewmodel.SettingsUiState
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onToggleProPreview: (Boolean) -> Unit,
    onUpdateDisplay: (ThemeMode?, Boolean?, Boolean?, Boolean?) -> Unit,
    onUpdateSensors: (Boolean?, Boolean?, Double?) -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: (String) -> Unit,
    onToggleAccount: (Activity?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var showTierComparison by remember { mutableStateOf(false) }

    val importLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                val raw =
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                if (!raw.isNullOrBlank()) {
                    onImportJson(raw)
                }
            }
        }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ProPreviewCard(
                state = state,
                onTogglePro = onToggleProPreview,
                onOpenComparison = { showTierComparison = true },
            )
        }
        item { DisplaySettingsCard(state = state, onUpdateDisplay = onUpdateDisplay) }
        item { SensorCalibrationCard(state = state, onUpdateSensors = onUpdateSensors) }
        item {
            ExportAndBackupCard(
                onExportCsv = onExportCsv,
                onExportJson = onExportJson,
                onImportJsonClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
            )
        }
        item {
            PrivacyAndAccountCard(
                state = state,
                onToggleAccount = { onToggleAccount(activity) },
            )
        }
    }

    if (showTierComparison) {
        TierComparisonDialog(
            currentTier = state.tier,
            onTogglePro = onToggleProPreview,
            onDismiss = { showTierComparison = false },
        )
    }
}

@Composable
private fun ProPreviewCard(state: SettingsUiState, onTogglePro: (Boolean) -> Unit, onOpenComparison: () -> Unit) {
    val isPro = state.tier == AppTier.PRO
    val tierBadge =
        if (isPro) {
            "PRO PREVIEW ACTIVE (${state.entitlementSource.name})"
        } else {
            "FREE TIER (${state.entitlementSource.name})"
        }
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("card_pro_preview"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Free <-> Pro Preview", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = tierBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Switch(
                    checked = isPro,
                    onCheckedChange = onTogglePro,
                    modifier = Modifier.testTag("switch_pro_preview"),
                )
            }
            Text(
                text = "Test both tiers locally with zero billing dependencies. Billing live: ${state.isBillingLive}.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onOpenComparison,
                modifier = Modifier.fillMaxWidth().testTag("btn_compare_tiers"),
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Compare Free vs Pro Features")
            }
        }
    }
}

@Composable
private fun DisplaySettingsCard(
    state: SettingsUiState,
    onUpdateDisplay: (ThemeMode?, Boolean?, Boolean?, Boolean?) -> Unit,
) {
    val prefs = state.preferences
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Observatory Theme & Units", style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = prefs.themeMode == mode,
                        onClick = { onUpdateDisplay(mode, null, null, null) },
                        label = { Text(mode.label.substringBefore(" "), maxLines = 1) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            SettingSwitchRow(
                title = "Material You Dynamic Color",
                subtitle = "Blend system wallpaper tones instead of Observatory Gold",
                checked = prefs.dynamicColorEnabled,
                tag = "switch_dynamic_color",
                onCheckedChange = { onUpdateDisplay(null, it, null, null) },
            )
            SettingSwitchRow(
                title = "Metric Units (meters / km)",
                subtitle = "Switch between metric meters and imperial feet",
                checked = prefs.useMetricUnits,
                tag = "switch_metric_units",
                onCheckedChange = { onUpdateDisplay(null, null, it, null) },
            )
            SettingSwitchRow(
                title = "24-Hour Astronomical Clock",
                subtitle = "Display ephemeris times in 24h tabular format",
                checked = prefs.use24HourTime,
                tag = "switch_24h_time",
                onCheckedChange = { onUpdateDisplay(null, null, null, it) },
            )
        }
    }
}

@Composable
private fun SensorCalibrationCard(state: SettingsUiState, onUpdateSensors: (Boolean?, Boolean?, Double?) -> Unit) {
    val prefs = state.preferences
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Compass & Geomagnetic Calibration", style = MaterialTheme.typography.titleMedium)
            SettingSwitchRow(
                title = "Simulated Compass Mode",
                subtitle = "Use manual azimuth slider instead of hardware magnetometer",
                checked = prefs.simulatedCompassEnabled,
                tag = "switch_sim_compass",
                onCheckedChange = { onUpdateSensors(it, null, null) },
            )
            SettingSwitchRow(
                title = "Auto WMM2025 Declination",
                subtitle = "Correct magnetic heading to True North offline",
                checked = prefs.autoDeclinationEnabled,
                tag = "switch_auto_decl",
                onCheckedChange = { onUpdateSensors(null, it, null) },
            )
            if (!prefs.autoDeclinationEnabled) {
                Text(
                    text = "Manual Declination Offset: %+.1f°".format(prefs.manualDeclinationDeg),
                    style = MaterialTheme.typography.labelLarge,
                )
                Slider(
                    value = prefs.manualDeclinationDeg.toFloat(),
                    onValueChange = { onUpdateSensors(null, false, it.roundToInt().toDouble()) },
                    valueRange = -30f..30f,
                )
            }
        }
    }
}

@Composable
private fun ExportAndBackupCard(onExportCsv: () -> Unit, onExportJson: () -> Unit, onImportJsonClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Offline Exports & Backup", style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onExportCsv,
                    modifier = Modifier.weight(1f).testTag("btn_export_csv"),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Daily CSV")
                }
                OutlinedButton(
                    onClick = onExportJson,
                    modifier = Modifier.weight(1f).testTag("btn_export_json"),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("JSON Backup")
                }
            }
            OutlinedButton(onClick = onImportJsonClick, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Restore JSON Backup")
            }
        }
    }
}

@Composable
private fun PrivacyAndAccountCard(state: SettingsUiState, onToggleAccount: () -> Unit) {
    val privacySummary =
        "Channel: ${state.distributionChannel}. Zero internet permission required — all solar, lunar, " +
            "geomagnetic, and shadow math runs locally on-device."
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Offline Privacy Guarantee", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = privacySummary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.AccountCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    val accountText =
                        when (val acc = state.accountState) {
                            is AccountState.SignedOut -> "Local Offline Session"
                            is AccountState.SignedIn -> "${acc.displayName} (${acc.provider})"
                        }
                    Text(accountText, style = MaterialTheme.typography.bodyMedium)
                }
                TextButton(onClick = onToggleAccount) {
                    Text(if (state.accountState is AccountState.SignedIn) "Sign Out" else "Profile Preview")
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
        )
    }
}

@Composable
private fun TierComparisonDialog(currentTier: AppTier, onTogglePro: (Boolean) -> Unit, onDismiss: () -> Unit) {
    val freeHighlights =
        "• NOAA/Meeus Sun & Moon Ephemeris (1900–2100)\n" +
            "• Golden/Blue Hour & Twilights + Time Scrub\n" +
            "• 2D Astrolabe Compass + 574 World Cities\n" +
            "• Glance Home Screen Countdown Widget"
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("SolarArc Free vs Pro") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "FREE (100% Offline, Zero Ads)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(freeHighlights)
                HorizontalDivider()
                Text(
                    text = "PRO PREVIEW",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                ProFeature.entries.forEach { feature ->
                    Text("• ${feature.title}: ${feature.summary}", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onTogglePro(currentTier != AppTier.PRO)
                    onDismiss()
                },
            ) {
                Text(if (currentTier == AppTier.PRO) "Switch to Free" else "Enable Pro Preview")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
