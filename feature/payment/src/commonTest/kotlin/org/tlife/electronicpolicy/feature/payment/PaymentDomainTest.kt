package org.tlife.electronicpolicy.feature.payment

import kotlinx.coroutines.test.runTest
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.testing.TestDispatcherProvider
import org.tlife.electronicpolicy.feature.payment.data.mapper.toDomain
import org.tlife.electronicpolicy.feature.payment.data.mapper.toDomainNewestFirst
import org.tlife.electronicpolicy.feature.payment.data.remote.dto.BillQrDto
import org.tlife.electronicpolicy.feature.payment.data.remote.dto.DueBillDto
import org.tlife.electronicpolicy.feature.payment.data.remote.dto.PaymentDto
import org.tlife.electronicpolicy.feature.payment.domain.model.DueBill
import org.tlife.electronicpolicy.feature.payment.domain.repository.PaymentRepository
import org.tlife.electronicpolicy.feature.payment.domain.usecase.CreateBillQrUseCase
import org.tlife.electronicpolicy.feature.payment.domain.usecase.GetDueBillsUseCase
import org.tlife.electronicpolicy.feature.payment.domain.usecase.GetPaymentHistoryUseCase
import org.tlife.electronicpolicy.feature.payment.domain.usecase.SimulateScanUseCase
import org.tlife.electronicpolicy.feature.payment.presentation.common.toUi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class PaymentDomainTest {
    private val io = TestDispatcherProvider().io

    @Test
    fun dueMapperCopiesEveryField() {
        val bill = DueBillDto("5100012345", "plan", "2026-12-15", 5, 1, 25_800.0).toDomain()
        assertEquals(BILL.copy(planName = "plan"), bill)
    }

    @Test
    fun missingDtoValuesFallBackToDefaults() {
        val qr = BillQrDto(payload = "P").toDomain()
        assertEquals("", qr.ref2)
        assertEquals(0.0, qr.amount)
    }

    @Test
    fun historyMapperSortsNewestFirst() {
        val list =
            listOf(
                PaymentDto("a", "1", "2024-12-14"),
                PaymentDto("b", "1", "2026-06-03"),
                PaymentDto("c", "1", "2025-12-12"),
            ).toDomainNewestFirst()
        assertEquals(listOf("b", "c", "a"), list.map { it.id })
    }

    @Test
    fun uiModelsAreFormattedInBuddhistEraAndSatang() {
        val due = BILL.toUi()
        assertEquals("15/12/2569", due.dueText)
        assertEquals("25,800.00", due.amountText)
        assertEquals("14/12/2569", QR.toUi().expiresText)
        assertEquals("03/06/2569", PAID.toUi().paidText)
        assertEquals("4,500.00", PAID.toUi().amountText)
    }

    @Test
    fun useCasesDelegateToTheRepository() =
        runTest {
            val repo = FakePaymentRepository()
            assertEquals(listOf(BILL), (GetDueBillsUseCase(repo, io)(Unit) as AppResult.Success).data)
            assertEquals(QR, (CreateBillQrUseCase(repo, io)("5100012345") as AppResult.Success).data)
            assertIs<AppResult.Success<*>>(SimulateScanUseCase(repo, io)("5100012345"))
            assertEquals(listOf(PAID), (GetPaymentHistoryUseCase(repo, io)(Unit) as AppResult.Success).data)
            assertEquals(listOf("5100012345"), repo.qrCalls)
            assertEquals(listOf("5100012345"), repo.scanCalls)
        }

    @Test
    fun useCaseTurnsExceptionsIntoFailures() =
        runTest {
            val repo =
                object : PaymentRepository by FakePaymentRepository() {
                    override suspend fun dueBills(): AppResult<List<DueBill>> = error("boom")
                }
            assertIs<AppResult.Failure>(GetDueBillsUseCase(repo, io)(Unit))
        }
}
