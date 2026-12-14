package org.tlife.electronicpolicy.feature.home.presentation.hub

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.tlife.electronicpolicy.core.navigation.Destination
import org.tlife.electronicpolicy.core.resources.ErrorUi

/** The three histories the hub links to, in display order. */
enum class HistoryKind { Claim, Change, Pay }

/** V6 33: transaction history hub. */
interface HistoryHubStore : Store<HistoryHubStore.Intent, HistoryHubStore.State, HistoryHubStore.Label> {
    sealed interface Intent {
        data object Retry : Intent

        data class Open(val kind: HistoryKind) : Intent
    }

    /** [counts] is null until loaded; a failed load still lets the user open every history (no count shown). */
    data class State(
        val isLoading: Boolean = true,
        val error: ErrorUi? = null,
        val counts: Map<HistoryKind, Int>? = null,
    )

    sealed interface Label {
        data class OpenDestination(val destination: Destination) : Label
    }
}

internal sealed interface HistoryHubMsg {
    data object Loading : HistoryHubMsg

    data class Failed(val error: ErrorUi) : HistoryHubMsg

    data class Loaded(val counts: Map<HistoryKind, Int>) : HistoryHubMsg
}

internal object HistoryHubReducer : Reducer<HistoryHubStore.State, HistoryHubMsg> {
    override fun HistoryHubStore.State.reduce(msg: HistoryHubMsg): HistoryHubStore.State =
        when (msg) {
            HistoryHubMsg.Loading -> copy(isLoading = true, error = null)
            is HistoryHubMsg.Failed -> copy(isLoading = false, error = msg.error)
            is HistoryHubMsg.Loaded -> copy(isLoading = false, error = null, counts = msg.counts)
        }
}
