package org.tlife.electronicpolicy.feature.claim.presentation.detail

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.jetbrains.compose.resources.StringResource
import org.tlife.electronicpolicy.core.designsystem.component.AttachmentFileUi
import org.tlife.electronicpolicy.core.media.PickSource
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimStatus
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.SummaryRow

/** V6 25: one claim's status and details; when the company asked for more documents, they can be sent from here. */
internal interface ClaimDetailStore : Store<ClaimDetailStore.Intent, ClaimDetailStore.State, ClaimDetailStore.Label> {
    sealed interface Intent {
        data object Retry : Intent

        data object Back : Intent

        data class Pick(val source: PickSource) : Intent

        data class RemoveFile(val id: String) : Intent

        data object Send : Intent

        data object DismissSent : Intent

        data object DismissNotice : Intent
    }

    data class State(
        val isLoading: Boolean = true,
        val error: ErrorUi? = null,
        val detail: ClaimDetailUi? = null,
        /** Files chosen for "send more documents", not sent yet. */
        val files: List<AttachmentFileUi> = emptyList(),
        val picking: Boolean = false,
        val sending: Boolean = false,
        val sentDialog: Boolean = false,
        val notice: ErrorUi? = null,
    ) {
        val showSkeleton: Boolean get() = isLoading && detail == null
    }

    sealed interface Label {
        data object Leave : Label
    }
}

internal data class TimelineStep(val label: StringResource, val reached: Boolean, val badge: StringResource? = null)

internal data class ClaimDetailUi(
    val no: String,
    val status: ClaimStatus,
    val steps: List<TimelineStep>,
    val requestedDocuments: List<String>,
    val rejectReason: String?,
    val rows: List<SummaryRow>,
)

internal sealed interface ClaimDetailMsg {
    data object Loading : ClaimDetailMsg

    data class Failed(val error: ErrorUi) : ClaimDetailMsg

    data class Loaded(val detail: ClaimDetailUi) : ClaimDetailMsg

    data class Files(val files: List<AttachmentFileUi>) : ClaimDetailMsg

    data class Picking(val picking: Boolean) : ClaimDetailMsg

    data class Sending(val sending: Boolean) : ClaimDetailMsg

    data class Sent(val shown: Boolean) : ClaimDetailMsg

    data class Notice(val error: ErrorUi?) : ClaimDetailMsg
}

internal object ClaimDetailReducer : Reducer<ClaimDetailStore.State, ClaimDetailMsg> {
    override fun ClaimDetailStore.State.reduce(msg: ClaimDetailMsg): ClaimDetailStore.State =
        when (msg) {
            ClaimDetailMsg.Loading -> copy(isLoading = true, error = null)
            is ClaimDetailMsg.Failed -> copy(isLoading = false, error = msg.error)
            is ClaimDetailMsg.Loaded -> copy(isLoading = false, error = null, detail = msg.detail)
            is ClaimDetailMsg.Files -> copy(files = msg.files)
            is ClaimDetailMsg.Picking -> copy(picking = msg.picking)
            is ClaimDetailMsg.Sending -> copy(sending = msg.sending)
            is ClaimDetailMsg.Sent -> copy(sentDialog = msg.shown)
            is ClaimDetailMsg.Notice -> copy(notice = msg.error)
        }
}
