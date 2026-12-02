package io.appfactory.solararc

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import io.appfactory.solararc.platform.AccountState
import io.appfactory.solararc.platform.AppTier
import io.appfactory.solararc.platform.DistributionInfo
import io.appfactory.solararc.platform.PlatformAccountAuthRepository
import io.appfactory.solararc.ui.screens.auth.AuthScreen
import io.appfactory.solararc.ui.screens.settings.LegalDocumentDialog
import io.appfactory.solararc.ui.screens.settings.LegalDocumentType
import io.appfactory.solararc.ui.screens.settings.SettingsScreen
import io.appfactory.solararc.ui.screens.settings.SubscriptionScreen
import io.appfactory.solararc.ui.theme.SolarArcTheme
import io.appfactory.solararc.ui.viewmodel.AuthViewModel
import io.appfactory.solararc.ui.viewmodel.SettingsUiState
import io.appfactory.solararc.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AuthAndAccountFlowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun fossPlatformRepository_hasZeroCloudDependenciesAndReportsOffline() {
        val app = ApplicationProvider.getApplicationContext<SolarArcApplication>()
        val repo = PlatformAccountAuthRepository(app)
        assertTrue(DistributionInfo.IS_FOSS)
        assertFalse(repo.supportsCloudAccount)
        assertFalse(repo.isFirebaseConfigured)
        assertEquals(AccountState.SignedOut, repo.accountState.value)
    }

    @Test
    fun authViewModel_handlesGoogleEmailSignUpResetAndErrors() = runTest {
        val app = ApplicationProvider.getApplicationContext<SolarArcApplication>()
        val fakeAuth = FakeAccountAuthRepository()
        val container = AppContainer(app, authRepositoryOverride = fakeAuth)
        val vm = AuthViewModel(container)
        val collectJob = backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        fakeAuth.failNextError = "Network offline"
        vm.signInWithGoogle(null)
        assertEquals("Network offline", vm.uiState.value.errorMessage)

        vm.signInWithGoogle(null)
        assertNull(vm.uiState.value.errorMessage)
        assertTrue(vm.uiState.value.accountState is AccountState.SignedIn)

        vm.signUpWithEmail("Carl Sagan", "carl@cosmos.org", "palebluedot")
        val signedUp = vm.uiState.value.accountState as AccountState.SignedIn
        assertEquals("Carl Sagan", signedUp.displayName)

        vm.sendPasswordReset("carl@cosmos.org")
        assertEquals("carl@cosmos.org", fakeAuth.lastResetEmailSent)
        collectJob.cancel()
    }

    @Test
    fun settingsViewModel_syncLogoutAndSafeDeleteWithRecentLoginGuard() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<SolarArcApplication>()
        val fakeAuth = FakeAccountAuthRepository().apply { requireRecentLoginOnDelete = true }
        val container = AppContainer(app, authRepositoryOverride = fakeAuth)
        container.locationRepository.ensureSeeded()
        val vm = SettingsViewModel(container, app)
        val collectJob = launch(testDispatcher) { vm.uiState.collect {} }

        try {
            fakeAuth.signInWithEmail("astro@solararc.io", "secret123")
            vm.syncCloud(restore = false)
            val syncedState = withTimeout(5_000) { vm.uiState.first { it.preferences.lastCloudSyncEpochMs != null } }
            assertNotNull(fakeAuth.cloudBackupStored)
            assertNotNull(syncedState.preferences.lastCloudSyncEpochMs)

            // Delete requires recent login -> must NOT wipe Firestore data yet
            vm.requestDeleteAccount(activity = null, passwordForReauth = null)
            val reauthState = withTimeout(5_000) { vm.uiState.first { it.pendingDeleteReauth != null } }
            assertNotNull(reauthState.pendingDeleteReauth)
            assertNotNull(fakeAuth.cloudBackupStored)
            assertEquals(0, fakeAuth.cloudWipeCount)

            // Re-auth with correct password -> wipes cloud data & signs out cleanly
            vm.requestDeleteAccount(activity = null, passwordForReauth = "secret123")
            val deletedState =
                withTimeout(5_000) {
                    vm.uiState.first {
                        !it.isAuthBusy &&
                            it.accountState == AccountState.SignedOut &&
                            it.preferences.lastCloudSyncEpochMs == null
                    }
                }
            assertNull(deletedState.pendingDeleteReauth)
            assertNull(fakeAuth.cloudBackupStored)
            assertEquals(1, fakeAuth.cloudWipeCount)
            assertEquals(AccountState.SignedOut, deletedState.accountState)
            assertNull(deletedState.preferences.lastCloudSyncEpochMs)

            // Local saved locations remain intact after logout / deletion
            assertTrue(container.locationRepository.locations.first().isNotEmpty())
        } finally {
            collectJob.cancel()
        }
    }

    @Test
    fun authScreen_rendersGoogleEmailToggleAndOfflineEscapeHatch() {
        val app = ApplicationProvider.getApplicationContext<SolarArcApplication>()
        val fakeAuth = FakeAccountAuthRepository()
        val container = AppContainer(app, authRepositoryOverride = fakeAuth)
        val vm = AuthViewModel(container)
        var continuedOffline = false

        composeRule.setContent {
            SolarArcTheme {
                AuthScreen(
                    state = vm.uiState.value,
                    onGoogleSignIn = { vm.signInWithGoogle(it) },
                    onEmailSignIn = { e, p -> vm.signInWithEmail(e, p) },
                    onEmailSignUp = { n, e, p -> vm.signUpWithEmail(n, e, p) },
                    onSendPasswordReset = vm::sendPasswordReset,
                    onClearError = vm::clearError,
                    onContinueOffline = { continuedOffline = true },
                )
            }
        }

        composeRule.onNodeWithTag("btn_google_signin").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_auth_signup").performScrollTo().performClick()
        composeRule.onNodeWithTag("input_auth_name").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tab_auth_signin").performScrollTo().performClick()
        composeRule.onNodeWithTag("input_auth_email").performScrollTo().performTextInput("test@solararc.io")
        composeRule.onNodeWithTag("btn_toggle_password").performScrollTo().performClick()
        composeRule.onNodeWithTag("btn_forgot_password").performScrollTo().performClick()
        composeRule.onNodeWithTag("input_reset_email").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()

        composeRule.onNodeWithTag("btn_continue_offline").performScrollTo().performClick()
        assertTrue(continuedOffline)
    }

    @Test
    fun settingsAccountDialogs_logoutAndTwoStepReauthDeleteFlow() {
        val fakeState =
            SettingsUiState(
                supportsCloudAccount = true,
                isFossBuild = false,
                accountState =
                AccountState.SignedIn(
                    uid = "uid-1",
                    displayName = "Henrietta Leavitt",
                    email = "henrietta@stars.org",
                    provider = "Email",
                ),
            )
        var logoutConfirmed = false
        var deleteCalls = 0
        var reauthPasswordSubmitted: String? = null

        composeRule.setContent {
            SolarArcTheme {
                SettingsScreen(
                    state = fakeState,
                    onOpenAuth = {},
                    onOpenSubscription = {},
                    onSyncCloudNow = {},
                    onRestoreFromCloud = {},
                    onSignOut = { logoutConfirmed = true },
                    onDeleteAccount = { _, pwd ->
                        deleteCalls++
                        reauthPasswordSubmitted = pwd
                    },
                    onDismissDeleteReauth = {},
                    onToggleProPreview = {},
                    onUpdateDisplay = { _, _, _, _, _ -> },
                    onUpdateSensors = { _, _, _, _ -> },
                    onExportCsv = {},
                    onExportJson = {},
                    onImportJson = {},
                    onClearExportCache = {},
                    onShareApp = {},
                    onOpenLegalDoc = {},
                )
            }
        }

        composeRule.onNodeWithTag("btn_logout").performScrollTo().performClick()
        composeRule.onNodeWithTag("btn_confirm_logout").performClick()
        assertTrue(logoutConfirmed)

        composeRule.onNodeWithTag("btn_delete_account").performScrollTo().performClick()
        composeRule.onNodeWithTag("btn_delete_step_one_continue").performClick()
        composeRule.onNodeWithTag("btn_delete_step_two_confirm").performClick()
        assertEquals(1, deleteCalls)
        assertNull(reauthPasswordSubmitted)
    }

    @Test
    fun subscriptionScreenAndLegalDialog_renderPlansAndPolicy() {
        val state = SettingsUiState(tier = AppTier.FREE, isFossBuild = false, supportsCloudAccount = true)
        var toggledPro = false

        composeRule.setContent {
            SolarArcTheme {
                SubscriptionScreen(
                    state = state,
                    onToggleProPreview = { toggledPro = it },
                    onRestorePurchases = {},
                    onOpenLegalDoc = {},
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithTag("plan_card_monthly").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("plan_card_yearly").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("plan_card_lifetime").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btn_restore_purchases").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btn_sub_primary_cta").performScrollTo().performClick()
        assertTrue(toggledPro)
    }

    @Test
    fun legalDocumentDialog_displaysPrivacyPolicy() {
        composeRule.setContent {
            SolarArcTheme {
                LegalDocumentDialog(
                    docType = LegalDocumentType.PRIVACY_POLICY,
                    isFossBuild = false,
                    onDismiss = {},
                )
            }
        }
        composeRule.onNodeWithText("Privacy Policy").assertIsDisplayed()
        composeRule.onNodeWithText("Offline-First Ephemeris").assertIsDisplayed()
    }
}
