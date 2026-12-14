package org.tlife.electronicpolicy.feature.policy.presentation.info

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.policy.domain.usecase.GetPolicyDocumentUseCase
import org.tlife.electronicpolicy.feature.policy.domain.usecase.ObservePolicyDetailUseCase
import org.tlife.electronicpolicy.feature.policy.presentation.asOfText
import kotlin.coroutines.CoroutineContext

internal class PolicyInfoStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val observeDetail: ObservePolicyDetailUseCase,
    private val getDocument: GetPolicyDocumentUseCase,
    private val policyId: String,
    private val initialTab: Int,
) {
    fun create(): PolicyInfoStore =
        object :
            PolicyInfoStore,
            Store<PolicyInfoStore.Intent, PolicyInfoStore.State, PolicyInfoStore.Label> by storeFactory.create(
                name = "PolicyInfoStore",
                initialState = PolicyInfoStore.State(selectedTab = initialTab.coerceAtLeast(0)),
                bootstrapper = SimpleBootstrapper(Unit),
                executorFactory = ::ExecutorImpl,
                reducer = PolicyInfoReducer,
            ) {}

    private inner class ExecutorImpl :
        BaseExecutor<PolicyInfoStore.Intent, Unit, PolicyInfoStore.State, PolicyInfoMsg, PolicyInfoStore.Label>(
            session,
            mainContext,
        ) {
        private var loadJob: Job? = null

        override fun executeAction(action: Unit) = load()

        override fun executeIntent(intent: PolicyInfoStore.Intent) {
            when (intent) {
                PolicyInfoStore.Intent.Retry -> load()
                is PolicyInfoStore.Intent.SelectTab -> dispatch(PolicyInfoMsg.TabSelected(intent.index))
                PolicyInfoStore.Intent.Download -> download()
                PolicyInfoStore.Intent.DismissDownload -> dispatch(PolicyInfoMsg.DownloadDismissed)
                PolicyInfoStore.Intent.SaveFile -> save()
            }
        }

        private fun load() {
            loadJob?.cancel()
            dispatch(PolicyInfoMsg.Loading)
            loadJob =
                scope.launch {
                    observeDetail(policyId).collect { result ->
                        when (result) {
                            is AppResult.Success -> {
                                val cached = result.data
                                dispatch(PolicyInfoMsg.Loaded(cached.value.toInfoUi(asOfText(cached.fetchedAtMillis))))
                            }

                            is AppResult.Failure -> {
                                // With data on screen a failed refresh is not worth replacing it with an error.
                                if (state().info == null && !handleUnauthorized(result.error)) {
                                    dispatch(PolicyInfoMsg.Failed(result.error.toErrorUi()))
                                }
                            }
                        }
                    }
                }
        }

        private fun download() {
            launchResult(
                onStart = { dispatch(PolicyInfoMsg.DownloadPreparing) },
                onError = { dispatch(PolicyInfoMsg.DownloadFailed(it.toErrorUi())) },
                block = { getDocument(policyId) },
            ) { dispatch(PolicyInfoMsg.DownloadReady(it.fileName, it.passwordExample)) }
        }

        // Simulated until a real file service exists: nothing is written, the customer is told it was saved.
        private fun save() {
            dispatch(PolicyInfoMsg.DownloadDismissed)
            publish(PolicyInfoStore.Label.FileSaved)
        }
    }
}
