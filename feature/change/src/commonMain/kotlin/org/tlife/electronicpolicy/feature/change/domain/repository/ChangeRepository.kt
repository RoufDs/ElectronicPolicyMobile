package org.tlife.electronicpolicy.feature.change.domain.repository

import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.feature.change.domain.model.AddressCatalog
import org.tlife.electronicpolicy.feature.change.domain.model.AddressForm
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeRequest
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeablePolicy
import org.tlife.electronicpolicy.feature.change.domain.model.CurrentAddress

/** Change-of-personal-data requests of the signed-in customer. */
internal interface ChangeRepository {
    suspend fun policies(): AppResult<List<ChangeablePolicy>>

    suspend fun addressCatalog(): AppResult<AddressCatalog>

    /** The addresses on file; [policyId] null = the customer level ("all policies"). */
    suspend fun currentAddress(policyId: String?): AppResult<CurrentAddress>

    /** Uploads the documents then sends the request; all or nothing (UnitOfWork). Uploaded files leave the store. */
    suspend fun submitAddress(form: AddressForm): AppResult<ChangeRequest>

    /** Newest first. */
    suspend fun requests(): AppResult<List<ChangeRequest>>

    suspend fun request(refNo: String): AppResult<ChangeRequest>
}
