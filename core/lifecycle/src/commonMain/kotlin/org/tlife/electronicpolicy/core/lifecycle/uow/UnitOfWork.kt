package org.tlife.electronicpolicy.core.lifecycle.uow

import app.cash.sqldelight.TransactionWithReturn
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.tlife.electronicpolicy.core.common.error.toAppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.database.DatabaseProvider
import kotlin.coroutines.cancellation.CancellationException

/**
 * "Transaction + compensation" for multi-step work that must roll back (claim upload + submit,
 * logout). Single-step work does not need it.
 */
interface UnitOfWorkScope {
    /** Registered compensations run in reverse order if a later step fails. */
    fun onRollback(action: suspend () -> Unit)

    /** Side effects that must only happen after every step succeeded (cache invalidation, draft cleanup). */
    fun onCommit(action: suspend () -> Unit)

    suspend fun <T> dbTransaction(block: TransactionWithReturn<T>.() -> T): T
}

interface UnitOfWork {
    suspend fun <T> execute(block: suspend UnitOfWorkScope.() -> T): AppResult<T>
}

class DefaultUnitOfWork(
    private val db: DatabaseProvider,
    private val io: CoroutineDispatcher,
) : UnitOfWork {
    @Suppress("TooGenericExceptionCaught") // boundary: every failure becomes AppResult.Failure
    override suspend fun <T> execute(block: suspend UnitOfWorkScope.() -> T): AppResult<T> {
        val rollbacks = mutableListOf<suspend () -> Unit>()
        val commits = mutableListOf<suspend () -> Unit>()
        val scope =
            object : UnitOfWorkScope {
                override fun onRollback(action: suspend () -> Unit) {
                    rollbacks += action
                }

                override fun onCommit(action: suspend () -> Unit) {
                    commits += action
                }

                override suspend fun <R> dbTransaction(block: TransactionWithReturn<R>.() -> R): R =
                    withContext(io) { db.database().transactionWithResult(bodyWithReturn = block) }
            }
        return try {
            val result = scope.block()
            commits.forEach { runCatching { it() } }
            AppResult.Success(result)
        } catch (e: Throwable) {
            withContext(NonCancellable) { rollbacks.asReversed().forEach { runCatching { it() } } }
            if (e is CancellationException) throw e
            AppResult.Failure(e.toAppError())
        }
    }
}
