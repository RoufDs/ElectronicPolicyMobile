package org.tlife.electronicpolicy.feature.claim.presentation.wizard

import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimForm
import org.tlife.electronicpolicy.feature.claim.domain.model.PayoutMethod
import org.tlife.electronicpolicy.feature.claim.domain.validation.ACCOUNT_MAX_DIGITS
import org.tlife.electronicpolicy.feature.claim.domain.validation.CAUSE_MAX_LENGTH
import org.tlife.electronicpolicy.feature.claim.domain.validation.ClaimField

private const val MAX_WHOLE_DIGITS = 9
private const val MAX_FRACTION_DIGITS = 2
private const val MAX_NAME_LENGTH = 100

/** One change the customer made to the form. Text is cleaned here, so the form never holds a bad character. */
internal sealed interface FormEdit {
    data class ConsentHealth(val on: Boolean) : FormEdit

    data class ConsentHospital(val on: Boolean) : FormEdit

    data class MainType(val name: String) : FormEdit

    data class SubType(val name: String) : FormEdit

    data class Cause(val text: String) : FormEdit

    data class Hospital(val name: String) : FormEdit

    /** "Other" picked from the hospital list: the name is typed in. */
    data object OtherHospital : FormEdit

    data class OtherHospitalName(val text: String) : FormEdit

    data class AdmitDate(val iso: String) : FormEdit

    data class DischargeDate(val iso: String) : FormEdit

    data class Amount(val text: String) : FormEdit

    data class Payout(val method: PayoutMethod) : FormEdit

    data class Bank(val name: String) : FormEdit

    data class AccountName(val text: String) : FormEdit

    data class AccountNumber(val text: String) : FormEdit

    data class Certified(val on: Boolean) : FormEdit
}

@Suppress("CyclomaticComplexMethod") // one branch per kind of edit
internal fun ClaimForm.edit(edit: FormEdit): ClaimForm =
    when (edit) {
        is FormEdit.ConsentHealth -> copy(consentHealth = edit.on)
        is FormEdit.ConsentHospital -> copy(consentHospital = edit.on)
        is FormEdit.MainType -> if (edit.name == mainType) this else copy(mainType = edit.name, subType = "")
        is FormEdit.SubType -> copy(subType = edit.name)
        is FormEdit.Cause -> copy(cause = edit.text.take(CAUSE_MAX_LENGTH))
        is FormEdit.Hospital -> copy(hospital = edit.name, otherHospital = false)
        FormEdit.OtherHospital -> copy(hospital = "", otherHospital = true)
        is FormEdit.OtherHospitalName -> copy(otherHospitalName = edit.text.take(MAX_NAME_LENGTH))
        is FormEdit.AdmitDate -> copy(admitDate = edit.iso)
        is FormEdit.DischargeDate -> copy(dischargeDate = edit.iso)
        is FormEdit.Amount -> copy(amount = sanitizeAmount(edit.text))
        is FormEdit.Payout -> copy(payout = edit.method)
        is FormEdit.Bank -> copy(bank = edit.name)
        is FormEdit.AccountName -> copy(accountName = edit.text.take(MAX_NAME_LENGTH))
        is FormEdit.AccountNumber -> copy(accountNumber = edit.text.filter(Char::isDigit).take(ACCOUNT_MAX_DIGITS))
        is FormEdit.Certified -> copy(certified = edit.on)
    }

/** The fields whose error message no longer applies once [this] edit was made. */
internal fun FormEdit.clears(): Set<ClaimField> =
    when (this) {
        is FormEdit.ConsentHealth, is FormEdit.ConsentHospital -> {
            setOf(ClaimField.Consent)
        }

        is FormEdit.MainType -> {
            setOf(ClaimField.MainType, ClaimField.SubType, ClaimField.Amount)
        }

        is FormEdit.SubType -> {
            setOf(ClaimField.SubType, ClaimField.Amount)
        }

        is FormEdit.Cause -> {
            setOf(ClaimField.Cause)
        }

        is FormEdit.Hospital, FormEdit.OtherHospital, is FormEdit.OtherHospitalName -> {
            setOf(ClaimField.Hospital)
        }

        is FormEdit.AdmitDate -> {
            setOf(ClaimField.AdmitDate, ClaimField.DischargeDate)
        }

        is FormEdit.DischargeDate -> {
            setOf(ClaimField.DischargeDate)
        }

        is FormEdit.Amount -> {
            setOf(ClaimField.Amount)
        }

        is FormEdit.Payout -> {
            setOf(
                ClaimField.Bank,
                ClaimField.AccountName,
                ClaimField.AccountNumber,
                ClaimField.BankBook,
            )
        }

        is FormEdit.Bank -> {
            setOf(ClaimField.Bank)
        }

        is FormEdit.AccountName -> {
            setOf(ClaimField.AccountName)
        }

        is FormEdit.AccountNumber -> {
            setOf(ClaimField.AccountNumber)
        }

        is FormEdit.Certified -> {
            setOf(ClaimField.Certify)
        }
    }

/** Digits and one decimal point, at most 2 decimals: what a baht amount from a receipt looks like. */
internal fun sanitizeAmount(text: String): String {
    val filtered = text.filter { it.isDigit() || it == '.' }
    val dot = filtered.indexOf('.')
    if (dot < 0) return filtered.take(MAX_WHOLE_DIGITS)
    val whole = filtered.substring(0, dot).take(MAX_WHOLE_DIGITS)
    val fraction = filtered.substring(dot + 1).filter(Char::isDigit).take(MAX_FRACTION_DIGITS)
    return "$whole.$fraction"
}
