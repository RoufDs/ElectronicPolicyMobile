package org.tlife.electronicpolicy.feature.claim.presentation.detail

import org.tlife.electronicpolicy.core.common.format.formatMoney
import org.tlife.electronicpolicy.core.common.format.formatThaiDate
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.claim_payout_cheque
import org.tlife.electronicpolicy.core.resources.claim_payout_transfer
import org.tlife.electronicpolicy.core.resources.claim_row_account
import org.tlife.electronicpolicy.core.resources.claim_row_admit
import org.tlife.electronicpolicy.core.resources.claim_row_bank
import org.tlife.electronicpolicy.core.resources.claim_row_claimed
import org.tlife.electronicpolicy.core.resources.claim_row_hospital
import org.tlife.electronicpolicy.core.resources.claim_row_main_type
import org.tlife.electronicpolicy.core.resources.claim_row_paid
import org.tlife.electronicpolicy.core.resources.claim_row_pay_date
import org.tlife.electronicpolicy.core.resources.claim_row_payout
import org.tlife.electronicpolicy.core.resources.claim_row_policy
import org.tlife.electronicpolicy.core.resources.claim_row_received
import org.tlife.electronicpolicy.core.resources.claim_row_sub_type
import org.tlife.electronicpolicy.core.resources.claim_status_approved
import org.tlife.electronicpolicy.core.resources.claim_status_badge_more_docs
import org.tlife.electronicpolicy.core.resources.claim_status_in_progress
import org.tlife.electronicpolicy.core.resources.claim_status_paid
import org.tlife.electronicpolicy.core.resources.claim_status_received
import org.tlife.electronicpolicy.core.resources.claim_status_rejected
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimDetail
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimStatus
import org.tlife.electronicpolicy.feature.claim.domain.model.PayoutMethod
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.RowKind
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.SummaryRow

private const val NONE = "-"
private const val STEP_PAID = 3

internal fun ClaimDetail.toUi(): ClaimDetailUi =
    ClaimDetailUi(
        no = summary.no,
        status = summary.status,
        steps = steps(summary.status),
        requestedDocuments = requestedDocuments,
        rejectReason = rejectReason,
        rows = rows(),
    )

/**
 * Received -> in progress -> approved / rejected -> paid. A rejected claim has no payment step; "more documents
 * requested" is a flag on the first step (the claim is still waiting there).
 */
private fun steps(status: ClaimStatus): List<TimelineStep> {
    val reached =
        when (status) {
            ClaimStatus.Received, ClaimStatus.MoreDocuments -> 0
            ClaimStatus.InProgress -> 1
            ClaimStatus.Approved, ClaimStatus.Rejected -> 2
            ClaimStatus.Paid -> STEP_PAID
        }
    val rejected = status == ClaimStatus.Rejected
    return buildList {
        add(
            TimelineStep(
                Res.string.claim_status_received,
                reached >= 0,
                badge = Res.string.claim_status_badge_more_docs.takeIf { status == ClaimStatus.MoreDocuments },
            ),
        )
        add(TimelineStep(Res.string.claim_status_in_progress, reached >= 1))
        add(
            TimelineStep(
                if (rejected) Res.string.claim_status_rejected else Res.string.claim_status_approved,
                reached >= 2,
            ),
        )
        if (!rejected) add(TimelineStep(Res.string.claim_status_paid, reached >= STEP_PAID))
    }
}

private fun ClaimDetail.rows(): List<SummaryRow> =
    buildList {
        add(SummaryRow(Res.string.claim_row_policy, policyNumber))
        add(SummaryRow(Res.string.claim_row_admit, formatThaiDate(summary.admitDate)))
        add(SummaryRow(Res.string.claim_row_received, formatThaiDate(receivedDate)))
        add(SummaryRow(Res.string.claim_row_hospital, summary.hospital))
        add(SummaryRow(Res.string.claim_row_main_type, mainType))
        add(SummaryRow(Res.string.claim_row_sub_type, summary.subType))
        add(SummaryRow(Res.string.claim_row_claimed, formatMoney(summary.amount), RowKind.Money))
        val paid = summary.paid
        add(
            if (paid != null) {
                SummaryRow(Res.string.claim_row_paid, formatMoney(paid), RowKind.Money)
            } else {
                SummaryRow(Res.string.claim_row_paid, NONE)
            },
        )
        add(SummaryRow(Res.string.claim_row_pay_date, payDate?.let(::formatThaiDate) ?: NONE))
        add(
            when (payType) {
                PayoutMethod.Transfer -> {
                    SummaryRow(
                        Res.string.claim_row_payout,
                        kind = RowKind.Resource,
                        resource = Res.string.claim_payout_transfer,
                    )
                }

                PayoutMethod.Cheque -> {
                    SummaryRow(
                        Res.string.claim_row_payout,
                        kind = RowKind.Resource,
                        resource = Res.string.claim_payout_cheque,
                    )
                }

                null -> {
                    SummaryRow(Res.string.claim_row_payout, NONE)
                }
            },
        )
        if (payType == PayoutMethod.Transfer) {
            add(SummaryRow(Res.string.claim_row_bank, bank ?: NONE))
            add(SummaryRow(Res.string.claim_row_account, maskedAccount ?: NONE))
        }
    }
