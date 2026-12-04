package org.tlife.electronicpolicy.core.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.tlife.electronicpolicy.core.security.db.DatabaseKeyProvider
import org.tlife.electronicpolicy.core.security.storage.SecureKeys
import org.tlife.electronicpolicy.core.testing.FakeSecureStorage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** Key loss must not leave the app with a database it can never open again. */
class DatabaseProviderTest {
    /** Simulates one encrypted file: only the passphrase it was created with can read it. */
    private class FakeEncryptedFile : SqlDriverFactory {
        var fileKey: String? = null
        var deletions = 0

        override fun create(passphrase: String): SqlDriver {
            val key = fileKey
            if (key != null && key != passphrase) {
                return object : SqlDriver by JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY) {
                    override fun <R> executeQuery(
                        identifier: Int?,
                        sql: String,
                        mapper: (app.cash.sqldelight.db.SqlCursor) -> app.cash.sqldelight.db.QueryResult<R>,
                        parameters: Int,
                        binders: (app.cash.sqldelight.db.SqlPreparedStatement.() -> Unit)?,
                    ): app.cash.sqldelight.db.QueryResult<R> = error("file is not a database")
                }
            }
            fileKey = passphrase
            return JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { TLifeDatabase.Schema.create(it) }
        }

        override fun delete() {
            deletions++
            fileKey = null
        }
    }

    private val storage = FakeSecureStorage()
    private val file = FakeEncryptedFile()

    private fun kotlinx.coroutines.test.TestScope.provider() =
        DefaultDatabaseProvider(file, DatabaseKeyProvider(storage), StandardTestDispatcher(testScheduler))

    @Test
    fun firstLaunchCreatesKeyAndFile() =
        runTest {
            provider().database()
            assertEquals(storage.values[SecureKeys.DB_PASSPHRASE], file.fileKey)
        }

    @Test
    fun lostKeyDeletesTheOldFileInsteadOfFailingForever() =
        runTest {
            file.fileKey = "key-from-before-the-wipe" // secure storage was wiped, the file was not
            provider()
                .database()
                .consentQueries
                .selectAll()
                .executeAsList()
            assertEquals(1, file.deletions)
            assertEquals(storage.values[SecureKeys.DB_PASSPHRASE], file.fileKey)
        }

    @Test
    fun keyThatNoLongerMatchesIsRotated() =
        runTest {
            storage.values[SecureKeys.DB_PASSPHRASE] = "stored-key"
            file.fileKey = "different-key" // e.g. corrupted / replaced file
            provider()
                .database()
                .consentQueries
                .selectAll()
                .executeAsList()
            assertEquals(1, file.deletions)
            assertNotEquals("stored-key", storage.values[SecureKeys.DB_PASSPHRASE])
        }
}
