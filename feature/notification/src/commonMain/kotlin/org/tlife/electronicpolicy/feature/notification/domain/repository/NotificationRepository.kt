package org.tlife.electronicpolicy.feature.notification.domain.repository

import kotlinx.coroutines.flow.Flow
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.feature.notification.domain.model.Notice

/** The signed-in customer's inbox. The list lives in memory: it changes often, so it is not cached on disk. */
internal interface NotificationRepository {
    /** Latest known list, newest first. Empty until the first [refresh] succeeds. */
    fun observeNotices(): Flow<List<Notice>>

    fun observeUnreadCount(): Flow<Int>

    suspend fun refresh(): AppResult<Unit>

    /** Loads the list once per customer (used by the tab badge before the inbox is opened). */
    suspend fun ensureLoaded()

    suspend fun markRead(id: Long): AppResult<Unit>

    suspend fun markAllRead(): AppResult<Unit>
}
