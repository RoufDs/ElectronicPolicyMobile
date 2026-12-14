package org.tlife.electronicpolicy.feature.change.presentation.history

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeItem
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeStatus

/** V6 29: change requests sent through the app, newest first. A short list: loaded in one call. */
internal interface ChangeHistoryStore : Store<ChangeHistoryStore.Intent, ChangeHistoryStore.State, Nothing> {
    sealed interface Intent {
        data object Refresh : Intent
    }

    data class State(
        val items: List<ChangeRowUi> = emptyList(),
        val isLoading: Boolean = true,
        val error: ErrorUi? = null,
    ) {
        val showSkeleton: Boolean get() = isLoading && items.isEmpty()
        val isEmpty: Boolean get() = !isLoading && error == null && items.isEmpty()
    }
}

/** A request row, ready to draw: the date is formatted already. [policyNumber] null = all policies. */
internal data class ChangeRowUi(
    val refNo: String,
    val item: ChangeItem,
    val status: ChangeStatus,
    val policyNumber: String?,
    val dateText: String,
)

internal sealed interface ChangeHistoryMsg {
    data object Loading : ChangeHistoryMsg

    data class Failed(val error: ErrorUi) : ChangeHistoryMsg

    data class Loaded(val items: List<ChangeRowUi>) : ChangeHistoryMsg
}

internal object ChangeHistoryReducer : Reducer<ChangeHistoryStore.State, ChangeHistoryMsg> {
    override fun ChangeHistoryStore.State.reduce(msg: ChangeHistoryMsg): ChangeHistoryStore.State =
        when (msg) {
            ChangeHistoryMsg.Loading -> copy(isLoading = true, error = null)
            is ChangeHistoryMsg.Failed -> copy(isLoading = false, error = msg.error)
            is ChangeHistoryMsg.Loaded -> copy(isLoading = false, error = null, items = msg.items)
        }
}
