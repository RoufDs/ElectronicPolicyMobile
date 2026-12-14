package org.tlife.electronicpolicy.feature.payment.data.repository

import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.common.result.map
import org.tlife.electronicpolicy.core.network.IdempotencyKeys
import org.tlife.electronicpolicy.core.network.newIdempotencyKey
import org.tlife.electronicpolicy.feature.payment.data.mapper.toDomain
import org.tlife.electronicpolicy.feature.payment.data.mapper.toDomainNewestFirst
import org.tlife.electronicpolicy.feature.payment.data.remote.PaymentApi
import org.tlife.electronicpolicy.feature.payment.data.remote.dto.BillQrRequestDto
import org.tlife.electronicpolicy.feature.payment.data.remote.dto.MockScanRequestDto
import org.tlife.electronicpolicy.feature.payment.domain.model.BillQr
import org.tlife.electronicpolicy.feature.payment.domain.model.DueBill
import org.tlife.electronicpolicy.feature.payment.domain.model.PaidPayment
import org.tlife.electronicpolicy.feature.payment.domain.repository.PaymentRepository

/**
 * Nothing is cached: due bills and history change whenever a payment is made. The only state is the pending
 * Idempotency-Key of an unanswered bill-QR request (in memory, no personal data beyond the policy number).
 */
internal class PaymentRepositoryImpl(
    private val api: PaymentApi,
    private val idempotencyKeys: IdempotencyKeys = IdempotencyKeys(),
) : PaymentRepository {
    override suspend fun dueBills(): AppResult<List<DueBill>> = api.due().map { dto -> dto.items.map { it.toDomain() } }

    // Key policy: a transient failure (no answer) keeps the key, so the user's explicit retry for the same policy
    // re-sends it and API Core can drop a duplicate; once the backend answered, the next attempt gets a new key.
    override suspend fun createBillQr(policyNo: String): AppResult<BillQr> =
        idempotencyKeys
            .submit("payment-bill-qr", policyNo) { key -> api.createBillQr(BillQrRequestDto(policyNo), key) }
            .map { it.toDomain() }

    override suspend fun simulateScan(policyNo: String): AppResult<Unit> =
        api.mockScan(MockScanRequestDto(policyNo), newIdempotencyKey())

    override suspend fun history(): AppResult<List<PaidPayment>> =
        api.history().map { it.items.toDomainNewestFirst() }
}
