package org.tlife.electronicpolicy.feature.settings

import app.cash.turbine.test
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import kotlinx.coroutines.test.advanceUntilIdle
import org.tlife.electronicpolicy.core.lifecycle.session.SessionState
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.error_no_internet
import org.tlife.electronicpolicy.core.security.biometric.BiometricAvailability
import org.tlife.electronicpolicy.core.security.biometric.BiometricPreference
import org.tlife.electronicpolicy.core.security.biometric.BiometricPromptText
import org.tlife.electronicpolicy.core.testing.FakeBiometricAuthenticator
import org.tlife.electronicpolicy.core.testing.FakeDeviceSettingsLauncher
import org.tlife.electronicpolicy.core.testing.FakePinStore
import org.tlife.electronicpolicy.core.testing.FakeSecureStorage
import org.tlife.electronicpolicy.core.testing.TestDispatcherProvider
import org.tlife.electronicpolicy.core.testing.runStoreTest
import org.tlife.electronicpolicy.feature.settings.data.repository.SecurityRepositoryImpl
import org.tlife.electronicpolicy.feature.settings.domain.model.BiometricState
import org.tlife.electronicpolicy.feature.settings.domain.model.NotificationKind
import org.tlife.electronicpolicy.feature.settings.domain.model.NotificationPrefs
import org.tlife.electronicpolicy.feature.settings.domain.usecase.DisableBiometricUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.EnableBiometricUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.GetBiometricStateUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.GetSettingsUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.OpenBiometricSettingsUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.SaveMarketingConsentUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.SaveNotificationsUseCase
import org.tlife.electronicpolicy.feature.settings.presentation.common.BiometricPromptProvider
import org.tlife.electronicpolicy.feature.settings.presentation.settings.SettingsMsg
import org.tlife.electronicpolicy.feature.settings.presentation.settings.SettingsReducer
import org.tlife.electronicpolicy.feature.settings.presentation.settings.SettingsStore
import org.tlife.electronicpolicy.feature.settings.presentation.settings.SettingsStoreFactory
import org.tlife.electronicpolicy.feature.settings.presentation.settings.SettingsUseCases
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SettingsStoreTest {
    private val repo = FakeSettingsRepository()
    private val authenticator = FakeBiometricAuthenticator()
    private val storage = FakeSecureStorage()
    private val preference = BiometricPreference(storage)
    private val launcher = FakeDeviceSettingsLauncher()
    private val security = SecurityRepositoryImpl(authenticator, preference, launcher, FakePinStore("135790"))
    private val session = TestSession()
    private val io = TestDispatcherProvider().io
    private val error = ErrorUi(Res.string.error_no_internet)

    private fun store(main: kotlin.coroutines.CoroutineContext) =
        SettingsStoreFactory(
            DefaultStoreFactory(),
            session.manager,
            main,
            SettingsUseCases(
                GetSettingsUseCase(repo, io),
                SaveNotificationsUseCase(repo, io),
                SaveMarketingConsentUseCase(repo, io),
                GetBiometricStateUseCase(security, io),
                EnableBiometricUseCase(security, io),
                DisableBiometricUseCase(security, io),
                OpenBiometricSettingsUseCase(security, io),
            ),
            BiometricPromptProvider { BiometricPromptText("title", "subtitle", "cancel") },
        ).create()

    // ---- reducers

    @Test
    fun loadReducerFormatsProfileAndFails() {
        val loading = with(SettingsReducer) { SettingsStore.State().reduce(SettingsMsg.Loading) }
        assertTrue(loading.showSkeleton)
        val loaded = with(SettingsReducer) { loading.reduce(SettingsMsg.Loaded(SETTINGS, "01/12/2569")) }
        assertFalse(loaded.showSkeleton)
        assertEquals("ส", loaded.profile.initial)
        assertEquals("นาย สมชาย ใจดี", loaded.profile.name)
        assertEquals("08X-XXX-5678 • somchai.j@example.com", loaded.profile.contact)
        assertEquals("01/12/2569", loaded.termsDate)
        val failed = with(SettingsReducer) { SettingsStore.State().reduce(SettingsMsg.Failed(error)) }
        assertEquals(error, failed.error)
        assertFalse(failed.loaded)
    }

    @Test
    fun notificationReducersApplyAndRollBack() {
        val previous = NotificationPrefs(claim = true, change = true, pay = true, news = false)
        var state = SettingsStore.State(notifications = previous)
        state = with(SettingsReducer) { state.reduce(SettingsMsg.NotificationChanged(NotificationKind.News, true)) }
        assertTrue(state.notifications.news)
        assertTrue(state.savingNotifications)
        state = with(SettingsReducer) { state.reduce(SettingsMsg.NotificationsRolledBack(previous)) }
        assertEquals(previous, state.notifications)
        assertFalse(state.savingNotifications)
        state = with(SettingsReducer) { state.reduce(SettingsMsg.MarketingChanged(true)) }
        assertTrue(state.marketing && state.savingMarketing)
        state = with(SettingsReducer) { state.reduce(SettingsMsg.MarketingRolledBack(false)) }
        assertFalse(state.marketing || state.savingMarketing)
    }

    @Test
    fun biometricReducerTracksDialogAndSettingsTrip() {
        var state = SettingsStore.State()
        state = with(SettingsReducer) { state.reduce(SettingsMsg.BiometricBusy) }
        assertTrue(state.biometric.busy)
        state = with(SettingsReducer) { state.reduce(SettingsMsg.ShowBiometricDialog) }
        assertTrue(state.biometric.showSettingsDialog)
        assertFalse(state.biometric.busy)
        state = with(SettingsReducer) { state.reduce(SettingsMsg.OpenedBiometricSettings) }
        assertTrue(state.biometric.awaitingSettings)
        assertFalse(state.biometric.showSettingsDialog)
        state = with(SettingsReducer) { state.reduce(SettingsMsg.ReturnedFromBiometricSettings) }
        assertFalse(state.biometric.awaitingSettings)
        state = with(SettingsReducer) { state.reduce(SettingsMsg.BiometricEnabled) }
        assertTrue(state.biometric.on && state.biometric.visible)
    }

    // ---- load

    @Test
    fun loadsSettingsAndFormatsTermsDate() =
        runStoreTest { main ->
            val store = store(main)
            advanceUntilIdle()
            assertTrue(store.state.loaded)
            assertEquals("นาย สมชาย ใจดี", store.state.profile.name)
            assertEquals("1.2", store.state.termsVersion)
            assertEquals("01/12/2569", store.state.termsDate)
            store.dispose()
        }

    @Test
    fun loadErrorThenRetryRecovers() =
        runStoreTest { main ->
            repo.settings = NO_INTERNET
            val store = store(main)
            advanceUntilIdle()
            assertNotNull(store.state.error)
            assertFalse(store.state.loaded)
            repo.settings =
                org.tlife.electronicpolicy.core.common.result.AppResult
                    .Success(SETTINGS)
            store.accept(SettingsStore.Intent.Retry)
            advanceUntilIdle()
            assertTrue(store.state.loaded)
            assertNull(store.state.error)
            store.dispose()
        }

    // ---- biometric row visibility

    @Test
    fun biometricRowIsShownWhenAvailable() =
        runStoreTest { main ->
            authenticator.availability = BiometricAvailability.Available
            val store = store(main)
            advanceUntilIdle()
            assertTrue(store.state.biometric.visible)
            assertFalse(store.state.biometric.on)
            store.dispose()
        }

    @Test
    fun biometricRowIsShownWhenNotEnrolled() =
        runStoreTest { main ->
            authenticator.availability = BiometricAvailability.NotEnrolled
            val store = store(main)
            advanceUntilIdle()
            assertTrue(store.state.biometric.visible)
            assertFalse(store.state.biometric.on)
            store.dispose()
        }

    @Test
    fun biometricRowIsHiddenOnlyWhenUnavailable() =
        runStoreTest { main ->
            authenticator.availability = BiometricAvailability.Unavailable
            val store = store(main)
            advanceUntilIdle()
            assertFalse(store.state.biometric.visible)
            store.dispose()
        }

    @Test
    fun switchIsOffWhenStoredButTheDeviceNoLongerHasAFace() =
        runStoreTest { main ->
            preference.setEnabled(true)
            authenticator.availability = BiometricAvailability.NotEnrolled
            val store = store(main)
            advanceUntilIdle()
            assertTrue(store.state.biometric.visible)
            assertFalse(store.state.biometric.on)
            // The device offers it again (resume): the stored choice shows through.
            authenticator.availability = BiometricAvailability.Available
            store.accept(SettingsStore.Intent.RefreshBiometric)
            advanceUntilIdle()
            assertTrue(store.state.biometric.on)
            store.dispose()
        }

    @Test
    fun resumeShowsTheRowWhenTheCustomerEnrolledMeanwhile() =
        runStoreTest { main ->
            authenticator.availability = BiometricAvailability.Unavailable
            val store = store(main)
            advanceUntilIdle()
            assertFalse(store.state.biometric.visible)
            authenticator.availability = BiometricAvailability.Available
            store.accept(SettingsStore.Intent.RefreshBiometric)
            advanceUntilIdle()
            assertTrue(store.state.biometric.visible)
            store.dispose()
        }

    @Test
    fun biometricStateComputesVisibilityAndSwitch() {
        assertTrue(BiometricState(BiometricAvailability.NotEnrolled, enabled = true).visible)
        assertFalse(BiometricState(BiometricAvailability.NotEnrolled, enabled = true).switchOn)
        assertFalse(BiometricState(BiometricAvailability.Unavailable, enabled = true).visible)
        assertTrue(BiometricState(BiometricAvailability.Available, enabled = true).switchOn)
        assertFalse(BiometricState(BiometricAvailability.Available, enabled = false).switchOn)
    }

    // ---- enabling biometrics

    @Test
    fun enablingProvesTheBiometricOnceAndStoresTheChoice() =
        runStoreTest { main ->
            val store = store(main)
            advanceUntilIdle()
            store.accept(SettingsStore.Intent.ToggleBiometric(true))
            advanceUntilIdle()
            assertEquals(1, authenticator.prompts)
            assertTrue(preference.isEnabled())
            assertTrue(store.state.biometric.on)
            assertFalse(store.state.biometric.busy)
            store.dispose()
        }

    @Test
    fun cancelledPromptLeavesItOffWithoutAMessage() =
        runStoreTest { main ->
            authenticator.result = FakeBiometricAuthenticator.Cancelled
            val store = store(main)
            advanceUntilIdle()
            store.labels.test {
                store.accept(SettingsStore.Intent.ToggleBiometric(true))
                advanceUntilIdle()
                expectNoEvents()
            }
            assertEquals(1, authenticator.prompts)
            assertFalse(preference.isEnabled())
            assertFalse(store.state.biometric.on)
            assertFalse(store.state.biometric.busy)
            store.dispose()
        }

    @Test
    fun notEnrolledAsksToOpenTheDeviceSettingsWithoutPrompting() =
        runStoreTest { main ->
            authenticator.availability = BiometricAvailability.NotEnrolled
            val store = store(main)
            advanceUntilIdle()
            store.accept(SettingsStore.Intent.ToggleBiometric(true))
            advanceUntilIdle()
            assertTrue(store.state.biometric.showSettingsDialog)
            assertEquals(0, authenticator.prompts)
            assertFalse(preference.isEnabled())

            store.accept(SettingsStore.Intent.ConfirmOpenBiometricSettings)
            advanceUntilIdle()
            assertEquals(1, launcher.opened)
            assertTrue(store.state.biometric.awaitingSettings)
            assertFalse(store.state.biometric.showSettingsDialog)

            // The customer enrolled a face and comes back: the prompt runs and the choice is stored.
            authenticator.availability = BiometricAvailability.Available
            store.accept(SettingsStore.Intent.RefreshBiometric)
            advanceUntilIdle()
            assertEquals(1, authenticator.prompts)
            assertTrue(store.state.biometric.on)
            assertTrue(preference.isEnabled())
            store.dispose()
        }

    @Test
    fun comingBackFromSettingsWithNothingEnrolledStaysOff() =
        runStoreTest { main ->
            authenticator.availability = BiometricAvailability.NotEnrolled
            val store = store(main)
            advanceUntilIdle()
            store.accept(SettingsStore.Intent.ToggleBiometric(true))
            store.accept(SettingsStore.Intent.ConfirmOpenBiometricSettings)
            advanceUntilIdle()
            store.accept(SettingsStore.Intent.RefreshBiometric)
            advanceUntilIdle()
            assertEquals(0, authenticator.prompts)
            assertFalse(store.state.biometric.on)
            assertFalse(store.state.biometric.awaitingSettings)
            store.dispose()
        }

    @Test
    fun noSettingsScreenOnTheDevicePublishesAnError() =
        runStoreTest { main ->
            authenticator.availability = BiometricAvailability.NotEnrolled
            launcher.result = false
            val store = store(main)
            advanceUntilIdle()
            store.accept(SettingsStore.Intent.ToggleBiometric(true))
            advanceUntilIdle()
            store.labels.test {
                store.accept(SettingsStore.Intent.ConfirmOpenBiometricSettings)
                assertIs<SettingsStore.Label.Failed>(awaitItem())
            }
            assertFalse(store.state.biometric.showSettingsDialog)
            store.dispose()
        }

    @Test
    fun turningOffJustClearsTheChoice() =
        runStoreTest { main ->
            preference.setEnabled(true)
            val store = store(main)
            advanceUntilIdle()
            assertTrue(store.state.biometric.on)
            store.accept(SettingsStore.Intent.ToggleBiometric(false))
            advanceUntilIdle()
            assertFalse(preference.isEnabled())
            assertFalse(store.state.biometric.on)
            assertEquals(0, authenticator.prompts)
            store.dispose()
        }

    // ---- notifications and consent

    @Test
    fun notificationToggleIsSavedOptimistically() =
        runStoreTest { main ->
            val store = store(main)
            advanceUntilIdle()
            store.accept(SettingsStore.Intent.ToggleNotification(NotificationKind.News, true))
            // Optimistic: shown and blocked before the answer arrives.
            assertTrue(store.state.notifications.news)
            assertTrue(store.state.savingNotifications)
            advanceUntilIdle()
            assertFalse(store.state.savingNotifications)
            assertEquals(
                listOf(NotificationPrefs(claim = true, change = true, pay = true, news = true)),
                repo.savedNotifications,
            )
            store.dispose()
        }

    @Test
    fun notificationToggleRollsBackAndReportsWhenTheSaveFails() =
        runStoreTest { main ->
            repo.notifications = NO_INTERNET
            val store = store(main)
            advanceUntilIdle()
            store.labels.test {
                store.accept(SettingsStore.Intent.ToggleNotification(NotificationKind.Claim, false))
                advanceUntilIdle()
                assertIs<SettingsStore.Label.Failed>(awaitItem())
            }
            assertTrue(store.state.notifications.claim)
            assertFalse(store.state.savingNotifications)
            store.dispose()
        }

    @Test
    fun marketingConsentIsSavedAndRolledBackOnFailure() =
        runStoreTest { main ->
            val store = store(main)
            advanceUntilIdle()
            store.accept(SettingsStore.Intent.ToggleMarketing(true))
            advanceUntilIdle()
            assertTrue(store.state.marketing)
            assertEquals(listOf(true), repo.savedMarketing)

            repo.marketing = NO_INTERNET
            store.labels.test {
                store.accept(SettingsStore.Intent.ToggleMarketing(false))
                advanceUntilIdle()
                assertIs<SettingsStore.Label.Failed>(awaitItem())
            }
            assertTrue(store.state.marketing)
            assertFalse(store.state.savingMarketing)
            store.dispose()
        }

    @Test
    fun togglesAreIgnoredBeforeLoadAndWhileSaving() =
        runStoreTest { main ->
            repo.settings = NO_INTERNET
            val failedStore = store(main)
            advanceUntilIdle()
            failedStore.accept(SettingsStore.Intent.ToggleNotification(NotificationKind.News, true))
            advanceUntilIdle()
            assertTrue(repo.savedNotifications.isEmpty())
            failedStore.dispose()

            repo.settings =
                org.tlife.electronicpolicy.core.common.result.AppResult
                    .Success(SETTINGS)
            val store = store(main)
            advanceUntilIdle()
            store.accept(SettingsStore.Intent.ToggleNotification(NotificationKind.News, true))
            store.accept(SettingsStore.Intent.ToggleNotification(NotificationKind.Pay, false))
            advanceUntilIdle()
            assertEquals(1, repo.savedNotifications.size)
            store.dispose()
        }

    // ---- navigation and logout

    @Test
    fun rowsPublishNavigationLabels() =
        runStoreTest { main ->
            val store = store(main)
            store.labels.test {
                store.accept(SettingsStore.Intent.OpenChangePin)
                store.accept(SettingsStore.Intent.OpenCancelAccount)
                store.accept(SettingsStore.Intent.OpenChangeInfo)
                store.accept(SettingsStore.Intent.OpenTerms)
                assertEquals(SettingsStore.Label.OpenChangePin, awaitItem())
                assertEquals(SettingsStore.Label.OpenCancelAccount, awaitItem())
                assertEquals(SettingsStore.Label.OpenChangeInfo, awaitItem())
                assertEquals(SettingsStore.Label.OpenTerms, awaitItem())
            }
            store.dispose()
        }

    @Test
    fun logoutLocksTheSessionWithoutWipingAnything() =
        runStoreTest { main ->
            val store = store(main)
            store.accept(SettingsStore.Intent.Logout)
            assertEquals(SessionState.Locked, session.manager.state.value)
            assertEquals(0, session.wipes)
            store.dispose()
        }
}
