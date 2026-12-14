package org.tlife.electronicpolicy.feature.claim.presentation.detail

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.designsystem.component.AttachmentFileUi
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.media.PickSource
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimAttachment
import org.tlife.electronicpolicy.feature.claim.domain.usecase.GetClaimDetailUseCase
import org.tlife.electronicpolicy.feature.claim.domain.usecase.PickAttachmentUseCase
import org.tlife.electronicpolicy.feature.claim.domain.usecase.RemoveAttachmentUseCase
import org.tlife.electronicpolicy.feature.claim.domain.usecase.SendMoreDocumentsParams
import org.tlife.electronicpolicy.feature.claim.domain.usecase.SendMoreDocumentsUseCase
import org.tlife.electronicpolicy.feature.claim.presentation.common.formatFileSize
import kotlin.coroutines.CoroutineContext

internal class ClaimDetailStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val getDetail: GetClaimDetailUseCase,
    private val pickAttachment: PickAttachmentUseCase,
    private val removeAttachment: RemoveAttachmentUseCase,
    private val sendDocuments: SendMoreDocumentsUseCase,
) {
    fun create(claimNo: String): ClaimDetailStore =
        object :
            ClaimDetailStore,
            Store<ClaimDetailStore.Intent, ClaimDetailStore.State, ClaimDetailStore.Label> by storeFactory.create(
                name = "ClaimDetailStore",
                initialState = ClaimDetailStore.State(),
                bootstrapper = SimpleBootstrapper(Unit),
                executorFactory = { ExecutorImpl(claimNo) },
                reducer = ClaimDetailReducer,
            ) {}

    private inner class ExecutorImpl(private val claimNo: String) :
        BaseExecutor<ClaimDetailStore.Intent, Unit, ClaimDetailStore.State, ClaimDetailMsg, ClaimDetailStore.Label>(
            session,
            mainContext,
        ) {
        // The files chosen so far; the state only holds how they are shown.
        private val pending = mutableListOf<ClaimAttachment>()

        override fun executeAction(action: Unit) = load()

        override fun executeIntent(intent: ClaimDetailStore.Intent) {
            when (intent) {
                ClaimDetailStore.Intent.Retry -> load()
                ClaimDetailStore.Intent.Back -> leave()
                is ClaimDetailStore.Intent.Pick -> pick(intent.source)
                is ClaimDetailStore.Intent.RemoveFile -> removeFile(intent.id)
                ClaimDetailStore.Intent.Send -> send()
                ClaimDetailStore.Intent.DismissSent -> dispatch(ClaimDetailMsg.Sent(false))
                ClaimDetailStore.Intent.DismissNotice -> dispatch(ClaimDetailMsg.Notice(null))
            }
        }

        private fun load() {
            launchResult(
                onStart = { dispatch(ClaimDetailMsg.Loading) },
                onError = { dispatch(ClaimDetailMsg.Failed(it.toErrorUi())) },
                block = { getDetail(claimNo) },
            ) { dispatch(ClaimDetailMsg.Loaded(it.toUi())) }
        }

        private fun pick(source: PickSource) {
            if (state().picking) return
            launchResult(
                onStart = { dispatch(ClaimDetailMsg.Picking(true)) },
                onError = {
                    dispatch(ClaimDetailMsg.Picking(false))
                    dispatch(ClaimDetailMsg.Notice(it.toErrorUi()))
                },
                block = { pickAttachment(source) },
            ) { file ->
                dispatch(ClaimDetailMsg.Picking(false))
                if (file != null) {
                    pending += file
                    publishFiles()
                }
            }
        }

        private fun removeFile(id: String) {
            pending.removeAll { it.id == id }
            publishFiles()
            scope.launch { removeAttachment(id) }
        }

        private fun publishFiles() =
            dispatch(
                ClaimDetailMsg.Files(pending.map { AttachmentFileUi(it.id, it.name, formatFileSize(it.sizeBytes)) }),
            )

        private fun send() {
            if (state().sending || pending.isEmpty()) return
            val files = pending.toList()
            launchResult(
                onStart = { dispatch(ClaimDetailMsg.Sending(true)) },
                onError = {
                    dispatch(ClaimDetailMsg.Sending(false))
                    dispatch(ClaimDetailMsg.Notice(it.toErrorUi()))
                },
                block = { sendDocuments(SendMoreDocumentsParams(claimNo, files)) },
            ) {
                // The repository already deleted the sent files.
                pending.clear()
                publishFiles()
                dispatch(ClaimDetailMsg.Sending(false))
                dispatch(ClaimDetailMsg.Sent(true))
                load()
            }
        }

        /** Unsent files are private documents: they go when the customer leaves the screen. */
        private fun leave() {
            val unsent = pending.toList()
            pending.clear()
            scope.launch {
                unsent.forEach { removeAttachment(it.id) }
                publish(ClaimDetailStore.Label.Leave)
            }
        }
    }
}
