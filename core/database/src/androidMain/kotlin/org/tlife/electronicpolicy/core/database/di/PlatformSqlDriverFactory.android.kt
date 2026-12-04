package org.tlife.electronicpolicy.core.database.di

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.koin.core.scope.Scope
import org.tlife.electronicpolicy.core.database.DATABASE_NAME
import org.tlife.electronicpolicy.core.database.SqlDriverFactory
import org.tlife.electronicpolicy.core.database.TLifeDatabase

internal actual fun platformSqlDriverFactory(scope: Scope): SqlDriverFactory =
    AndroidSqlCipherDriverFactory(scope.get())

private class AndroidSqlCipherDriverFactory(private val context: Context) : SqlDriverFactory {
    override fun create(passphrase: String): SqlDriver {
        System.loadLibrary("sqlcipher") // required before any SQLCipher use
        return AndroidSqliteDriver(
            schema = TLifeDatabase.Schema,
            context = context,
            name = DATABASE_NAME,
            // The factory keeps this array for later re-opens: do not wipe it.
            factory = SupportOpenHelperFactory(passphrase.encodeToByteArray()),
        )
    }

    override fun delete() {
        context.deleteDatabase(DATABASE_NAME) // also removes -wal / -shm / -journal
    }
}
