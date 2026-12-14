package org.tlife.electronicpolicy.feature.notification

import app.cash.turbine.test
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.database.UserDataCleaner
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.network.mock.MockReply
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.core.security.biometric.BiometricPreference
import org.tlife.electronicpolicy.core.security.token.AuthTokens
import org.tlife.electronicpolicy.core.testing.FakePinStore
import org.tlife.electronicpolicy.core.testing.FakeSecureStorage
import org.tlife.electronicpolicy.core.testing.FakeTokenStore
import org.tlife.electronicpolicy.core.testing.mockHttpClient
import org.tlife.electronicpolicy.feature.notification.data.remote.NotificationApi
import org.tlife.electronicpolicy.feature.notification.data.remote.mock.NotificationMockRoutes
import org.tlife.electronicpolicy.feature.notification.data.repository.NotificationRepositoryImpl
import org.tlife.electronicpolicy.feature.notification.domain.model.NoticeTarget
import org.tlife.electronicpolicy.feature.notification.domain.model.NoticeType
import org.tlife.electronicpolicy.feature.notification.presentation.inbox.InboxMsg
import org.tlife.electronicpolicy.feature.notification.presentation.inbox.InboxReducer
import org.tlife.electronicpolicy.feature.notification.presentation.inbox.InboxStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class NotificationTest {
    private val clock =
        object : Clock {
            override fun now(): Instant = Instant.fromEpochSeconds(1_800_000_000)
        }
    private val session =
        SessionManager(
            FakeTokenStore(AuthTokens("a", "r", "C-1")),
            FakePinStore(),
            BiometricPreference(FakeSecureStorage()),
            UserDataCleaner {},
            clock,
            5.minutes,
        )

    /** While true every POST fails with a 500 (the optimistic change must be undone). */
    private var failWrites = false
    private val failingWrites =
        MockRoute { request ->
            if (failWrites &&
                request.method == HttpMethod.Post
            ) {
                MockReply(HttpStatusCode.InternalServerError, "")
            } else {
                null
            }
        }
    private val repository =
        NotificationRepositoryImpl(NotificationApi(mockHttpClient(failingWrites, NotificationMockRoutes())), session)

    @Test
    fun refreshLoadsTheDemoNoticesNewestFirstWithTwoUnread() =
        runTest {
            assertIs<AppResult.Success<Unit>>(repository.refresh())
            val notices = repository.observeNotices().first()
            assertEquals(3, notices.size)
            assertEquals(notices.sortedByDescending { it.at }, notices)
            assertEquals(2, repository.observeUnreadCount().first())
        }

    @Test
    fun markReadLowersTheUnreadCount() =
        runTest {
            repository.refresh()
            val unread = repository.observeNotices().first().first { !it.read }
            assertIs<AppResult.Success<Unit>>(repository.markRead(unread.id))
            assertEquals(1, repository.observeUnreadCount().first())
        }

    @Test
    fun failedMarkReadIsRolledBack() =
        runTest {
            repository.refresh()
            val unread = repository.observeNotices().first().first { !it.read }
            failWrites = true
            assertIs<AppResult.Failure>(repository.markRead(unread.id))
            assertEquals(2, repository.observeUnreadCount().first())
        }

    @Test
    fun markAllReadClearsAndRollsBackOnFailure() =
        runTest {
            repository.refresh()
            failWrites = true
            assertIs<AppResult.Failure>(repository.markAllRead())
            assertEquals(2, repository.observeUnreadCount().first())
            failWrites = false
            assertIs<AppResult.Success<Unit>>(repository.markAllRead())
            assertEquals(0, repository.observeUnreadCount().first())
        }

    @Test
    fun unreadCountEmitsEachChange() =
        runTest {
            repository.refresh()
            repository.observeUnreadCount().test {
                assertEquals(2, awaitItem())
                repository.markAllRead()
                assertEquals(0, awaitItem())
            }
        }

    private fun InboxStore.State.reduce(msg: InboxMsg) = with(InboxReducer) { reduce(msg) }

    @Test
    fun reducerKeepsItemsOnFailureAndStopsLoading() {
        val loading = InboxStore.State().reduce(InboxMsg.Loading)
        assertTrue(loading.isLoading)
        val failed = loading.reduce(InboxMsg.Failed(AppError.NoInternet.toErrorUi()))
        assertFalse(failed.isLoading)
        assertNotNull(failed.error)
        assertNull(failed.reduce(InboxMsg.Refreshed).error)
    }

    @Test
    fun enumsCoverTheDocumentedTypes() {
        assertEquals(5, NoticeType.entries.size)
        assertTrue(NoticeTarget.Policies in NoticeTarget.entries)
    }
}
