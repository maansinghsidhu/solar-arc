package io.appfactory.solararc.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StarRate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.solararc.BuildConfig
import io.appfactory.solararc.data.model.ThemeMode
import io.appfactory.solararc.platform.AccountState
import io.appfactory.solararc.platform.AppTier
import io.appfactory.solararc.ui.viewmodel.SettingsUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    onSyncCloudNow: () -> Unit,
    onRestoreFromCloud: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: (Activity?, String?) -> Unit,
    onDismissDeleteReauth: () -> Unit,
    onToggleProPreview: (Boolean) -> Unit,
    onUpdateDisplay: (ThemeMode?, Boolean?, Boolean?, Boolean?, Boolean?) -> Unit,
    onUpdateSensors: (Boolean?, Boolean?, Double?, Double?) -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: (String) -> Unit,
    onClearExportCache: () -> Unit,
    onShareApp: () -> Unit,
    onOpenLegalDoc: (LegalDocumentType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var deleteDialogStep by rememberSaveable { mutableIntStateOf(0) }
    var showClearCacheDialog by rememberSaveable { mutableStateOf(false) }

    val importLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                val raw =
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                if (!raw.isNullOrBlank()) onImportJson(raw)
            }
        }

    SettingsListContent(
        state = state,
        onOpenAuth = onOpenAuth,
        onOpenSubscription = onOpenSubscription,
        onSyncCloudNow = onSyncCloudNow,
        onRestoreFromCloud = onRestoreFromCloud,
        onToggleProPreview = onToggleProPreview,
        onUpdateDisplay = onUpdateDisplay,
        onUpdateSensors = onUpdateSensors,
        onExportCsv = onExportCsv,
        onExportJson = onExportJson,
        onImportJsonClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
        onRequestLogout = { showLogoutDialog = true },
        onRequestDeleteAccount = { deleteDialogStep = 1 },
        onRequestClearCache = { showClearCacheDialog = true },
        onShareApp = onShareApp,
        onOpenLegalDoc = onOpenLegalDoc,
        modifier = modifier,
    )

    SettingsDialogsHost(
        state = state,
        activity = activity,
        showLogoutDialog = showLogoutDialog,
        deleteDialogStep = deleteDialogStep,
        showClearCacheDialog = showClearCacheDialog,
        onDismissLogout = { showLogoutDialog = false },
        onConfirmLogout = {
            showLogoutDialog = false
            onSignOut()
        },
        onAdvanceDeleteStep = { deleteDialogStep = 2 },
        onConfirmDelete = { act, pwd ->
            deleteDialogStep = 0
            onDeleteAccount(act, pwd)
        },
        onDismissDelete = {
            deleteDialogStep = 0
            onDismissDeleteReauth()
        },
        onDismissClearCache = { showClearCacheDialog = false },
        onConfirmClearCache = {
            showClearCacheDialog = false
            onClearExportCache()
        },
    )
}

@Composable
private fun SettingsListContent(
    state: SettingsUiState,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    onSyncCloudNow: () -> Unit,
    onRestoreFromCloud: () -> Unit,
    onToggleProPreview: (Boolean) -> Unit,
    onUpdateDisplay: (ThemeMode?, Boolean?, Boolean?, Boolean?, Boolean?) -> Unit,
    onUpdateSensors: (Boolean?, Boolean?, Double?, Double?) -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onImportJsonClick: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
    onRequestClearCache: () -> Unit,
    onShareApp: () -> Unit,
    onOpenLegalDoc: (LegalDocumentType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("settings_lazy_list"),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 64.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            AccountAndSyncCard(
                state = state,
                onOpenAuth = onOpenAuth,
                onSyncNow = onSyncCloudNow,
                onRestoreCloud = onRestoreFromCloud,
                onExportJson = onExportJson,
                onImportJsonClick = onImportJsonClick,
                onRequestLogout = onRequestLogout,
                onRequestDeleteAccount = onRequestDeleteAccount,
            )
        }
        item { PlanSummaryCard(state = state, onOpenSubscription = onOpenSubscription) }
        item { DisplaySettingsCard(state = state, onUpdateDisplay = onUpdateDisplay) }
        item { SensorCalibrationCard(state = state, onUpdateSensors = onUpdateSensors) }
        item {
            DataAndPrivacyCard(
                onExportCsv = onExportCsv,
                onExportJson = onExportJson,
                onImportJsonClick = onImportJsonClick,
                onClearCache = onRequestClearCache,
                onOpenLegalDoc = onOpenLegalDoc,
            )
        }
        item {
            AboutAndGrowthCard(
                state = state,
                onShareApp = onShareApp,
                onRateApp = { openExternalUri(context, rateStoreUri(state.isFossBuild)) },
                onSendFeedback = { openExternalUri(context, "https://github.com/maansinghsidhu/solar-arc/issues") },
                onOpenLicenses = { onOpenLegalDoc(LegalDocumentType.OPEN_SOURCE_LICENSES) },
            )
        }
        item { DeveloperPreviewCard(state = state, onTogglePro = onToggleProPreview) }
    }
}

@Composable
private fun SettingsDialogsHost(
    state: SettingsUiState,
    activity: Activity?,
    showLogoutDialog: Boolean,
    deleteDialogStep: Int,
    showClearCacheDialog: Boolean,
    onDismissLogout: () -> Unit,
    onConfirmLogout: () -> Unit,
    onAdvanceDeleteStep: () -> Unit,
    onConfirmDelete: (Activity?, String?) -> Unit,
    onDismissDelete: () -> Unit,
    onDismissClearCache: () -> Unit,
    onConfirmClearCache: () -> Unit,
) {
    if (showLogoutDialog) {
        LogoutConfirmDialog(onConfirm = onConfirmLogout, onDismiss = onDismissLogout)
    }
    if (deleteDialogStep > 0 || state.pendingDeleteReauth != null) {
        DeleteAccountFlowDialog(
            step = deleteDialogStep.coerceAtLeast(1),
            pendingReauth = state.pendingDeleteReauth,
            errorMessage = state.deleteErrorMessage,
            isBusy = state.isAuthBusy,
            activity = activity,
            onAdvanceToStepTwo = onAdvanceDeleteStep,
            onConfirmDelete = onConfirmDelete,
            onDismiss = onDismissDelete,
        )
    }
    if (showClearCacheDialog) {
        ClearCacheConfirmDialog(onConfirm = onConfirmClearCache, onDismiss = onDismissClearCache)
    }
}

@Composable
private fun AccountAndSyncCard(
    state: SettingsUiState,
    onOpenAuth: () -> Unit,
    onSyncNow: () -> Unit,
    onRestoreCloud: () -> Unit,
    onExportJson: () -> Unit,
    onImportJsonClick: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("card_account_sync"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!state.supportsCloudAccount || state.isFossBuild) {
                FossOfflineAccountContent(onExportJson = onExportJson, onImportJsonClick = onImportJsonClick)
            } else {
                when (val acc = state.accountState) {
                    is AccountState.SignedOut -> PlaySignedOutContent(onOpenAuth = onOpenAuth)
                    is AccountState.SignedIn ->
                        PlaySignedInContent(
                            account = acc,
                            lastSyncMs = state.preferences.lastCloudSyncEpochMs,
                            isSyncBusy = state.isSyncBusy,
                            onSyncNow = onSyncNow,
                            onRestoreCloud = onRestoreCloud,
                            onRequestLogout = onRequestLogout,
                            onRequestDeleteAccount = onRequestDeleteAccount,
                        )
                }
            }
        }
    }
}

@Composable
private fun FossOfflineAccountContent(onExportJson: () -> Unit, onImportJsonClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(8.dp))
        Text("Offline Observatory Vault", style = MaterialTheme.typography.titleMedium)
    }
    Text(
        text =
        "100% offline FOSS edition. Zero network requests, zero trackers. Back up your saved locations, " +
            "alignment plans, and alert rules locally anytime.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onExportJson, modifier = Modifier.weight(1f)) {
            Text("Local Backup", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(onClick = onImportJsonClick, modifier = Modifier.weight(1f)) {
            Text("Restore File", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PlaySignedOutContent(onOpenAuth: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(8.dp))
        Text("Account & Cloud Sync", style = MaterialTheme.typography.titleMedium)
    }
    Text(
        text =
        "Optional cloud backup keeps your pinned coordinates, alignment shoot plans, and preferences safe " +
            "across devices. Core tools always work offline.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Button(
        onClick = onOpenAuth,
        modifier = Modifier.fillMaxWidth().testTag("btn_open_auth"),
    ) {
        Text("Sign In / Create Account", maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PlaySignedInContent(
    account: AccountState.SignedIn,
    lastSyncMs: Long?,
    isSyncBusy: Boolean,
    onSyncNow: () -> Unit,
    onRestoreCloud: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
) {
    SignedInProfileHeader(account = account, lastSyncMs = lastSyncMs)

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onSyncNow,
            enabled = !isSyncBusy,
            modifier = Modifier.weight(1f).testTag("btn_sync_now"),
        ) {
            Icon(Icons.Rounded.CloudDone, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isSyncBusy) "Syncing..." else "Sync Now", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onRestoreCloud,
            enabled = !isSyncBusy,
            modifier = Modifier.weight(1f).testTag("btn_restore_cloud"),
        ) {
            Text("Restore Cloud", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton(onClick = onRequestLogout, modifier = Modifier.testTag("btn_logout")) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Log Out")
        }
        TextButton(
            onClick = onRequestDeleteAccount,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.testTag("btn_delete_account"),
        ) {
            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Delete Account")
        }
    }
}

@Composable
private fun SignedInProfileHeader(account: AccountState.SignedIn, lastSyncMs: Long?) {
    val initials =
        account.displayName
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "SA" }
    val syncLabel =
        if (lastSyncMs != null) {
            "Last synced: ${formatEpochTime(lastSyncMs)}"
        } else {
            "Not synced yet — tap Sync Now"
        }

    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier =
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = account.displayName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (account.email.isNotBlank()) {
                Text(
                    text = account.email,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "${account.provider} · $syncLabel",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PlanSummaryCard(state: SettingsUiState, onOpenSubscription: () -> Unit) {
    val isPro = state.tier == AppTier.PRO
    val badgeText =
        when {
            isPro && state.isBillingLive -> "PRO ACTIVE"
            isPro -> "PRO PREVIEW ACTIVE"
            else -> "FREE TIER"
        }
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("card_subscription_summary"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isPro) "SolarArc Pro" else "SolarArc Free",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            Text(
                text =
                if (isPro) {
                    "Live AR Sky-Arc, Shadow & Solar Tilt Optimizer, Alignment Planner, and Custom Alerts are unlocked."
                } else {
                    "Compare Free vs Pro features, view plans, or restore purchases."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onOpenSubscription,
                modifier = Modifier.fillMaxWidth().testTag("btn_open_subscription"),
            ) {
                Text("Manage Plan & Pricing", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun DisplaySettingsCard(
    state: SettingsUiState,
    onUpdateDisplay: (ThemeMode?, Boolean?, Boolean?, Boolean?, Boolean?) -> Unit,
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
                        onClick = { onUpdateDisplay(mode, null, null, null, null) },
                        label = {
                            Text(
                                text = mode.label.substringBefore(" "),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            SettingSwitchRow(
                title = "Material You Dynamic Color",
                subtitle = "Blend system wallpaper tones instead of Observatory Gold",
                checked = prefs.dynamicColorEnabled,
                tag = "switch_dynamic_color",
                onCheckedChange = { onUpdateDisplay(null, it, null, null, null) },
            )
            SettingSwitchRow(
                title = "Metric Units (meters / km)",
                subtitle = "Switch between metric meters and imperial feet",
                checked = prefs.useMetricUnits,
                tag = "switch_metric_units",
                onCheckedChange = { onUpdateDisplay(null, null, it, null, null) },
            )
            SettingSwitchRow(
                title = "24-Hour Astronomical Clock",
                subtitle = "Display ephemeris times in 24h tabular format",
                checked = prefs.use24HourTime,
                tag = "switch_24h_time",
                onCheckedChange = { onUpdateDisplay(null, null, null, it, null) },
            )
            SettingSwitchRow(
                title = "Tactile Scrub Haptics",
                subtitle = "Subtle detents every 15 minutes while scrubbing the sun arc",
                checked = prefs.hapticsEnabled,
                tag = "switch_haptics",
                onCheckedChange = { onUpdateDisplay(null, null, null, null, it) },
            )
        }
    }
}

@Composable
private fun SensorCalibrationCard(
    state: SettingsUiState,
    onUpdateSensors: (Boolean?, Boolean?, Double?, Double?) -> Unit,
) {
    val prefs = state.preferences
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Compass & AR Calibration", style = MaterialTheme.typography.titleMedium)
            SettingSwitchRow(
                title = "Simulated Compass Mode",
                subtitle = "Use manual azimuth slider instead of hardware magnetometer",
                checked = prefs.simulatedCompassEnabled,
                tag = "switch_sim_compass",
                onCheckedChange = { onUpdateSensors(it, null, null, null) },
            )
            SettingSwitchRow(
                title = "Auto WMM2025 Declination",
                subtitle = "Correct magnetic heading to True North offline",
                checked = prefs.autoDeclinationEnabled,
                tag = "switch_auto_decl",
                onCheckedChange = { onUpdateSensors(null, it, null, null) },
            )
            if (!prefs.autoDeclinationEnabled) {
                Text(
                    text = "Manual Declination Offset: %+.1f°".format(prefs.manualDeclinationDeg),
                    style = MaterialTheme.typography.labelLarge,
                )
                Slider(
                    value = prefs.manualDeclinationDeg.toFloat(),
                    onValueChange = { onUpdateSensors(null, false, it.roundToInt().toDouble(), null) },
                    valueRange = -30f..30f,
                )
            }
            Text(
                text = "AR Camera Field of View: ${prefs.arFovDegrees.roundToInt()}°",
                style = MaterialTheme.typography.labelLarge,
            )
            Slider(
                value = prefs.arFovDegrees.toFloat(),
                onValueChange = { onUpdateSensors(null, null, null, it.roundToInt().toDouble()) },
                valueRange = 30f..110f,
            )
        }
    }
}

@Composable
private fun DataAndPrivacyCard(
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onImportJsonClick: () -> Unit,
    onClearCache: () -> Unit,
    onOpenLegalDoc: (LegalDocumentType) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Data & Privacy", style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onExportCsv,
                    modifier = Modifier.weight(1f).testTag("btn_export_csv"),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Daily CSV", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onExportJson,
                    modifier = Modifier.weight(1f).testTag("btn_export_json"),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("JSON Backup", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onImportJsonClick, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Restore JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onClearCache,
                    modifier = Modifier.weight(1f).testTag("btn_clear_cache"),
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Clear Cache", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = { onOpenLegalDoc(LegalDocumentType.PRIVACY_POLICY) },
                    modifier = Modifier.weight(1f).testTag("btn_privacy_policy"),
                ) {
                    Icon(Icons.Rounded.PrivacyTip, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Privacy Policy", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                TextButton(
                    onClick = { onOpenLegalDoc(LegalDocumentType.TERMS_OF_SERVICE) },
                    modifier = Modifier.weight(1f).testTag("btn_terms_of_service"),
                ) {
                    Icon(Icons.Rounded.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Terms of Service", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun AboutAndGrowthCard(
    state: SettingsUiState,
    onShareApp: () -> Unit,
    onRateApp: () -> Unit,
    onSendFeedback: () -> Unit,
    onOpenLicenses: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("About SolarArc", style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onRateApp,
                    modifier = Modifier.weight(1f).testTag("btn_rate_app"),
                ) {
                    Icon(Icons.Rounded.StarRate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Rate", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onShareApp,
                    modifier = Modifier.weight(1f).testTag("btn_share_app"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onSendFeedback,
                    modifier = Modifier.weight(1f).testTag("btn_feedback"),
                ) {
                    Icon(Icons.Rounded.Feedback, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Feedback", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "v${BuildConfig.VERSION_NAME} · ${state.distributionChannel}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                TextButton(onClick = onOpenLicenses, modifier = Modifier.testTag("btn_oss_licenses")) {
                    Text("Licenses")
                }
            }
        }
    }
}

@Composable
private fun DeveloperPreviewCard(state: SettingsUiState, onTogglePro: (Boolean) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val isPro = state.tier == AppTier.PRO

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .testTag("section_developer_preview"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Developer & Tier Preview",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse preview controls" else "Expand preview controls",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingSwitchRow(
                        title = "Preview Mode (Free <-> Pro)",
                        subtitle = if (isPro) "PRO PREVIEW ACTIVE" else "FREE TIER",
                        checked = isPro,
                        tag = "switch_pro_preview",
                        onCheckedChange = onTogglePro,
                    )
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

private fun formatEpochTime(epochMs: Long): String {
    val formatter = DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.US).withZone(ZoneId.systemDefault())
    return formatter.format(Instant.ofEpochMilli(epochMs))
}

private fun rateStoreUri(isFoss: Boolean): String = if (isFoss) {
    "https://github.com/maansinghsidhu/solar-arc"
} else {
    "https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"
}

private fun openExternalUri(context: Context, url: String) {
    val intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    runCatching { context.startActivity(intent) }
}
