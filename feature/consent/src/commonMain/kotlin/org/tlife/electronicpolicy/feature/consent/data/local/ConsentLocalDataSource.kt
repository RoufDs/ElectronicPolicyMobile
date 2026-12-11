package org.tlife.electronicpolicy.feature.consent.data.local

import org.tlife.electronicpolicy.core.database.DatabaseProvider
import org.tlife.electronicpolicy.core.security.storage.SecureStorage

internal data class ConsentAcceptanceEntity(val docId: String, val version: String, val acceptedAtMillis: Long)

internal interface ConsentLocalDataSource {
    suspend fun acceptances(): List<ConsentAcceptanceEntity>

    suspend fun save(acceptance: ConsentAcceptanceEntity)

    suspend fun saveMarketingOptIn(optIn: Boolean)
}

/** Acceptances live in the encrypted SQLDelight database (core:database owns the schema). */
internal class SqlConsentLocalDataSource(
    private val db: DatabaseProvider,
    private val storage: SecureStorage,
) : ConsentLocalDataSource {
    override suspend fun acceptances(): List<ConsentAcceptanceEntity> =
        db
            .database()
            .consentQueries
            .selectAll { docId, version, acceptedAt ->
                ConsentAcceptanceEntity(docId, version, acceptedAt)
            }.executeAsList()

    override suspend fun save(acceptance: ConsentAcceptanceEntity) {
        db.database().consentQueries.upsert(
            doc_id = acceptance.docId,
            version = acceptance.version,
            accepted_at = acceptance.acceptedAtMillis,
        )
    }

    /** Optional marketing consent. TODO: send to the API once it has a field for it. */
    override suspend fun saveMarketingOptIn(optIn: Boolean) {
        storage.put(MARKETING_KEY, optIn.toString())
    }

    private companion object {
        const val MARKETING_KEY = "consent.marketing_opt_in"
    }
}

/**
 * Current editions of the documents, bundled with the app until a T&C API exists
 * (open question in the architecture doc).
 */
internal object BundledConsentCatalog {
    val documents: List<Pair<String, String>> =
        listOf(
            "terms_privacy" to "1.2",
        )
}
