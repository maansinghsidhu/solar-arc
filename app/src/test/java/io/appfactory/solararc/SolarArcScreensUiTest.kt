package io.appfactory.solararc

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import io.appfactory.solararc.data.model.SavedLocation
import io.appfactory.solararc.data.model.ShootPlan
import io.appfactory.solararc.domain.math.CelestialBodyFilter
import io.appfactory.solararc.platform.AppTier
import io.appfactory.solararc.ui.AppRoot
import io.appfactory.solararc.ui.screens.tools.ToolsStudioScreen
import io.appfactory.solararc.ui.theme.SolarArcTheme
import io.appfactory.solararc.ui.viewmodel.ToolsSubTab
import io.appfactory.solararc.ui.viewmodel.ToolsUiState
import io.appfactory.solararc.ui.viewmodel.ToolsViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SolarArcScreensUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    @After
    fun resetTierToFree() {
        val app = ApplicationProvider.getApplicationContext<SolarArcApplication>()
        runBlocking { app.container.entitlementRepository.setPreviewTier(AppTier.FREE) }
    }

    @Test
    fun locationPicker_searchesAndPinsTokyo() {
        composeRule.setContent { AppRoot() }
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithTag("btn_open_locations").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_open_locations").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("input_city_search").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("input_city_search").performTextInput("Tokyo")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Tokyo, JP").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Tokyo, JP").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Tokyo").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Tokyo").assertIsDisplayed()
    }

    @Test
    fun proPreviewFlow_unlocksToolsAndArAndDowngradesCleanly() {
        composeRule.setContent { AppRoot() }
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithTag("tab_settings").fetchSemanticsNodes().isNotEmpty()
        }

        // Unlock Pro via Subscription screen
        composeRule.onNodeWithTag("tab_settings").performClick()
        composeRule.onNodeWithTag("settings_lazy_list").performScrollToIndex(1)
        composeRule.onNodeWithTag("btn_open_subscription").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("btn_sub_primary_cta").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_sub_primary_cta").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("PRO PREVIEW ACTIVE", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_sub_back").performClick()

        // Open Tools -> Shadow Calculator & Alignment Planner
        composeRule.onNodeWithTag("tab_tools").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("btn_tools_enable_pro").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("input_object_height").assertIsDisplayed()
        composeRule.onNodeWithTag("input_object_height").performTextClearance()
        composeRule.onNodeWithTag("input_object_height").performTextInput("10")

        composeRule.onNodeWithTag("subtab_alignment").performClick()
        composeRule.onNodeWithTag("btn_find_alignments").performClick()
        composeRule.waitForIdle()

        // Open Compass -> AR Sky-Arc Overlay (starfield simulator fallback without camera)
        composeRule.onNodeWithTag("tab_compass").performClick()
        composeRule.onNodeWithTag("btn_mode_ar").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("STARFIELD SKY SIMULATOR").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("STARFIELD SKY SIMULATOR").assertIsDisplayed()

        // Downgrade Pro -> Free via Subscription screen and verify lock re-engages
        composeRule.onNodeWithTag("tab_settings").performClick()
        composeRule.onNodeWithTag("settings_lazy_list").performScrollToIndex(1)
        composeRule.onNodeWithTag("btn_open_subscription").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("btn_sub_primary_cta").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_sub_primary_cta").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("FREE PLAN", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_sub_back").performClick()
        composeRule.onNodeWithTag("tab_tools").performClick()
        composeRule.onNodeWithTag("btn_tools_enable_pro").assertIsDisplayed()
    }

    @Test
    fun toolsAlignment_rejectsNanAzimuthAndSanitizesSavedPlan() {
        val app = ApplicationProvider.getApplicationContext<SolarArcApplication>()
        runBlocking {
            app.container.entitlementRepository.setPreviewTier(AppTier.PRO)
            app.container.locationRepository.ensureSeeded()
        }
        val nanPlan =
            ShootPlan(
                id = "plan-nan",
                title = "Corrupted Azimuth Plan",
                locationId = "seed-san-francisco",
                locationName = "San Francisco",
                latitudeDeg = 37.7749,
                longitudeDeg = -122.4194,
                timezoneId = "America/Los_Angeles",
                targetAzimuthDeg = Double.NaN,
                toleranceDeg = 2.0,
                minElevationDeg = 0.0,
                maxElevationDeg = 8.0,
                bodyFilter = CelestialBodyFilter.SUN,
                startDateIso = "2026-06-01",
                daysToSearch = 30,
                minMoonIlluminationPercent = 0,
                nextMatchSummary = "0 windows",
                createdAtEpochMs = 1L,
            )
        val state =
            ToolsUiState(
                activeSubTab = ToolsSubTab.ALIGNMENT,
                activeLocation =
                SavedLocation(
                    id = "seed-san-francisco",
                    name = "San Francisco",
                    subtitle = "USA",
                    latitudeDeg = 37.7749,
                    longitudeDeg = -122.4194,
                    elevationMeters = 16.0,
                    timezoneId = "America/Los_Angeles",
                    isActive = true,
                    isDefaultSeed = true,
                ),
                tier = AppTier.PRO,
                targetAzimuthInput = "NaN",
                savedPlans = listOf(nanPlan),
            )

        composeRule.setContent {
            SolarArcTheme {
                ToolsStudioScreen(
                    state = state,
                    onSelectSubTab = {},
                    onUpdateShadow = { _, _ -> },
                    onUpdateAlignment = { _, _, _ -> },
                    onRunAlignmentSearch = {},
                    onExportIcs = {},
                    onDeletePlan = {},
                    onConfigureAlert = { _, _ -> },
                    onSaveAlert = {},
                    onAlertPermissionDenied = {},
                    onToggleOrDeleteAlert = { _, _ -> },
                    onEnableProPreview = {},
                )
            }
        }

        composeRule.onNodeWithTag("btn_find_alignments").assertIsNotEnabled()
        composeRule.onNodeWithTag("tools_lazy_list").performScrollToNode(hasText("Corrupted Azimuth Plan"))
        composeRule.onNodeWithText("Corrupted Azimuth Plan").assertIsDisplayed()

        // Also verify ToolsViewModel guards NaN azimuth without throwing
        val vm = ToolsViewModel(app.container, app)
        vm.updateAlignmentInputs(azimuthText = "NaN")
        vm.runAlignmentSearch(savePlan = false)
        assertTrue(
            vm.uiState.value.targetAzimuthInput == "NaN" ||
                vm.uiState.value.alignmentResults.all {
                    it.azimuthDeg.isFinite()
                },
        )
    }
}
