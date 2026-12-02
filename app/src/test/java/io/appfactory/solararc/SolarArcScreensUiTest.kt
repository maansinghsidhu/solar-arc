package io.appfactory.solararc

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import io.appfactory.solararc.platform.AppTier
import io.appfactory.solararc.ui.AppRoot
import kotlinx.coroutines.runBlocking
import org.junit.After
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
        composeRule.onNodeWithTag("btn_open_subscription").performScrollTo().performClick()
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

        // Downgrade Pro -> Free via Developer Preview toggle in Settings and verify lock re-engages
        composeRule.onNodeWithTag("tab_settings").performClick()
        composeRule.onNodeWithTag("settings_lazy_list").performScrollToNode(hasTestTag("section_developer_preview"))
        composeRule.onNodeWithTag("section_developer_preview").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("switch_pro_preview").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("settings_lazy_list").performScrollToNode(hasTestTag("switch_pro_preview"))
        composeRule.onNodeWithTag("switch_pro_preview").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("FREE TIER", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("tab_tools").performClick()
        composeRule.onNodeWithTag("btn_tools_enable_pro").assertIsDisplayed()
    }
}
