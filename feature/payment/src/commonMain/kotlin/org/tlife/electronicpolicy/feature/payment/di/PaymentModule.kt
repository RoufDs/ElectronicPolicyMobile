package org.tlife.electronicpolicy.feature.payment.di

import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module
import org.tlife.electronicpolicy.core.common.config.AppConfig
import org.tlife.electronicpolicy.core.common.dispatcher.DispatcherProvider
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.feature.payment.data.remote.PaymentApi
import org.tlife.electronicpolicy.feature.payment.data.remote.mock.PaymentMockRoutes
import org.tlife.electronicpolicy.feature.payment.data.repository.PaymentRepositoryImpl
import org.tlife.electronicpolicy.feature.payment.domain.repository.PaymentRepository
import org.tlife.electronicpolicy.feature.payment.domain.usecase.CreateBillQrUseCase
import org.tlife.electronicpolicy.feature.payment.domain.usecase.GetDueBillsUseCase
import org.tlife.electronicpolicy.feature.payment.domain.usecase.GetPaymentHistoryUseCase
import org.tlife.electronicpolicy.feature.payment.domain.usecase.SimulateScanUseCase
import org.tlife.electronicpolicy.feature.payment.presentation.DefaultPaymentComponentFactory
import org.tlife.electronicpolicy.feature.payment.presentation.PaymentComponentFactory
import org.tlife.electronicpolicy.feature.payment.presentation.history.PayHistoryStoreFactory
import org.tlife.electronicpolicy.feature.payment.presentation.list.PayListStoreFactory
import org.tlife.electronicpolicy.feature.payment.presentation.qr.PayQrStoreFactory

val paymentModule: Module =
    module {
        single { PaymentApi(client = get()) }
        // Nothing per-customer is cached or persisted, so there is nothing to clear at logout.
        single<PaymentRepository> { PaymentRepositoryImpl(api = get()) }
        // Only used when AppConfig.useMockBackend.
        single { PaymentMockRoutes() } bind MockRoute::class

        factory { GetDueBillsUseCase(get(), get<DispatcherProvider>().io) }
        factory { CreateBillQrUseCase(get(), get<DispatcherProvider>().io) }
        factory { SimulateScanUseCase(get(), get<DispatcherProvider>().io) }
        factory { GetPaymentHistoryUseCase(get(), get<DispatcherProvider>().io) }

        single<PaymentComponentFactory> {
            val main = get<DispatcherProvider>().main
            DefaultPaymentComponentFactory(
                list = PayListStoreFactory(get(), get(), main, get()),
                qr = PayQrStoreFactory(get(), get(), main, get(), get(), isMock = get<AppConfig>().useMockBackend),
                history = PayHistoryStoreFactory(get(), get(), main, get()),
                messages = get(),
            )
        }
    }
