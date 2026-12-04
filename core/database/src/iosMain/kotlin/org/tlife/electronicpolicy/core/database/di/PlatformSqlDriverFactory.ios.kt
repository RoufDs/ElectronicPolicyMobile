package org.tlife.electronicpolicy.core.database.di

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import co.touchlab.sqliter.DatabaseConfiguration
import co.touchlab.sqliter.DatabaseFileContext
import org.koin.core.scope.Scope
import org.tlife.electronicpolicy.core.database.DATABASE_NAME
import org.tlife.electronicpolicy.core.database.SqlDriverFactory
import org.tlife.electronicpolicy.core.database.TLifeDatabase

internal actual fun platformSqlDriverFactory(scope: Scope): SqlDriverFactory = IosSqlCipherDriverFactory

/**
 * SQLCipher must be linked into the iOS app (SPM package SQLCipher.swift) and system libsqlite3 must
 * NOT be linked; otherwise PRAGMA key is a no-op and the file is written unencrypted. The
 * cipher_version check below fails closed in that case.
 */
private object IosSqlCipherDriverFactory : SqlDriverFactory {
    override fun create(passphrase: String): SqlDriver {
        val driver =
            NativeSqliteDriver(
                schema = TLifeDatabase.Schema,
                name = DATABASE_NAME,
                maxReaderConnections = 1,
                onConfiguration = { config ->
                    config.copy(encryptionConfig = DatabaseConfiguration.Encryption(key = passphrase))
                },
            )
        val cipherVersion =
            driver
                .executeQuery(
                    identifier = null,
                    sql = "PRAGMA cipher_version;",
                    mapper = { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getString(0) else null) },
                    parameters = 0,
                ).value
        if (cipherVersion.isNullOrEmpty()) {
            driver.close()
            error("SQLCipher is not linked: refusing to open an unencrypted database")
        }
        return driver
    }

    override fun delete() {
        DatabaseFileContext.deleteDatabase(DATABASE_NAME)
    }
}
