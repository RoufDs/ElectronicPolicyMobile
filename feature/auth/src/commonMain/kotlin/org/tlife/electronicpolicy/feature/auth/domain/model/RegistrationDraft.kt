package org.tlife.electronicpolicy.feature.auth.domain.model

import kotlin.concurrent.Volatile

/**
 * What registration already knows that later steps need (today: the date of birth, so the PIN cannot be it).
 * Memory only: never persisted, never logged, cleared once the PIN is saved.
 */
class RegistrationDraft {
    @Volatile
    var birthDate: BirthDate? = null

    fun clear() {
        birthDate = null
    }
}
