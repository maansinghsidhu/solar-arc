package io.appfactory.solararc

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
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
class AppRootUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    @After
    fun resetTierToFree() {
        val app = ApplicationProvider.getApplicationContext<SolarArcApplication>()
        runBlocking { app.container.entitlementRepository.setPreviewTier(AppTier.FREE) }
    }

    @Test
    fun appRoot_navigatesAcrossAllFourTabsAndTogglesProPreview() {
        composeRule.setContent {
            AppRoot()
        }
        composeRule.onNodeWithTag("tab_today").assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithTag("slider_time_scrub").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("slider_time_scrub").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("tab_compass").performClick()
        composeRule.onNodeWithTag("btn_mode_dial").assertIsDisplayed()

        composeRule.onNodeWithTag("tab_tools").performClick()
        composeRule.onNodeWithTag("btn_tools_enable_pro").assertIsDisplayed()

        composeRule.onNodeWithTag("tab_settings").performClick()
        composeRule.onNodeWithTag("btn_open_subscription").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_lazy_list").performScrollToNode(hasTestTag("section_developer_preview"))
        composeRule.onNodeWithTag("section_developer_preview").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("switch_pro_preview").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("settings_lazy_list").performScrollToNode(hasTestTag("switch_pro_preview"))
        composeRule.onNodeWithTag("switch_pro_preview").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("PRO PREVIEW ACTIVE", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
