package org.tlife.electronicpolicy.feature.consent

import kotlinx.coroutines.test.runTest
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.feature.consent.data.local.ConsentAcceptanceEntity
import org.tlife.electronicpolicy.feature.consent.data.local.ConsentLocalDataSource
import org.tlife.electronicpolicy.feature.consent.data.repository.ConsentRepositoryImpl
import org.tlife.electronicpolicy.feature.consent.domain.model.ConsentDocument
import org.tlife.electronicpolicy.feature.consent.domain.model.ConsentDocumentId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Clock
import kotlin.time.Instant

class ConsentRepositoryTest {
    private class FakeLocal : ConsentLocalDataSource {
        val rows = mutableListOf<ConsentAcceptanceEntity>()
        var fail = false

        override suspend fun acceptances(): List<ConsentAcceptanceEntity> {
            if (fail) error("db locked")
            return rows
        }

        var marketing: Boolean? = null

        override suspend fun saveMarketingOptIn(optIn: Boolean) {
            marketing = optIn
        }

        override suspend fun save(acceptance: ConsentAcceptanceEntity) {
            rows.removeAll { it.docId == acceptance.docId }
            rows += acceptance
        }
    }

    private val clock =
        object : Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(1_700_000_000_000)
        }
    private val local = FakeLocal()
    private val repository = ConsentRepositoryImpl(local, clock)

    @Test
    fun everythingPendingOnFirstLaunch() =
        runTest {
            val pending = (repository.getPendingDocuments() as AppResult.Success).data
            assertEquals(listOf(ConsentDocumentId.TermsAndPrivacy), pending.map { it.id })
            assertEquals("1.2", pending.single().version)
        }

    @Test
    fun acceptedCurrentVersionIsNotPending() =
        runTest {
            repository.accept(ConsentDocument(ConsentDocumentId.TermsAndPrivacy, "1.2"))
            val pending = (repository.getPendingDocuments() as AppResult.Success).data
            assertEquals(emptyList(), pending)
            assertEquals(1_700_000_000_000, local.rows.single().acceptedAtMillis)
        }

    @Test
    fun olderAcceptedVersionIsPendingAgain() =
        runTest {
            local.rows += ConsentAcceptanceEntity("terms_privacy", "1.1", 0)
            val pending = (repository.getPendingDocuments() as AppResult.Success).data
            assertEquals(ConsentDocumentId.TermsAndPrivacy, pending.first().id)
        }

    @Test
    fun storageFailureIsLocalError() =
        runTest {
            local.fail = true
            val failure = assertIs<AppResult.Failure>(repository.getPendingDocuments())
            assertIs<AppError.Local>(failure.error)
        }
}
