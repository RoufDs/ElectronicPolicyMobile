package org.tlife.electronicpolicy.core.database

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.tlife.electronicpolicy.core.security.db.DatabaseKeyProvider
import kotlin.coroutines.cancellation.CancellationException

/** Opens the encrypted database lazily, off the main thread (SQLCipher key derivation is slow). */
interface DatabaseProvider {
    suspend fun database(): TLifeDatabase
}

/** Platform access to the SQLCipher database file. */
interface SqlDriverFactory {
    /** Opens (or creates) the database encrypted with [passphrase]. */
    fun create(passphrase: String): SqlDriver

    /** Deletes the database file (it can no longer be decrypted). */
    fun delete()
}

/** Deletes every per-customer table. Called when a session ends so data never crosses accounts. */
fun interface UserDataCleaner {
    suspend fun clearUserData()
}

/**
 * The database only holds data that can be fetched or entered again (cache, consent acceptance), so
 * when it cannot be decrypted (Keystore key invalidated, secure storage wiped, corrupted file) it is
 * deleted and recreated instead of leaving the app stuck. Revisit this if unsynced data is ever stored.
 */
internal class DefaultDatabaseProvider(
    private val driverFactory: SqlDriverFactory,
    private val keyProvider: DatabaseKeyProvider,
    private val io: CoroutineDispatcher,
) : DatabaseProvider {
    private val mutex = Mutex()
    private var instance: TLifeDatabase? = null

    override suspend fun database(): TLifeDatabase =
        mutex.withLock {
            instance ?: withContext(io) { TLifeDatabase(openDriver()) }.also { instance = it }
        }

    @Suppress("TooGenericExceptionCaught", "SwallowedException") // unreadable file -> start over once
    private suspend fun openDriver(): SqlDriver {
        val key = keyProvider.getOrCreate()
        // A brand-new key can never decrypt a file left from before (e.g. after secure storage was wiped).
        if (key.isNew) driverFactory.delete()
        return try {
            openReadable(key.passphrase)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            driverFactory.delete()
            openReadable(keyProvider.rotate().passphrase)
        }
    }

    /** SQLCipher opens lazily; reading the schema proves the key actually decrypts the file. */
    @Suppress("TooGenericExceptionCaught")
    private fun openReadable(passphrase: String): SqlDriver {
        val driver = driverFactory.create(passphrase)
        try {
            driver.executeQuery(
                identifier = null,
                sql = "SELECT count(*) FROM sqlite_master",
                mapper = { cursor -> QueryResult.Value(cursor.next().value) },
                parameters = 0,
            )
        } catch (e: Exception) {
            runCatching { driver.close() }
            throw e
        }
        return driver
    }
}

internal class DatabaseUserDataCleaner(private val db: DatabaseProvider) : UserDataCleaner {
    override suspend fun clearUserData() {
        val database = db.database()
        database.consentQueries.deleteAll()
        database.policyQueries.deleteAllLists()
        database.policyQueries.deleteAllDetails()
        database.claimDraftQueries.deleteAllDrafts()
    }
}

internal const val DATABASE_NAME = "tlife.db"
