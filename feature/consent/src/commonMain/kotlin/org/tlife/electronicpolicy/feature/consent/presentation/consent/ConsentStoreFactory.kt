package org.tlife.electronicpolicy.feature.consent.presentation.consent

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.consent_accept_prefix
import org.tlife.electronicpolicy.core.resources.consent_and
import org.tlife.electronicpolicy.core.resources.consent_doc_terms_short
import org.tlife.electronicpolicy.core.resources.consent_end_of_document
import org.tlife.electronicpolicy.core.resources.consent_error_load
import org.tlife.electronicpolicy.core.resources.consent_privacy_heading
import org.tlife.electronicpolicy.core.resources.consent_privacy_name
import org.tlife.electronicpolicy.core.resources.consent_privacy_p1
import org.tlife.electronicpolicy.core.resources.consent_privacy_p2
import org.tlife.electronicpolicy.core.resources.consent_privacy_p3
import org.tlife.electronicpolicy.core.resources.consent_terms_heading
import org.tlife.electronicpolicy.core.resources.consent_terms_name
import org.tlife.electronicpolicy.core.resources.consent_terms_p1
import org.tlife.electronicpolicy.core.resources.consent_terms_p2
import org.tlife.electronicpolicy.core.resources.consent_terms_p3
import org.tlife.electronicpolicy.core.resources.consent_terms_p4
import org.tlife.electronicpolicy.core.resources.consent_terms_p5
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.consent.domain.model.ConsentDocument
import org.tlife.electronicpolicy.feature.consent.domain.model.ConsentDocumentId
import org.tlife.electronicpolicy.feature.consent.domain.usecase.AcceptConsentUseCase
import org.tlife.electronicpolicy.feature.consent.domain.usecase.GetPendingConsentsUseCase
import org.tlife.electronicpolicy.feature.consent.domain.usecase.SaveMarketingOptInUseCase
import kotlin.coroutines.CoroutineContext

internal class ConsentStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val getPendingConsents: GetPendingConsentsUseCase,
    private val acceptConsent: AcceptConsentUseCase,
    private val saveMarketingOptIn: SaveMarketingOptInUseCase,
) {
    fun create(): ConsentStore =
        object :
            ConsentStore,
            Store<ConsentStore.Intent, ConsentStore.State, ConsentStore.Label> by storeFactory.create(
                name = "ConsentStore",
                initialState = ConsentStore.State(),
                bootstrapper = SimpleBootstrapper(Action.Load),
                executorFactory = ::ExecutorImpl,
                reducer = ConsentReducer,
            ) {}

    private sealed interface Action {
        data object Load : Action
    }

    private inner class ExecutorImpl :
        BaseExecutor<ConsentStore.Intent, Action, ConsentStore.State, ConsentMsg, ConsentStore.Label>(
            session,
            mainContext,
        ) {
        override fun executeAction(action: Action) {
            when (action) {
                Action.Load -> load()
            }
        }

        override fun executeIntent(intent: ConsentStore.Intent) {
            val state = state()
            when (intent) {
                is ConsentStore.Intent.SelectDocument -> {
                    dispatch(ConsentMsg.Selected(intent.index))
                }

                is ConsentStore.Intent.ScrolledToEnd -> {
                    dispatch(ConsentMsg.ReadToEnd(intent.index))
                }

                is ConsentStore.Intent.ToggleAccepted -> {
                    if (state.canCheck) dispatch(ConsentMsg.Checked(state.selectedIndex, intent.checked))
                }

                is ConsentStore.Intent.ToggleMarketing -> {
                    dispatch(ConsentMsg.MarketingChanged(intent.checked))
                }

                ConsentStore.Intent.Accept -> {
                    accept()
                }

                ConsentStore.Intent.Retry -> {
                    load()
                }
            }
        }

        private fun load() {
            launchResult(
                onStart = { dispatch(ConsentMsg.Loading) },
                onError = { dispatch(ConsentMsg.LoadFailed(it.toErrorUi(Res.string.consent_error_load))) },
                block = { getPendingConsents(Unit) },
            ) { documents ->
                if (documents.isEmpty()) {
                    // Empty state: nothing to accept, continue onboarding.
                    publish(ConsentStore.Label.AllAccepted)
                } else {
                    dispatch(ConsentMsg.Loaded(documents.map(::toUi)))
                }
            }
        }

        /** Last document accepted: store the optional marketing choice (a failure must not block onboarding). */
        private fun finish() {
            launchResult(
                onError = { publish(ConsentStore.Label.AllAccepted) },
                block = { saveMarketingOptIn(state().marketingOptIn) },
            ) { publish(ConsentStore.Label.AllAccepted) }
        }

        private fun accept() {
            val state = state()
            val selected = state.selected ?: return
            if (!state.canAccept) return
            val index = state.selectedIndex
            launchResult(
                onStart = { dispatch(ConsentMsg.Accepting) },
                onError = { dispatch(ConsentMsg.AcceptFailed(it.toErrorUi())) },
                block = { acceptConsent(selected.document) },
            ) {
                dispatch(ConsentMsg.Accepted(index))
                if (state().documents.all { it.accepted }) finish()
            }
        }
    }
}

/** Domain document -> UI model with its bundled texts (copied from the V6 demo, `termsText()`). */
internal fun toUi(document: ConsentDocument): ConsentDocumentUi =
    when (document.id) {
        ConsentDocumentId.TermsAndPrivacy -> {
            ConsentDocumentUi(
                document = document,
                shortName = Res.string.consent_doc_terms_short,
                blocks = termsBlocks(document.version),
                acceptLabel =
                    listOf(
                        LabelPart(Res.string.consent_accept_prefix),
                        LabelPart(Res.string.consent_terms_name, bold = true),
                        LabelPart(Res.string.consent_and),
                        LabelPart(Res.string.consent_privacy_name, bold = true),
                    ),
            )
        }
    }

private fun termsBlocks(version: String): List<ConsentBlock> =
    listOf(
        ConsentBlock(ConsentBlockKind.Heading, Res.string.consent_terms_heading),
        ConsentBlock(ConsentBlockKind.Paragraph, Res.string.consent_terms_p1),
        ConsentBlock(ConsentBlockKind.Paragraph, Res.string.consent_terms_p2),
        ConsentBlock(ConsentBlockKind.Paragraph, Res.string.consent_terms_p3),
        ConsentBlock(ConsentBlockKind.Paragraph, Res.string.consent_terms_p4),
        ConsentBlock(ConsentBlockKind.Paragraph, Res.string.consent_terms_p5),
        ConsentBlock(ConsentBlockKind.Heading, Res.string.consent_privacy_heading),
        ConsentBlock(ConsentBlockKind.Paragraph, Res.string.consent_privacy_p1),
        ConsentBlock(ConsentBlockKind.Paragraph, Res.string.consent_privacy_p2),
        ConsentBlock(ConsentBlockKind.Paragraph, Res.string.consent_privacy_p3),
        ConsentBlock(ConsentBlockKind.Muted, Res.string.consent_end_of_document, version),
    )
