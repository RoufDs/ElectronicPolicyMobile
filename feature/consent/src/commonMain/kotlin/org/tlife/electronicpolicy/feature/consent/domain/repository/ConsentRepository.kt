package org.tlife.electronicpolicy.feature.consent.domain.repository

import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.feature.consent.domain.model.ConsentDocument

interface ConsentRepository {
    /** Documents whose current version has not been accepted yet, in the order they must be accepted. */
    suspend fun getPendingDocuments(): AppResult<List<ConsentDocument>>

    suspend fun accept(document: ConsentDocument): AppResult<Unit>

    /** The optional marketing checkbox; never blocks registration. */
    suspend fun saveMarketingOptIn(optIn: Boolean): AppResult<Unit>
}
