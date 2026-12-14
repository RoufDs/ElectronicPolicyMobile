package org.tlife.electronicpolicy.feature.payment.presentation.history

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.feature.payment.presentation.common.PaidUi

/** V6 32: premiums already paid, newest first. */
internal interface PayHistoryStore : Store<PayHistoryStore.Intent, PayHistoryStore.State, PayHistoryStore.Label> {
    sealed interface Intent {
        data object Refresh : Intent

        /** The e-Receipt download is simulated: it only asks the screen to show a toast. */
        data class DownloadReceipt(val id: String) : Intent
    }

    data class State(
        val items: List<PaidUi> = emptyList(),
        val isLoading: Boolean = true,
        val error: ErrorUi? = null,
    ) {
        val showSkeleton: Boolean get() = isLoading && items.isEmpty()
        val isEmpty: Boolean get() = !isLoading && error == null && items.isEmpty()
    }

    sealed interface Label {
        data object ReceiptSaved : Label
    }
}

internal sealed interface PayHistoryMsg {
    data object Loading : PayHistoryMsg

    data class Failed(val error: ErrorUi) : PayHistoryMsg

    data class Loaded(val items: List<PaidUi>) : PayHistoryMsg
}

internal object PayHistoryReducer : Reducer<PayHistoryStore.State, PayHistoryMsg> {
    override fun PayHistoryStore.State.reduce(msg: PayHistoryMsg): PayHistoryStore.State =
        when (msg) {
            PayHistoryMsg.Loading -> copy(isLoading = true, error = null)
            is PayHistoryMsg.Failed -> copy(isLoading = false, error = msg.error)
            is PayHistoryMsg.Loaded -> copy(isLoading = false, error = null, items = msg.items)
        }
}
