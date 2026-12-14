package org.tlife.electronicpolicy.feature.policy.presentation.policies

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.feature.policy.presentation.PolicyCardUi

/** V6 11: the customer's policy cards. */
interface PoliciesStore : Store<PoliciesStore.Intent, PoliciesStore.State, PoliciesStore.Label> {
    sealed interface Intent {
        data object Refresh : Intent

        data class Open(val id: String) : Intent
    }

    data class State(
        val isLoading: Boolean = true,
        val items: List<PolicyCardUi> = emptyList(),
        /** "ข้อมูล ณ วันที่ ..." of the list on screen; null until something was loaded. */
        val asOf: String? = null,
        val error: ErrorUi? = null,
    ) {
        val showSkeleton: Boolean get() = isLoading && items.isEmpty() && error == null
        val isEmpty: Boolean get() = !isLoading && items.isEmpty() && error == null

        /** A refresh failed but a saved copy is still on screen. */
        val showingSavedCopy: Boolean get() = error != null && items.isNotEmpty()
    }

    sealed interface Label {
        data class OpenCard(val id: String) : Label

        /** The tapped policy is no longer in force: its details cannot be shown. */
        data object EndedPolicyTapped : Label
    }
}

internal sealed interface PoliciesMsg {
    data object Loading : PoliciesMsg

    data class Loaded(val items: List<PolicyCardUi>, val asOf: String) : PoliciesMsg

    data class Failed(val error: ErrorUi) : PoliciesMsg
}

internal object PoliciesReducer : Reducer<PoliciesStore.State, PoliciesMsg> {
    override fun PoliciesStore.State.reduce(msg: PoliciesMsg): PoliciesStore.State =
        when (msg) {
            PoliciesMsg.Loading -> copy(isLoading = true, error = null)
            is PoliciesMsg.Loaded -> copy(isLoading = false, items = msg.items, asOf = msg.asOf, error = null)
            is PoliciesMsg.Failed -> copy(isLoading = false, error = msg.error)
        }
}
