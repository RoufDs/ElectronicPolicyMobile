package org.tlife.electronicpolicy.root

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.router.stack.pushNew
import com.arkivanov.decompose.router.stack.replaceAll
import com.arkivanov.decompose.router.stack.replaceCurrent
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.koin.mp.KoinPlatform
import org.tlife.electronicpolicy.core.common.config.AppConfig
import org.tlife.electronicpolicy.core.lifecycle.session.AppLifecycleObserver
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.lifecycle.session.SessionState
import org.tlife.electronicpolicy.core.navigation.AuthNav
import org.tlife.electronicpolicy.core.navigation.ConsentNav
import org.tlife.electronicpolicy.feature.auth.presentation.AuthComponentFactory
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.BiometricSetupComponent
import org.tlife.electronicpolicy.feature.auth.presentation.otp.OtpComponent
import org.tlife.electronicpolicy.feature.auth.presentation.pin.PinSetupComponent
import org.tlife.electronicpolicy.feature.auth.presentation.register.RegisterComponent
import org.tlife.electronicpolicy.feature.auth.presentation.welcome.WelcomeComponent
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ConsentComponent
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ConsentComponentFactory

/**
 * Root of the Decompose stack. The launch stack comes from [SessionManager]; moving through
 * onboarding goes through the [AuthNav] / [ConsentNav] contracts the features call.
 */
class RootComponent internal constructor(
    componentContext: ComponentContext,
    private val session: SessionManager,
    private val authFactory: AuthComponentFactory,
    private val consentFactory: ConsentComponentFactory,
    val isDebug: Boolean,
) : ComponentContext by componentContext {
    private val navigation = StackNavigation<Config>()
    private val scope = coroutineScope()
    private var launchResolved = false

    // NOTE: the nav contracts must be initialized BEFORE `stack`. When Decompose restores a saved
    // stack (configuration change, process death), childStack() creates the restored children
    // immediately, inside this constructor, and they receive these objects.
    private val authNav =
        object : AuthNav {
            override fun openConsent() = navigation.pushNew(Config.Consent)

            override fun openContact() = navigation.pushNew(Config.Contact)

            override fun openOtp() = navigation.pushNew(Config.Otp)

            // OTP is consumed: Back must not return to it.
            override fun openPinSetup() = navigation.replaceAll(Config.PinSetup)

            // The PIN is saved (session Active): Back must not return to PIN setup.
            override fun openBiometricSetup() = navigation.replaceAll(Config.BiometricSetup)

            override fun finishOnboarding() {
                // A screen restored after process death can be tapped before restore() resolves the launch
                // state; the launch resolution decides then (e.g. Unlock), so never flash Main first.
                if (launchResolved) navigation.replaceAll(Config.Main)
            }

            override fun back() = navigation.pop()
        }

    private val consentNav =
        object : ConsentNav {
            // Accepted documents are not shown again: Back from Register returns to Welcome.
            override fun onConsentsAccepted() = navigation.replaceCurrent(Config.Register)

            override fun back() = navigation.pop()
        }

    val stack: Value<ChildStack<*, Child>> =
        childStack(
            source = navigation,
            serializer = Config.serializer(),
            initialConfiguration = Config.Splash,
            handleBackButton = true,
            childFactory = ::child,
        )

    init {
        AppLifecycleObserver(lifecycle, session)
        scope.launch {
            if (session.state.value == SessionState.Initializing) session.restore()
            session.state.collect(::onSessionState)
        }
    }

    private fun onSessionState(state: SessionState) {
        if (state == SessionState.Initializing) return
        val top = stack.value.active.configuration as? Config ?: Config.Splash
        if (!launchResolved) {
            launchResolved = true
            // Keep a stack restored after process death when it still fits the session.
            if (top == Config.Splash || !top.fits(state)) navigation.replaceAll(launchConfig(state))
            return
        }
        when (state) {
            SessionState.Locked -> navigation.replaceAll(Config.Unlock)

            // The session was wiped (consent rows included): start onboarding from the beginning.
            SessionState.Expired, SessionState.NotRegistered -> navigation.replaceAll(Config.Welcome)

            // PinSetupPending / Active are reached through the onboarding navigation itself.
            else -> Unit
        }
    }

    private fun launchConfig(state: SessionState): Config =
        when (state) {
            SessionState.NotRegistered, SessionState.Initializing, SessionState.Expired -> Config.Welcome
            SessionState.PinSetupPending -> Config.PinSetup
            SessionState.Locked -> Config.Unlock
            SessionState.Active -> Config.Main
        }

    private fun Config.fits(state: SessionState): Boolean =
        when (this) {
            Config.Welcome, Config.Consent, Config.Register, Config.Otp, Config.Contact -> {
                state == SessionState.NotRegistered || state == SessionState.Expired
            }

            Config.PinSetup -> {
                state == SessionState.PinSetupPending
            }

            // Offered once, right after the PIN is saved (Active). After process death the session restores
            // to Locked, so the user unlocks instead and is not offered biometrics a second time.
            Config.BiometricSetup -> {
                state == SessionState.Active
            }

            Config.Unlock -> {
                state == SessionState.Locked
            }

            Config.Main -> {
                state == SessionState.Active
            }

            Config.Splash -> {
                false
            }
        }

    private fun child(config: Config, context: ComponentContext): Child =
        when (config) {
            Config.Splash -> {
                Child.Splash
            }

            Config.Welcome -> {
                Child.Welcome(authFactory.welcome(context, authNav))
            }

            Config.Consent -> {
                Child.Consent(consentFactory.create(context, consentNav))
            }

            Config.Register -> {
                Child.Register(authFactory.register(context, authNav))
            }

            Config.Otp -> {
                Child.Otp(authFactory.otp(context, authNav))
            }

            Config.PinSetup -> {
                Child.PinSetup(authFactory.pinSetup(context, authNav))
            }

            Config.BiometricSetup -> {
                Child.BiometricSetup(authFactory.biometricSetup(context, authNav))
            }

            Config.Contact -> {
                Child.Placeholder(PlaceholderKind.Contact, onBack = navigation::pop)
            }

            Config.Main -> {
                Child.Placeholder(
                    kind = PlaceholderKind.Main,
                    onReset = ::resetOnboarding.takeIf { isDebug },
                )
            }

            Config.Unlock -> {
                Child.Placeholder(
                    kind = PlaceholderKind.Unlock,
                    onContinue = ::continueUnlocked.takeIf { isDebug },
                    onReset = ::resetOnboarding.takeIf { isDebug },
                )
            }
        }

    /** Debug only: the Unlock screen is not designed yet. */
    private fun continueUnlocked() {
        session.activate()
        navigation.replaceAll(Config.Main)
    }

    /** Debug only: forget tokens and PIN so onboarding can be run again. */
    private fun resetOnboarding() {
        scope.launch { session.reset() }
    }

    sealed interface Child {
        data object Splash : Child

        class Welcome(val component: WelcomeComponent) : Child

        class Consent(val component: ConsentComponent) : Child

        class Register(val component: RegisterComponent) : Child

        class Otp(val component: OtpComponent) : Child

        class PinSetup(val component: PinSetupComponent) : Child

        class BiometricSetup(val component: BiometricSetupComponent) : Child

        /** Screens outside section "1 · เข้าใช้งานครั้งแรก". */
        class Placeholder(
            val kind: PlaceholderKind,
            val onBack: (() -> Unit)? = null,
            val onContinue: (() -> Unit)? = null,
            val onReset: (() -> Unit)? = null,
        ) : Child
    }

    /** Saved in the Android state bundle: ids only, never personal data. */
    @Serializable
    private sealed interface Config {
        @Serializable data object Splash : Config

        @Serializable data object Welcome : Config

        @Serializable data object Consent : Config

        @Serializable data object Register : Config

        @Serializable data object Otp : Config

        @Serializable data object PinSetup : Config

        @Serializable data object BiometricSetup : Config

        @Serializable data object Contact : Config

        @Serializable data object Main : Config

        @Serializable data object Unlock : Config
    }
}

enum class PlaceholderKind { Main, Unlock, Contact }

/** Builds the root from the Koin graph started by [org.tlife.electronicpolicy.di.initKoin]. */
fun createRootComponent(componentContext: ComponentContext): RootComponent {
    val koin = KoinPlatform.getKoin()
    return RootComponent(
        componentContext = componentContext,
        session = koin.get(),
        authFactory = koin.get(),
        consentFactory = koin.get(),
        isDebug = koin.get<AppConfig>().isDebug,
    )
}
