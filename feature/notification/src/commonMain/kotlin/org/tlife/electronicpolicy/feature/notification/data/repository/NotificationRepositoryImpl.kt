package org.tlife.electronicpolicy.feature.notification.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.network.IdempotencyKeys
import org.tlife.electronicpolicy.feature.notification.data.mapper.toDomain
import org.tlife.electronicpolicy.feature.notification.data.remote.NotificationApi
import org.tlife.electronicpolicy.feature.notification.domain.model.Notice
import org.tlife.electronicpolicy.feature.notification.domain.repository.NotificationRepository

internal class NotificationRepositoryImpl(
    private val api: NotificationApi,
    private val session: SessionManager,
    private val idempotencyKeys: IdempotencyKeys = IdempotencyKeys(),
) : NotificationRepository {
    private val notices = MutableStateFlow<List<Notice>>(emptyList())
    private val refreshLock = Mutex()

    // The customer the list belongs to; a different customer (after logout) never sees it.
    private var loadedFor: String? = null

    override fun observeNotices(): Flow<List<Notice>> = notices

    override fun observeUnreadCount(): Flow<Int> =
        notices.map { list -> list.count { !it.read } }.distinctUntilChanged()

    override suspend fun refresh(): AppResult<Unit> =
        refreshLock.withLock {
            val customer = session.customerId().orEmpty()
            when (val result = api.list()) {
                is AppResult.Success -> {
                    notices.value =
                        result.data.items
                            .map { it.toDomain() }
                            .sortedByDescending { it.at }
                    loadedFor = customer
                    AppResult.Success(Unit)
                }

                is AppResult.Failure -> {
                    result
                }
            }
        }

    override suspend fun ensureLoaded() {
        val customer = session.customerId().orEmpty()
        if (customer == loadedFor) return
        notices.value = emptyList()
        refresh()
    }

    override suspend fun markRead(id: Long): AppResult<Unit> {
        if (notices.value.none { it.id == id && !it.read }) return AppResult.Success(Unit)
        notices.update { list -> list.map { if (it.id == id) it.copy(read = true) else it } }
        val result = idempotencyKeys.submit("notice-read-$id", fingerprint = "") { key -> api.markRead(id, key) }
        // Undo only this message, so a change made meanwhile to another one is kept.
        if (result is AppResult.Failure) {
            notices.update { list -> list.map { if (it.id == id) it.copy(read = false) else it } }
        }
        return result
    }

    override suspend fun markAllRead(): AppResult<Unit> {
        val unread =
            notices.value
                .filter { !it.read }
                .map { it.id }
                .toSet()
        if (unread.isEmpty()) return AppResult.Success(Unit)
        notices.update { list -> list.map { it.copy(read = true) } }
        val result =
            idempotencyKeys.submit("notice-read-all", fingerprint = unread.sorted().joinToString(",")) { key ->
                api.markAllRead(key)
            }
        if (result is AppResult.Failure) {
            notices.update { list -> list.map { if (it.id in unread) it.copy(read = false) else it } }
        }
        return result
    }
}
