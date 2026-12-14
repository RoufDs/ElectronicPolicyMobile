package org.tlife.electronicpolicy.feature.claim.presentation.history

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimStatus

/** V6 24: claims sent through the app, newest treatment first, loaded page by page while scrolling. */
internal interface ClaimHistoryStore :
    Store<ClaimHistoryStore.Intent, ClaimHistoryStore.State, ClaimHistoryStore.Label> {
    sealed interface Intent {
        data object Refresh : Intent

        data object LoadMore : Intent

        data class Open(val claimNo: String) : Intent
    }

    data class State(
        val items: List<ClaimRowUi> = emptyList(),
        val isLoading: Boolean = true,
        val endReached: Boolean = false,
        val error: ErrorUi? = null,
    ) {
        val showSkeleton: Boolean get() = isLoading && items.isEmpty()
        val isEmpty: Boolean get() = !isLoading && error == null && items.isEmpty()
        val isLoadingMore: Boolean get() = isLoading && items.isNotEmpty()
    }

    sealed interface Label {
        data class OpenDetail(val claimNo: String) : Label
    }
}

/** A claim row, ready to draw: the date and money are formatted already. */
internal data class ClaimRowUi(
    val no: String,
    val status: ClaimStatus,
    val subType: String,
    val admitText: String,
    val hospital: String,
    val amountText: String,
    /** true = the amount is what was paid, false = what was claimed. */
    val isPaid: Boolean,
)

internal sealed interface ClaimHistoryMsg {
    data class Paging(
        val items: List<ClaimRowUi>,
        val isLoading: Boolean,
        val endReached: Boolean,
        val error: ErrorUi?,
    ) : ClaimHistoryMsg
}

internal object ClaimHistoryReducer : Reducer<ClaimHistoryStore.State, ClaimHistoryMsg> {
    override fun ClaimHistoryStore.State.reduce(msg: ClaimHistoryMsg): ClaimHistoryStore.State =
        when (msg) {
            is ClaimHistoryMsg.Paging -> {
                copy(items = msg.items, isLoading = msg.isLoading, endReached = msg.endReached, error = msg.error)
            }
        }
}
