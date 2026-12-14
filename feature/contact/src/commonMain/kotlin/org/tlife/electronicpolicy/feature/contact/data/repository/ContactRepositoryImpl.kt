package org.tlife.electronicpolicy.feature.contact.data.repository

import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.common.result.map
import org.tlife.electronicpolicy.feature.contact.data.mapper.toDomain
import org.tlife.electronicpolicy.feature.contact.data.remote.ContactApi
import org.tlife.electronicpolicy.feature.contact.domain.model.ContactChannels
import org.tlife.electronicpolicy.feature.contact.domain.repository.ContactRepository

/** Not cached: it is one small read of public data, and Back Office changes should show on the next visit. */
internal class ContactRepositoryImpl(private val api: ContactApi) : ContactRepository {
    override suspend fun channels(): AppResult<ContactChannels> = api.channels().map { it.toDomain() }
}
