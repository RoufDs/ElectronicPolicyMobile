@file:Suppress("MagicNumber") // EMVCo tag ids and CRC constants

package org.tlife.electronicpolicy.feature.payment.data.remote.mock

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.tlife.electronicpolicy.core.common.format.formatMoney
import org.tlife.electronicpolicy.core.network.mock.MockReply
import org.tlife.electronicpolicy.core.network.mock.MockResponses
import org.tlife.electronicpolicy.core.network.mock.MockRoute
import org.tlife.electronicpolicy.core.network.mock.jsonBody
import org.tlife.electronicpolicy.feature.payment.data.remote.dto.BillQrDto
import org.tlife.electronicpolicy.feature.payment.data.remote.dto.DueBillDto
import org.tlife.electronicpolicy.feature.payment.data.remote.dto.DueListDto
import org.tlife.electronicpolicy.feature.payment.data.remote.dto.PaymentDto
import org.tlife.electronicpolicy.feature.payment.data.remote.dto.PaymentHistoryDto

/**
 * Fake payment backend for debug builds, with the V6.0 demo's data. Stateful until the app exits: the due list
 * starts with policy 5100012345 only; `payment/mock/scan` moves a due bill to the top of the history.
 * bill-qr without an Idempotency-Key header answers 400 IDEMPOTENCY_KEY_REQUIRED (the client must always send one).
 */
internal class PaymentMockRoutes : MockRoute {
    private var due: List<DueBillDto> = listOf(SEED_DUE)
    private var history: List<PaymentDto> = SEED_HISTORY
    private var paid = 0

    override suspend fun handle(request: HttpRequestData): MockReply? {
        val tail = ROUTE.matchEntire(request.url.encodedPath)?.groupValues?.get(1) ?: return null
        return when {
            request.method == HttpMethod.Get && tail == "due" -> {
                MockResponses.success(json(DueListDto.serializer(), DueListDto(due)))
            }

            request.method == HttpMethod.Get && tail == "history" -> {
                MockResponses.success(json(PaymentHistoryDto.serializer(), PaymentHistoryDto(history)))
            }

            request.method == HttpMethod.Post && tail == "bill-qr" -> {
                billQr(request)
            }

            request.method == HttpMethod.Post && tail == "mock/scan" -> {
                scan(request)
            }

            else -> {
                null
            }
        }
    }

    private fun billQr(request: HttpRequestData): MockReply {
        if (request.headers["Idempotency-Key"].isNullOrBlank()) {
            return MockResponses.failure(HttpStatusCode.BadRequest, code = "IDEMPOTENCY_KEY_REQUIRED")
        }
        val bill = findDue(request) ?: return MockResponses.failure(HttpStatusCode.NotFound, code = BILL_NOT_FOUND)
        // Reference 2 = yyMMdd of the due date + "01", e.g. 26121501.
        val ref2 = bill.dueDate.replace("-", "").drop(2) + "01"
        val qr =
            BillQrDto(
                payload = billPaymentPayload(bill.policyNo, ref2, bill.amount),
                payeeName = PAYEE,
                ref1 = bill.policyNo,
                ref2 = ref2,
                amount = bill.amount,
                expiresAt = QR_EXPIRES,
            )
        return MockResponses.success(json(BillQrDto.serializer(), qr))
    }

    private fun scan(request: HttpRequestData): MockReply {
        val bill = findDue(request) ?: return MockResponses.failure(HttpStatusCode.NotFound, code = BILL_NOT_FOUND)
        paid++
        due = due.filterNot { it.policyNo == bill.policyNo }
        history =
            listOf(PaymentDto("PAY-$paid", bill.policyNo, TODAY, bill.year, bill.instalment, bill.amount)) + history
        return MockResponses.success(JsonNull)
    }

    private fun findDue(request: HttpRequestData): DueBillDto? {
        val policyNo =
            request
                .jsonBody()
                ?.let { runCatching { it.jsonObject }.getOrNull() }
                ?.get("policyNo")
                ?.jsonPrimitive
                ?.contentOrNull
        return due.firstOrNull { it.policyNo == policyNo }
    }

    private fun <T> json(serializer: KSerializer<T>, value: T): JsonElement =
        Json.encodeToJsonElement(
            serializer,
            value,
        )

    companion object {
        private val ROUTE = Regex(".*/payment/(due|history|bill-qr|mock/scan)")
        const val BILL_NOT_FOUND = "BILL_NOT_FOUND"
        const val PAYEE = "บริษัท ที ไลฟ์ ประกันชีวิต จำกัด (มหาชน)"
        const val TODAY = "2026-12-14"
        const val QR_EXPIRES = "2026-12-14"
        private const val BILLER_ID = "010753600031500"
        private const val BILL_PAYMENT_AID = "A000000677010112"

        val SEED_DUE =
            DueBillDto(
                policyNo = "5100012345",
                planName = "ทีไลฟ์ สะสมทรัพย์ 20/10 (ตัวอย่าง)",
                dueDate = "2026-12-15",
                year = 5,
                instalment = 1,
                amount = 25_800.0,
            )

        val SEED_HISTORY =
            listOf(
                PaymentDto("PAY-S3", "7200056789", "2026-06-03", 1, 1, 4_500.0),
                PaymentDto("PAY-S2", "5100012345", "2025-12-12", 4, 1, 25_800.0),
                PaymentDto("PAY-S1", "5100012345", "2024-12-14", 3, 1, 25_800.0),
            )

        private fun tlv(tag: String, value: String) = tag + value.length.toString().padStart(2, '0') + value

        /** An EMVCo-style Thai Bill Payment string (tag 30) with a real CRC16 in tag 63; for the demo only. */
        fun billPaymentPayload(ref1: String, ref2: String, amount: Double): String {
            val merchant = tlv("00", BILL_PAYMENT_AID) + tlv("01", BILLER_ID) + tlv("02", ref1) + tlv("03", ref2)
            val body =
                tlv("00", "01") +
                    tlv("01", "12") +
                    tlv("30", merchant) +
                    tlv("53", "764") +
                    tlv("54", formatMoney(amount).replace(",", "")) +
                    tlv("58", "TH") +
                    "6304"
            return body + crc16(body).toString(16).uppercase().padStart(4, '0')
        }

        /** CRC-16/CCITT-FALSE (poly 0x1021, init 0xFFFF), as EMVCo QR requires. */
        fun crc16(text: String): Int {
            var crc = 0xFFFF
            for (byte in text.encodeToByteArray()) {
                crc = crc xor ((byte.toInt() and 0xFF) shl 8)
                repeat(8) { crc = if (crc and 0x8000 != 0) (crc shl 1) xor 0x1021 else crc shl 1 }
                crc = crc and 0xFFFF
            }
            return crc
        }
    }
}
