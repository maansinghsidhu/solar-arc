package io.appfactory.solararc.ui.screens.settings

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.solararc.BuildConfig
import io.appfactory.solararc.R
import io.appfactory.solararc.data.model.ThemeMode
import io.appfactory.solararc.platform.AccountState
import io.appfactory.solararc.platform.AppTier
import io.appfactory.solararc.ui.viewmodel.BackupUriReadResult
import io.appfactory.solararc.ui.viewmodel.SettingsUiState
import io.appfactory.solararc.ui.viewmodel.readBoundedUriText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    onImportBackupUri: ((Uri) -> Unit)? = null,
    onReportStatus: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var deleteDialogStep by rememberSaveable { mutableIntStateOf(0) }
    var showClearCacheDialog by rememberSaveable { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }

    val importLauncher =
        rememberBackupImportLauncher(
            onImportJson = onImportJson,
            onImportBackupUri = onImportBackupUri,
            onReportStatus = onReportStatus,
        )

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
        onOpenLanguagePicker = { showLanguageDialog = true },
        onShareApp = onShareApp,
        onOpenLegalDoc = onOpenLegalDoc,
        onReportStatus = onReportStatus,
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
        onReportStatus = onReportStatus,
    )
    if (showLanguageDialog) {
        LanguagePickerDialog(onDismiss = { showLanguageDialog = false })
    }
}

@Composable
private fun rememberBackupImportLauncher(
    onImportJson: (String) -> Unit,
    onImportBackupUri: ((Uri) -> Unit)?,
    onReportStatus: (String) -> Unit,
) = run {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            if (onImportBackupUri != null) {
                onImportBackupUri(uri)
            } else {
                scope.launch {
                    when (val res = withContext(Dispatchers.IO) { readBoundedUriText(context, uri) }) {
                        is BackupUriReadResult.Success -> onImportJson(res.text)
                        BackupUriReadResult.Empty ->
                            onReportStatus(context.getString(R.string.status_backup_empty))
                        BackupUriReadResult.TooLarge ->
                            onReportStatus(context.getString(R.string.status_backup_too_large))
                        BackupUriReadResult.ReadError ->
                            onReportStatus(context.getString(R.string.status_backup_read_failed))
                    }
                }
            }
        }
    }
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
    onOpenLanguagePicker: () -> Unit,
    onShareApp: () -> Unit,
    onOpenLegalDoc: (LegalDocumentType) -> Unit,
    onReportStatus: (String) -> Unit,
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
        item { LanguageSectionCard(onOpenLanguagePicker = onOpenLanguagePicker) }
        item { DisplaySettingsCard(state = state, onUpdateDisplay = onUpdateDisplay) }
        item { SensorCalibrationCard(state = state, onUpdateSensors = onUpdateSensors) }
        item {
            DataAndPrivacyCard(
                showAccountDeleteWebLink = state.supportsCloudAccount && !state.isFossBuild,
                onExportCsv = onExportCsv,
                onExportJson = onExportJson,
                onImportJsonClick = onImportJsonClick,
                onClearCache = onRequestClearCache,
                onOpenLegalDoc = onOpenLegalDoc,
                onOpenPrivacyWeb = { openExternalUri(context, StudioHubLinks.PRIVACY_POLICY, onReportStatus) },
                onOpenDeleteAccountWeb = { openExternalUri(context, StudioHubLinks.DELETE_ACCOUNT, onReportStatus) },
            )
        }
        item {
            AboutAndGrowthCard(
                state = state,
                onShareApp = onShareApp,
                onRateApp = { openExternalUri(context, rateStoreUri(state.isFossBuild), onReportStatus) },
                onSendFeedback = {
                    openExternalUri(context, "https://github.com/maansinghsidhu/solar-arc/issues", onReportStatus)
                },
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
    onReportStatus: (String) -> Unit,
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
            onOpenUrlFailed = onReportStatus,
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
        Text(stringResource(R.string.settings_foss_vault_title), style = MaterialTheme.typography.titleMedium)
    }
    Text(
        text = stringResource(R.string.settings_foss_vault_body),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = onExportJson,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_foss_local_backup"),
        ) {
            Text(
                stringResource(R.string.settings_btn_local_backup),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedButton(
            onClick = onImportJsonClick,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_foss_restore_file"),
        ) {
            Text(
                stringResource(R.string.settings_btn_restore_file),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PlaySignedOutContent(onOpenAuth: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.settings_account_sync_title), style = MaterialTheme.typography.titleMedium)
    }
    Text(
        text = stringResource(R.string.settings_account_sync_body),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Button(
        onClick = onOpenAuth,
        modifier = Modifier.fillMaxWidth().testTag("btn_open_auth"),
    ) {
        Text(stringResource(R.string.settings_btn_sign_in_create), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            Text(
                stringResource(if (isSyncBusy) R.string.settings_btn_syncing else R.string.settings_btn_sync_now),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedButton(
            onClick = onRestoreCloud,
            enabled = !isSyncBusy,
            modifier = Modifier.weight(1f).testTag("btn_restore_cloud"),
        ) {
            Text(stringResource(R.string.settings_btn_restore_cloud), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton(onClick = onRequestLogout, modifier = Modifier.testTag("btn_logout")) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.settings_btn_logout))
        }
        TextButton(
            onClick = onRequestDeleteAccount,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.testTag("btn_delete_account"),
        ) {
            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.settings_btn_delete_account))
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
            stringResource(R.string.settings_last_synced, formatEpochTime(lastSyncMs))
        } else {
            stringResource(R.string.settings_not_synced)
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
        stringResource(
            when {
                isPro && state.isBillingLive -> R.string.plan_badge_pro_active
                isPro -> R.string.plan_badge_pro_preview
                else -> R.string.plan_badge_free_tier
            },
        )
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
                            text = stringResource(if (isPro) R.string.plan_name_pro else R.string.plan_name_free),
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
                stringResource(
                    if (isPro) R.string.settings_plan_pro_summary else R.string.settings_plan_free_summary,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onOpenSubscription,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_open_subscription"),
            ) {
                Text(
                    stringResource(R.string.settings_btn_manage_plan_pricing),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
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
            Text(stringResource(R.string.settings_theme_units_title), style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val colors = MaterialTheme.colorScheme
                ThemeMode.entries.forEach { mode ->
                    val isSelected = prefs.themeMode == mode
                    Surface(
                        onClick = { onUpdateDisplay(mode, null, null, null, null) },
                        shape = MaterialTheme.shapes.small,
                        color = if (isSelected) colors.secondaryContainer else colors.surface,
                        border = if (isSelected) null else BorderStroke(1.dp, colors.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 36.dp)
                            .semantics { selected = isSelected }
                            .testTag("chip_theme_${mode.name.lowercase()}"),
                    ) {
                        Text(
                            text = stringResource(mode.chipLabelRes),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) colors.onSecondaryContainer else colors.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
                        )
                    }
                }
            }
            SettingSwitchRow(
                title = stringResource(R.string.settings_dynamic_color_title),
                subtitle = stringResource(R.string.settings_dynamic_color_sub),
                checked = prefs.dynamicColorEnabled,
                tag = "switch_dynamic_color",
                onCheckedChange = { onUpdateDisplay(null, it, null, null, null) },
            )
            SettingSwitchRow(
                title = stringResource(R.string.settings_metric_title),
                subtitle = stringResource(R.string.settings_metric_sub),
                checked = prefs.useMetricUnits,
                tag = "switch_metric_units",
                onCheckedChange = { onUpdateDisplay(null, null, it, null, null) },
            )
            SettingSwitchRow(
                title = stringResource(R.string.settings_clock24_title),
                subtitle = stringResource(R.string.settings_clock24_sub),
                checked = prefs.use24HourTime,
                tag = "switch_24h_time",
                onCheckedChange = { onUpdateDisplay(null, null, null, it, null) },
            )
            SettingSwitchRow(
                title = stringResource(R.string.settings_haptics_title),
                subtitle = stringResource(R.string.settings_haptics_sub),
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
            Text(stringResource(R.string.settings_calibration_title), style = MaterialTheme.typography.titleMedium)
            SettingSwitchRow(
                title = stringResource(R.string.settings_sim_compass_title),
                subtitle = stringResource(R.string.settings_sim_compass_sub),
                checked = prefs.simulatedCompassEnabled,
                tag = "switch_sim_compass",
                onCheckedChange = { onUpdateSensors(it, null, null, null) },
            )
            SettingSwitchRow(
                title = stringResource(R.string.settings_auto_decl_title),
                subtitle = stringResource(R.string.settings_auto_decl_sub),
                checked = prefs.autoDeclinationEnabled,
                tag = "switch_auto_decl",
                onCheckedChange = { onUpdateSensors(null, it, null, null) },
            )
            if (!prefs.autoDeclinationEnabled) {
                Text(
                    text =
                    stringResource(
                        R.string.settings_manual_decl_label,
                        "%+.1f".format(prefs.manualDeclinationDeg),
                    ),
                    style = MaterialTheme.typography.labelLarge,
                )
                Slider(
                    value = prefs.manualDeclinationDeg.toFloat(),
                    onValueChange = { onUpdateSensors(null, false, it.roundToInt().toDouble(), null) },
                    valueRange = -30f..30f,
                    modifier = Modifier.testTag("slider_manual_decl"),
                )
            }
            Text(
                text = stringResource(R.string.settings_ar_fov_label, prefs.arFovDegrees.roundToInt()),
                style = MaterialTheme.typography.labelLarge,
            )
            Slider(
                value = prefs.arFovDegrees.toFloat(),
                onValueChange = { onUpdateSensors(null, null, null, it.roundToInt().toDouble()) },
                valueRange = 30f..110f,
                modifier = Modifier.testTag("slider_ar_fov"),
            )
        }
    }
}

@Composable
private fun DataAndPrivacyCard(
    showAccountDeleteWebLink: Boolean,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onImportJsonClick: () -> Unit,
    onClearCache: () -> Unit,
    onOpenLegalDoc: (LegalDocumentType) -> Unit,
    onOpenPrivacyWeb: () -> Unit,
    onOpenDeleteAccountWeb: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.settings_data_privacy_title), style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onExportCsv,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_export_csv"),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.settings_btn_daily_csv),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onExportJson,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_export_json"),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.settings_btn_json_backup),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onImportJsonClick,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_restore_json"),
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.settings_btn_restore_json),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onClearCache,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_clear_cache"),
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.settings_btn_clear_cache),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            DataAndPrivacyLegalRow(
                showAccountDeleteWebLink = showAccountDeleteWebLink,
                onOpenLegalDoc = onOpenLegalDoc,
                onOpenPrivacyWeb = onOpenPrivacyWeb,
                onOpenDeleteAccountWeb = onOpenDeleteAccountWeb,
            )
        }
    }
}

@Composable
private fun DataAndPrivacyLegalRow(
    showAccountDeleteWebLink: Boolean,
    onOpenLegalDoc: (LegalDocumentType) -> Unit,
    onOpenPrivacyWeb: () -> Unit,
    onOpenDeleteAccountWeb: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(
            onClick = { onOpenLegalDoc(LegalDocumentType.PRIVACY_POLICY) },
            modifier = Modifier.weight(1f).testTag("btn_privacy_policy"),
        ) {
            Icon(Icons.Rounded.PrivacyTip, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.settings_btn_privacy), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        TextButton(
            onClick = { onOpenLegalDoc(LegalDocumentType.TERMS_OF_SERVICE) },
            modifier = Modifier.weight(1f).testTag("btn_terms_of_service"),
        ) {
            Icon(Icons.Rounded.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.settings_btn_terms), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    TextButton(
        onClick = onOpenPrivacyWeb,
        modifier = Modifier.fillMaxWidth().testTag("btn_settings_privacy_web"),
    ) {
        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.legal_btn_privacy_web), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    if (showAccountDeleteWebLink) {
        TextButton(
            onClick = onOpenDeleteAccountWeb,
            modifier = Modifier.fillMaxWidth().testTag("btn_account_delete_web_link"),
        ) {
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.dialog_delete_web_link), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutAndGrowthCard(
    state: SettingsUiState,
    onShareApp: () -> Unit,
    onRateApp: () -> Unit,
    onSendFeedback: () -> Unit,
    onOpenLicenses: () -> Unit,
) {
    val channelLabel =
        stringResource(
            if (state.isFossBuild) R.string.distribution_channel_foss else R.string.distribution_channel_play,
        )
    val btnPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.settings_about_title), style = MaterialTheme.typography.titleMedium)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onRateApp,
                    contentPadding = btnPadding,
                    modifier = Modifier.testTag("btn_rate_app"),
                ) {
                    Icon(Icons.Rounded.StarRate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.settings_btn_rate), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onShareApp,
                    contentPadding = btnPadding,
                    modifier = Modifier.testTag("btn_share_app"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.settings_btn_share), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onSendFeedback,
                    contentPadding = btnPadding,
                    modifier = Modifier.testTag("btn_feedback"),
                ) {
                    Icon(Icons.Rounded.Feedback, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.settings_btn_feedback), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "v${BuildConfig.VERSION_NAME} · $channelLabel",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                TextButton(onClick = onOpenLicenses, modifier = Modifier.testTag("btn_oss_licenses")) {
                    Text(stringResource(R.string.settings_btn_licenses))
                }
            }
        }
    }
}

@Composable
private fun DeveloperPreviewCard(state: SettingsUiState, onTogglePro: (Boolean) -> Unit) {
    if (!BuildConfig.DEBUG && BuildConfig.FLAVOR != "foss") return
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
                    .heightIn(min = 48.dp)
                    .clickable { expanded = !expanded }
                    .testTag("section_developer_preview"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.settings_dev_preview_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription =
                    stringResource(
                        if (expanded) {
                            R.string.settings_cd_collapse_preview
                        } else {
                            R.string.settings_cd_expand_preview
                        },
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingSwitchRow(
                        title = stringResource(R.string.settings_dev_preview_switch),
                        subtitle =
                        stringResource(
                            if (isPro) R.string.plan_badge_pro_preview else R.string.plan_badge_free_tier,
                        ),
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
    val formatter = DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.getDefault()).withZone(ZoneId.systemDefault())
    return formatter.format(Instant.ofEpochMilli(epochMs))
}

private fun rateStoreUri(isFoss: Boolean): String = if (isFoss) {
    "https://github.com/maansinghsidhu/solar-arc"
} else {
    "https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"
}
