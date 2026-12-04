package org.tlife.electronicpolicy.core.common.usecase

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.tlife.electronicpolicy.core.common.error.toAppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import kotlin.coroutines.cancellation.CancellationException

/** One action per class; switches dispatcher and converts any exception to [AppResult.Failure] in one place. */
abstract class UseCase<in P, out R>(private val dispatcher: CoroutineDispatcher) {
    @Suppress("TooGenericExceptionCaught") // single boundary that turns any failure into AppResult
    suspend operator fun invoke(params: P): AppResult<R> =
        withContext(dispatcher) {
            try {
                execute(params)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                AppResult.Failure(e.toAppError())
            }
        }

    protected abstract suspend fun execute(params: P): AppResult<R>
}

abstract class FlowUseCase<in P, out R>(private val dispatcher: CoroutineDispatcher) {
    operator fun invoke(params: P): Flow<AppResult<R>> =
        execute(params)
            .catch { emit(AppResult.Failure(it.toAppError())) }
            .flowOn(dispatcher)

    protected abstract fun execute(params: P): Flow<AppResult<R>>
}
