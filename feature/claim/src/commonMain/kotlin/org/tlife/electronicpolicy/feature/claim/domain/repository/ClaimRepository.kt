package org.tlife.electronicpolicy.feature.claim.domain.repository

import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimAttachment
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimCatalog
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimDetail
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimDraft
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimForm
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimPage
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimReceipt
import org.tlife.electronicpolicy.feature.claim.domain.model.ClaimablePolicy
import org.tlife.electronicpolicy.feature.claim.domain.model.OtpChallenge

/** Online claims of the signed-in customer. */
internal interface ClaimRepository {
    suspend fun eligiblePolicies(): AppResult<List<ClaimablePolicy>>

    suspend fun catalog(): AppResult<ClaimCatalog>

    /** The saved draft, or null when there is none or it is older than 30 days (then it is deleted). */
    suspend fun draft(): AppResult<ClaimDraft?>

    suspend fun saveDraft(form: ClaimForm): AppResult<Unit>

    suspend fun deleteDraft(): AppResult<Unit>

    suspend fun requestOtp(): AppResult<OtpChallenge>

    /**
     * Confirms [otp], uploads every file, then sends the claim; all or nothing (UnitOfWork). On success the
     * draft and its files are removed.
     */
    suspend fun submit(form: ClaimForm, otp: String, challenge: OtpChallenge): AppResult<ClaimReceipt>

    suspend fun history(page: Int): AppResult<ClaimPage>

    suspend fun detail(claimNo: String): AppResult<ClaimDetail>

    /** Uploads [files] and adds them to a claim the company asked more documents for. */
    suspend fun sendMoreDocuments(claimNo: String, files: List<ClaimAttachment>): AppResult<Unit>
}
