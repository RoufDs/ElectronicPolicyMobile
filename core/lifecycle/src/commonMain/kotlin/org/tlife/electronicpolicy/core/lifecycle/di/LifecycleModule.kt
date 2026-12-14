package org.tlife.electronicpolicy.core.lifecycle.di

import org.koin.core.module.Module
import org.koin.dsl.module
import org.tlife.electronicpolicy.core.common.config.AppConfig
import org.tlife.electronicpolicy.core.common.dispatcher.DispatcherProvider
import org.tlife.electronicpolicy.core.database.UserDataCleaner
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.lifecycle.uow.DefaultUnitOfWork
import org.tlife.electronicpolicy.core.lifecycle.uow.UnitOfWork
import kotlin.time.Clock

val lifecycleModule: Module =
    module {
        single {
            SessionManager(
                tokens = get(),
                pinStore = get(),
                biometricPreference = get(),
                // Every module that keeps per-customer data (database, claim attachments...) registers a cleaner.
                userData = UserDataCleaner { getAll<UserDataCleaner>().forEach { it.clearUserData() } },
                clock = Clock.System,
                lockAfter = get<AppConfig>().lockAfter,
            )
        }
        single<UnitOfWork> { DefaultUnitOfWork(db = get(), io = get<DispatcherProvider>().io) }
    }
