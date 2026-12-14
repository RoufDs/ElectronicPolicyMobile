package org.tlife.electronicpolicy.feature.notification.presentation

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.mvikotlin.core.store.StoreFactory
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.navigation.MainNav
import org.tlife.electronicpolicy.feature.notification.domain.usecase.MarkAllNoticesReadUseCase
import org.tlife.electronicpolicy.feature.notification.domain.usecase.MarkNoticeReadUseCase
import org.tlife.electronicpolicy.feature.notification.domain.usecase.ObserveNoticesUseCase
import org.tlife.electronicpolicy.feature.notification.domain.usecase.RefreshNoticesUseCase
import org.tlife.electronicpolicy.feature.notification.presentation.inbox.InboxComponent
import org.tlife.electronicpolicy.feature.notification.presentation.inbox.InboxStoreFactory
import kotlin.coroutines.CoroutineContext

/** The feature's public entry point: :shared creates the inbox through this (bound in Koin). */
interface NotificationComponentFactory {
    fun inbox(componentContext: ComponentContext, nav: MainNav): InboxComponent
}

internal class DefaultNotificationComponentFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val observeNotices: ObserveNoticesUseCase,
    private val refreshNotices: RefreshNoticesUseCase,
    private val markRead: MarkNoticeReadUseCase,
    private val markAllRead: MarkAllNoticesReadUseCase,
) : NotificationComponentFactory {
    override fun inbox(componentContext: ComponentContext, nav: MainNav): InboxComponent =
        InboxComponent(
            componentContext,
            InboxStoreFactory(
                storeFactory,
                session,
                mainContext,
                observeNotices,
                refreshNotices,
                markRead,
                markAllRead,
            ),
            nav,
        )
}
