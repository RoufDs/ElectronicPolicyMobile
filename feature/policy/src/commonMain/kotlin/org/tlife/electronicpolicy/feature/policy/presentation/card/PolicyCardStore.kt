package org.tlife.electronicpolicy.feature.policy.presentation.card

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.tlife.electronicpolicy.core.navigation.Destination
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.feature.policy.presentation.PolicyCardUi

/** The buttons of a card's menu (V6 12), in display order. */
enum class CardAction { Expand, Info, Claim, ChangeInfo, Pay, History }

/** V6 12: one policy's card with the menu of what can be done with it. */
interface PolicyCardStore : Store<PolicyCardStore.Intent, PolicyCardStore.State, PolicyCardStore.Label> {
    sealed interface Intent {
        data object Retry : Intent

        data class Select(val action: CardAction) : Intent

        data object CloseLandscape : Intent
    }

    data class State(
        val isLoading: Boolean = true,
        val error: ErrorUi? = null,
        val card: PolicyCardUi? = null,
        val actions: List<CardAction> = emptyList(),
        /** The full-screen landscape card (V6 `showLandscape`). */
        val showLandscape: Boolean = false,
    )

    sealed interface Label {
        data object OpenInfo : Label

        data class OpenDestination(val destination: Destination) : Label
    }
}

internal sealed interface PolicyCardMsg {
    data object Loading : PolicyCardMsg

    data class Loaded(val card: PolicyCardUi, val actions: List<CardAction>) : PolicyCardMsg

    data class Failed(val error: ErrorUi) : PolicyCardMsg

    data class Landscape(val shown: Boolean) : PolicyCardMsg
}

internal object PolicyCardReducer : Reducer<PolicyCardStore.State, PolicyCardMsg> {
    override fun PolicyCardStore.State.reduce(msg: PolicyCardMsg): PolicyCardStore.State =
        when (msg) {
            PolicyCardMsg.Loading -> copy(isLoading = true, error = null)
            is PolicyCardMsg.Loaded -> copy(isLoading = false, error = null, card = msg.card, actions = msg.actions)
            is PolicyCardMsg.Failed -> copy(isLoading = false, error = msg.error)
            is PolicyCardMsg.Landscape -> copy(showLandscape = msg.shown)
        }
}
