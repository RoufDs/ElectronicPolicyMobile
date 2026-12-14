package org.tlife.electronicpolicy.feature.contact.domain.repository

import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.feature.contact.domain.model.ContactChannels

internal interface ContactRepository {
    suspend fun channels(): AppResult<ContactChannels>
}
