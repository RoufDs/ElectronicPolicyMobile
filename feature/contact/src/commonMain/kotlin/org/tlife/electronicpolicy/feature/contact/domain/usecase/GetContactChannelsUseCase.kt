package org.tlife.electronicpolicy.feature.contact.domain.usecase

import kotlinx.coroutines.CoroutineDispatcher
import org.tlife.electronicpolicy.core.common.usecase.UseCase
import org.tlife.electronicpolicy.feature.contact.domain.model.ContactChannels
import org.tlife.electronicpolicy.feature.contact.domain.repository.ContactRepository

internal class GetContactChannelsUseCase(
    private val repository: ContactRepository,
    dispatcher: CoroutineDispatcher,
) : UseCase<Unit, ContactChannels>(dispatcher) {
    override suspend fun execute(params: Unit) = repository.channels()
}
