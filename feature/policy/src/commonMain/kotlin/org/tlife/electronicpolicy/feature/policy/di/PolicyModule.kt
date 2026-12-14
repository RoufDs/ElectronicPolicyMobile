package org.tlife.electronicpolicy.feature.policy.di

import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module
import org.tlife.electronicpolicy.core.common.dispatcher.DispatcherProvider
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.feature.policy.data.local.PolicyLocalDataSource
import org.tlife.electronicpolicy.feature.policy.data.local.SqlPolicyLocalDataSource
import org.tlife.electronicpolicy.feature.policy.data.remote.PolicyApi
import org.tlife.electronicpolicy.feature.policy.data.remote.mock.PolicyMockRoutes
import org.tlife.electronicpolicy.feature.policy.data.repository.PolicyRepositoryImpl
import org.tlife.electronicpolicy.feature.policy.data.store.PolicyStores
import org.tlife.electronicpolicy.feature.policy.domain.repository.PolicyRepository
import org.tlife.electronicpolicy.feature.policy.domain.usecase.GetPolicyDocumentUseCase
import org.tlife.electronicpolicy.feature.policy.domain.usecase.ObservePoliciesUseCase
import org.tlife.electronicpolicy.feature.policy.domain.usecase.ObservePolicyDetailUseCase
import org.tlife.electronicpolicy.feature.policy.presentation.DefaultPolicyComponentFactory
import org.tlife.electronicpolicy.feature.policy.presentation.PolicyComponentFactory
import kotlin.time.Clock

val policyModule: Module =
    module {
        single { PolicyApi(client = get()) }
        single<PolicyLocalDataSource> { SqlPolicyLocalDataSource(db = get(), io = get<DispatcherProvider>().io) }
        single { PolicyStores(api = get(), local = get(), clock = Clock.System) }
        single<PolicyRepository> { PolicyRepositoryImpl(stores = get(), api = get(), session = get()) }
        // Only used when AppConfig.useMockBackend.
        single { PolicyMockRoutes() } bind MockRoute::class

        factory { ObservePoliciesUseCase(get(), get<DispatcherProvider>().default) }
        factory { ObservePolicyDetailUseCase(get(), get<DispatcherProvider>().default) }
        factory { GetPolicyDocumentUseCase(get(), get<DispatcherProvider>().io) }

        factory<PolicyComponentFactory> {
            DefaultPolicyComponentFactory(
                storeFactory = get(),
                session = get(),
                mainContext = get<DispatcherProvider>().main,
                messages = get(),
                observePolicies = get(),
                observeDetail = get(),
                getDocument = get(),
            )
        }
    }
