package org.tlife.electronicpolicy.core.lifecycle

import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.error.AppException
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.database.DatabaseProvider
import org.tlife.electronicpolicy.core.database.TLifeDatabase
import org.tlife.electronicpolicy.core.lifecycle.uow.DefaultUnitOfWork
import kotlin.test.Test
import kotlin.test.assertEquals

class UnitOfWorkTest {
    private val noDatabase =
        object : DatabaseProvider {
            override suspend fun database(): TLifeDatabase = error("not used in this test")
        }

    @Test
    fun commitsRunOnlyAfterSuccess() =
        runTest {
            val events = mutableListOf<String>()
            val uow = DefaultUnitOfWork(noDatabase, StandardTestDispatcher(testScheduler))

            val result =
                uow.execute {
                    onRollback { events += "rollback" }
                    onCommit { events += "commit" }
                    events += "step"
                    42
                }

            assertEquals(AppResult.Success(42), result)
            assertEquals(listOf("step", "commit"), events)
        }

    @Test
    fun failureRollsBackInReverseOrderAndSkipsCommits() =
        runTest {
            val events = mutableListOf<String>()
            val uow = DefaultUnitOfWork(noDatabase, StandardTestDispatcher(testScheduler))

            val result =
                uow.execute<Int> {
                    onRollback { events += "undo upload 1" }
                    onRollback { events += "undo upload 2" }
                    onCommit { events += "commit" }
                    throw AppException(AppError.NoInternet)
                }

            assertEquals(AppResult.Failure(AppError.NoInternet), result)
            assertEquals(listOf("undo upload 2", "undo upload 1"), events)
        }
}
