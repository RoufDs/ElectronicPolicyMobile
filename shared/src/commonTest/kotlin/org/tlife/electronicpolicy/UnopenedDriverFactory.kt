package org.tlife.electronicpolicy

import app.cash.sqldelight.db.SqlDriver
import org.tlife.electronicpolicy.core.database.SqlDriverFactory

/** The graph must resolve without opening the database (no SQLCipher on the JVM host). */
internal object UnopenedDriverFactory : SqlDriverFactory {
    override fun create(passphrase: String): SqlDriver = error("the database is not opened in this test")

    override fun delete() = Unit
}
