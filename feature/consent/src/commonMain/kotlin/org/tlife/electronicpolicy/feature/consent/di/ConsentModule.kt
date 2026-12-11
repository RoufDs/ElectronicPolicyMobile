package org.tlife.electronicpolicy.feature.consent.di

import org.koin.core.module.Module
import org.koin.dsl.module
import org.tlife.electronicpolicy.core.common.dispatcher.DispatcherProvider
import org.tlife.electronicpolicy.feature.consent.data.local.ConsentLocalDataSource
import org.tlife.electronicpolicy.feature.consent.data.local.SqlConsentLocalDataSource
import org.tlife.electronicpolicy.feature.consent.data.repository.ConsentRepositoryImpl
import org.tlife.electronicpolicy.feature.consent.domain.repository.ConsentRepository
import org.tlife.electronicpolicy.feature.consent.domain.usecase.AcceptConsentUseCase
import org.tlife.electronicpolicy.feature.consent.domain.usecase.GetPendingConsentsUseCase
import org.tlife.electronicpolicy.feature.consent.domain.usecase.SaveMarketingOptInUseCase
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ConsentComponent
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ConsentComponentFactory
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ConsentStoreFactory
import kotlin.time.Clock

val consentModule: Module =
    module {
        single<ConsentLocalDataSource> { SqlConsentLocalDataSource(db = get(), storage = get()) }
        single<ConsentRepository> { ConsentRepositoryImpl(local = get(), clock = Clock.System) }
        factory { GetPendingConsentsUseCase(repository = get(), dispatcher = get<DispatcherProvider>().io) }
        factory { SaveMarketingOptInUseCase(repository = get(), dispatcher = get<DispatcherProvider>().io) }
        factory { AcceptConsentUseCase(repository = get(), dispatcher = get<DispatcherProvider>().io) }
        factory<ConsentComponentFactory> {
            ConsentComponentFactory { componentContext, nav ->
                ConsentComponent(
                    componentContext = componentContext,
                    storeFactory =
                        ConsentStoreFactory(
                            storeFactory = get(),
                            session = get(),
                            mainContext = get<DispatcherProvider>().main,
                            getPendingConsents = get(),
                            acceptConsent = get(),
                            saveMarketingOptIn = get(),
                        ),
                    nav = nav,
                )
            }
        }
    }
