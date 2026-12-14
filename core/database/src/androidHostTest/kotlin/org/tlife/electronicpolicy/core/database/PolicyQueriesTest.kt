package org.tlife.electronicpolicy.core.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PolicyQueriesTest {
    private val queries =
        TLifeDatabase(
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { TLifeDatabase.Schema.create(it) },
        ).policyQueries

    @Test
    fun listsAreKeptPerCustomerAndEmptyListsAreValid() {
        queries.upsertList("C1", "[]", 10L)
        queries.upsertList("C2", "[{}]", 20L)

        assertEquals("[]", queries.selectList("C1").executeAsOne().payload)
        assertEquals(20L, queries.selectList("C2").executeAsOne().fetched_at)
        assertNull(queries.selectList("C3").executeAsOneOrNull())
    }

    @Test
    fun upsertReplacesAndDeleteRemovesOnlyThatCustomer() {
        queries.upsertList("C1", "[1]", 1L)
        queries.upsertList("C1", "[2]", 2L)
        queries.upsertList("C2", "[3]", 3L)
        queries.deleteList("C1")

        assertNull(queries.selectList("C1").executeAsOneOrNull())
        assertEquals("[3]", queries.selectList("C2").executeAsOne().payload)
    }

    @Test
    fun detailKeyIsCustomerAndPolicy() {
        queries.upsertDetail("C1", "P1", "{a}", 1L)
        queries.upsertDetail("C2", "P1", "{b}", 1L)
        queries.upsertDetail("C1", "P1", "{c}", 2L)

        assertEquals("{c}", queries.selectDetail("C1", "P1").executeAsOne().payload)
        assertEquals("{b}", queries.selectDetail("C2", "P1").executeAsOne().payload)
        queries.deleteDetail("C1", "P1")
        assertNull(queries.selectDetail("C1", "P1").executeAsOneOrNull())
    }

    @Test
    fun deleteAllClearsBothTables() {
        queries.upsertList("C1", "[]", 1L)
        queries.upsertDetail("C1", "P1", "{}", 1L)
        queries.deleteAllLists()
        queries.deleteAllDetails()

        assertNull(queries.selectList("C1").executeAsOneOrNull())
        assertNull(queries.selectDetail("C1", "P1").executeAsOneOrNull())
    }
}
