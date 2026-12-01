package io.appfactory.solararc.ui

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.appfactory.solararc.AppContainer
import io.appfactory.solararc.SolarArcApplication
import io.appfactory.solararc.data.model.ThemeMode
import io.appfactory.solararc.ui.screens.compass.CompassAndArScreen
import io.appfactory.solararc.ui.screens.settings.SettingsScreen
import io.appfactory.solararc.ui.screens.today.LocationPickerSheet
import io.appfactory.solararc.ui.screens.today.TodayObservatoryScreen
import io.appfactory.solararc.ui.screens.tools.ToolsStudioScreen
import io.appfactory.solararc.ui.theme.SolarArcTheme
import io.appfactory.solararc.ui.viewmodel.ObservatoryUiState
import io.appfactory.solararc.ui.viewmodel.ObservatoryViewModel
import io.appfactory.solararc.ui.viewmodel.SettingsUiState
import io.appfactory.solararc.ui.viewmodel.SettingsViewModel
import io.appfactory.solararc.ui.viewmodel.ToolsUiState
import io.appfactory.solararc.ui.viewmodel.ToolsViewModel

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

    val observatoryState by observatoryVm.uiState.collectAsStateWithLifecycle()
    val toolsState by toolsVm.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsVm.uiState.collectAsStateWithLifecycle()

    val darkTheme =
        when (settingsState.preferences.themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
        }

    var currentTab by rememberSaveable(initialTab) { mutableStateOf(initialTab) }
    var showLocationSheet by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val activeMessage = observatoryState.statusBanner ?: toolsState.statusMessage ?: settingsState.statusMessage
    LaunchedEffect(activeMessage) {
        if (activeMessage != null) {
            snackbarHostState.showSnackbar(activeMessage)
            observatoryVm.clearStatusBanner()
            toolsVm.unlockOrDismiss(unlockPro = false)
            settingsVm.clearStatusMessage()
        }
    }

    SolarArcTheme(
        darkTheme = darkTheme,
        dynamicColor = settingsState.preferences.dynamicColorEnabled,
    ) {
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
            modifier = modifier,
        )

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
                onAddCustomPin = observatoryVm::addCustomPin,
                onDismiss = { showLocationSheet = false },
            )
        }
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
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar {
                SolarArcTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { onSelectTab(tab) },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag(tab.testTag),
                    )
                }
            }
        },
    ) { innerPadding ->
        val contentModifier = Modifier.fillMaxSize().padding(innerPadding)
        when (currentTab) {
            SolarArcTab.TODAY ->
                TodayObservatoryScreen(
                    state = observatoryState,
                    onSelectDate = { observatoryVm.updateTimeline(date = it) },
                    onScrubMinute = { observatoryVm.updateTimeline(minuteOfDay = it) },
                    onJumpNow = { observatoryVm.updateTimeline(jumpToNow = true) },
                    onOpenLocationPicker = onOpenLocationSheet,
                    modifier = contentModifier,
                )
            SolarArcTab.COMPASS ->
                CompassAndArScreen(
                    state = observatoryState,
                    onScrubMinute = { observatoryVm.updateTimeline(minuteOfDay = it) },
                    onUpdateCompass = { active, heading, pitch ->
                        observatoryVm.updateCompass(active, heading, pitch)
                    },
                    onEnableProPreview = { settingsVm.toggleProPreview(true) },
                    modifier = contentModifier,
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
                    onToggleOrDeleteAlert = toolsVm::toggleOrDeleteAlert,
                    onEnableProPreview = { toolsVm.unlockOrDismiss(unlockPro = true) },
                    modifier = contentModifier,
                )
            SolarArcTab.SETTINGS ->
                SettingsScreen(
                    state = settingsState,
                    onToggleProPreview = settingsVm::toggleProPreview,
                    onUpdateDisplay = settingsVm::updateDisplaySettings,
                    onUpdateSensors = settingsVm::updateSensorSettings,
                    onExportCsv = settingsVm::exportDailyCsv,
                    onExportJson = settingsVm::exportJsonBackup,
                    onImportJson = settingsVm::importJsonBackup,
                    onToggleAccount = settingsVm::toggleAccountSignIn,
                    modifier = contentModifier,
                )
        }
    }
}

private fun resolveContainer(context: Context): AppContainer =
    (context.applicationContext as? SolarArcApplication)?.container ?: AppContainer(context)
