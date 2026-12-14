package org.tlife.electronicpolicy.feature.payment

import app.cash.turbine.test
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import kotlinx.coroutines.test.advanceUntilIdle
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.error_no_internet
import org.tlife.electronicpolicy.core.testing.TestDispatcherProvider
import org.tlife.electronicpolicy.core.testing.runStoreTest
import org.tlife.electronicpolicy.feature.payment.domain.usecase.CreateBillQrUseCase
import org.tlife.electronicpolicy.feature.payment.domain.usecase.GetDueBillsUseCase
import org.tlife.electronicpolicy.feature.payment.domain.usecase.GetPaymentHistoryUseCase
import org.tlife.electronicpolicy.feature.payment.domain.usecase.SimulateScanUseCase
import org.tlife.electronicpolicy.feature.payment.presentation.common.toUi
import org.tlife.electronicpolicy.feature.payment.presentation.history.PayHistoryMsg
import org.tlife.electronicpolicy.feature.payment.presentation.history.PayHistoryReducer
import org.tlife.electronicpolicy.feature.payment.presentation.history.PayHistoryStore
import org.tlife.electronicpolicy.feature.payment.presentation.history.PayHistoryStoreFactory
import org.tlife.electronicpolicy.feature.payment.presentation.list.PayListMsg
import org.tlife.electronicpolicy.feature.payment.presentation.list.PayListReducer
import org.tlife.electronicpolicy.feature.payment.presentation.list.PayListStore
import org.tlife.electronicpolicy.feature.payment.presentation.list.PayListStoreFactory
import org.tlife.electronicpolicy.feature.payment.presentation.qr.PayQrMsg
import org.tlife.electronicpolicy.feature.payment.presentation.qr.PayQrReducer
import org.tlife.electronicpolicy.feature.payment.presentation.qr.PayQrStore
import org.tlife.electronicpolicy.feature.payment.presentation.qr.PayQrStoreFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PaymentStoresTest {
    private val repo = FakePaymentRepository()
    private val io = TestDispatcherProvider().io
    private val session = testSession()
    private val error = ErrorUi(Res.string.error_no_internet)

    private fun listStore(main: kotlin.coroutines.CoroutineContext) =
        PayListStoreFactory(DefaultStoreFactory(), session, main, GetDueBillsUseCase(repo, io)).create()

    private fun qrStore(main: kotlin.coroutines.CoroutineContext, mock: Boolean = true) =
        PayQrStoreFactory(
            DefaultStoreFactory(),
            session,
            main,
            CreateBillQrUseCase(repo, io),
            SimulateScanUseCase(repo, io),
            mock,
        ).create("5100012345")

    private fun historyStore(main: kotlin.coroutines.CoroutineContext) =
        PayHistoryStoreFactory(DefaultStoreFactory(), session, main, GetPaymentHistoryUseCase(repo, io)).create()

    // ---- reducers

    @Test
    fun listReducerLoadsAndFails() {
        val loading = with(PayListReducer) { PayListStore.State().reduce(PayListMsg.Loading) }
        assertTrue(loading.showSkeleton)
        val loaded = with(PayListReducer) { loading.reduce(PayListMsg.Loaded(emptyList())) }
        assertTrue(loaded.isEmpty)
        // A quiet reload keeps the loaded flag: no skeleton flash.
        val reloading = with(PayListReducer) { loaded.reduce(PayListMsg.Loading) }
        assertFalse(reloading.showSkeleton)
        val failed = with(PayListReducer) { PayListStore.State().reduce(PayListMsg.Failed(error)) }
        assertEquals(error, failed.error)
        assertFalse(failed.isEmpty)
    }

    @Test
    fun qrReducerTracksQrScanAndNotice() {
        var state = with(PayQrReducer) { PayQrStore.State().reduce(PayQrMsg.Failed(error)) }
        assertEquals(error, state.error)
        state = with(PayQrReducer) { state.reduce(PayQrMsg.Loading) }
        assertNull(state.error)
        state = with(PayQrReducer) { state.reduce(PayQrMsg.Loaded(QR.toUi())) }
        assertFalse(state.showSkeleton)
        state = with(PayQrReducer) { state.reduce(PayQrMsg.Scanning(true)) }
        assertTrue(state.scanning)
        state = with(PayQrReducer) { state.reduce(PayQrMsg.Notice(error)) }
        assertFalse(state.scanning)
        assertEquals(error, state.notice)
        assertNotNull(state.qr)
    }

    @Test
    fun historyReducerLoadsAndFails() {
        var state = with(PayHistoryReducer) { PayHistoryStore.State().reduce(PayHistoryMsg.Loaded(emptyList())) }
        assertTrue(state.isEmpty)
        state = with(PayHistoryReducer) { state.reduce(PayHistoryMsg.Failed(error)) }
        assertEquals(error, state.error)
        assertFalse(state.isEmpty)
    }

    // ---- list

    @Test
    fun listLoadsDueBillsFormatted() =
        runStoreTest { main ->
            val store = listStore(main)
            advanceUntilIdle()
            val item = store.state.items.single()
            assertEquals("15/12/2569", item.dueText)
            assertEquals("25,800.00", item.amountText)
            assertEquals(false, store.state.isLoading)
            store.dispose()
        }

    @Test
    fun listErrorThenExplicitRefreshRecovers() =
        runStoreTest { main ->
            repo.due = NO_INTERNET
            val store = listStore(main)
            advanceUntilIdle()
            assertNotNull(store.state.error)
            repo.due = AppResult.Success(emptyList())
            store.accept(PayListStore.Intent.Refresh)
            advanceUntilIdle()
            assertTrue(store.state.isEmpty)
            store.dispose()
        }

    @Test
    fun listPublishesNavigationLabels() =
        runStoreTest { main ->
            val store = listStore(main)
            store.labels.test {
                store.accept(PayListStore.Intent.Pay("5100012345"))
                store.accept(PayListStore.Intent.OpenHistory)
                assertEquals(PayListStore.Label.OpenQr("5100012345"), awaitItem())
                assertEquals(PayListStore.Label.OpenHistory, awaitItem())
            }
            store.dispose()
        }

    // ---- qr

    @Test
    fun qrIsCreatedOnceOnOpen() =
        runStoreTest { main ->
            val store = qrStore(main)
            advanceUntilIdle()
            assertEquals(listOf("5100012345"), repo.qrCalls)
            assertEquals("14/12/2569", store.state.qr?.expiresText)
            store.dispose()
        }

    @Test
    fun qrFailureIsNotRetriedAutomaticallyOnlyOnExplicitRetry() =
        runStoreTest { main ->
            repo.qr = NO_INTERNET
            val store = qrStore(main)
            advanceUntilIdle()
            assertEquals(1, repo.qrCalls.size)
            assertNotNull(store.state.error)
            // Time passes: still exactly one POST.
            advanceUntilIdle()
            assertEquals(1, repo.qrCalls.size)
            repo.qr = AppResult.Success(QR)
            store.accept(PayQrStore.Intent.Retry)
            advanceUntilIdle()
            assertEquals(2, repo.qrCalls.size)
            assertNotNull(store.state.qr)
            // Retry with nothing to retry is ignored.
            store.accept(PayQrStore.Intent.Retry)
            advanceUntilIdle()
            assertEquals(2, repo.qrCalls.size)
            store.dispose()
        }

    @Test
    fun qrSaveImagePublishesALabelOnlyWhenThereIsAQr() =
        runStoreTest { main ->
            val store = qrStore(main)
            advanceUntilIdle()
            store.labels.test {
                store.accept(PayQrStore.Intent.SaveImage)
                assertEquals(PayQrStore.Label.ImageSaved, awaitItem())
            }
            store.dispose()
        }

    @Test
    fun simulatedScanPublishesPaid() =
        runStoreTest { main ->
            val store = qrStore(main)
            advanceUntilIdle()
            store.labels.test {
                store.accept(PayQrStore.Intent.SimulateScan)
                assertEquals(PayQrStore.Label.Paid, awaitItem())
            }
            assertEquals(listOf("5100012345"), repo.scanCalls)
            store.dispose()
        }

    @Test
    fun scanIsIgnoredWithoutTheMockBackend() =
        runStoreTest { main ->
            val store = qrStore(main, mock = false)
            advanceUntilIdle()
            store.accept(PayQrStore.Intent.SimulateScan)
            advanceUntilIdle()
            assertTrue(repo.scanCalls.isEmpty())
            assertFalse(store.state.isMock)
            store.dispose()
        }

    @Test
    fun failedScanShowsANoticeAndKeepsTheQr() =
        runStoreTest { main ->
            val store = qrStore(main)
            advanceUntilIdle()
            repo.scan = AppResult.Failure(AppError.Timeout)
            store.accept(PayQrStore.Intent.SimulateScan)
            advanceUntilIdle()
            assertNotNull(store.state.notice)
            assertNotNull(store.state.qr)
            store.accept(PayQrStore.Intent.DismissNotice)
            advanceUntilIdle()
            assertNull(store.state.notice)
            store.dispose()
        }

    // ---- history

    @Test
    fun historyLoadsFormattedRows() =
        runStoreTest { main ->
            val store = historyStore(main)
            advanceUntilIdle()
            val row = store.state.items.single()
            assertEquals("03/06/2569", row.paidText)
            assertEquals("4,500.00", row.amountText)
            store.dispose()
        }

    @Test
    fun historyEmptyAndError() =
        runStoreTest { main ->
            repo.history = AppResult.Success(emptyList())
            val store = historyStore(main)
            advanceUntilIdle()
            assertTrue(store.state.isEmpty)
            repo.history = NO_INTERNET
            store.accept(PayHistoryStore.Intent.Refresh)
            advanceUntilIdle()
            assertNotNull(store.state.error)
            store.dispose()
        }

    @Test
    fun receiptDownloadIsSimulatedWithALabel() =
        runStoreTest { main ->
            val store = historyStore(main)
            advanceUntilIdle()
            store.labels.test {
                store.accept(PayHistoryStore.Intent.DownloadReceipt("PAY-1"))
                assertEquals(PayHistoryStore.Label.ReceiptSaved, awaitItem())
            }
            store.dispose()
        }
}
