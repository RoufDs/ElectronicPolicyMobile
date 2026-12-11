package org.tlife.electronicpolicy.feature.auth.di

import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module
import org.tlife.electronicpolicy.core.common.config.AppConfig
import org.tlife.electronicpolicy.core.common.dispatcher.DispatcherProvider
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.feature.auth.data.mapper.OtpChallengeMapper
import org.tlife.electronicpolicy.feature.auth.data.remote.AuthApi
import org.tlife.electronicpolicy.feature.auth.data.remote.mock.AuthMockRoutes
import org.tlife.electronicpolicy.feature.auth.data.repository.AuthRepositoryImpl
import org.tlife.electronicpolicy.feature.auth.data.repository.CredentialRepositoryImpl
import org.tlife.electronicpolicy.feature.auth.data.repository.SecureRegistrationGuard
import org.tlife.electronicpolicy.feature.auth.domain.model.RegistrationDraft
import org.tlife.electronicpolicy.feature.auth.domain.model.RegistrationGuard
import org.tlife.electronicpolicy.feature.auth.domain.repository.AuthRepository
import org.tlife.electronicpolicy.feature.auth.domain.repository.CredentialRepository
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
import org.tlife.electronicpolicy.feature.auth.presentation.AuthComponentFactory
import org.tlife.electronicpolicy.feature.auth.presentation.DefaultAuthComponentFactory
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.ResourceBiometricPromptProvider
import kotlin.time.Clock

val authModule: Module =
    module {
        // data
        single { AuthApi(client = get()) }
        single { RegistrationDraft() }
        single<RegistrationGuard> { SecureRegistrationGuard(storage = get(), clock = Clock.System) }
        single<AuthRepository> {
            AuthRepositoryImpl(
                api = get(),
                tokens = get(),
                session = get(),
                mapper = OtpChallengeMapper(Clock.System),
                draft = get(),
            )
        }
        single<CredentialRepository> {
            CredentialRepositoryImpl(pinStore = get(), biometric = get(), biometricPreference = get(), session = get())
        }
        // Only used when AppConfig.useMockBackend (the network module collects every MockRoute).
        single { AuthMockRoutes(messages = get()) } bind MockRoute::class

        // domain
        factory { VerifyCustomerUseCase(get(), Clock.System, get<DispatcherProvider>().io) }
        factory { ResendOtpUseCase(get(), get<DispatcherProvider>().io) }
        factory { VerifyOtpUseCase(get(), get<DispatcherProvider>().io) }
        factory { GetOtpSessionUseCase(get(), get<DispatcherProvider>().io) }
        factory { SetPinUseCase(get(), get<DispatcherProvider>().default) }
        factory { GetBiometricSupportUseCase(get(), get<DispatcherProvider>().main) }
        // Biometric prompts must be launched from the main thread.
        factory { EnableBiometricUseCase(get(), get<DispatcherProvider>().main) }
        factory { OpenBiometricSettingsUseCase(get(), get<DispatcherProvider>().main) }
        factory { VerifyPinUseCase(get(), get<DispatcherProvider>().io) }
        factory { UnlockUseCase(get(), get<DispatcherProvider>().main) }
        factory { GetBiometricUnlockUseCase(get(), get<DispatcherProvider>().main) }
        factory { UnlockWithBiometricUseCase(get(), get<DispatcherProvider>().main) }
        factory { ResetRegistrationUseCase(get(), get<DispatcherProvider>().main) }
        factory { CompleteOnboardingUseCase(get(), get<DispatcherProvider>().main) }

        // presentation
        factory<AuthComponentFactory> {
            DefaultAuthComponentFactory(
                storeFactory = get(),
                session = get(),
                mainContext = get<DispatcherProvider>().main,
                clock = Clock.System,
                verifyCustomer = get(),
                getOtpSession = get(),
                verifyOtp = get(),
                resendOtp = get(),
                setPin = get(),
                getBiometricSupport = get(),
                enableBiometric = get(),
                openBiometricSettings = get(),
                verifyPin = get(),
                unlock = get(),
                getBiometricUnlock = get(),
                unlockWithBiometric = get(),
                resetRegistration = get(),
                completeOnboarding = get(),
                draft = get(),
                guard = get(),
                messages = get(),
                versionName = get<AppConfig>().versionName,
                locale = get(),
                promptProvider = ResourceBiometricPromptProvider,
            )
        }
    }
