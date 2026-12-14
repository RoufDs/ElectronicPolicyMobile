package org.tlife.electronicpolicy.feature.contact.presentation.contact

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.contact.domain.usecase.GetContactChannelsUseCase
import kotlin.coroutines.CoroutineContext

internal class ContactStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val getChannels: GetContactChannelsUseCase,
) {
    fun create(): ContactStore =
        object :
            ContactStore,
            Store<ContactStore.Intent, ContactStore.State, ContactStore.Label> by storeFactory.create(
                name = "ContactStore",
                initialState = ContactStore.State(),
                bootstrapper = SimpleBootstrapper(Unit),
                executorFactory = ::ExecutorImpl,
                reducer = ContactReducer,
            ) {}

    // BaseExecutor only touches the session on a 401, and only when one exists: pre-login this is a plain error.
    private inner class ExecutorImpl :
        BaseExecutor<ContactStore.Intent, Unit, ContactStore.State, ContactMsg, ContactStore.Label>(
            session,
            mainContext,
        ) {
        override fun executeAction(action: Unit) = load()

        override fun executeIntent(intent: ContactStore.Intent) {
            when (intent) {
                ContactStore.Intent.Refresh -> load()
                is ContactStore.Intent.Open -> publish(ContactStore.Label.OpenLink(intent.url))
            }
        }

        private fun load() {
            launchResult(
                onStart = { dispatch(ContactMsg.Loading) },
                onError = { dispatch(ContactMsg.Failed(it.toErrorUi())) },
                block = { getChannels(Unit) },
            ) { channels -> dispatch(ContactMsg.Loaded(channels.toUi())) }
        }
    }
}
