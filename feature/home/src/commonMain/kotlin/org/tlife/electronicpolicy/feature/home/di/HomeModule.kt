package org.tlife.electronicpolicy.feature.home.di

import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module
import org.tlife.electronicpolicy.core.common.dispatcher.DispatcherProvider
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.feature.home.data.remote.HomeApi
import org.tlife.electronicpolicy.feature.home.data.remote.mock.HomeMockRoutes
import org.tlife.electronicpolicy.feature.home.data.repository.HomeRepositoryImpl
import org.tlife.electronicpolicy.feature.home.domain.repository.HomeRepository
import org.tlife.electronicpolicy.feature.home.domain.usecase.GetHistoryCountsUseCase
import org.tlife.electronicpolicy.feature.home.domain.usecase.GetHomeSummaryUseCase
import org.tlife.electronicpolicy.feature.home.domain.usecase.GetPromoContentsUseCase
import org.tlife.electronicpolicy.feature.home.presentation.DefaultHomeComponentFactory
import org.tlife.electronicpolicy.feature.home.presentation.HomeComponentFactory
import kotlin.time.Clock

val homeModule: Module =
    module {
        single { HomeApi(client = get()) }
        single<HomeRepository> { HomeRepositoryImpl(api = get()) }
        // Only used when AppConfig.useMockBackend.
        single { HomeMockRoutes() } bind MockRoute::class

        factory { GetHomeSummaryUseCase(get(), get<DispatcherProvider>().io) }
        factory { GetPromoContentsUseCase(get(), get<DispatcherProvider>().io) }
        factory { GetHistoryCountsUseCase(get(), get<DispatcherProvider>().io) }

        factory<HomeComponentFactory> {
            DefaultHomeComponentFactory(
                storeFactory = get(),
                session = get(),
                mainContext = get<DispatcherProvider>().main,
                clock = Clock.System,
                unreadCount = get(),
                getSummary = get(),
                getPromos = get(),
                getHistoryCounts = get(),
            )
        }
    }
