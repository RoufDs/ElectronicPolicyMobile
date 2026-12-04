package org.tlife.electronicpolicy.feature.auth.presentation

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.mvikotlin.core.store.StoreFactory
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.navigation.AuthNav
import org.tlife.electronicpolicy.feature.auth.domain.usecase.CompleteOnboardingUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.EnableBiometricUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.GetBiometricSupportUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.GetOtpSessionUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.ResendOtpUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.SetPinUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.VerifyCustomerUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.VerifyOtpUseCase
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.BiometricPromptProvider
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.BiometricSetupComponent
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.BiometricSetupStoreFactory
import org.tlife.electronicpolicy.feature.auth.presentation.otp.OtpComponent
import org.tlife.electronicpolicy.feature.auth.presentation.otp.OtpStoreFactory
import org.tlife.electronicpolicy.feature.auth.presentation.pin.PinSetupComponent
import org.tlife.electronicpolicy.feature.auth.presentation.pin.PinSetupStoreFactory
import org.tlife.electronicpolicy.feature.auth.presentation.register.RegisterComponent
import org.tlife.electronicpolicy.feature.auth.presentation.register.RegisterStoreFactory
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
    private val completeOnboarding: CompleteOnboardingUseCase,
    private val promptProvider: BiometricPromptProvider,
) : AuthComponentFactory {
    override fun welcome(componentContext: ComponentContext, nav: AuthNav) = WelcomeComponent(componentContext, nav)

    override fun register(componentContext: ComponentContext, nav: AuthNav) =
        RegisterComponent(
            componentContext = componentContext,
            storeFactory = RegisterStoreFactory(storeFactory, session, mainContext, verifyCustomer),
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
                    promptProvider = promptProvider,
                ),
            nav = nav,
        )
}
