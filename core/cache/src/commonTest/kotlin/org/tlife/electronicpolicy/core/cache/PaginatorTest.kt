package org.tlife.electronicpolicy.core.cache

import kotlinx.coroutines.test.runTest
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PaginatorTest {
    private val pages =
        mapOf<String?, Page<String?, Int>>(
            null to Page(listOf(1, 2), nextKey = "c1"),
            "c1" to Page(listOf(3), nextKey = null),
        )

    @Test
    fun loadsUntilEndReached() =
        runTest {
            var calls = 0
            val paginator =
                Paginator<String?, Int>(initialKey = null) { key ->
                    calls++
                    AppResult.Success(pages.getValue(key))
                }
            paginator.loadNext()
            paginator.loadNext()
            paginator.loadNext() // already at the end: no extra call

            assertEquals(listOf(1, 2, 3), paginator.state.value.items)
            assertTrue(paginator.state.value.endReached)
            assertEquals(2, calls)
        }

    @Test
    fun failureKeepsItemsAndAllowsRetry() =
        runTest {
            var fail = false
            val paginator =
                Paginator<String?, Int>(initialKey = null) { key ->
                    if (fail) AppResult.Failure(AppError.NoInternet) else AppResult.Success(pages.getValue(key))
                }
            paginator.loadNext()
            fail = true
            paginator.loadNext()
            assertEquals(AppError.NoInternet, paginator.state.value.error)
            assertEquals(listOf(1, 2), paginator.state.value.items)

            fail = false
            paginator.loadNext()
            assertEquals(listOf(1, 2, 3), paginator.state.value.items)
        }

    @Test
    fun resetStartsOver() =
        runTest {
            val paginator = Paginator<String?, Int>(initialKey = null) { key -> AppResult.Success(pages.getValue(key)) }
            paginator.loadNext()
            paginator.reset()
            assertEquals(PagingState(), paginator.state.value)
            paginator.loadNext()
            assertEquals(listOf(1, 2), paginator.state.value.items)
        }
}
