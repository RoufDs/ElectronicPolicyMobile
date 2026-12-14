package org.tlife.electronicpolicy.feature.notification.di

import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module
import org.tlife.electronicpolicy.core.common.dispatcher.DispatcherProvider
import org.tlife.electronicpolicy.core.navigation.UnreadCountSource
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.feature.notification.data.remote.NotificationApi
import org.tlife.electronicpolicy.feature.notification.data.remote.mock.NotificationMockRoutes
import org.tlife.electronicpolicy.feature.notification.data.repository.NotificationRepositoryImpl
import org.tlife.electronicpolicy.feature.notification.domain.repository.NotificationRepository
import org.tlife.electronicpolicy.feature.notification.domain.usecase.MarkAllNoticesReadUseCase
import org.tlife.electronicpolicy.feature.notification.domain.usecase.MarkNoticeReadUseCase
import org.tlife.electronicpolicy.feature.notification.domain.usecase.ObserveNoticesUseCase
import org.tlife.electronicpolicy.feature.notification.domain.usecase.RefreshNoticesUseCase
import org.tlife.electronicpolicy.feature.notification.presentation.DefaultNotificationComponentFactory
import org.tlife.electronicpolicy.feature.notification.presentation.NotificationComponentFactory

val notificationModule: Module =
    module {
        single { NotificationApi(client = get()) }
        single<NotificationRepository> { NotificationRepositoryImpl(api = get(), session = get()) }
        // Only used when AppConfig.useMockBackend.
        single { NotificationMockRoutes() } bind MockRoute::class

        // Lets Home and the tab bar show the unread count without importing this feature. Collecting it
        // also loads the inbox once, so the badge is right before the inbox tab is opened.
        single<UnreadCountSource> {
            val repository = get<NotificationRepository>()
            UnreadCountSource {
                channelFlow {
                    launch { repository.ensureLoaded() }
                    repository.observeUnreadCount().collect { send(it) }
                }
            }
        }

        factory { ObserveNoticesUseCase(get(), get<DispatcherProvider>().default) }
        factory { RefreshNoticesUseCase(get(), get<DispatcherProvider>().io) }
        factory { MarkNoticeReadUseCase(get(), get<DispatcherProvider>().io) }
        factory { MarkAllNoticesReadUseCase(get(), get<DispatcherProvider>().io) }

        factory<NotificationComponentFactory> {
            DefaultNotificationComponentFactory(
                storeFactory = get(),
                session = get(),
                mainContext = get<DispatcherProvider>().main,
                observeNotices = get(),
                refreshNotices = get(),
                markRead = get(),
                markAllRead = get(),
            )
        }
    }
