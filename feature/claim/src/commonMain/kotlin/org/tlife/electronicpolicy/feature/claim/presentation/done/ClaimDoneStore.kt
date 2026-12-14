package org.tlife.electronicpolicy.feature.claim.presentation.done

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimStatus

/** V6 23: the claim was received. The number is known already; the rest is read back from the claim. */
internal interface ClaimDoneStore : Store<ClaimDoneStore.Intent, ClaimDoneStore.State, ClaimDoneStore.Label> {
    sealed interface Intent {
        data object Retry : Intent

        data object Download : Intent

        data object DismissDownload : Intent

        data object OpenHistory : Intent

        data object OpenHome : Intent
    }

    data class State(
        val claimNo: String,
        val isLoading: Boolean = true,
        val error: ErrorUi? = null,
        val receipt: ReceiptUi? = null,
        val downloadShown: Boolean = false,
    )

    sealed interface Label {
        data object OpenHistory : Label

        data object OpenHome : Label
    }
}

/** [email] is the (masked) address the acknowledgement letter was sent to; null after a process restart. */
internal data class ReceiptUi(
    val submittedText: String,
    val policyNumber: String,
    val subType: String,
    val amountText: String,
    val status: ClaimStatus,
    val email: String?,
)

internal sealed interface ClaimDoneMsg {
    data object Loading : ClaimDoneMsg

    data class Failed(val error: ErrorUi) : ClaimDoneMsg

    data class Loaded(val receipt: ReceiptUi) : ClaimDoneMsg

    data class Download(val shown: Boolean) : ClaimDoneMsg
}

internal object ClaimDoneReducer : Reducer<ClaimDoneStore.State, ClaimDoneMsg> {
    override fun ClaimDoneStore.State.reduce(msg: ClaimDoneMsg): ClaimDoneStore.State =
        when (msg) {
            ClaimDoneMsg.Loading -> copy(isLoading = true, error = null)
            is ClaimDoneMsg.Failed -> copy(isLoading = false, error = msg.error)
            is ClaimDoneMsg.Loaded -> copy(isLoading = false, error = null, receipt = msg.receipt)
            is ClaimDoneMsg.Download -> copy(downloadShown = msg.shown)
        }
}
