package org.tlife.electronicpolicy.core.mvi.di

import com.arkivanov.mvikotlin.core.store.StoreFactory
import org.koin.core.module.Module
import org.koin.dsl.module
import org.tlife.electronicpolicy.core.common.config.AppConfig
import org.tlife.electronicpolicy.core.mvi.provideStoreFactory

val mviModule: Module =
    module {
        single<StoreFactory> { provideStoreFactory(isDebug = get<AppConfig>().isDebug, logger = get()) }
    }
