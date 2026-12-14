package org.tlife.electronicpolicy.feature.notification.domain.usecase

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.common.usecase.FlowUseCase
import org.tlife.electronicpolicy.core.common.usecase.UseCase
import org.tlife.electronicpolicy.feature.notification.domain.model.Notice
import org.tlife.electronicpolicy.feature.notification.domain.repository.NotificationRepository

internal class ObserveNoticesUseCase(
    private val repository: NotificationRepository,
    dispatcher: CoroutineDispatcher,
) : FlowUseCase<Unit, List<Notice>>(dispatcher) {
    override fun execute(params: Unit): Flow<AppResult<List<Notice>>> =
        repository.observeNotices().map { AppResult.Success(it) }
}

internal class RefreshNoticesUseCase(
    private val repository: NotificationRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, Unit>(dispatcher) {
    override suspend fun execute(params: Unit): AppResult<Unit> = repository.refresh()
}

internal class MarkNoticeReadUseCase(
    private val repository: NotificationRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Long, Unit>(dispatcher) {
    override suspend fun execute(params: Long): AppResult<Unit> = repository.markRead(params)
}

internal class MarkAllNoticesReadUseCase(
    private val repository: NotificationRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, Unit>(dispatcher) {
    override suspend fun execute(params: Unit): AppResult<Unit> = repository.markAllRead()
}
