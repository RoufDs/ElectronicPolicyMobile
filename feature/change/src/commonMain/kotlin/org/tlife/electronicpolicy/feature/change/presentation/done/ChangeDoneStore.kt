package org.tlife.electronicpolicy.feature.change.presentation.done

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeItem
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeStatus

/** V6 28: the request was received. The number is known already; the rest is read back from the request. */
internal interface ChangeDoneStore : Store<ChangeDoneStore.Intent, ChangeDoneStore.State, ChangeDoneStore.Label> {
    sealed interface Intent {
        data object Retry : Intent

        data object Download : Intent

        data object DismissDownload : Intent

        data object OpenHistory : Intent

        data object OpenHome : Intent
    }

    data class State(
        val refNo: String,
        val isLoading: Boolean = true,
        val error: ErrorUi? = null,
        val request: RequestUi? = null,
        val downloadShown: Boolean = false,
    )

    sealed interface Label {
        data object OpenHistory : Label

        data object OpenHome : Label
    }
}

/** [policyNumber] null = all policies. [submittedText] is the Thai date and time, formatted already. */
internal data class RequestUi(
    val item: ChangeItem,
    val policyNumber: String?,
    val submittedText: String,
    val status: ChangeStatus,
)

internal sealed interface ChangeDoneMsg {
    data object Loading : ChangeDoneMsg

    data class Failed(val error: ErrorUi) : ChangeDoneMsg

    data class Loaded(val request: RequestUi) : ChangeDoneMsg

    data class Download(val shown: Boolean) : ChangeDoneMsg
}

internal object ChangeDoneReducer : Reducer<ChangeDoneStore.State, ChangeDoneMsg> {
    override fun ChangeDoneStore.State.reduce(msg: ChangeDoneMsg): ChangeDoneStore.State =
        when (msg) {
            ChangeDoneMsg.Loading -> copy(isLoading = true, error = null)
            is ChangeDoneMsg.Failed -> copy(isLoading = false, error = msg.error)
            is ChangeDoneMsg.Loaded -> copy(isLoading = false, error = null, request = msg.request)
            is ChangeDoneMsg.Download -> copy(downloadShown = msg.shown)
        }
}
