package org.tlife.electronicpolicy.core.database.di

import org.koin.core.module.Module
import org.koin.dsl.module
import org.tlife.electronicpolicy.core.common.dispatcher.DispatcherProvider
import org.tlife.electronicpolicy.core.database.DatabaseProvider
import org.tlife.electronicpolicy.core.database.DatabaseUserDataCleaner
import org.tlife.electronicpolicy.core.database.DefaultDatabaseProvider
import org.tlife.electronicpolicy.core.database.SqlDriverFactory
import org.tlife.electronicpolicy.core.database.UserDataCleaner

val databaseModule: Module =
    module {
        single<SqlDriverFactory> { platformSqlDriverFactory(this) }
        single<DatabaseProvider> {
            DefaultDatabaseProvider(driverFactory = get(), keyProvider = get(), io = get<DispatcherProvider>().io)
        }
        single<UserDataCleaner> { DatabaseUserDataCleaner(db = get()) }
    }

internal expect fun platformSqlDriverFactory(scope: org.koin.core.scope.Scope): SqlDriverFactory
