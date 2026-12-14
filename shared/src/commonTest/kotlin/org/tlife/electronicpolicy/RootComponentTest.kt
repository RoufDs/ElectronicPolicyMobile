package org.tlife.electronicpolicy

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.backhandler.BackDispatcher
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.essenty.lifecycle.stop
import com.arkivanov.essenty.statekeeper.SerializableContainer
import com.arkivanov.essenty.statekeeper.StateKeeperDispatcher
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.tlife.electronicpolicy.core.common.config.AppConfig
import org.tlife.electronicpolicy.core.common.dispatcher.DispatcherProvider
import org.tlife.electronicpolicy.core.common.log.AppLogger
import org.tlife.electronicpolicy.core.common.log.NoOpLogger
import org.tlife.electronicpolicy.core.database.SqlDriverFactory
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.lifecycle.session.SessionState
import org.tlife.electronicpolicy.core.media.AttachmentStore
import org.tlife.electronicpolicy.core.media.FilePicker
import org.tlife.electronicpolicy.core.navigation.ExternalLinkLauncher
import org.tlife.electronicpolicy.core.navigation.MainTab
import org.tlife.electronicpolicy.core.security.biometric.BiometricAuthenticator
import org.tlife.electronicpolicy.core.security.biometric.BiometricAvailability
import org.tlife.electronicpolicy.core.security.biometric.DeviceSettingsLauncher
import org.tlife.electronicpolicy.core.security.storage.SecureStorage
import org.tlife.electronicpolicy.core.security.token.AuthTokens
import org.tlife.electronicpolicy.core.security.token.TokenStore
import org.tlife.electronicpolicy.core.testing.FakeAttachmentStore
import org.tlife.electronicpolicy.core.testing.FakeBiometricAuthenticator
import org.tlife.electronicpolicy.core.testing.FakeDeviceSettingsLauncher
import org.tlife.electronicpolicy.core.testing.FakeFilePicker
import org.tlife.electronicpolicy.core.testing.FakeSecureStorage
import org.tlife.electronicpolicy.core.testing.TestDispatcherProvider
import org.tlife.electronicpolicy.core.testing.runStoreTest
import org.tlife.electronicpolicy.di.appModules
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.BiometricSetupStore
import org.tlife.electronicpolicy.feature.auth.presentation.login.LoginStore
import org.tlife.electronicpolicy.feature.auth.presentation.pin.PinSetupStore
import org.tlife.electronicpolicy.feature.home.presentation.home.HomeService
import org.tlife.electronicpolicy.feature.home.presentation.home.HomeStore
import org.tlife.electronicpolicy.feature.home.presentation.home.TodoKind
import org.tlife.electronicpolicy.main.MainComponent
import org.tlife.electronicpolicy.root.RootComponent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Root navigation against the real Koin graph (platform services faked):
 * - a restored stack (configuration change / process death) creates its children inside the RootComponent
 *   constructor; this crashed when the nav contracts were declared after `stack`;
 * - the 05b face / fingerprint offer after the PIN: Back, configuration change, process death, auto-lock.
 */
class RootComponentTest {
    private val config = AppConfig(isDebug = true, useMockBackend = true, baseUrl = "https://api.example.invalid/")

    private class MutableClock(var now: Instant = Instant.fromEpochSeconds(1_800_000_000)) : Clock {
        override fun now(): Instant = now
    }

    // Shared by every graph of one test, so a second graph sees the same "device" (process death).
    private val storage = FakeSecureStorage()
    private val clock = MutableClock()
    private val biometric = FakeBiometricAuthenticator()
    private var gate: CompletableDeferred<Unit>? = null

    private val platformFakes =
        module {
            single<DispatcherProvider> { TestDispatcherProvider() }
            single<AppLogger> { NoOpLogger } // android.util.Log does not exist on the JVM host
            // While a gate is set, every secure-storage read waits on it (keeps restore() from resolving).
            single<SecureStorage> {
                object : SecureStorage by storage {
                    override suspend fun get(key: String): String? {
                        gate?.await()
                        return storage.get(key)
                    }
                }
            }
            single<BiometricAuthenticator> { biometric }
            single<DeviceSettingsLauncher> { FakeDeviceSettingsLauncher() }
            single<ExternalLinkLauncher> { ExternalLinkLauncher {} }
            single<SqlDriverFactory> { UnopenedDriverFactory }
            // The real picker / store need an Android Context.
            single<AttachmentStore> { FakeAttachmentStore() }
            single<FilePicker> { FakeFilePicker() }
            single {
                SessionManager(
                    tokens = get(),
                    pinStore = get(),
                    biometricPreference = get(),
                    userData = get(),
                    clock = clock,
                    lockAfter = config.lockAfter,
                )
            }
        }

    private class Harness(
        val root: RootComponent,
        val stateKeeper: StateKeeperDispatcher,
        val lifecycle: LifecycleRegistry,
        val back: BackDispatcher,
    ) {
        val active: RootComponent.Child get() = root.stack.value.active.instance
    }

    private fun Koin.newRoot(savedState: SerializableContainer?): Harness {
        val lifecycle = LifecycleRegistry()
        val stateKeeper = StateKeeperDispatcher(savedState)
        val back = BackDispatcher()
        val root =
            RootComponent(
                componentContext =
                    DefaultComponentContext(lifecycle = lifecycle, stateKeeper = stateKeeper, backHandler = back),
                session = get(),
                authFactory = get(),
                consentFactory = get(),
                mainDependencies = get(),
                isDebug = true,
            )
        lifecycle.resume()
        return Harness(root, stateKeeper, lifecycle, back)
    }

    /**
     * Runs [block] against a fresh graph and closes it. Koin keeps `single` instances inside the (global)
     * module objects, so a graph left open would leak its singletons into the next one; closing it also
     * makes a second graph a faithful "new process".
     */
    private inline fun <T> withGraph(block: (Koin) -> T): T {
        val app =
            koinApplication {
                allowOverride(true)
                modules(appModules(config) + platformFakes)
            }
        try {
            return block(app.koin)
        } finally {
            app.close()
        }
    }

    /** OTP verified (tokens saved) -> PIN setup -> "135790" twice. */
    private suspend fun TestScope.setPin(koin: Koin): Harness {
        koin.get<TokenStore>().save(AuthTokens("access", "refresh"))
        koin.get<SessionManager>().onRegistered()
        val harness = koin.newRoot(savedState = null)
        advanceUntilIdle()
        val pin = assertIs<RootComponent.Child.PinSetup>(harness.active)
        repeat(2) { "135790".forEach { pin.component.onIntent(PinSetupStore.Intent.EnterDigit(it - '0')) } }
        advanceUntilIdle()
        return harness
    }

    private fun TestScope.unlock(harness: Harness) {
        val login = assertIs<RootComponent.Child.Login>(harness.active)
        "135790".forEach { login.component.onIntent(LoginStore.Intent.EnterDigit(it - '0')) }
        advanceUntilIdle()
    }

    private suspend fun TestScope.reachBiometricOffer(koin: Koin): Harness =
        setPin(koin).also { assertIs<RootComponent.Child.BiometricSetup>(it.active) }

    @Test
    fun restoredStackIsRecreatedWithoutCrashing() =
        runStoreTest {
            withGraph { koin -> restoreOnboardingStack(koin) }
        }

    private suspend fun TestScope.restoreOnboardingStack(koin: Koin) {
        val first = koin.newRoot(savedState = null)
        advanceUntilIdle()
        val welcome = assertIs<RootComponent.Child.Welcome>(first.active)

        welcome.component.onStart()
        assertIs<RootComponent.Child.Consent>(first.active)

        // Recreate from the saved state, as after rotation or a theme / locale change.
        val restored = koin.newRoot(savedState = first.stateKeeper.save())
        assertIs<RootComponent.Child.Consent>(restored.active)
        advanceUntilIdle()
        // Still not registered, so the restored onboarding stack is kept.
        assertIs<RootComponent.Child.Consent>(restored.active)
    }

    @Test
    fun pinOnADeviceWithoutBiometricsGoesStraightToRegistrationDone() =
        runStoreTest {
            biometric.availability = BiometricAvailability.Unavailable
            withGraph { koin -> assertIs<RootComponent.Child.RegisterDone>(setPin(koin).active) }
        }

    @Test
    fun pinOnADeviceWithNothingEnrolledStillOffersBiometrics() =
        runStoreTest {
            biometric.availability = BiometricAvailability.NotEnrolled
            withGraph { koin -> assertIs<RootComponent.Child.BiometricSetup>(setPin(koin).active) }
        }

    @Test
    fun registrationDoneContinuesToMain() =
        runStoreTest {
            biometric.availability = BiometricAvailability.Unavailable
            withGraph { koin ->
                val harness = setPin(koin)
                assertIs<RootComponent.Child.RegisterDone>(harness.active).component.onContinue()
                advanceUntilIdle()
                // Continuing locks the session on purpose (V6): the PIN login opens the app.
                assertIs<RootComponent.Child.Login>(harness.active)
                unlock(harness)
                val main = assertIs<RootComponent.Child.Main>(harness.active).component
                assertEquals(MainTab.Home, main.selectedTab)
            }
        }

    @Test
    fun signedInShellSwitchesTabs() =
        runStoreTest {
            biometric.availability = BiometricAvailability.Unavailable
            withGraph { koin ->
                val harness = setPin(koin)
                assertIs<RootComponent.Child.RegisterDone>(harness.active).component.onContinue()
                advanceUntilIdle()
                unlock(harness)
                val main = assertIs<RootComponent.Child.Main>(harness.active).component

                main.select(MainTab.Inbox)
                assertEquals(MainTab.Inbox, main.selectedTab)
                main.select(MainTab.Policies)
                assertEquals(MainTab.Policies, main.selectedTab)
            }
        }

    @Test
    fun claimEntryPointsOpenRealScreensAndBackReturns() =
        runStoreTest {
            biometric.availability = BiometricAvailability.Unavailable
            withGraph { koin ->
                val harness = setPin(koin)
                assertIs<RootComponent.Child.RegisterDone>(harness.active).component.onContinue()
                advanceUntilIdle()
                unlock(harness)
                val main = assertIs<RootComponent.Child.Main>(harness.active).component
                val home = assertIs<MainComponent.Child.Home>(main.stack.value.active.instance).component

                // Home "claim" opens the policy list, not the coming-soon dialog.
                home.onIntent(HomeStore.Intent.OpenService(HomeService.Claim))
                advanceUntilIdle()
                val select = assertIs<RootComponent.Child.ClaimSelect>(harness.active).component
                assertEquals(null, harness.root.comingSoon.value)

                // Claim history is reachable too.
                select.onBack()
                assertIs<RootComponent.Child.Main>(harness.active)
                home.onIntent(HomeStore.Intent.OpenTodo(TodoKind.ClaimDocuments))
                advanceUntilIdle()
                assertIs<RootComponent.Child.ClaimHistory>(harness.active)
            }
        }

    @Test
    fun contactAndSettingsOpenAsScreensOverMainAndBackReturnsToIt() =
        runStoreTest {
            biometric.availability = BiometricAvailability.Unavailable
            withGraph { koin ->
                val harness = setPin(koin)
                assertIs<RootComponent.Child.RegisterDone>(harness.active).component.onContinue()
                advanceUntilIdle()
                unlock(harness)
                val main = assertIs<RootComponent.Child.Main>(harness.active).component

                main.openContact()
                val contact = assertIs<RootComponent.Child.Contact>(harness.active).component
                assertEquals(null, harness.root.comingSoon.value)
                contact.onBack()
                assertIs<RootComponent.Child.Main>(harness.active)
                assertEquals(MainTab.Home, main.selectedTab)

                main.openSettings()
                val settings = assertIs<RootComponent.Child.Settings>(harness.active).component
                settings.onBack()
                assertIs<RootComponent.Child.Main>(harness.active)
            }
        }

    @Test
    fun lockedLaunchShowsLoginAfterTheSplash() =
        runStoreTest {
            val saved = withGraph { koin -> reachBiometricOffer(koin).stateKeeper.save() }
            withGraph { koin ->
                val restored = koin.newRoot(savedState = null)
                assertIs<RootComponent.Child.Splash>(restored.active)
                advanceUntilIdle()
                assertIs<RootComponent.Child.Login>(restored.active)
            }
            assertTrue(saved.toString().isNotEmpty())
        }

    @Test
    fun biometricOfferOpensWithTheSessionAlreadyActive() =
        runStoreTest {
            withGraph { koin ->
                reachBiometricOffer(koin)
                assertEquals(SessionState.Active, koin.get<SessionManager>().state.value)
            }
        }

    @Test
    fun backOnTheBiometricOfferMeansLater() =
        runStoreTest {
            withGraph { koin ->
                val harness = reachBiometricOffer(koin)
                assertTrue(harness.back.back(), "05b handles Back itself instead of closing the app")
                advanceUntilIdle()
                assertIs<RootComponent.Child.RegisterDone>(harness.active)
                assertEquals(0, biometric.prompts)
            }
        }

    @Test
    fun configurationChangeKeepsTheBiometricOffer() =
        runStoreTest {
            withGraph { koin ->
                val first = reachBiometricOffer(koin)
                val restored = koin.newRoot(savedState = first.stateKeeper.save())
                advanceUntilIdle()
                assertIs<RootComponent.Child.BiometricSetup>(restored.active)
            }
        }

    @Test
    fun processDeathOnTheBiometricOfferUnlocksInstead() =
        runStoreTest {
            val saved = withGraph { koin -> reachBiometricOffer(koin).stateKeeper.save() }
            // New process: a new graph (SessionManager starts Initializing) over the same device storage.
            withGraph { koin ->
                val restored = koin.newRoot(savedState = saved)
                advanceUntilIdle()
                assertIs<RootComponent.Child.Login>(restored.active)
            }
        }

    @Test
    fun longBackgroundOnTheBiometricOfferLocks() =
        runStoreTest {
            withGraph { koin ->
                val harness = reachBiometricOffer(koin)
                harness.lifecycle.stop()
                clock.now += config.lockAfter + 1.minutes
                harness.lifecycle.resume()
                advanceUntilIdle()
                assertIs<RootComponent.Child.Login>(harness.active)
            }
        }

    @Test
    fun loginBackArrowOpensTheRegisteredWelcomeAndBackReturnsToLogin() =
        runStoreTest {
            val saved = withGraph { koin -> reachBiometricOffer(koin).stateKeeper.save() }
            withGraph { koin ->
                val restored = koin.newRoot(savedState = null)
                advanceUntilIdle()
                val login = assertIs<RootComponent.Child.Login>(restored.active)
                login.component.onBack()
                advanceUntilIdle()
                val welcome = assertIs<RootComponent.Child.Welcome>(restored.active)
                assertTrue(welcome.component.registered.value, "a PIN exists, so Welcome offers sign-in")
                welcome.component.onLogin("not registered")
                advanceUntilIdle()
                assertIs<RootComponent.Child.Login>(restored.active)
            }
            assertTrue(saved.toString().isNotEmpty())
        }

    @Test
    fun tapOnARestoredBiometricOfferBeforeLaunchResolvesNeverShowsMain() =
        runStoreTest {
            val saved = withGraph { koin -> reachBiometricOffer(koin).stateKeeper.save() }
            val hold = CompletableDeferred<Unit>().also { gate = it }
            withGraph { koin ->
                val restored = koin.newRoot(savedState = saved)
                runCurrent() // restore() waits on the gate; the restored 05b is already interactive
                val offer = assertIs<RootComponent.Child.BiometricSetup>(restored.active)
                offer.component.onIntent(BiometricSetupStore.Intent.Later)
                runCurrent()
                assertIs<RootComponent.Child.BiometricSetup>(restored.active, "Main must not flash before Login")
                hold.complete(Unit)
                advanceUntilIdle()
                assertIs<RootComponent.Child.Login>(restored.active)
            }
        }
}
