package org.tlife.electronicpolicy.feature.payment.presentation.list

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.feature.payment.presentation.common.DueBillUi

/** V6 30: premiums waiting to be paid. */
internal interface PayListStore : Store<PayListStore.Intent, PayListStore.State, PayListStore.Label> {
    sealed interface Intent {
        /** Explicit retry after an error (shows the skeleton again). */
        data object Refresh : Intent

        /** Quiet reload when the screen comes back (e.g. after paying): keeps the list on screen. */
        data object Reload : Intent

        data class Pay(val policyNo: String) : Intent

        data object OpenHistory : Intent
    }

    data class State(
        val items: List<DueBillUi> = emptyList(),
        val isLoading: Boolean = true,
        /** true once a load has succeeded; before that a load shows the skeleton. */
        val loaded: Boolean = false,
        val error: ErrorUi? = null,
    ) {
        val showSkeleton: Boolean get() = isLoading && !loaded
        val isEmpty: Boolean get() = loaded && !isLoading && error == null && items.isEmpty()
    }

    sealed interface Label {
        data class OpenQr(val policyNo: String) : Label

        data object OpenHistory : Label
    }
}

internal sealed interface PayListMsg {
    data object Loading : PayListMsg

    data class Failed(val error: ErrorUi) : PayListMsg

    data class Loaded(val items: List<DueBillUi>) : PayListMsg
}

internal object PayListReducer : Reducer<PayListStore.State, PayListMsg> {
    override fun PayListStore.State.reduce(msg: PayListMsg): PayListStore.State =
        when (msg) {
            PayListMsg.Loading -> copy(isLoading = true, error = null)
            is PayListMsg.Failed -> copy(isLoading = false, error = msg.error)
            is PayListMsg.Loaded -> copy(isLoading = false, loaded = true, error = null, items = msg.items)
        }
}
