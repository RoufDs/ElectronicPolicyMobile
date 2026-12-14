package org.tlife.electronicpolicy.feature.change

import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.feature.change.domain.model.AddressCatalog
import org.tlife.electronicpolicy.feature.change.domain.model.AddressForm
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeItem
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeRequest
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeStatus
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeablePolicy
import org.tlife.electronicpolicy.feature.change.domain.model.CurrentAddress
import org.tlife.electronicpolicy.feature.change.domain.model.District
import org.tlife.electronicpolicy.feature.change.domain.model.Province
import org.tlife.electronicpolicy.feature.change.domain.model.Subdistrict
import org.tlife.electronicpolicy.feature.change.domain.repository.ChangeRepository

/** In-memory [ChangeRepository]; set the `*Result` fields to make a call fail. */
internal class FakeChangeRepository : ChangeRepository {
    var policiesResult: AppResult<List<ChangeablePolicy>> =
        AppResult.Success(listOf(ChangeablePolicy("P1", "5100012345", "ทีไลฟ์ สะสมทรัพย์")))
    var catalogResult: AppResult<AddressCatalog> =
        AppResult.Success(
            AddressCatalog(
                listOf(
                    Province(
                        "กรุงเทพมหานคร",
                        listOf(District("เขตจตุจักร", listOf(Subdistrict("แขวงจตุจักร", "10900")))),
                    ),
                ),
            ),
        )
    var currentResult: AppResult<CurrentAddress> =
        AppResult.Success(
            CurrentAddress("5100012345 • OL", "ที่อยู่เดิม", "ที่อยู่เดิม"),
        )
    var requestsResult: AppResult<List<ChangeRequest>> = AppResult.Success(emptyList())
    var submitResult: AppResult<ChangeRequest>? = null
    val submitted = mutableListOf<AddressForm>()

    override suspend fun policies() = policiesResult

    override suspend fun addressCatalog() = catalogResult

    override suspend fun currentAddress(policyId: String?) = currentResult

    override suspend fun submitAddress(form: AddressForm): AppResult<ChangeRequest> {
        submitted += form
        return submitResult
            ?: AppResult.Success(
                ChangeRequest(
                    "EN6900120",
                    ChangeItem.AddressRegistered,
                    null,
                    "2026-12-14T10:00:00",
                    ChangeStatus.InProgress,
                ),
            )
    }

    override suspend fun requests() = requestsResult

    override suspend fun request(refNo: String): AppResult<ChangeRequest> =
        when (val result = requestsResult) {
            is AppResult.Success -> {
                result.data.firstOrNull { it.refNo == refNo }?.let { AppResult.Success(it) }
                    ?: AppResult.Failure(AppError.Local("not found"))
            }

            is AppResult.Failure -> {
                result
            }
        }
}
