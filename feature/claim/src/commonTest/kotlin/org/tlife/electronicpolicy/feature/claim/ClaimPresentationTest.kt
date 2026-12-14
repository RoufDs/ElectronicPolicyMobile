package org.tlife.electronicpolicy.feature.claim

import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.otp_error_invalid
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimForm
import org.tlife.electronicpolicy.feature.claim.domain.model.PayoutMethod
import org.tlife.electronicpolicy.feature.claim.domain.validation.ClaimField
import org.tlife.electronicpolicy.feature.claim.domain.validation.FieldError
import org.tlife.electronicpolicy.feature.claim.presentation.common.formatFileSize
import org.tlife.electronicpolicy.feature.claim.presentation.common.maskAccountNumber
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.ClaimDisplay
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.ClaimWizardMsg
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.ClaimWizardReducer
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.ClaimWizardStore
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.FormEdit
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.OtpState
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.clears
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.edit
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.sanitizeAmount
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.tlife.electronicpolicy.core.resources.ErrorUi as Ui

class ClaimPresentationTest {
    private fun reduce(
        state: ClaimWizardStore.State,
        msg: ClaimWizardMsg,
    ) = with(ClaimWizardReducer) { state.reduce(msg) }

    @Test
    fun accountsAreMaskedToTheLastFourDigits() {
        assertEquals("xxxxxx7890", maskAccountNumber("123-456-7890"))
        assertEquals("xxx", maskAccountNumber("123"))
    }

    @Test
    fun fileSizesAreShortAndLanguageNeutral() {
        assertEquals("1 KB", formatFileSize(1))
        assertEquals("850 KB", formatFileSize(850 * 1024L))
        assertEquals("1.4 MB", formatFileSize(1_500_000))
    }

    @Test
    fun amountKeepsDigitsAndTwoDecimals() {
        assertEquals("1200.50", sanitizeAmount("1,200.509"))
        assertEquals("12", sanitizeAmount("1a2"))
        // A second dot is dropped, its digits stay: 1.55.
        assertEquals("1.55", sanitizeAmount("1.5.5"))
    }

    @Test
    fun changingTheMainTypeClearsTheSubType() {
        val form = ClaimForm("P2", mainType = "A", subType = "x")
        assertEquals("", form.edit(FormEdit.MainType("B")).subType)
        assertEquals("x", form.edit(FormEdit.MainType("A")).subType)
    }

    @Test
    fun accountNumberKeepsDigitsOnly() {
        // Digits only, at most 12.
        assertEquals("123456789099", ClaimForm("P2").edit(FormEdit.AccountNumber("12-3456 7890 999")).accountNumber)
    }

    @Test
    fun otherHospitalReplacesTheListChoice() {
        val form = ClaimForm("P2", hospital = "รพ. ก").edit(FormEdit.OtherHospital)
        assertTrue(form.otherHospital)
        assertEquals("", form.hospital)
        assertEquals("รพ. ข", form.edit(FormEdit.Hospital("รพ. ข")).hospital)
        assertEquals(false, form.edit(FormEdit.Hospital("รพ. ข")).otherHospital)
    }

    @Test
    fun payoutEditClearsTheBankErrors() {
        assertTrue(ClaimField.Bank in FormEdit.Payout(PayoutMethod.Cheque).clears())
    }

    @Test
    fun editingAFieldClearsOnlyItsError() {
        val state =
            ClaimWizardStore.State(
                errors = mapOf(ClaimField.Cause to FieldError.Required, ClaimField.Amount to FieldError.Required),
            )
        val next = reduce(state, ClaimWizardMsg.Form(ClaimForm("P2"), ClaimDisplay(), setOf(ClaimField.Cause)))
        assertEquals(setOf(ClaimField.Amount), next.errors.keys)
    }

    @Test
    fun movingToAnotherStepDropsTheErrors() {
        val state = ClaimWizardStore.State(errors = mapOf(ClaimField.Cause to FieldError.Required))
        val next = reduce(state, ClaimWizardMsg.Step(3))
        assertEquals(3, next.step)
        assertTrue(next.errors.isEmpty())
    }

    @Test
    fun otpSheetStates() {
        var state = reduce(ClaimWizardStore.State(), ClaimWizardMsg.OtpOpened(OtpState("REF1", resendIn = 30)))
        state = reduce(state, ClaimWizardMsg.OtpCode("123456"))
        state = reduce(state, ClaimWizardMsg.OtpTick(29))
        assertEquals(29, state.otp?.resendIn)
        state = reduce(state, ClaimWizardMsg.OtpSubmitting(true))
        assertEquals(true, state.otp?.submitting)
        state = reduce(state, ClaimWizardMsg.OtpFailed(Ui(Res.string.otp_error_invalid)))
        assertEquals(false, state.otp?.submitting)
        assertEquals(Res.string.otp_error_invalid, state.otp?.error?.message)
        // Typing again clears the error.
        state = reduce(state, ClaimWizardMsg.OtpCode("12345"))
        assertNull(state.otp?.error)
        assertNull(reduce(state, ClaimWizardMsg.OtpClosed).otp)
    }
}
