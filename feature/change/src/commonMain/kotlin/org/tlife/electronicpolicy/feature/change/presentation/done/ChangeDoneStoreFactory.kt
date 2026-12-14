package org.tlife.electronicpolicy.feature.change.presentation.done

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import org.tlife.electronicpolicy.core.common.format.formatThaiDateTime
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeRequest
import org.tlife.electronicpolicy.feature.change.domain.usecase.GetChangeRequestUseCase
import kotlin.coroutines.CoroutineContext

internal class ChangeDoneStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val getRequest: GetChangeRequestUseCase,
) {
    fun create(refNo: String): ChangeDoneStore =
        object :
            ChangeDoneStore,
            Store<ChangeDoneStore.Intent, ChangeDoneStore.State, ChangeDoneStore.Label> by storeFactory.create(
                name = "ChangeDoneStore",
                initialState = ChangeDoneStore.State(refNo),
                bootstrapper = SimpleBootstrapper(Unit),
                executorFactory = { ExecutorImpl(refNo) },
                reducer = ChangeDoneReducer,
            ) {}

    private inner class ExecutorImpl(private val refNo: String) :
        BaseExecutor<ChangeDoneStore.Intent, Unit, ChangeDoneStore.State, ChangeDoneMsg, ChangeDoneStore.Label>(
            session,
            mainContext,
        ) {
        override fun executeAction(action: Unit) = load()

        override fun executeIntent(intent: ChangeDoneStore.Intent) {
            when (intent) {
                ChangeDoneStore.Intent.Retry -> load()
                ChangeDoneStore.Intent.Download -> dispatch(ChangeDoneMsg.Download(true))
                ChangeDoneStore.Intent.DismissDownload -> dispatch(ChangeDoneMsg.Download(false))
                ChangeDoneStore.Intent.OpenHistory -> publish(ChangeDoneStore.Label.OpenHistory)
                ChangeDoneStore.Intent.OpenHome -> publish(ChangeDoneStore.Label.OpenHome)
            }
        }

        private fun load() {
            launchResult(
                onStart = { dispatch(ChangeDoneMsg.Loading) },
                onError = { dispatch(ChangeDoneMsg.Failed(it.toErrorUi())) },
                block = { getRequest(refNo) },
            ) { request -> dispatch(ChangeDoneMsg.Loaded(request.toUi())) }
        }
    }
}

private fun ChangeRequest.toUi() =
    RequestUi(item, policyNumber, formatThaiDateTime(submittedAt), status)
