package org.tlife.electronicpolicy.feature.contact.di

import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module
import org.tlife.electronicpolicy.core.common.dispatcher.DispatcherProvider
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.feature.contact.data.remote.ContactApi
import org.tlife.electronicpolicy.feature.contact.data.remote.mock.ContactMockRoutes
import org.tlife.electronicpolicy.feature.contact.data.repository.ContactRepositoryImpl
import org.tlife.electronicpolicy.feature.contact.domain.repository.ContactRepository
import org.tlife.electronicpolicy.feature.contact.domain.usecase.GetContactChannelsUseCase
import org.tlife.electronicpolicy.feature.contact.presentation.ContactComponentFactory
import org.tlife.electronicpolicy.feature.contact.presentation.DefaultContactComponentFactory
import org.tlife.electronicpolicy.feature.contact.presentation.contact.ContactStoreFactory

/** Needs from the graph: HttpClient, StoreFactory, SessionManager, DispatcherProvider and ExternalLinkLauncher. */
val contactModule: Module =
    module {
        single { ContactApi(client = get()) }
        // Nothing is cached or per-customer, so there is nothing to clear at logout.
        single<ContactRepository> { ContactRepositoryImpl(api = get()) }
        // Only used when AppConfig.useMockBackend.
        single { ContactMockRoutes() } bind MockRoute::class

        factory { GetContactChannelsUseCase(get(), get<DispatcherProvider>().io) }

        single<ContactComponentFactory> {
            DefaultContactComponentFactory(
                store = ContactStoreFactory(get(), get(), get<DispatcherProvider>().main, get()),
                launcher = get(),
            )
        }
    }
