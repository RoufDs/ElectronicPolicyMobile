package org.tlife.electronicpolicy.feature.payment.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.network.idempotencyKey
import org.tlife.electronicpolicy.core.network.safeApiCall
import org.tlife.electronicpolicy.core.network.safeApiCallNoData
import org.tlife.electronicpolicy.feature.payment.data.remote.dto.BillQrDto
import org.tlife.electronicpolicy.feature.payment.data.remote.dto.BillQrRequestDto
import org.tlife.electronicpolicy.feature.payment.data.remote.dto.DueListDto
import org.tlife.electronicpolicy.feature.payment.data.remote.dto.MockScanRequestDto
import org.tlife.electronicpolicy.feature.payment.data.remote.dto.PaymentHistoryDto

/**
 * Renewal-premium payment API (proposed routes, to confirm with API Core):
 * - GET `payment/due`: premiums waiting to be paid.
 * - POST `payment/bill-qr` {policyNo} + `Idempotency-Key`: creates the Bill Payment QR.
 * - POST `payment/mock/scan` {policyNo}: mock backend only, simulates the bank confirming the payment.
 * - GET `payment/history`: premiums already paid.
 * The e-Receipt download is simulated on the client, so it has no route yet.
 * POSTs are never retried automatically.
 */
internal class PaymentApi(private val client: HttpClient) {
    suspend fun due(): AppResult<DueListDto> = safeApiCall { client.get(DUE) }

    suspend fun createBillQr(body: BillQrRequestDto, idempotencyKey: String): AppResult<BillQrDto> =
        safeApiCall {
            client.post(BILL_QR) {
                contentType(ContentType.Application.Json)
                idempotencyKey(idempotencyKey)
                setBody(body)
            }
        }

    suspend fun mockScan(body: MockScanRequestDto, idempotencyKey: String): AppResult<Unit> =
        safeApiCallNoData {
            client.post(MOCK_SCAN) {
                contentType(ContentType.Application.Json)
                idempotencyKey(idempotencyKey)
                setBody(body)
            }
        }

    suspend fun history(): AppResult<PaymentHistoryDto> = safeApiCall { client.get(HISTORY) }

    companion object {
        const val DUE = "payment/due"
        const val BILL_QR = "payment/bill-qr"
        const val MOCK_SCAN = "payment/mock/scan"
        const val HISTORY = "payment/history"
    }
}
