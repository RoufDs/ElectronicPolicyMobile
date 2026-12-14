package org.tlife.electronicpolicy.feature.claim.presentation.select

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.tlife.electronicpolicy.core.resources.ErrorUi

/** V6 17: how claiming works, a saved draft if there is one, and the policies a claim can be made on. */
internal interface ClaimSelectStore : Store<ClaimSelectStore.Intent, ClaimSelectStore.State, ClaimSelectStore.Label> {
    sealed interface Intent {
        data object Refresh : Intent

        data class Open(val policyId: String) : Intent

        data object ResumeDraft : Intent
    }

    data class State(
        val isLoading: Boolean = true,
        val error: ErrorUi? = null,
        val policies: List<ClaimPolicyUi> = emptyList(),
        /** "Saved 14 Dec 2026 10:00" of the draft, null when there is none. */
        val draftSavedText: String? = null,
    ) {
        val isEmpty: Boolean get() = !isLoading && error == null && policies.isEmpty()
    }

    sealed interface Label {
        data class OpenWizard(val policyId: String) : Label

        data object ResumeDraft : Label
    }
}

internal data class ClaimPolicyUi(val id: String, val title: String, val subtitle: String)

internal sealed interface ClaimSelectMsg {
    data object Loading : ClaimSelectMsg

    data class Failed(val error: ErrorUi) : ClaimSelectMsg

    data class Loaded(val policies: List<ClaimPolicyUi>) : ClaimSelectMsg

    data class Draft(val savedText: String?) : ClaimSelectMsg
}

internal object ClaimSelectReducer : Reducer<ClaimSelectStore.State, ClaimSelectMsg> {
    override fun ClaimSelectStore.State.reduce(msg: ClaimSelectMsg): ClaimSelectStore.State =
        when (msg) {
            ClaimSelectMsg.Loading -> copy(isLoading = true, error = null)
            is ClaimSelectMsg.Failed -> copy(isLoading = false, error = msg.error)
            is ClaimSelectMsg.Loaded -> copy(isLoading = false, error = null, policies = msg.policies)
            is ClaimSelectMsg.Draft -> copy(draftSavedText = msg.savedText)
        }
}
