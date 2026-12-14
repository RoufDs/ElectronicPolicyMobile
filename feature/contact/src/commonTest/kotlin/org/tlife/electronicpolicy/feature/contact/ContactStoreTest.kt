package org.tlife.electronicpolicy.feature.contact

import app.cash.turbine.test
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import kotlinx.coroutines.test.advanceUntilIdle
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.error_no_internet
import org.tlife.electronicpolicy.core.testing.TestDispatcherProvider
import org.tlife.electronicpolicy.core.testing.runStoreTest
import org.tlife.electronicpolicy.feature.contact.domain.model.ContactChannels
import org.tlife.electronicpolicy.feature.contact.domain.usecase.GetContactChannelsUseCase
import org.tlife.electronicpolicy.feature.contact.presentation.contact.ChannelKind
import org.tlife.electronicpolicy.feature.contact.presentation.contact.ContactMsg
import org.tlife.electronicpolicy.feature.contact.presentation.contact.ContactReducer
import org.tlife.electronicpolicy.feature.contact.presentation.contact.ContactStore
import org.tlife.electronicpolicy.feature.contact.presentation.contact.ContactStoreFactory
import org.tlife.electronicpolicy.feature.contact.presentation.contact.toUi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ContactStoreTest {
    private val repo = FakeContactRepository()
    private val io = TestDispatcherProvider().io
    private val session = testSession()

    private fun store(main: kotlin.coroutines.CoroutineContext) =
        ContactStoreFactory(DefaultStoreFactory(), session, main, GetContactChannelsUseCase(repo, io)).create()

    // ---- reducer

    @Test
    fun reducerLoadsAndFails() {
        val loading = with(ContactReducer) { ContactStore.State().reduce(ContactMsg.Loading) }
        assertTrue(loading.showSkeleton)
        val failed = with(ContactReducer) { loading.reduce(ContactMsg.Failed(ErrorUi(Res.string.error_no_internet))) }
        assertNotNull(failed.error)
        assertFalse(failed.isLoading)
        val loaded = with(ContactReducer) { failed.reduce(ContactMsg.Loaded(emptyList())) }
        assertNull(loaded.error)
        assertTrue(loaded.isEmpty)
        val withData = with(ContactReducer) { loaded.reduce(ContactMsg.Loaded(CHANNELS.toUi())) }
        assertFalse(withData.isEmpty)
        // A reload keeps the data on screen: no skeleton flash.
        assertFalse(with(ContactReducer) { withData.reduce(ContactMsg.Loading) }.showSkeleton)
    }

    @Test
    fun toUiKeepsOrderAndHidesMissingChannels() {
        assertEquals(
            listOf(ChannelKind.Call, ChannelKind.Web, ChannelKind.Line, ChannelKind.Complaint),
            CHANNELS.toUi().map { it.kind },
        )
        val partial = CHANNELS.copy(callCenter = null, lineUrl = null).toUi()
        assertEquals(listOf(ChannelKind.Web, ChannelKind.Complaint), partial.map { it.kind })
        val complaint = partial.last()
        assertEquals("1186", complaint.hotlineText)
        assertEquals("tel:1186", complaint.hotlineUrl)
        assertTrue(ContactChannels().toUi().isEmpty())
    }

    // ---- store

    @Test
    fun loadsChannelsWithoutASession() =
        runStoreTest { main ->
            val store = store(main)
            advanceUntilIdle()
            assertEquals(4, store.state.channels.size)
            assertFalse(store.state.isLoading)
            store.dispose()
        }

    @Test
    fun errorThenRetry() =
        runStoreTest { main ->
            repo.result = NO_INTERNET
            val store = store(main)
            advanceUntilIdle()
            assertNotNull(store.state.error)
            repo.result = AppResult.Success(CHANNELS)
            store.accept(ContactStore.Intent.Refresh)
            advanceUntilIdle()
            assertNull(store.state.error)
            assertEquals(2, repo.calls)
            assertEquals(4, store.state.channels.size)
            store.dispose()
        }

    @Test
    fun emptyWhenNoChannels() =
        runStoreTest { main ->
            repo.result = AppResult.Success(ContactChannels())
            val store = store(main)
            advanceUntilIdle()
            assertTrue(store.state.isEmpty)
            store.dispose()
        }

    @Test
    fun tapPublishesTheChannelUrl() =
        runStoreTest { main ->
            val store = store(main)
            advanceUntilIdle()
            val launcher = RecordingLauncher()
            store.labels.test {
                store.state.channels.forEach { store.accept(ContactStore.Intent.Open(it.url)) }
                store.accept(
                    ContactStore.Intent.Open(
                        store.state.channels
                            .last()
                            .hotlineUrl
                            .orEmpty(),
                    ),
                )
                repeat(5) { launcher.open((awaitItem() as ContactStore.Label.OpenLink).url) }
            }
            assertEquals(
                listOf(
                    "tel:020000000",
                    "https://example.com/contact",
                    "https://example.com/line",
                    "https://example.com/complaint",
                    "tel:1186",
                ),
                launcher.urls,
            )
            store.dispose()
        }
}
