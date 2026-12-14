package org.tlife.electronicpolicy.feature.payment

import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.database.UserDataCleaner
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.security.biometric.BiometricPreference
import org.tlife.electronicpolicy.core.security.token.AuthTokens
import org.tlife.electronicpolicy.core.testing.FakePinStore
import org.tlife.electronicpolicy.core.testing.FakeSecureStorage
import org.tlife.electronicpolicy.core.testing.FakeTokenStore
import org.tlife.electronicpolicy.feature.payment.domain.model.BillQr
import org.tlife.electronicpolicy.feature.payment.domain.model.DueBill
import org.tlife.electronicpolicy.feature.payment.domain.model.PaidPayment
import org.tlife.electronicpolicy.feature.payment.domain.repository.PaymentRepository
import kotlin.time.Duration.Companion.minutes

internal fun testSession() =
    SessionManager(
        FakeTokenStore(AuthTokens("a", "r", "C-1")),
        FakePinStore(),
        BiometricPreference(FakeSecureStorage()),
        UserDataCleaner {},
        kotlin.time.Clock.System,
        5.minutes,
    )

internal val BILL = DueBill("5100012345", "ทีไลฟ์ สะสมทรัพย์ 20/10 (ตัวอย่าง)", "2026-12-15", 5, 1, 25_800.0)
internal val QR = BillQr("PAYLOAD", "บริษัท", "5100012345", "26121501", 25_800.0, "2026-12-14")
internal val PAID = PaidPayment("PAY-1", "7200056789", "2026-06-03", 1, 1, 4_500.0)

/** A scripted repository: every call returns the configured result and is recorded. */
internal class FakePaymentRepository : PaymentRepository {
    var due: AppResult<List<DueBill>> = AppResult.Success(listOf(BILL))
    var qr: AppResult<BillQr> = AppResult.Success(QR)
    var scan: AppResult<Unit> = AppResult.Success(Unit)
    var history: AppResult<List<PaidPayment>> = AppResult.Success(listOf(PAID))
    var dueCalls = 0
    val qrCalls = mutableListOf<String>()
    val scanCalls = mutableListOf<String>()

    override suspend fun dueBills(): AppResult<List<DueBill>> = due.also { dueCalls++ }

    override suspend fun createBillQr(policyNo: String): AppResult<BillQr> = qr.also { qrCalls += policyNo }

    override suspend fun simulateScan(policyNo: String): AppResult<Unit> = scan.also { scanCalls += policyNo }

    override suspend fun history(): AppResult<List<PaidPayment>> = history
}

internal val NO_INTERNET = AppResult.Failure(AppError.NoInternet)
