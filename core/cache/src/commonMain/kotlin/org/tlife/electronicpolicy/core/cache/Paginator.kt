package org.tlife.electronicpolicy.core.cache

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult

data class Page<K, T>(val items: List<T>, val nextKey: K?)

data class PagingState<T>(
    val items: List<T> = emptyList(),
    val isLoading: Boolean = false,
    val endReached: Boolean = false,
    val error: AppError? = null,
)

/**
 * Infinite scroll: loads the next page, ignores calls while a load runs, and is replaced (or
 * [reset]) when the filter changes. Works with offset or cursor keys through [K].
 */
class Paginator<K, T>(
    private val initialKey: K,
    private val loadPage: suspend (K) -> AppResult<Page<K, T>>,
) {
    private val mutex = Mutex()

    // K may itself be nullable (a null first cursor); "no next page" is tracked by [finished].
    private var nextKey: K = initialKey
    private var finished = false
    private val mutableState = MutableStateFlow(PagingState<T>())
    val state: StateFlow<PagingState<T>> = mutableState.asStateFlow()

    suspend fun loadNext() {
        if (!mutex.tryLock()) return // a load is already running (fast scroll)
        try {
            if (finished) return
            mutableState.update { it.copy(isLoading = true, error = null) }
            when (val result = loadPage(nextKey)) {
                is AppResult.Success -> {
                    val next = result.data.nextKey
                    if (next == null) finished = true else nextKey = next
                    mutableState.update {
                        it.copy(items = it.items + result.data.items, isLoading = false, endReached = finished)
                    }
                }

                is AppResult.Failure -> {
                    mutableState.update { it.copy(isLoading = false, error = result.error) }
                }
            }
        } finally {
            mutex.unlock()
        }
    }

    fun reset() {
        nextKey = initialKey
        finished = false
        mutableState.value = PagingState()
    }
}
