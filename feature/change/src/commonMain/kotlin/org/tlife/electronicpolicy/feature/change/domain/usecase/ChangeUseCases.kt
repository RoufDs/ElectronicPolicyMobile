package org.tlife.electronicpolicy.feature.change.domain.usecase

import kotlinx.coroutines.CoroutineDispatcher
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.common.usecase.UseCase
import org.tlife.electronicpolicy.core.media.AttachmentStore
import org.tlife.electronicpolicy.core.media.FilePicker
import org.tlife.electronicpolicy.core.media.PickSource
import org.tlife.electronicpolicy.feature.change.domain.model.AddressCatalog
import org.tlife.electronicpolicy.feature.change.domain.model.AddressForm
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeAttachment
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeRequest
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeablePolicy
import org.tlife.electronicpolicy.feature.change.domain.model.CurrentAddress
import org.tlife.electronicpolicy.feature.change.domain.repository.ChangeRepository
import org.tlife.electronicpolicy.feature.change.domain.validation.AddressValidator

internal class GetChangeablePoliciesUseCase(
    private val repository: ChangeRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, List<ChangeablePolicy>>(dispatcher) {
    override suspend fun execute(params: Unit) = repository.policies()
}

internal class GetAddressCatalogUseCase(
    private val repository: ChangeRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, AddressCatalog>(dispatcher) {
    override suspend fun execute(params: Unit) = repository.addressCatalog()
}

/** Param: the policy id, null = all policies. */
internal class GetCurrentAddressUseCase(
    private val repository: ChangeRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<String?, CurrentAddress>(dispatcher) {
    override suspend fun execute(params: String?) = repository.currentAddress(params)
}

/** Refuses a form the validator rejects, so an invalid request never reaches the network. */
internal class SubmitAddressChangeUseCase(
    private val repository: ChangeRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<AddressForm, ChangeRequest>(dispatcher) {
    override suspend fun execute(params: AddressForm): AppResult<ChangeRequest> {
        val errors = AddressValidator.validate(params)
        if (errors.isNotEmpty()) {
            return AppResult.Failure(AppError.Validation(errors.keys.associate { it.name to "invalid" }))
        }
        return repository.submitAddress(params)
    }
}

internal class GetChangeRequestsUseCase(
    private val repository: ChangeRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, List<ChangeRequest>>(dispatcher) {
    override suspend fun execute(params: Unit) = repository.requests()
}

internal class GetChangeRequestUseCase(
    private val repository: ChangeRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<String, ChangeRequest>(dispatcher) {
    override suspend fun execute(params: String) = repository.request(params)
}

/** Opens the camera / photo library / file picker; the file goes to the private store. Success(null) = cancelled. */
internal class PickAttachmentUseCase(
    private val picker: FilePicker,
    dispatcher: CoroutineDispatcher,
) : UseCase<PickSource, ChangeAttachment?>(dispatcher) {
    override suspend fun execute(params: PickSource): AppResult<ChangeAttachment?> =
        when (val result = picker.pick(params)) {
            is AppResult.Success -> {
                AppResult.Success(result.data?.let { ChangeAttachment(it.id, it.name, it.mimeType, it.sizeBytes) })
            }

            is AppResult.Failure -> {
                result
            }
        }
}

/** Removes a file the customer attached but does not want any more. */
internal class RemoveAttachmentUseCase(
    private val store: AttachmentStore,
    dispatcher: CoroutineDispatcher,
) : UseCase<String, Unit>(dispatcher) {
    override suspend fun execute(params: String): AppResult<Unit> {
        store.delete(params)
        return AppResult.Success(Unit)
    }
}
