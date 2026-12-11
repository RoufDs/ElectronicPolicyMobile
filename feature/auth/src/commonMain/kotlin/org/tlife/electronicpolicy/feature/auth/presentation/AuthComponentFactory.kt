package org.tlife.electronicpolicy.feature.auth.presentation

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.mvikotlin.core.store.StoreFactory
import org.tlife.electronicpolicy.core.common.message.AppMessages
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.navigation.AuthNav
import org.tlife.electronicpolicy.core.resources.AppLocale
import org.tlife.electronicpolicy.core.resources.LanguageStore
import org.tlife.electronicpolicy.feature.auth.domain.model.InMemoryRegistrationGuard
import org.tlife.electronicpolicy.feature.auth.domain.model.RegistrationDraft
import org.tlife.electronicpolicy.feature.auth.domain.model.RegistrationGuard
import org.tlife.electronicpolicy.feature.auth.domain.usecase.CompleteOnboardingUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.EnableBiometricUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.GetBiometricSupportUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.GetBiometricUnlockUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.GetOtpSessionUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.OpenBiometricSettingsUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.ResendOtpUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.ResetRegistrationUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.SetPinUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.UnlockUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.UnlockWithBiometricUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.VerifyCustomerUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.VerifyOtpUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.VerifyPinUseCase
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.BiometricPromptProvider
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.BiometricSetupComponent
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.BiometricSetupStoreFactory
import org.tlife.electronicpolicy.feature.auth.presentation.login.LoginComponent
import org.tlife.electronicpolicy.feature.auth.presentation.login.LoginStoreFactory
import org.tlife.electronicpolicy.feature.auth.presentation.otp.OtpComponent
import org.tlife.electronicpolicy.feature.auth.presentation.otp.OtpStoreFactory
import org.tlife.electronicpolicy.feature.auth.presentation.pin.PinSetupComponent
import org.tlife.electronicpolicy.feature.auth.presentation.pin.PinSetupStoreFactory
import org.tlife.electronicpolicy.feature.auth.presentation.register.RegisterComponent
import org.tlife.electronicpolicy.feature.auth.presentation.register.RegisterStoreFactory
import org.tlife.electronicpolicy.feature.auth.presentation.registerdone.RegisterDoneComponent
import org.tlife.electronicpolicy.feature.auth.presentation.welcome.WelcomeComponent
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock

/** The feature's public entry point: :shared creates every auth screen through this (bound in Koin). */
interface AuthComponentFactory {
    fun welcome(componentContext: ComponentContext, nav: AuthNav): WelcomeComponent

    fun register(componentContext: ComponentContext, nav: AuthNav): RegisterComponent

    fun otp(componentContext: ComponentContext, nav: AuthNav): OtpComponent

    fun pinSetup(componentContext: ComponentContext, nav: AuthNav): PinSetupComponent

    fun biometricSetup(componentContext: ComponentContext, nav: AuthNav): BiometricSetupComponent

    fun registerDone(componentContext: ComponentContext, nav: AuthNav): RegisterDoneComponent

    fun login(componentContext: ComponentContext, nav: AuthNav): LoginComponent
}

internal class DefaultAuthComponentFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val clock: Clock,
    private val verifyCustomer: VerifyCustomerUseCase,
    private val getOtpSession: GetOtpSessionUseCase,
    private val verifyOtp: VerifyOtpUseCase,
    private val resendOtp: ResendOtpUseCase,
    private val setPin: SetPinUseCase,
    private val getBiometricSupport: GetBiometricSupportUseCase,
    private val enableBiometric: EnableBiometricUseCase,
    private val openBiometricSettings: OpenBiometricSettingsUseCase,
    private val completeOnboarding: CompleteOnboardingUseCase,
    private val verifyPin: VerifyPinUseCase,
    private val unlock: UnlockUseCase,
    private val getBiometricUnlock: GetBiometricUnlockUseCase,
    private val unlockWithBiometric: UnlockWithBiometricUseCase,
    private val resetRegistration: ResetRegistrationUseCase,
    private val promptProvider: BiometricPromptProvider,
    private val draft: RegistrationDraft = RegistrationDraft(),
    private val guard: RegistrationGuard = InMemoryRegistrationGuard(),
    private val messages: AppMessages = AppMessages(),
    private val versionName: String = "",
    private val locale: AppLocale = AppLocale(store = EmptyLanguageStore),
) : AuthComponentFactory {
    override fun welcome(
        componentContext: ComponentContext,
        nav: AuthNav,
    ) = WelcomeComponent(componentContext, nav, messages, session, resetRegistration, versionName, locale)

    override fun register(componentContext: ComponentContext, nav: AuthNav) =
        RegisterComponent(
            componentContext = componentContext,
            storeFactory = RegisterStoreFactory(storeFactory, session, mainContext, clock, verifyCustomer, guard),
            nav = nav,
        )

    override fun otp(componentContext: ComponentContext, nav: AuthNav) =
        OtpComponent(
            componentContext = componentContext,
            storeFactory =
                OtpStoreFactory(
                    storeFactory,
                    session,
                    mainContext,
                    clock,
                    getOtpSession,
                    verifyOtp,
                    resendOtp,
                    guard,
                ),
            nav = nav,
        )

    override fun pinSetup(componentContext: ComponentContext, nav: AuthNav) =
        PinSetupComponent(
            componentContext = componentContext,
            storeFactory =
                PinSetupStoreFactory(
                    storeFactory = storeFactory,
                    session = session,
                    mainContext = mainContext,
                    setPin = setPin,
                    completeOnboarding = completeOnboarding,
                    getBiometricSupport = getBiometricSupport,
                    draft = draft,
                ),
            nav = nav,
        )

    override fun registerDone(componentContext: ComponentContext, nav: AuthNav) =
        RegisterDoneComponent(componentContext, nav)

    override fun login(componentContext: ComponentContext, nav: AuthNav) =
        LoginComponent(
            componentContext = componentContext,
            storeFactory =
                LoginStoreFactory(
                    storeFactory = storeFactory,
                    session = session,
                    mainContext = mainContext,
                    verifyPin = verifyPin,
                    unlock = unlock,
                    getBiometricUnlock = getBiometricUnlock,
                    unlockWithBiometric = unlockWithBiometric,
                    resetRegistration = resetRegistration,
                    promptProvider = promptProvider,
                ),
            nav = nav,
        )

    override fun biometricSetup(componentContext: ComponentContext, nav: AuthNav) =
        BiometricSetupComponent(
            componentContext = componentContext,
            storeFactory =
                BiometricSetupStoreFactory(
                    storeFactory = storeFactory,
                    session = session,
                    mainContext = mainContext,
                    enableBiometric = enableBiometric,
                    getBiometricSupport = getBiometricSupport,
                    openBiometricSettings = openBiometricSettings,
                    promptProvider = promptProvider,
                ),
            nav = nav,
        )
}

private object EmptyLanguageStore : LanguageStore {
    override suspend fun load(): String? = null

    override suspend fun save(code: String) = Unit
}
