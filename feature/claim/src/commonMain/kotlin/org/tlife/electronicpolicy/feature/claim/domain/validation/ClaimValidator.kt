package org.tlife.electronicpolicy.feature.claim.domain.validation

import org.tlife.electronicpolicy.core.common.format.isoToEpochDay
import org.tlife.electronicpolicy.feature.claim.domain.model.AttachmentSlot
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimCatalog
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimForm
import org.tlife.electronicpolicy.feature.claim.domain.model.PayoutMethod

internal const val CLAIM_STEPS = 5
internal const val STEP_CONSENT = 1
internal const val STEP_INFO = 2
internal const val STEP_PAYOUT = 3
internal const val STEP_DOCUMENTS = 4
internal const val STEP_SUMMARY = 5

internal const val CAUSE_MAX_LENGTH = 200
internal const val ACCOUNT_MIN_DIGITS = 10
internal const val ACCOUNT_MAX_DIGITS = 12

/** The inputs a step can reject. */
internal enum class ClaimField {
    Consent,
    MainType,
    SubType,
    Cause,
    Hospital,
    AdmitDate,
    DischargeDate,
    Amount,
    Bank,
    AccountName,
    AccountNumber,
    BankBook,
    Documents,
    Certify,
}

internal sealed interface FieldError {
    data object Required : FieldError

    data object FutureDate : FieldError

    data object BeforeAdmit : FieldError

    data class OverCap(val cap: Double) : FieldError

    data object AccountDigits : FieldError
}

/** The rules of the demo's `claimErrors`, one step at a time. Pure: [today] is an ISO date (Thailand time). */
internal object ClaimValidator {
    fun validate(step: Int, form: ClaimForm, catalog: ClaimCatalog, today: String): Map<ClaimField, FieldError> =
        when (step) {
            STEP_CONSENT -> consent(form)
            STEP_INFO -> info(form, catalog, today)
            STEP_PAYOUT -> payout(form)
            STEP_DOCUMENTS -> documents(form)
            STEP_SUMMARY -> if (form.certified) emptyMap() else mapOf(ClaimField.Certify to FieldError.Required)
            else -> emptyMap()
        }

    /** The first step that fails (used by the summary to refuse a form edited into an invalid state). */
    fun firstInvalidStep(form: ClaimForm, catalog: ClaimCatalog, today: String): Int? =
        (STEP_CONSENT..STEP_SUMMARY).firstOrNull { validate(it, form, catalog, today).isNotEmpty() }

    private fun consent(form: ClaimForm) =
        if (form.consentHealth && form.consentHospital) emptyMap() else mapOf(ClaimField.Consent to FieldError.Required)

    private fun info(form: ClaimForm, catalog: ClaimCatalog, today: String): Map<ClaimField, FieldError> =
        buildMap {
            if (form.mainType.isBlank()) put(ClaimField.MainType, FieldError.Required)
            if (form.subType.isBlank()) put(ClaimField.SubType, FieldError.Required)
            if (form.cause.isBlank()) put(ClaimField.Cause, FieldError.Required)
            if (form.hospitalName.isBlank()) put(ClaimField.Hospital, FieldError.Required)
            dateErrors(form, today).forEach { (field, error) -> put(field, error) }
            val amount = form.amountValue
            val cap = catalog.capOf(form.mainType, form.subType)
            when {
                amount == null || amount <= 0.0 -> put(ClaimField.Amount, FieldError.Required)
                cap != null && amount > cap -> put(ClaimField.Amount, FieldError.OverCap(cap))
            }
        }

    private fun dateErrors(form: ClaimForm, today: String): Map<ClaimField, FieldError> =
        buildMap {
            val admit = form.admitDate
            val discharge = form.dischargeDate
            when {
                isoToEpochDay(admit) == null -> put(ClaimField.AdmitDate, FieldError.Required)
                admit > today -> put(ClaimField.AdmitDate, FieldError.FutureDate)
            }
            when {
                isoToEpochDay(discharge) == null -> put(ClaimField.DischargeDate, FieldError.Required)

                discharge > today -> put(ClaimField.DischargeDate, FieldError.FutureDate)

                isoToEpochDay(
                    admit,
                ) != null && discharge < admit -> put(ClaimField.DischargeDate, FieldError.BeforeAdmit)
            }
        }

    private fun payout(form: ClaimForm): Map<ClaimField, FieldError> {
        if (form.payout == PayoutMethod.Cheque) return emptyMap()
        return buildMap {
            if (form.bank.isBlank()) put(ClaimField.Bank, FieldError.Required)
            if (form.accountName.isBlank()) put(ClaimField.AccountName, FieldError.Required)
            val digits = form.accountNumber
            if (digits.length !in ACCOUNT_MIN_DIGITS..ACCOUNT_MAX_DIGITS || !digits.all(Char::isDigit)) {
                put(ClaimField.AccountNumber, FieldError.AccountDigits)
            }
            if (form.files(AttachmentSlot.BankBook).isEmpty()) put(ClaimField.BankBook, FieldError.Required)
        }
    }

    private fun documents(form: ClaimForm) =
        if (form.files(AttachmentSlot.Receipt).isEmpty() || form.files(AttachmentSlot.MedicalCert).isEmpty()) {
            mapOf(ClaimField.Documents to FieldError.Required)
        } else {
            emptyMap()
        }
}
