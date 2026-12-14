package org.tlife.electronicpolicy.feature.notification.presentation.inbox

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.common.format.formatThaiDateTime
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.notification.domain.model.Notice
import org.tlife.electronicpolicy.feature.notification.domain.model.NoticeTarget
import org.tlife.electronicpolicy.feature.notification.domain.usecase.MarkAllNoticesReadUseCase
import org.tlife.electronicpolicy.feature.notification.domain.usecase.MarkNoticeReadUseCase
import org.tlife.electronicpolicy.feature.notification.domain.usecase.ObserveNoticesUseCase
import org.tlife.electronicpolicy.feature.notification.domain.usecase.RefreshNoticesUseCase
import kotlin.coroutines.CoroutineContext

internal class InboxStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val observeNotices: ObserveNoticesUseCase,
    private val refreshNotices: RefreshNoticesUseCase,
    private val markRead: MarkNoticeReadUseCase,
    private val markAllRead: MarkAllNoticesReadUseCase,
) {
    fun create(): InboxStore =
        object :
            InboxStore,
            Store<InboxStore.Intent, InboxStore.State, InboxStore.Label> by storeFactory.create(
                name = "InboxStore",
                initialState = InboxStore.State(),
                bootstrapper = SimpleBootstrapper(Unit),
                executorFactory = ::ExecutorImpl,
                reducer = InboxReducer,
            ) {}

    private inner class ExecutorImpl :
        BaseExecutor<InboxStore.Intent, Unit, InboxStore.State, InboxMsg, InboxStore.Label>(session, mainContext) {
        private var targets: Map<Long, NoticeTarget?> = emptyMap()
        private var notices: Map<Long, NoticeUi> = emptyMap()

        override fun executeAction(action: Unit) {
            scope.launch {
                observeNotices(Unit).collect { result ->
                    if (result is AppResult.Success) {
                        targets = result.data.associate { it.id to it.target }
                        val ui = result.data.map { it.toUi() }
                        notices = ui.associateBy { it.id }
                        dispatch(InboxMsg.Loaded(ui))
                    }
                }
            }
            refresh()
        }

        override fun executeIntent(intent: InboxStore.Intent) {
            when (intent) {
                InboxStore.Intent.Refresh -> {
                    refresh()
                }

                is InboxStore.Intent.Open -> {
                    // The list updates through the repository flow; a failed mark-read is undone there.
                    launchResult(block = { markRead(intent.id) }) {}
                    val promo = notices[intent.id]?.takeIf { it.isPromo }
                    if (promo != null) {
                        // A promotion opens its image sheet first; its button leads on to the target.
                        dispatch(InboxMsg.DetailShown(promo.copy(read = true)))
                    } else {
                        publish(InboxStore.Label.OpenTarget(targets[intent.id]))
                    }
                }

                InboxStore.Intent.CloseDetail -> {
                    dispatch(InboxMsg.DetailHidden)
                }

                InboxStore.Intent.OpenDetailTarget -> {
                    val open = state().detail
                    dispatch(InboxMsg.DetailHidden)
                    if (open != null) publish(InboxStore.Label.OpenTarget(targets[open.id]))
                }

                InboxStore.Intent.ReadAll -> {
                    launchResult(block = { markAllRead(Unit) }) {}
                }
            }
        }

        private fun refresh() {
            launchResult(
                onStart = { dispatch(InboxMsg.Loading) },
                onError = { dispatch(InboxMsg.Failed(it.toErrorUi())) },
                block = { refreshNotices(Unit) },
            ) { dispatch(InboxMsg.Refreshed) }
        }
    }
}

private fun Notice.toUi() =
    NoticeUi(
        id = id,
        type = type,
        title = title,
        body = body,
        dateText = formatThaiDateTime(at),
        read = read,
        imageUrl = imageUrl,
        hasTarget = target != null,
    )
