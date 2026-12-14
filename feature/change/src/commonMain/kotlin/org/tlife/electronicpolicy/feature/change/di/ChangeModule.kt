package org.tlife.electronicpolicy.feature.change.di

import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module
import org.tlife.electronicpolicy.core.common.dispatcher.DispatcherProvider
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.feature.change.data.remote.ChangeApi
import org.tlife.electronicpolicy.feature.change.data.remote.mock.ChangeMockRoutes
import org.tlife.electronicpolicy.feature.change.data.repository.ChangeRepositoryImpl
import org.tlife.electronicpolicy.feature.change.domain.repository.ChangeRepository
import org.tlife.electronicpolicy.feature.change.domain.usecase.GetAddressCatalogUseCase
import org.tlife.electronicpolicy.feature.change.domain.usecase.GetChangeRequestUseCase
import org.tlife.electronicpolicy.feature.change.domain.usecase.GetChangeRequestsUseCase
import org.tlife.electronicpolicy.feature.change.domain.usecase.GetChangeablePoliciesUseCase
import org.tlife.electronicpolicy.feature.change.domain.usecase.GetCurrentAddressUseCase
import org.tlife.electronicpolicy.feature.change.domain.usecase.PickAttachmentUseCase
import org.tlife.electronicpolicy.feature.change.domain.usecase.RemoveAttachmentUseCase
import org.tlife.electronicpolicy.feature.change.domain.usecase.SubmitAddressChangeUseCase
import org.tlife.electronicpolicy.feature.change.presentation.ChangeComponentFactory
import org.tlife.electronicpolicy.feature.change.presentation.DefaultChangeComponentFactory
import org.tlife.electronicpolicy.feature.change.presentation.address.ChangeAddressStoreFactory
import org.tlife.electronicpolicy.feature.change.presentation.address.ChangeAddressUseCases
import org.tlife.electronicpolicy.feature.change.presentation.done.ChangeDoneStoreFactory
import org.tlife.electronicpolicy.feature.change.presentation.history.ChangeHistoryStoreFactory
import org.tlife.electronicpolicy.feature.change.presentation.select.ChangeSelectStoreFactory

val changeModule: Module =
    module {
        single { ChangeApi(client = get()) }
        single<ChangeRepository> {
            ChangeRepositoryImpl(
                api = get(),
                uploader = get(),
                attachments = get(),
                unitOfWork = get(),
            )
        }
        // Only used when AppConfig.useMockBackend.
        single { ChangeMockRoutes() } bind MockRoute::class

        factory { GetChangeablePoliciesUseCase(get(), get<DispatcherProvider>().io) }
        factory { GetAddressCatalogUseCase(get(), get<DispatcherProvider>().io) }
        factory { GetCurrentAddressUseCase(get(), get<DispatcherProvider>().io) }
        factory { SubmitAddressChangeUseCase(get(), get<DispatcherProvider>().io) }
        factory { GetChangeRequestsUseCase(get(), get<DispatcherProvider>().io) }
        factory { GetChangeRequestUseCase(get(), get<DispatcherProvider>().io) }
        factory { PickAttachmentUseCase(get(), get<DispatcherProvider>().main) }
        factory { RemoveAttachmentUseCase(get(), get<DispatcherProvider>().io) }

        single<ChangeComponentFactory> {
            val main = get<DispatcherProvider>().main
            DefaultChangeComponentFactory(
                select = ChangeSelectStoreFactory(get(), get(), main, get()),
                address =
                    ChangeAddressStoreFactory(
                        storeFactory = get(),
                        session = get(),
                        mainContext = main,
                        useCases =
                            ChangeAddressUseCases(
                                getCurrent = get(),
                                getCatalog = get(),
                                pickAttachment = get(),
                                removeAttachment = get(),
                                submit = get(),
                            ),
                    ),
                done = ChangeDoneStoreFactory(get(), get(), main, get()),
                history = ChangeHistoryStoreFactory(get(), get(), main, get()),
            )
        }
    }
