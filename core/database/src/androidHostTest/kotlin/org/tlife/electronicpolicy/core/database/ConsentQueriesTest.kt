package org.tlife.electronicpolicy.core.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlin.test.Test
import kotlin.test.assertEquals

class ConsentQueriesTest {
    private val database =
        TLifeDatabase(
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { TLifeDatabase.Schema.create(it) },
        )

    @Test
    fun upsertKeepsLatestVersionPerDocument() {
        val queries = database.consentQueries
        queries.upsert(doc_id = "app_usage", version = "1", accepted_at = 1L)
        queries.upsert(doc_id = "app_usage", version = "2", accepted_at = 2L)
        queries.upsert(doc_id = "claim", version = "1", accepted_at = 3L)

        val rows = queries.selectAll().executeAsList().associate { it.doc_id to it.version }
        assertEquals(mapOf("app_usage" to "2", "claim" to "1"), rows)
    }

    @Test
    fun deleteAllClearsTable() {
        val queries = database.consentQueries
        queries.upsert(doc_id = "app_usage", version = "2", accepted_at = 1L)
        queries.deleteAll()
        assertEquals(0, queries.selectAll().executeAsList().size)
    }
}
