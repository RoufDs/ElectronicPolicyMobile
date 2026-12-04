package org.tlife.electronicpolicy.core.network

import kotlinx.coroutines.test.runTest
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class IdempotencyKeysTest {
    private var counter = 0
    private val keys = IdempotencyKeys(newKey = { "key-${++counter}" })
    private val sent = mutableListOf<String>()

    private suspend fun submit(fingerprint: String, result: AppResult<Unit>) =
        keys.submit("verifyCustomer", fingerprint) { key ->
            sent += key
            result
        }

    @Test
    fun retryAfterTransientFailureReusesTheKey() =
        runTest {
            submit("id|mobile", AppResult.Failure(AppError.Timeout))
            submit("id|mobile", AppResult.Success(Unit))
            assertEquals(listOf("key-1", "key-1"), sent)
        }

    @Test
    fun answeredRequestGetsAFreshKeyNextTime() =
        runTest {
            submit("id|mobile", AppResult.Success(Unit))
            submit("id|mobile", AppResult.Failure(AppError.Api("X", null, false, 0, "c")))
            submit("id|mobile", AppResult.Success(Unit))
            assertEquals(listOf("key-1", "key-2", "key-3"), sent)
        }

    @Test
    fun changedInputGetsAFreshKey() =
        runTest {
            submit("id|mobile", AppResult.Failure(AppError.NoInternet))
            submit("id|other", AppResult.Success(Unit))
            assertNotEquals(sent[0], sent[1])
        }
}
