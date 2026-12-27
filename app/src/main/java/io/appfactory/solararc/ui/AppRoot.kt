package io.appfactory.solararc.ui

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.appfactory.solararc.AppContainer
import io.appfactory.solararc.R
import io.appfactory.solararc.SolarArcApplication
import io.appfactory.solararc.data.model.ThemeMode
import io.appfactory.solararc.ui.screens.auth.AuthScreen
import io.appfactory.solararc.ui.screens.compass.CompassAndArScreen
import io.appfactory.solararc.ui.screens.settings.LegalDocumentDialog
import io.appfactory.solararc.ui.screens.settings.LegalDocumentType
import io.appfactory.solararc.ui.screens.settings.SettingsScreen
import io.appfactory.solararc.ui.screens.settings.SubscriptionScreen
import io.appfactory.solararc.ui.screens.today.LocationPickerSheet
import io.appfactory.solararc.ui.screens.today.TodayObservatoryScreen
import io.appfactory.solararc.ui.screens.tools.ToolsStudioScreen
import io.appfactory.solararc.ui.theme.SolarArcTheme
import io.appfactory.solararc.ui.viewmodel.AuthUiState
import io.appfactory.solararc.ui.viewmodel.AuthViewModel
import io.appfactory.solararc.ui.viewmodel.ObservatoryUiState
import io.appfactory.solararc.ui.viewmodel.ObservatoryViewModel
import io.appfactory.solararc.ui.viewmodel.SettingsDataAction
import io.appfactory.solararc.ui.viewmodel.SettingsUiState
import io.appfactory.solararc.ui.viewmodel.SettingsViewModel
import io.appfactory.solararc.ui.viewmodel.ToolsUiState
import io.appfactory.solararc.ui.viewmodel.ToolsViewModel
import android.graphics.Color as AndroidColor

@Composable
fun AppRoot(
    initialTab: SolarArcTab = SolarArcTab.TODAY,
    containerOverride: AppContainer? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val container = remember(containerOverride) { containerOverride ?: resolveContainer(context) }

    val observatoryVm: ObservatoryViewModel = viewModel(factory = ObservatoryViewModel.factory(container, context))
    val toolsVm: ToolsViewModel = viewModel(factory = ToolsViewModel.factory(container, context))
    val settingsVm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(container, context))
    val authVm: AuthViewModel = viewModel(factory = AuthViewModel.factory(container, context))

    val observatoryState by observatoryVm.uiState.collectAsStateWithLifecycle()
    val toolsState by toolsVm.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsVm.uiState.collectAsStateWithLifecycle()
    val authState by authVm.uiState.collectAsStateWithLifecycle()

    val darkTheme = resolveDarkTheme(settingsState.preferences.themeMode)
    SystemBarThemeEffect(darkTheme = darkTheme)

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, settingsVm) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    settingsVm.refreshEntitlements()
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    SnackbarBannerEffect(
        snackbarHostState = snackbarHostState,
        observatoryVm = observatoryVm,
        toolsVm = toolsVm,
        settingsVm = settingsVm,
        authVm = authVm,
        observatoryState = observatoryState,
        toolsState = toolsState,
        settingsState = settingsState,
        authState = authState,
    )

    SolarArcTheme(
        darkTheme = darkTheme,
        dynamicColor = settingsState.preferences.dynamicColorEnabled,
    ) {
        AppRootScreenHost(
            initialTab = initialTab,
            observatoryVm = observatoryVm,
            toolsVm = toolsVm,
            settingsVm = settingsVm,
            authVm = authVm,
            observatoryState = observatoryState,
            toolsState = toolsState,
            settingsState = settingsState,
            authState = authState,
            snackbarHostState = snackbarHostState,
            modifier = modifier,
        )
    }
}

@Composable
private fun resolveDarkTheme(themeMode: ThemeMode): Boolean = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
}

@Composable
private fun SystemBarThemeEffect(darkTheme: Boolean) {
    val context = LocalContext.current
    LaunchedEffect(darkTheme) {
        val activity = context as? ComponentActivity ?: return@LaunchedEffect
        runCatching {
            val barStyle =
                if (darkTheme) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
            activity.enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        }
    }
}

@Composable
private fun SnackbarBannerEffect(
    snackbarHostState: SnackbarHostState,
    observatoryVm: ObservatoryViewModel,
    toolsVm: ToolsViewModel,
    settingsVm: SettingsViewModel,
    authVm: AuthViewModel,
    observatoryState: ObservatoryUiState,
    toolsState: ToolsUiState,
    settingsState: SettingsUiState,
    authState: AuthUiState,
) {
    val activeEntry: Pair<String, () -> Unit>? =
        observatoryState.statusBanner?.let { it to observatoryVm::clearStatusBanner }
            ?: toolsState.statusMessage?.let { it to { toolsVm.unlockOrStatus(message = null) } }
            ?: settingsState.statusMessage?.let { it to { settingsVm.clearTransientState(clearStatus = true) } }
            ?: authState.statusMessage?.let { it to authVm::clearStatusMessage }

    LaunchedEffect(activeEntry?.first) {
        if (activeEntry != null) {
            snackbarHostState.showSnackbar(activeEntry.first)
            activeEntry.second()
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun AppRootScreenHost(
    initialTab: SolarArcTab,
    observatoryVm: ObservatoryViewModel,
    toolsVm: ToolsViewModel,
    settingsVm: SettingsViewModel,
    authVm: AuthViewModel,
    observatoryState: ObservatoryUiState,
    toolsState: ToolsUiState,
    settingsState: SettingsUiState,
    authState: AuthUiState,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    var currentTab by rememberSaveable(initialTab) { mutableStateOf(initialTab) }
    var showLocationSheet by rememberSaveable { mutableStateOf(false) }
    var showAuthScreen by rememberSaveable { mutableStateOf(false) }
    var showSubscriptionScreen by rememberSaveable { mutableStateOf(false) }
    var activeLegalDoc by rememberSaveable { mutableStateOf<LegalDocumentType?>(null) }

    Box(modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true }) {
        when {
            showAuthScreen && settingsState.supportsCloudAccount && !settingsState.isFossBuild -> {
                AuthScreen(
                    state = authState,
                    onGoogleSignIn = { act -> authVm.signInWithGoogle(act) { showAuthScreen = false } },
                    onEmailSignIn = { email, pass -> authVm.signInWithEmail(email, pass) { showAuthScreen = false } },
                    onEmailSignUp = { name, email, pass ->
                        authVm.signUpWithEmail(name, email, pass) { showAuthScreen = false }
                    },
                    onSendPasswordReset = authVm::sendPasswordReset,
                    onClearError = authVm::clearError,
                    onContinueOffline = { showAuthScreen = false },
                )
            }
            showSubscriptionScreen -> {
                SubscriptionScreen(
                    state = settingsState,
                    onSelectPlan = settingsVm::selectBillingPlan,
                    onPurchasePlan = settingsVm::purchasePlan,
                    onToggleProPreview = settingsVm::toggleProPreview,
                    onRestorePurchases = settingsVm::restorePurchases,
                    onOpenLegalDoc = { activeLegalDoc = it },
                    onBack = { showSubscriptionScreen = false },
                )
            }
            else -> {
                SolarArcMainScaffold(
                    currentTab = currentTab,
                    onSelectTab = { currentTab = it },
                    snackbarHostState = snackbarHostState,
                    observatoryVm = observatoryVm,
                    toolsVm = toolsVm,
                    settingsVm = settingsVm,
                    observatoryState = observatoryState,
                    toolsState = toolsState,
                    settingsState = settingsState,
                    onOpenLocationSheet = { showLocationSheet = true },
                    onOpenAuth = { showAuthScreen = true },
                    onOpenSubscription = { showSubscriptionScreen = true },
                    onOpenLegalDoc = { activeLegalDoc = it },
                )
            }
        }
    }

    AppRootOverlays(
        showLocationSheet = showLocationSheet,
        activeLegalDoc = activeLegalDoc,
        isFossBuild = settingsState.isFossBuild,
        observatoryState = observatoryState,
        observatoryVm = observatoryVm,
        onDismissLocationSheet = {
            showLocationSheet = false
            observatoryVm.updateCitySearch("")
        },
        onDismissLegalDoc = { activeLegalDoc = null },
        onOpenUrlFailed = { msg -> settingsVm.clearTransientState(statusMessage = msg) },
    )
}

@Composable
private fun AppRootOverlays(
    showLocationSheet: Boolean,
    activeLegalDoc: LegalDocumentType?,
    isFossBuild: Boolean,
    observatoryState: ObservatoryUiState,
    observatoryVm: ObservatoryViewModel,
    onDismissLocationSheet: () -> Unit,
    onDismissLegalDoc: () -> Unit,
    onOpenUrlFailed: (String) -> Unit,
) {
    if (showLocationSheet) {
        LocationPickerSheet(
            locations = observatoryState.locations,
            searchQuery = observatoryState.citySearchQuery,
            searchResults = observatoryState.citySearchResults,
            onQueryChange = observatoryVm::updateCitySearch,
            onSelectSaved = { observatoryVm.manageSavedLocation(it, delete = false) },
            onDeleteSaved = { observatoryVm.manageSavedLocation(it, delete = true) },
            onPinCity = observatoryVm::pinAndActivateCity,
            onRequestGps = observatoryVm::captureDeviceGpsLocation,
            onGpsPermissionDenied = observatoryVm::reportLocationPermissionDenied,
            onAddCustomPin = observatoryVm::addCustomPin,
            onDismiss = onDismissLocationSheet,
        )
    }

    activeLegalDoc?.let { doc ->
        LegalDocumentDialog(
            docType = doc,
            isFossBuild = isFossBuild,
            onDismiss = onDismissLegalDoc,
            onOpenUrlFailed = onOpenUrlFailed,
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun SolarArcMainScaffold(
    currentTab: SolarArcTab,
    onSelectTab: (SolarArcTab) -> Unit,
    snackbarHostState: SnackbarHostState,
    observatoryVm: ObservatoryViewModel,
    toolsVm: ToolsViewModel,
    settingsVm: SettingsViewModel,
    observatoryState: ObservatoryUiState,
    toolsState: ToolsUiState,
    settingsState: SettingsUiState,
    onOpenLocationSheet: () -> Unit,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenLegalDoc: (LegalDocumentType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeInsets =
        WindowInsets.systemBars.union(
            WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal),
        )
    Scaffold(
        modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
        contentWindowInsets = safeInsets,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar {
                SolarArcTab.entries.forEach { tab ->
                    val tabLabel = stringResource(tab.labelRes)
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { onSelectTab(tab) },
                        icon = { Icon(tab.icon, contentDescription = tabLabel) },
                        label = { Text(tabLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag(tab.testTag),
                    )
                }
            }
        },
    ) { innerPadding ->
        TabDestinationContent(
            currentTab = currentTab,
            observatoryVm = observatoryVm,
            toolsVm = toolsVm,
            settingsVm = settingsVm,
            observatoryState = observatoryState,
            toolsState = toolsState,
            settingsState = settingsState,
            onOpenLocationSheet = onOpenLocationSheet,
            onOpenAuth = onOpenAuth,
            onOpenSubscription = onOpenSubscription,
            onOpenLegalDoc = onOpenLegalDoc,
            modifier = Modifier.fillMaxSize().padding(innerPadding),
        )
    }
}

@Composable
private fun TabDestinationContent(
    currentTab: SolarArcTab,
    observatoryVm: ObservatoryViewModel,
    toolsVm: ToolsViewModel,
    settingsVm: SettingsViewModel,
    observatoryState: ObservatoryUiState,
    toolsState: ToolsUiState,
    settingsState: SettingsUiState,
    onOpenLocationSheet: () -> Unit,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenLegalDoc: (LegalDocumentType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    when (currentTab) {
        SolarArcTab.TODAY ->
            TodayObservatoryScreen(
                state = observatoryState,
                onSelectDate = { observatoryVm.updateTimeline(date = it) },
                onScrubMinute = { observatoryVm.updateTimeline(minuteOfDay = it) },
                onJumpNow = { observatoryVm.updateTimeline(jumpToNow = true) },
                onOpenLocationPicker = onOpenLocationSheet,
                modifier = modifier,
            )
        SolarArcTab.COMPASS ->
            CompassAndArScreen(
                state = observatoryState,
                onScrubMinute = { observatoryVm.updateTimeline(minuteOfDay = it) },
                onUpdateCompass = { active, heading, pitch ->
                    observatoryVm.updateCompass(active, heading, pitch)
                },
                onEnableProPreview = { settingsVm.toggleProPreview(true) },
                modifier = modifier,
            )
        SolarArcTab.TOOLS ->
            ToolsStudioScreen(
                state = toolsState,
                onSelectSubTab = toolsVm::selectSubTab,
                onUpdateShadow = toolsVm::updateShadowInputs,
                onUpdateAlignment = toolsVm::updateAlignmentInputs,
                onRunAlignmentSearch = toolsVm::runAlignmentSearch,
                onExportIcs = toolsVm::exportMatchesOrPlanToIcs,
                onDeletePlan = toolsVm::deleteShootPlan,
                onConfigureAlert = toolsVm::configureAlertDraft,
                onSaveAlert = toolsVm::saveAndScheduleAlert,
                onAlertPermissionDenied = {
                    toolsVm.unlockOrStatus(message = context.getString(R.string.tools_alert_permission_required))
                },
                onToggleOrDeleteAlert = toolsVm::toggleOrDeleteAlert,
                onEnableProPreview = { toolsVm.unlockOrStatus(unlockPro = true) },
                modifier = modifier,
            )
        SolarArcTab.SETTINGS ->
            SettingsScreen(
                state = settingsState,
                onOpenAuth = onOpenAuth,
                onOpenSubscription = onOpenSubscription,
                onSyncCloudNow = { settingsVm.syncCloud(restore = false) },
                onRestoreFromCloud = { settingsVm.syncCloud(restore = true) },
                onSignOut = settingsVm::signOut,
                onDeleteAccount = settingsVm::requestDeleteAccount,
                onDismissDeleteReauth = { settingsVm.clearTransientState(dismissReauth = true) },
                onToggleProPreview = settingsVm::toggleProPreview,
                onUpdateDisplay = settingsVm::updateDisplaySettings,
                onUpdateSensors = settingsVm::updateSensorSettings,
                onExportCsv = { settingsVm.performDataAction(SettingsDataAction.EXPORT_DAILY_CSV) },
                onExportJson = { settingsVm.performDataAction(SettingsDataAction.EXPORT_JSON_BACKUP) },
                onImportJson = { raw -> settingsVm.importJsonBackup(rawJson = raw) },
                onClearExportCache = { settingsVm.performDataAction(SettingsDataAction.CLEAR_EXPORT_CACHE) },
                onShareApp = { settingsVm.performDataAction(SettingsDataAction.SHARE_APP) },
                onOpenLegalDoc = onOpenLegalDoc,
                onImportBackupUri = { uri -> settingsVm.importJsonBackup(uri = uri) },
                onReportStatus = { msg -> settingsVm.clearTransientState(statusMessage = msg) },
                modifier = modifier,
            )
    }
}

private fun resolveContainer(context: Context): AppContainer =
    (context.applicationContext as? SolarArcApplication)?.container ?: AppContainer(context)
