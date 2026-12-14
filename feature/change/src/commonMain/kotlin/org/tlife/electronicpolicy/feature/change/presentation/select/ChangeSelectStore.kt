package org.tlife.electronicpolicy.feature.change.presentation.select

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeItem

/** V6 26: the policy the change is about and the list of what can be changed. */
internal interface ChangeSelectStore :
    Store<ChangeSelectStore.Intent, ChangeSelectStore.State, ChangeSelectStore.Label> {
    sealed interface Intent {
        data object Refresh : Intent

        /** [index] into [State.options]. */
        data class SelectPolicy(val index: Int) : Intent

        data class OpenItem(val item: ChangeItem) : Intent
    }

    /** The "all policies" option is always the last of [options]; so the list is never empty once loaded. */
    data class State(
        val isLoading: Boolean = true,
        val error: ErrorUi? = null,
        val options: List<PolicyOptionUi> = emptyList(),
        val selectedIndex: Int = 0,
    ) {
        val selected: PolicyOptionUi? get() = options.getOrNull(selectedIndex)
    }

    sealed interface Label {
        data class OpenAddress(val policyId: String?) : Label

        data object ComingSoon : Label
    }
}

/** [policyId] and [label] are null for the "all policies" option (its text is a string resource). */
internal data class PolicyOptionUi(val policyId: String?, val label: String?)

internal sealed interface ChangeSelectMsg {
    data object Loading : ChangeSelectMsg

    data class Failed(val error: ErrorUi) : ChangeSelectMsg

    data class Loaded(val options: List<PolicyOptionUi>) : ChangeSelectMsg

    data class Selected(val index: Int) : ChangeSelectMsg
}

internal object ChangeSelectReducer : Reducer<ChangeSelectStore.State, ChangeSelectMsg> {
    override fun ChangeSelectStore.State.reduce(msg: ChangeSelectMsg): ChangeSelectStore.State =
        when (msg) {
            ChangeSelectMsg.Loading -> {
                copy(isLoading = true, error = null)
            }

            is ChangeSelectMsg.Failed -> {
                copy(isLoading = false, error = msg.error)
            }

            is ChangeSelectMsg.Loaded -> {
                copy(isLoading = false, error = null, options = msg.options, selectedIndex = 0)
            }

            is ChangeSelectMsg.Selected -> {
                copy(
                    selectedIndex = msg.index.coerceIn(0, (options.size - 1).coerceAtLeast(0)),
                )
            }
        }
}
