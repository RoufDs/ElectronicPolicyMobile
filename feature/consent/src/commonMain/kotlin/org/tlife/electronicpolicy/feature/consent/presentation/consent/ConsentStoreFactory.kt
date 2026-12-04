package org.tlife.electronicpolicy.feature.consent.presentation.consent

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.consent_doc_app_usage_body
import org.tlife.electronicpolicy.core.resources.consent_doc_app_usage_checkbox
import org.tlife.electronicpolicy.core.resources.consent_doc_app_usage_meta
import org.tlife.electronicpolicy.core.resources.consent_doc_app_usage_short
import org.tlife.electronicpolicy.core.resources.consent_doc_app_usage_title
import org.tlife.electronicpolicy.core.resources.consent_doc_claim_body
import org.tlife.electronicpolicy.core.resources.consent_doc_claim_checkbox
import org.tlife.electronicpolicy.core.resources.consent_doc_claim_meta
import org.tlife.electronicpolicy.core.resources.consent_doc_claim_short
import org.tlife.electronicpolicy.core.resources.consent_doc_claim_title
import org.tlife.electronicpolicy.core.resources.consent_error_load
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.consent.domain.model.ConsentDocument
import org.tlife.electronicpolicy.feature.consent.domain.model.ConsentDocumentId
import org.tlife.electronicpolicy.feature.consent.domain.usecase.AcceptConsentUseCase
import org.tlife.electronicpolicy.feature.consent.domain.usecase.GetPendingConsentsUseCase
import kotlin.coroutines.CoroutineContext

internal class ConsentStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val getPendingConsents: GetPendingConsentsUseCase,
    private val acceptConsent: AcceptConsentUseCase,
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
                if (state().documents.all { it.accepted }) publish(ConsentStore.Label.AllAccepted)
            }
        }
    }
}

/** Domain document -> UI model with its bundled texts. */
internal fun toUi(document: ConsentDocument): ConsentDocumentUi =
    when (document.id) {
        ConsentDocumentId.AppUsage -> {
            ConsentDocumentUi(
                document = document,
                shortName = Res.string.consent_doc_app_usage_short,
                title = Res.string.consent_doc_app_usage_title,
                meta = Res.string.consent_doc_app_usage_meta,
                body = Res.string.consent_doc_app_usage_body,
                checkboxLabel = Res.string.consent_doc_app_usage_checkbox,
            )
        }

        ConsentDocumentId.Claim -> {
            ConsentDocumentUi(
                document = document,
                shortName = Res.string.consent_doc_claim_short,
                title = Res.string.consent_doc_claim_title,
                meta = Res.string.consent_doc_claim_meta,
                body = Res.string.consent_doc_claim_body,
                checkboxLabel = Res.string.consent_doc_claim_checkbox,
            )
        }
    }
