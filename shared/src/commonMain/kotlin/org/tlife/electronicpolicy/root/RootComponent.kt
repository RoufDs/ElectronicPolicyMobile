package org.tlife.electronicpolicy.root

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.router.stack.popTo
import com.arkivanov.decompose.router.stack.pushNew
import com.arkivanov.decompose.router.stack.replaceAll
import com.arkivanov.decompose.router.stack.replaceCurrent
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.koin.mp.KoinPlatform
import org.tlife.electronicpolicy.core.common.config.AppConfig
import org.tlife.electronicpolicy.core.common.message.AppMessages
import org.tlife.electronicpolicy.core.lifecycle.session.AppLifecycleObserver
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.lifecycle.session.SessionState
import org.tlife.electronicpolicy.core.navigation.AuthNav
import org.tlife.electronicpolicy.core.navigation.ChangeNav
import org.tlife.electronicpolicy.core.navigation.ClaimNav
import org.tlife.electronicpolicy.core.navigation.ConsentNav
import org.tlife.electronicpolicy.core.navigation.ContactNav
import org.tlife.electronicpolicy.core.navigation.Destination
import org.tlife.electronicpolicy.core.navigation.MainNav
import org.tlife.electronicpolicy.core.navigation.MainTab
import org.tlife.electronicpolicy.core.navigation.PayNav
import org.tlife.electronicpolicy.core.navigation.SettingsNav
import org.tlife.electronicpolicy.core.resources.AppLocale
import org.tlife.electronicpolicy.core.resources.LanguageStore
import org.tlife.electronicpolicy.feature.auth.presentation.AuthComponentFactory
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.BiometricSetupComponent
import org.tlife.electronicpolicy.feature.auth.presentation.login.LoginComponent
import org.tlife.electronicpolicy.feature.auth.presentation.otp.OtpComponent
import org.tlife.electronicpolicy.feature.auth.presentation.pin.PinSetupComponent
import org.tlife.electronicpolicy.feature.auth.presentation.register.RegisterComponent
import org.tlife.electronicpolicy.feature.auth.presentation.registerdone.RegisterDoneComponent
import org.tlife.electronicpolicy.feature.auth.presentation.welcome.WelcomeComponent
import org.tlife.electronicpolicy.feature.change.presentation.address.ChangeAddressComponent
import org.tlife.electronicpolicy.feature.change.presentation.done.ChangeDoneComponent
import org.tlife.electronicpolicy.feature.change.presentation.history.ChangeHistoryComponent
import org.tlife.electronicpolicy.feature.change.presentation.select.ChangeSelectComponent
import org.tlife.electronicpolicy.feature.claim.presentation.detail.ClaimDetailComponent
import org.tlife.electronicpolicy.feature.claim.presentation.done.ClaimDoneComponent
import org.tlife.electronicpolicy.feature.claim.presentation.history.ClaimHistoryComponent
import org.tlife.electronicpolicy.feature.claim.presentation.select.ClaimSelectComponent
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.ClaimWizardComponent
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ConsentComponent
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ConsentComponentFactory
import org.tlife.electronicpolicy.feature.consent.presentation.terms.TermsComponent
import org.tlife.electronicpolicy.feature.contact.presentation.contact.ContactComponent
import org.tlife.electronicpolicy.feature.home.presentation.hub.HistoryHubComponent
import org.tlife.electronicpolicy.feature.payment.presentation.history.PayHistoryComponent
import org.tlife.electronicpolicy.feature.payment.presentation.list.PayListComponent
import org.tlife.electronicpolicy.feature.payment.presentation.qr.PayQrComponent
import org.tlife.electronicpolicy.feature.policy.presentation.card.PolicyCardComponent
import org.tlife.electronicpolicy.feature.policy.presentation.info.PolicyInfoComponent
import org.tlife.electronicpolicy.feature.settings.presentation.cancel.CancelAccountComponent
import org.tlife.electronicpolicy.feature.settings.presentation.changepin.ChangePinComponent
import org.tlife.electronicpolicy.feature.settings.presentation.settings.SettingsComponent
import org.tlife.electronicpolicy.main.MainComponent
import org.tlife.electronicpolicy.main.MainDependencies
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Root of the Decompose stack. The launch stack comes from [SessionManager]; moving through
 * onboarding goes through the [AuthNav] / [ConsentNav] contracts the features call.
 */
class RootComponent internal constructor(
    componentContext: ComponentContext,
    private val session: SessionManager,
    private val authFactory: AuthComponentFactory,
    private val consentFactory: ConsentComponentFactory,
    private val mainDependencies: MainDependencies,
    val isDebug: Boolean,
    val messages: AppMessages = AppMessages(),
    val locale: AppLocale = AppLocale(store = InMemoryLanguageStore()),
    /** The splash stays at least this long so its animation reads (the launch state itself is quick). */
    private val minSplash: Duration = MIN_SPLASH,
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
                // state; the launch resolution decides then (e.g. Login), so never flash the next screen first.
                if (launchResolved) navigation.replaceAll(Config.RegisterDone)
            }

            override fun openWelcome() = navigation.pushNew(Config.Welcome)

            override fun openLogin() {
                if (launchResolved) session.lock()
            }

            override fun enterApp() {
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

    private val comingSoonState = MutableStateFlow<Destination?>(null)

    /** The later-stage screen the user just tried to open; shown as a "coming soon" dialog until dismissed. */
    val comingSoon: StateFlow<Destination?> = comingSoonState

    // Exits of the signed-in screens. Cards and info are pushed over Main, so the tab bar is hidden there.
    private val mainNav =
        object : MainNav {
            override fun openTab(tab: MainTab) {
                mainIndex().takeIf { it >= 0 }?.let(navigation::popTo)
                mainComponent()?.select(tab)
            }

            override fun openPolicyCard(policyId: String) = navigation.pushNew(Config.PolicyCard(policyId))

            override fun openPolicyInfo(policyId: String, tab: Int) =
                navigation.pushNew(
                    Config.PolicyInfo(policyId, tab),
                )

            override fun open(destination: Destination, policyId: String?) {
                when (destination) {
                    Destination.Claim -> {
                        navigation.pushNew(
                            if (policyId !=
                                null
                            ) {
                                Config.ClaimWizard(policyId, false)
                            } else {
                                Config.ClaimSelect
                            },
                        )
                    }

                    Destination.ClaimHistory -> {
                        navigation.pushNew(Config.ClaimHistory)
                    }

                    Destination.ChangeInfo -> {
                        navigation.pushNew(Config.ChangeSelect)
                    }

                    Destination.ChangeHistory -> {
                        navigation.pushNew(Config.ChangeHistory)
                    }

                    Destination.Pay -> {
                        navigation.pushNew(Config.PayList)
                    }

                    Destination.PayHistory -> {
                        navigation.pushNew(Config.PayHistory)
                    }

                    Destination.History -> {
                        navigation.pushNew(Config.HistoryHub)
                    }

                    Destination.Contact -> {
                        navigation.pushNew(Config.Contact)
                    }

                    Destination.Settings -> {
                        navigation.pushNew(Config.Settings)
                    }

                    else -> {
                        comingSoonState.value = destination
                    }
                }
            }

            override fun openClaim(claimNo: String) = navigation.pushNew(Config.ClaimDetail(claimNo))

            override fun back() = navigation.pop()
        }

    // Exits of the claim screens (V6 17-25). The form is replaced by "sent" so Back cannot return to it.
    private val claimNav =
        object : ClaimNav {
            override fun openWizard(policyId: String) = navigation.pushNew(Config.ClaimWizard(policyId, false))

            override fun resumeDraft() = navigation.pushNew(Config.ClaimWizard(null, true))

            override fun openDetail(claimNo: String) = navigation.pushNew(Config.ClaimDetail(claimNo))

            override fun claimSubmitted(claimNo: String) = navigation.replaceCurrent(Config.ClaimDone(claimNo))

            override fun openHistory() {
                mainIndex().takeIf { it >= 0 }?.let(navigation::popTo)
                navigation.pushNew(Config.ClaimHistory)
            }

            override fun openHome() {
                mainIndex().takeIf { it >= 0 }?.let(navigation::popTo)
                mainComponent()?.select(MainTab.Home)
            }

            override fun openContact() = navigation.pushNew(Config.Contact)

            override fun back() = navigation.pop()
        }

    // Exits of the change-data screens (V6 26-29). The form is replaced by "sent" so Back cannot return to it.
    private val changeNav =
        object : ChangeNav {
            override fun openAddress(policyId: String?) = navigation.pushNew(Config.ChangeAddress(policyId))

            override fun changeSubmitted(refNo: String) = navigation.replaceCurrent(Config.ChangeDone(refNo))

            override fun openHistory() {
                mainIndex().takeIf { it >= 0 }?.let(navigation::popTo)
                navigation.pushNew(Config.ChangeHistory)
            }

            override fun openHome() {
                mainIndex().takeIf { it >= 0 }?.let(navigation::popTo)
                mainComponent()?.select(MainTab.Home)
            }

            // The other change types have no design yet.
            override fun comingSoon() {
                comingSoonState.value = Destination.ChangeInfo
            }

            override fun back() = navigation.pop()
        }

    // Exits of Contact (V6 34), signed in or not.
    private val contactNav =
        object : ContactNav {
            override fun back() = navigation.pop()
        }

    // Exits of Settings, Change PIN and Cancel account (V6 35-37). Logout and cancellation end the session in the
    // feature; the session observer below then replaces the whole stack, so no navigation is needed here.
    private val settingsNav =
        object : SettingsNav {
            override fun openChangePin() = navigation.pushNew(Config.ChangePin)

            override fun openCancelAccount() = navigation.pushNew(Config.CancelAccount)

            override fun openChangeInfo() = navigation.pushNew(Config.ChangeSelect)

            override fun openTerms() = navigation.pushNew(Config.Terms)

            override fun back() = navigation.pop()
        }

    // Exits of the premium payment screens (V6 30-32).
    private val payNav =
        object : PayNav {
            override fun openQr(policyNo: String) = navigation.pushNew(Config.PayQr(policyNo))

            override fun openHistory() = navigation.pushNew(Config.PayHistory)

            override fun openHome() {
                mainIndex().takeIf { it >= 0 }?.let(navigation::popTo)
                mainComponent()?.select(MainTab.Home)
            }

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
            coroutineScope {
                val minimum = launch { delay(minSplash) }
                // The saved language first, so the very first screen is already in it.
                locale.restore()
                if (session.state.value == SessionState.Initializing) session.restore()
                minimum.join()
            }
            session.state.collect(::onSessionState)
        }
    }

    private fun mainIndex(): Int = stack.value.items.indexOfFirst { it.configuration == Config.Main }

    private fun mainComponent(): MainComponent? =
        stack.value.items.firstNotNullOfOrNull { (it.instance as? Child.Main)?.component }

    fun dismissComingSoon() {
        comingSoonState.value = null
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
            SessionState.Locked -> navigation.replaceAll(Config.Login)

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
            SessionState.Locked -> Config.Login
            SessionState.Active -> Config.Main
        }

    @Suppress("CyclomaticComplexMethod") // one branch per screen of the stack
    private fun Config.fits(state: SessionState): Boolean =
        when (this) {
            // Welcome is also reachable from Login (back arrow), where the session is Locked.
            Config.Welcome -> {
                state == SessionState.NotRegistered || state == SessionState.Expired || state == SessionState.Locked
            }

            Config.Consent, Config.Register, Config.Otp -> {
                state == SessionState.NotRegistered || state == SessionState.Expired
            }

            // Reachable before registration (Welcome, Register) and from the signed-in app.
            Config.Contact -> {
                state == SessionState.NotRegistered || state == SessionState.Expired || state == SessionState.Active
            }

            Config.PinSetup -> {
                state == SessionState.PinSetupPending
            }

            // Offered once, right after the PIN is saved (Active). After process death the session restores
            // to Locked, so the user unlocks instead and is not offered biometrics a second time.
            Config.BiometricSetup -> {
                state == SessionState.Active
            }

            Config.Login -> {
                state == SessionState.Locked
            }

            Config.RegisterDone -> {
                state == SessionState.Active
            }

            Config.Main, is Config.PolicyCard, is Config.PolicyInfo,
            Config.ClaimSelect, is Config.ClaimWizard, is Config.ClaimDone, Config.ClaimHistory, is Config.ClaimDetail,
            Config.ChangeSelect, is Config.ChangeAddress, is Config.ChangeDone, Config.ChangeHistory,
            Config.PayList, is Config.PayQr, Config.PayHistory, Config.HistoryHub,
            Config.Settings, Config.ChangePin, Config.CancelAccount, Config.Terms,
            -> {
                state == SessionState.Active
            }

            Config.Splash -> {
                false
            }
        }

    @Suppress("CyclomaticComplexMethod", "LongMethod") // one branch per screen of the stack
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
                Child.Contact(mainDependencies.contact.contact(context, contactNav))
            }

            Config.Settings -> {
                Child.Settings(mainDependencies.settings.settings(context, settingsNav))
            }

            Config.ChangePin -> {
                Child.ChangePin(mainDependencies.settings.changePin(context, settingsNav))
            }

            Config.CancelAccount -> {
                Child.CancelAccount(mainDependencies.settings.cancelAccount(context, settingsNav))
            }

            Config.Terms -> {
                Child.Terms(mainDependencies.terms.create(context, onBack = navigation::pop))
            }

            Config.Main -> {
                Child.Main(MainComponent(context, mainNav, mainDependencies))
            }

            is Config.PolicyCard -> {
                Child.PolicyCard(mainDependencies.policy.card(context, mainNav, config.policyId))
            }

            is Config.PolicyInfo -> {
                Child.PolicyInfo(mainDependencies.policy.info(context, mainNav, config.policyId, config.tab))
            }

            Config.ChangeSelect -> {
                Child.ChangeSelect(mainDependencies.change.select(context, changeNav))
            }

            is Config.ChangeAddress -> {
                Child.ChangeAddress(mainDependencies.change.address(context, changeNav, config.policyId))
            }

            is Config.ChangeDone -> {
                Child.ChangeDone(mainDependencies.change.done(context, changeNav, config.refNo))
            }

            Config.ChangeHistory -> {
                Child.ChangeHistory(mainDependencies.change.history(context, changeNav))
            }

            Config.PayList -> {
                Child.PayList(mainDependencies.payment.list(context, payNav))
            }

            is Config.PayQr -> {
                Child.PayQr(mainDependencies.payment.qr(context, payNav, config.policyNo))
            }

            Config.PayHistory -> {
                Child.PayHistory(mainDependencies.payment.history(context, payNav))
            }

            Config.HistoryHub -> {
                Child.HistoryHub(mainDependencies.home.historyHub(context, mainNav))
            }

            Config.ClaimSelect -> {
                Child.ClaimSelect(mainDependencies.claim.select(context, claimNav))
            }

            is Config.ClaimWizard -> {
                Child.ClaimWizard(mainDependencies.claim.wizard(context, claimNav, config.policyId, config.resume))
            }

            is Config.ClaimDone -> {
                Child.ClaimDone(mainDependencies.claim.done(context, claimNav, config.claimNo))
            }

            Config.ClaimHistory -> {
                Child.ClaimHistory(mainDependencies.claim.history(context, claimNav))
            }

            is Config.ClaimDetail -> {
                Child.ClaimDetail(mainDependencies.claim.detail(context, claimNav, config.claimNo))
            }

            Config.Login -> {
                Child.Login(authFactory.login(context, authNav))
            }

            Config.RegisterDone -> {
                Child.RegisterDone(authFactory.registerDone(context, authNav))
            }
        }

    /** Debug only: forget tokens and PIN so onboarding can be run again. */
    fun resetOnboarding() {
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

        class RegisterDone(val component: RegisterDoneComponent) : Child

        class Login(val component: LoginComponent) : Child

        class Main(val component: MainComponent) : Child

        class PolicyCard(val component: PolicyCardComponent) : Child

        class PolicyInfo(val component: PolicyInfoComponent) : Child

        class Contact(val component: ContactComponent) : Child

        class Settings(val component: SettingsComponent) : Child

        class ChangePin(val component: ChangePinComponent) : Child

        class CancelAccount(val component: CancelAccountComponent) : Child

        class Terms(val component: TermsComponent) : Child

        class ChangeSelect(val component: ChangeSelectComponent) : Child

        class ChangeAddress(val component: ChangeAddressComponent) : Child

        class ChangeDone(val component: ChangeDoneComponent) : Child

        class ChangeHistory(val component: ChangeHistoryComponent) : Child

        class PayList(val component: PayListComponent) : Child

        class PayQr(val component: PayQrComponent) : Child

        class PayHistory(val component: PayHistoryComponent) : Child

        class HistoryHub(val component: HistoryHubComponent) : Child

        class ClaimSelect(val component: ClaimSelectComponent) : Child

        class ClaimWizard(val component: ClaimWizardComponent) : Child

        class ClaimDone(val component: ClaimDoneComponent) : Child

        class ClaimHistory(val component: ClaimHistoryComponent) : Child

        class ClaimDetail(val component: ClaimDetailComponent) : Child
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

        @Serializable data object Login : Config

        @Serializable data object RegisterDone : Config

        @Serializable data class PolicyCard(val policyId: String) : Config

        @Serializable data class PolicyInfo(val policyId: String, val tab: Int) : Config

        @Serializable data object Settings : Config

        @Serializable data object ChangePin : Config

        @Serializable data object CancelAccount : Config

        @Serializable data object Terms : Config

        @Serializable data object ChangeSelect : Config

        /** [policyId] null = the "all policies" choice. */
        @Serializable data class ChangeAddress(val policyId: String?) : Config

        @Serializable data class ChangeDone(val refNo: String) : Config

        @Serializable data object ChangeHistory : Config

        @Serializable data object PayList : Config

        @Serializable data class PayQr(val policyNo: String) : Config

        @Serializable data object PayHistory : Config

        @Serializable data object HistoryHub : Config

        @Serializable data object ClaimSelect : Config

        /** [policyId] starts a new claim; null with [resume] continues the saved draft. */
        @Serializable data class ClaimWizard(val policyId: String?, val resume: Boolean) : Config

        @Serializable data class ClaimDone(val claimNo: String) : Config

        @Serializable data object ClaimHistory : Config

        @Serializable data class ClaimDetail(val claimNo: String) : Config
    }
}

/** Default for tests and previews: nothing is persisted. */
internal class InMemoryLanguageStore : LanguageStore {
    private var code: String? = null

    override suspend fun load(): String? = code

    override suspend fun save(code: String) {
        this.code = code
    }
}

private val MIN_SPLASH = 1200.milliseconds

/** Builds the root from the Koin graph started by [org.tlife.electronicpolicy.di.initKoin]. */
fun createRootComponent(componentContext: ComponentContext): RootComponent {
    val koin = KoinPlatform.getKoin()
    return RootComponent(
        componentContext = componentContext,
        session = koin.get(),
        authFactory = koin.get(),
        consentFactory = koin.get(),
        mainDependencies = koin.get(),
        isDebug = koin.get<AppConfig>().isDebug,
        messages = koin.get(),
        locale = koin.get(),
    )
}
