package org.tlife.electronicpolicy.feature.payment.domain.repository

import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.feature.payment.domain.model.BillQr
import org.tlife.electronicpolicy.feature.payment.domain.model.DueBill
import org.tlife.electronicpolicy.feature.payment.domain.model.PaidPayment

internal interface PaymentRepository {
    suspend fun dueBills(): AppResult<List<DueBill>>

    /**
     * Creates the QR of [policyNo]'s due bill. Never retried automatically: the caller repeats it on an explicit
     * user action, and the repository re-sends the same Idempotency-Key when the previous attempt for the same
     * policy ended without an answer from the backend.
     */
    suspend fun createBillQr(policyNo: String): AppResult<BillQr>

    /** Mock backend only: marks the bill as paid, as if the customer had scanned the QR in a banking app. */
    suspend fun simulateScan(policyNo: String): AppResult<Unit>

    /** Paid premiums, newest first. */
    suspend fun history(): AppResult<List<PaidPayment>>
}
