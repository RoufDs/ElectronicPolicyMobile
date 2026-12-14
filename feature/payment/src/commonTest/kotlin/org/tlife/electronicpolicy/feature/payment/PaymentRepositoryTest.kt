package org.tlife.electronicpolicy.feature.payment

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.network.IdempotencyKeys
import org.tlife.electronicpolicy.core.network.mock.MockReply
import org.tlife.electronicpolicy.core.network.mock.MockResponses
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.core.testing.mockHttpClient
import org.tlife.electronicpolicy.feature.payment.data.remote.PaymentApi
import org.tlife.electronicpolicy.feature.payment.data.remote.mock.PaymentMockRoutes
import org.tlife.electronicpolicy.feature.payment.data.repository.PaymentRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** The repository against the in-app mock backend (and scripted failures). */
class PaymentRepositoryTest {
    private val keysSent = mutableListOf<String?>()
    private var keyCounter = 0
    private val repository =
        PaymentRepositoryImpl(
            PaymentApi(
                mockHttpClient(PaymentMockRoutes()) {
                    if (it.url.encodedPath.endsWith("bill-qr")) keysSent += it.headers["Idempotency-Key"]
                },
            ),
            IdempotencyKeys { "key-${++keyCounter}" },
        )

    @Test
    fun dueListStartsWithOnlyTheDemoPolicy() =
        runTest {
            val due = (repository.dueBills() as AppResult.Success).data
            val bill = due.single()
            assertEquals("5100012345", bill.policyNo)
            assertEquals("2026-12-15", bill.dueDate)
            assertEquals(25_800.0, bill.amount)
            assertEquals(5 to 1, bill.year to bill.instalment)
        }

    @Test
    fun historyIsSeededNewestFirst() =
        runTest {
            val history = (repository.history() as AppResult.Success).data
            assertEquals(listOf("7200056789", "5100012345", "5100012345"), history.map { it.policyNo })
            assertEquals(listOf("2026-06-03", "2025-12-12", "2024-12-14"), history.map { it.paidDate })
        }

    @Test
    fun billQrCarriesReferencesAndAValidEmvPayload() =
        runTest {
            val qr = (repository.createBillQr("5100012345") as AppResult.Success).data
            assertEquals("5100012345", qr.ref1)
            assertEquals("26121501", qr.ref2)
            assertEquals(25_800.0, qr.amount)
            assertTrue(qr.payload.startsWith("000201"))
            assertTrue("5100012345" in qr.payload && "26121501" in qr.payload && "54082580000" !in qr.payload)
            val body = qr.payload.dropLast(4)
            assertEquals(
                PaymentMockRoutes
                    .crc16(body)
                    .toString(16)
                    .uppercase()
                    .padStart(4, '0'),
                qr.payload.takeLast(4),
            )
            assertEquals(listOf<String?>("key-1"), keysSent)
        }

    @Test
    fun unknownBillIsABusinessError() =
        runTest {
            val failure = repository.createBillQr("9999999999")
            val error = (failure as AppResult.Failure).error
            assertIs<AppError.Api>(error)
            assertEquals(PaymentMockRoutes.BILL_NOT_FOUND, error.code)
        }

    @Test
    fun answeredRequestGetsANewKeyNextTime() =
        runTest {
            repository.createBillQr("5100012345")
            repository.createBillQr("5100012345")
            assertEquals(listOf<String?>("key-1", "key-2"), keysSent)
        }

    @Test
    fun sameKeyIsResentAfterAnUnansweredAttempt() =
        runTest {
            var calls = 0
            val flaky =
                MockRoute { request ->
                    if (!request.url.encodedPath.endsWith("bill-qr")) return@MockRoute null
                    keysSent += request.headers["Idempotency-Key"]
                    if (++calls == 1) {
                        MockReply(HttpStatusCode.BadGateway, "<html>bad gateway</html>")
                    } else {
                        PaymentMockRoutes().handle(request)
                    }
                }
            val repo =
                PaymentRepositoryImpl(PaymentApi(mockHttpClient(flaky)), IdempotencyKeys { "key-${++keyCounter}" })
            val first = repo.createBillQr("5100012345")
            assertIs<AppResult.Failure>(first)
            val second = repo.createBillQr("5100012345")
            assertIs<AppResult.Success<*>>(second)
            assertEquals(2, keysSent.size)
            assertEquals(keysSent[0], keysSent[1])
            // A different policy is a different request: new key.
            repo.createBillQr("5100012345")
            assertNotEquals(keysSent[1], keysSent[2])
        }

    @Test
    fun businessErrorKeepsItsRetryFlag() =
        runTest {
            val route = MockRoute { MockResponses.failure(HttpStatusCode.BadRequest, code = "X", retryable = true) }
            val repo = PaymentRepositoryImpl(PaymentApi(mockHttpClient(route)))
            val error = (repo.dueBills() as AppResult.Failure).error
            assertIs<AppError.Api>(error)
            assertTrue(error.retryable)
        }

    @Test
    fun scanMovesTheBillFromDueToTheTopOfTheHistory() =
        runTest {
            assertIs<AppResult.Success<*>>(repository.simulateScan("5100012345"))
            assertTrue((repository.dueBills() as AppResult.Success).data.isEmpty())
            val history = (repository.history() as AppResult.Success).data
            assertEquals(4, history.size)
            val newest = history.first()
            assertEquals("5100012345", newest.policyNo)
            assertEquals("2026-12-14", newest.paidDate)
            assertEquals(25_800.0, newest.amount)
            assertEquals(5 to 1, newest.year to newest.instalment)
        }

    @Test
    fun scanningTwiceFailsTheSecondTime() =
        runTest {
            repository.simulateScan("5100012345")
            val second = repository.simulateScan("5100012345")
            assertIs<AppError.Api>((second as AppResult.Failure).error)
        }
}
