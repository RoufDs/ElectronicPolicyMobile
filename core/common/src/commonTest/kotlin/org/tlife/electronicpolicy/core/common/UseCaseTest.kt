package org.tlife.electronicpolicy.core.common

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.error.AppException
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.common.usecase.UseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class UseCaseTest {
    private class Throwing(
        private val error: Throwable,
        dispatcher: CoroutineDispatcher,
    ) : UseCase<Unit, Int>(dispatcher) {
        override suspend fun execute(params: Unit): AppResult<Int> = throw error
    }

    @Test
    fun appExceptionKeepsItsError() =
        runTest {
            val result = Throwing(AppException(AppError.Timeout), StandardTestDispatcher(testScheduler)).invoke(Unit)
            assertEquals(AppResult.Failure(AppError.Timeout), result)
        }

    @Test
    fun unexpectedExceptionBecomesUnknown() =
        runTest {
            val result = Throwing(IllegalStateException("boom"), StandardTestDispatcher(testScheduler)).invoke(Unit)
            assertIs<AppError.Unknown>((result as AppResult.Failure).error)
        }
}
