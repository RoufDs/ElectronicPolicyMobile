package org.tlife.electronicpolicy.feature.claim.presentation.common

import org.jetbrains.compose.resources.StringResource
import org.tlife.electronicpolicy.core.designsystem.component.PillTone
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.claim_status_approved
import org.tlife.electronicpolicy.core.resources.claim_status_in_progress
import org.tlife.electronicpolicy.core.resources.claim_status_more_docs
import org.tlife.electronicpolicy.core.resources.claim_status_paid
import org.tlife.electronicpolicy.core.resources.claim_status_received
import org.tlife.electronicpolicy.core.resources.claim_status_rejected
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimStatus

internal fun ClaimStatus.labelRes(): StringResource =
    when (this) {
        ClaimStatus.Received -> Res.string.claim_status_received
        ClaimStatus.MoreDocuments -> Res.string.claim_status_more_docs
        ClaimStatus.InProgress -> Res.string.claim_status_in_progress
        ClaimStatus.Approved -> Res.string.claim_status_approved
        ClaimStatus.Rejected -> Res.string.claim_status_rejected
        ClaimStatus.Paid -> Res.string.claim_status_paid
    }

internal fun ClaimStatus.tone(): PillTone =
    when (this) {
        ClaimStatus.Paid, ClaimStatus.Approved -> PillTone.Success
        ClaimStatus.Rejected -> PillTone.Error
        ClaimStatus.MoreDocuments -> PillTone.Brand
        ClaimStatus.Received, ClaimStatus.InProgress -> PillTone.Neutral
    }
