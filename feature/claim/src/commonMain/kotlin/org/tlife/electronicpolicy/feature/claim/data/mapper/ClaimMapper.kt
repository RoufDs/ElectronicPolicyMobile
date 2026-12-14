@file:Suppress("TooManyFunctions") // one mapper per DTO

package org.tlife.electronicpolicy.feature.claim.data.mapper

import org.tlife.electronicpolicy.feature.claim.data.remote.dto.AttachmentRefDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.CatalogDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.ClaimDetailDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.ClaimListDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.ClaimReceiptDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.ClaimSummaryDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.EligiblePolicyDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.OtpChallengeDto
import org.tlife.electronicpolicy.feature.claim.data.remote.dto.SubmitClaimRequestDto
import org.tlife.electronicpolicy.feature.claim.domain.model.AttachmentSlot
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimCatalog
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimDetail
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimForm
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimMainType
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimPage
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimReceipt
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimStatus
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimSubType
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimSummary
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimablePolicy
import org.tlife.electronicpolicy.feature.claim.domain.model.OtpChallenge
import org.tlife.electronicpolicy.feature.claim.domain.model.PayoutMethod

private const val ACCOUNT_VISIBLE_TAIL = 4

internal fun EligiblePolicyDto.toDomain() = ClaimablePolicy(id, plan, typeName, number, certificate, insuredName)

internal fun CatalogDto.toDomain() =
    ClaimCatalog(
        types = types.map { main -> ClaimMainType(main.name, main.subTypes.map { ClaimSubType(it.name, it.cap) }) },
        hospitals = hospitals,
        banks = banks,
    )

internal fun OtpChallengeDto.toDomain() = OtpChallenge(reference, resendAfterSec)

// An unknown status from a newer backend reads as "received" instead of breaking the list.
internal fun String.toClaimStatus(): ClaimStatus =
    when (uppercase()) {
        "MORE_DOCS" -> ClaimStatus.MoreDocuments
        "IN_PROGRESS" -> ClaimStatus.InProgress
        "APPROVED" -> ClaimStatus.Approved
        "REJECTED" -> ClaimStatus.Rejected
        "PAID" -> ClaimStatus.Paid
        else -> ClaimStatus.Received
    }

internal fun ClaimSummaryDto.toDomain() =
    ClaimSummary(no, status.toClaimStatus(), subType, admitDate, hospital, amount, paid)

internal fun ClaimListDto.toDomain() = ClaimPage(items.map { it.toDomain() }, nextPage)

internal fun ClaimDetailDto.toDomain() =
    ClaimDetail(
        summary = summary.toDomain(),
        policyNumber = policyNumber,
        mainType = mainType,
        receivedDate = receivedDate,
        payDate = payDate,
        payType = payout?.toPayout(),
        bank = bank,
        maskedAccount = accountNumber?.let(::maskAccount),
        requestedDocuments = requestedDocuments,
        rejectReason = rejectReason,
    )

internal fun ClaimReceiptDto.toDomain() =
    ClaimReceipt(no, submittedAt, policyNumber, subType, amount, status.toClaimStatus(), email)

private fun String.toPayout(): PayoutMethod? =
    when (uppercase()) {
        "TRANSFER" -> PayoutMethod.Transfer
        "CHEQUE" -> PayoutMethod.Cheque
        else -> null
    }

/** The full account number must never be shown: keep only the last 4 digits (`xxxxxx7890`). */
internal fun maskAccount(account: String): String {
    val digits = account.filter(Char::isDigit)
    if (digits.length <= ACCOUNT_VISIBLE_TAIL) return "x".repeat(digits.length)
    return "x".repeat(digits.length - ACCOUNT_VISIBLE_TAIL) + digits.takeLast(ACCOUNT_VISIBLE_TAIL)
}

internal fun AttachmentSlot.wire(): String =
    when (this) {
        AttachmentSlot.BankBook -> "BANK_BOOK"
        AttachmentSlot.Receipt -> "RECEIPT"
        AttachmentSlot.MedicalCert -> "MEDICAL_CERT"
        AttachmentSlot.Other -> "OTHER"
    }

internal fun PayoutMethod.wire(): String = if (this == PayoutMethod.Transfer) "TRANSFER" else "CHEQUE"

internal fun ClaimForm.toRequest(otpToken: String, refs: List<AttachmentRefDto>): SubmitClaimRequestDto {
    val transfer = payout == PayoutMethod.Transfer
    return SubmitClaimRequestDto(
        otpToken = otpToken,
        policyId = policyId,
        mainType = mainType,
        subType = subType,
        cause = cause.trim(),
        hospital = hospitalName,
        admitDate = admitDate,
        dischargeDate = dischargeDate,
        amount = amountValue ?: 0.0,
        payout = payout.wire(),
        bank = bank.takeIf { transfer },
        accountName = accountName.trim().takeIf { transfer },
        accountNumber = accountNumber.takeIf { transfer },
        attachments = refs,
    )
}
