package org.tlife.electronicpolicy.feature.claim

import org.tlife.electronicpolicy.feature.claim.domain.model.AttachmentSlot
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimAttachment
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimCatalog
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimForm
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimMainType
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimSubType
import org.tlife.electronicpolicy.feature.claim.domain.model.PayoutMethod
import org.tlife.electronicpolicy.feature.claim.domain.validation.ClaimField
import org.tlife.electronicpolicy.feature.claim.domain.validation.ClaimValidator
import org.tlife.electronicpolicy.feature.claim.domain.validation.FieldError
import org.tlife.electronicpolicy.feature.claim.domain.validation.STEP_CONSENT
import org.tlife.electronicpolicy.feature.claim.domain.validation.STEP_DOCUMENTS
import org.tlife.electronicpolicy.feature.claim.domain.validation.STEP_INFO
import org.tlife.electronicpolicy.feature.claim.domain.validation.STEP_PAYOUT
import org.tlife.electronicpolicy.feature.claim.domain.validation.STEP_SUMMARY
import org.tlife.electronicpolicy.feature.claim.domain.validation.stayDays
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ClaimDomainTest {
    private val today = "2026-12-14"
    private val catalog =
        ClaimCatalog(
            types =
                listOf(
                    ClaimMainType("อุบัติเหตุ", listOf(ClaimSubType("ค่ารักษา", 50_000.0), ClaimSubType("อื่น", null))),
                ),
            hospitals = listOf("รพ. ก"),
            banks = listOf("ธนาคาร ก"),
        )
    private val file = ClaimAttachment("f1", "a.jpg", "image/jpeg", 1_000)

    private val validInfo =
        ClaimForm(
            policyId = "P2",
            mainType = "อุบัติเหตุ",
            subType = "ค่ารักษา",
            cause = "ลื่นล้ม",
            hospital = "รพ. ก",
            admitDate = "2026-12-01",
            dischargeDate = "2026-12-03",
            amount = "1200.50",
        )

    private fun errors(step: Int, form: ClaimForm) = ClaimValidator.validate(step, form, catalog, today)

    @Test
    fun consentNeedsBoth() {
        assertEquals(setOf(ClaimField.Consent), errors(STEP_CONSENT, ClaimForm("P2", consentHealth = true)).keys)
        assertTrue(errors(STEP_CONSENT, ClaimForm("P2", consentHealth = true, consentHospital = true)).isEmpty())
    }

    @Test
    fun validInfoPasses() {
        assertTrue(errors(STEP_INFO, validInfo).isEmpty())
    }

    @Test
    fun emptyInfoReportsEveryField() {
        val keys = errors(STEP_INFO, ClaimForm("P2")).keys
        assertEquals(
            setOf(
                ClaimField.MainType,
                ClaimField.SubType,
                ClaimField.Cause,
                ClaimField.Hospital,
                ClaimField.AdmitDate,
                ClaimField.DischargeDate,
                ClaimField.Amount,
            ),
            keys,
        )
    }

    @Test
    fun datesCannotBeInTheFutureOrReversed() {
        assertEquals(
            FieldError.FutureDate,
            errors(STEP_INFO, validInfo.copy(admitDate = "2026-12-15"))[ClaimField.AdmitDate],
        )
        assertEquals(
            FieldError.FutureDate,
            errors(STEP_INFO, validInfo.copy(dischargeDate = "2027-01-01"))[ClaimField.DischargeDate],
        )
        assertEquals(
            FieldError.BeforeAdmit,
            errors(STEP_INFO, validInfo.copy(dischargeDate = "2026-11-30"))[ClaimField.DischargeDate],
        )
    }

    @Test
    fun amountIsBoundedByTheSubTypeCap() {
        assertEquals(
            FieldError.OverCap(50_000.0),
            errors(STEP_INFO, validInfo.copy(amount = "50000.01"))[ClaimField.Amount],
        )
        assertTrue(errors(STEP_INFO, validInfo.copy(amount = "50000")).isEmpty())
        // No cap ("by the policy terms"): any positive amount is accepted.
        assertTrue(errors(STEP_INFO, validInfo.copy(subType = "อื่น", amount = "999999")).isEmpty())
        assertEquals(FieldError.Required, errors(STEP_INFO, validInfo.copy(amount = "0"))[ClaimField.Amount])
    }

    @Test
    fun otherHospitalNeedsAName() {
        val other = validInfo.copy(hospital = "", otherHospital = true, otherHospitalName = "  ")
        assertEquals(FieldError.Required, errors(STEP_INFO, other)[ClaimField.Hospital])
        assertTrue(errors(STEP_INFO, other.copy(otherHospitalName = "คลินิก")).isEmpty())
    }

    @Test
    fun transferNeedsBankAccountAndBankBook() {
        val form = ClaimForm("P2", payout = PayoutMethod.Transfer, accountNumber = "123")
        assertEquals(
            setOf(ClaimField.Bank, ClaimField.AccountName, ClaimField.AccountNumber, ClaimField.BankBook),
            errors(STEP_PAYOUT, form).keys,
        )
        val ok =
            form.copy(
                bank = "ธนาคาร ก",
                accountName = "สมชาย",
                accountNumber = "1234567890",
                attachments = mapOf(AttachmentSlot.BankBook to listOf(file)),
            )
        assertTrue(errors(STEP_PAYOUT, ok).isEmpty())
        assertEquals(
            FieldError.AccountDigits,
            errors(STEP_PAYOUT, ok.copy(accountNumber = "1234567890123"))[ClaimField.AccountNumber],
        )
    }

    @Test
    fun chequeNeedsNoBankDetails() {
        assertTrue(errors(STEP_PAYOUT, ClaimForm("P2", payout = PayoutMethod.Cheque)).isEmpty())
    }

    @Test
    fun documentsNeedReceiptAndMedicalCertificate() {
        val receiptOnly = ClaimForm("P2", attachments = mapOf(AttachmentSlot.Receipt to listOf(file)))
        assertEquals(setOf(ClaimField.Documents), errors(STEP_DOCUMENTS, receiptOnly).keys)
        val both =
            receiptOnly.copy(
                attachments = receiptOnly.attachments + (AttachmentSlot.MedicalCert to listOf(file)),
            )
        assertTrue(errors(STEP_DOCUMENTS, both).isEmpty())
    }

    @Test
    fun summaryNeedsTheCertification() {
        assertEquals(setOf(ClaimField.Certify), errors(STEP_SUMMARY, ClaimForm("P2")).keys)
        assertTrue(errors(STEP_SUMMARY, ClaimForm("P2", certified = true)).isEmpty())
    }

    @Test
    fun firstInvalidStepFindsTheEarliest() {
        assertEquals(STEP_CONSENT, ClaimValidator.firstInvalidStep(ClaimForm("P2"), catalog, today))
        val consented = validInfo.copy(consentHealth = true, consentHospital = true)
        assertEquals(STEP_PAYOUT, ClaimValidator.firstInvalidStep(consented, catalog, today))
    }

    @Test
    fun stayDaysCountsAtLeastOne() {
        assertEquals(1, stayDays("2026-12-01", "2026-12-01"))
        assertEquals(2, stayDays("2026-12-01", "2026-12-03"))
        assertNull(stayDays("2026-12-03", "2026-12-01"))
        assertNull(stayDays("", "2026-12-01"))
    }

    @Test
    fun billOfFilesSkipsTheBankBookForCheques() {
        val form =
            ClaimForm(
                "P2",
                payout = PayoutMethod.Cheque,
                attachments = mapOf(AttachmentSlot.BankBook to listOf(file), AttachmentSlot.Receipt to listOf(file)),
            )
        assertEquals(listOf(AttachmentSlot.Receipt), form.filesToSend.map { it.first })
    }
}
