package org.tlife.electronicpolicy.feature.consent.data.repository

import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.feature.consent.data.local.BundledConsentCatalog
import org.tlife.electronicpolicy.feature.consent.data.local.ConsentAcceptanceEntity
import org.tlife.electronicpolicy.feature.consent.data.local.ConsentLocalDataSource
import org.tlife.electronicpolicy.feature.consent.data.mapper.ConsentCatalogMapper
import org.tlife.electronicpolicy.feature.consent.domain.model.ConsentDocument
import org.tlife.electronicpolicy.feature.consent.domain.repository.ConsentRepository
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock

internal class ConsentRepositoryImpl(
    private val local: ConsentLocalDataSource,
    private val clock: Clock,
    private val catalog: List<Pair<String, String>> = BundledConsentCatalog.documents,
) : ConsentRepository {
    override suspend fun getPendingDocuments(): AppResult<List<ConsentDocument>> =
        localCall {
            val accepted = local.acceptances().associate { it.docId to it.version }
            catalog.mapNotNull(ConsentCatalogMapper::map).filter { accepted[it.id.key] != it.version }
        }

    override suspend fun accept(document: ConsentDocument): AppResult<Unit> =
        localCall {
            local.save(ConsentAcceptanceEntity(document.id.key, document.version, clock.now().toEpochMilliseconds()))
        }

    override suspend fun saveMarketingOptIn(optIn: Boolean): AppResult<Unit> =
        localCall { local.saveMarketingOptIn(optIn) }

    @Suppress("TooGenericExceptionCaught") // database / keystore failures become AppError.Local
    private inline fun <T> localCall(block: () -> T): AppResult<T> =
        try {
            AppResult.Success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Failure(AppError.Local(e::class.simpleName ?: "consent storage"))
        }
}
