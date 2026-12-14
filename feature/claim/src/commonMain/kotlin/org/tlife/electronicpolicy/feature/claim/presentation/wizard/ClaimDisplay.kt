package org.tlife.electronicpolicy.feature.claim.presentation.wizard

import org.jetbrains.compose.resources.StringResource
import org.tlife.electronicpolicy.core.common.format.formatMoney
import org.tlife.electronicpolicy.core.common.format.formatMoneyWhole
import org.tlife.electronicpolicy.core.common.format.formatThaiDate
import org.tlife.electronicpolicy.core.designsystem.component.AttachmentFileUi
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.claim_payout_cheque
import org.tlife.electronicpolicy.core.resources.claim_payout_transfer
import org.tlife.electronicpolicy.core.resources.claim_row_account
import org.tlife.electronicpolicy.core.resources.claim_row_account_name
import org.tlife.electronicpolicy.core.resources.claim_row_admit
import org.tlife.electronicpolicy.core.resources.claim_row_amount
import org.tlife.electronicpolicy.core.resources.claim_row_bank
import org.tlife.electronicpolicy.core.resources.claim_row_cause
import org.tlife.electronicpolicy.core.resources.claim_row_discharge
import org.tlife.electronicpolicy.core.resources.claim_row_hospital
import org.tlife.electronicpolicy.core.resources.claim_row_medical_cert
import org.tlife.electronicpolicy.core.resources.claim_row_other_docs
import org.tlife.electronicpolicy.core.resources.claim_row_payout
import org.tlife.electronicpolicy.core.resources.claim_row_policy
import org.tlife.electronicpolicy.core.resources.claim_row_receipt
import org.tlife.electronicpolicy.core.resources.claim_row_stay
import org.tlife.electronicpolicy.core.resources.claim_row_type
import org.tlife.electronicpolicy.core.resources.claim_section_docs
import org.tlife.electronicpolicy.core.resources.claim_section_info
import org.tlife.electronicpolicy.core.resources.claim_section_payout
import org.tlife.electronicpolicy.feature.claim.domain.model.AttachmentSlot
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimCatalog
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimForm
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimablePolicy
import org.tlife.electronicpolicy.feature.claim.domain.model.PayoutMethod
import org.tlife.electronicpolicy.feature.claim.domain.validation.STEP_DOCUMENTS
import org.tlife.electronicpolicy.feature.claim.domain.validation.STEP_INFO
import org.tlife.electronicpolicy.feature.claim.domain.validation.STEP_PAYOUT
import org.tlife.electronicpolicy.feature.claim.domain.validation.stayDays
import org.tlife.electronicpolicy.feature.claim.presentation.common.formatFileSize
import org.tlife.electronicpolicy.feature.claim.presentation.common.maskAccountNumber

internal enum class RowKind { Text, Money, Days, Files, Resource }

/** One line of the review step. Dates and money are already formatted; [count] feeds the "n days / n files" strings. */
internal data class SummaryRow(
    val label: StringResource,
    val text: String = "",
    val kind: RowKind = RowKind.Text,
    val count: Int = 0,
    val resource: StringResource? = null,
)

/** A block of the review step; [step] is where "edit" leads. */
internal data class SummarySection(val title: StringResource, val step: Int, val rows: List<SummaryRow>)

/** What the wizard shows that is derived from the form: formatted dates, limits, file lines, the review. */
internal data class ClaimDisplay(
    val policyNumber: String = "",
    val insuredName: String = "",
    val stayDays: Int? = null,
    /** Limit of the chosen sub type in whole baht; null = "by the policy terms" (or nothing chosen yet). */
    val capText: String? = null,
    val admitText: String = "",
    val dischargeText: String = "",
    val files: Map<AttachmentSlot, List<AttachmentFileUi>> = emptyMap(),
    val summary: List<SummarySection> = emptyList(),
)

internal fun buildDisplay(form: ClaimForm, catalog: ClaimCatalog?, policy: ClaimablePolicy?): ClaimDisplay =
    ClaimDisplay(
        policyNumber = policy?.numberText.orEmpty(),
        insuredName = policy?.insuredName.orEmpty(),
        stayDays = stayDays(form.admitDate, form.dischargeDate),
        capText = catalog?.capOf(form.mainType, form.subType)?.let(::formatMoneyWhole),
        admitText =
            form.admitDate
                .takeIf { it.isNotEmpty() }
                ?.let(::formatThaiDate)
                .orEmpty(),
        dischargeText =
            form.dischargeDate
                .takeIf { it.isNotEmpty() }
                ?.let(::formatThaiDate)
                .orEmpty(),
        files =
            form.attachments.mapValues { (_, list) ->
                list.map { AttachmentFileUi(it.id, it.name, formatFileSize(it.sizeBytes)) }
            },
        summary = summary(form, policy),
    )

private fun summary(form: ClaimForm, policy: ClaimablePolicy?): List<SummarySection> {
    val info =
        buildList {
            add(SummaryRow(Res.string.claim_row_policy, policy?.numberText.orEmpty()))
            add(SummaryRow(Res.string.claim_row_type, "${form.mainType} / ${form.subType}"))
            add(SummaryRow(Res.string.claim_row_cause, form.cause.trim()))
            add(SummaryRow(Res.string.claim_row_hospital, form.hospitalName))
            add(SummaryRow(Res.string.claim_row_admit, formatDateOrEmpty(form.admitDate)))
            add(SummaryRow(Res.string.claim_row_discharge, formatDateOrEmpty(form.dischargeDate)))
            stayDays(form.admitDate, form.dischargeDate)?.let {
                add(SummaryRow(Res.string.claim_row_stay, kind = RowKind.Days, count = it))
            }
            add(SummaryRow(Res.string.claim_row_amount, formatMoney(form.amountValue ?: 0.0), RowKind.Money))
        }
    val payout =
        buildList {
            val transfer = form.payout == PayoutMethod.Transfer
            add(
                SummaryRow(
                    Res.string.claim_row_payout,
                    kind = RowKind.Resource,
                    resource = if (transfer) Res.string.claim_payout_transfer else Res.string.claim_payout_cheque,
                ),
            )
            if (transfer) {
                add(SummaryRow(Res.string.claim_row_bank, form.bank))
                add(SummaryRow(Res.string.claim_row_account, maskAccountNumber(form.accountNumber)))
                add(SummaryRow(Res.string.claim_row_account_name, form.accountName.trim()))
            }
        }
    val documents =
        listOf(
            fileRow(Res.string.claim_row_receipt, form, AttachmentSlot.Receipt),
            fileRow(Res.string.claim_row_medical_cert, form, AttachmentSlot.MedicalCert),
            fileRow(Res.string.claim_row_other_docs, form, AttachmentSlot.Other),
        )
    return listOf(
        SummarySection(Res.string.claim_section_info, STEP_INFO, info),
        SummarySection(Res.string.claim_section_payout, STEP_PAYOUT, payout),
        SummarySection(Res.string.claim_section_docs, STEP_DOCUMENTS, documents),
    )
}

private fun fileRow(label: StringResource, form: ClaimForm, slot: AttachmentSlot) =
    SummaryRow(label, kind = RowKind.Files, count = form.files(slot).size)

private fun formatDateOrEmpty(iso: String) = if (iso.isEmpty()) "" else formatThaiDate(iso)
