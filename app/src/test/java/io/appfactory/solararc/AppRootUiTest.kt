package io.appfactory.solararc

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.appfactory.solararc.ui.AppRoot
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppRootUiTest {
    @get:Rule
    val composeRule = createComposeRule()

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
        composeRule.onNodeWithTag("switch_pro_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("switch_pro_preview").performClick()
        composeRule.waitForIdle()
    }
}
