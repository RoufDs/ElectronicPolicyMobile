package org.tlife.electronicpolicy.feature.consent.data.mapper

import org.tlife.electronicpolicy.core.common.mapper.Mapper
import org.tlife.electronicpolicy.feature.consent.domain.model.ConsentDocument
import org.tlife.electronicpolicy.feature.consent.domain.model.ConsentDocumentId

/** Catalog entry (key, version) -> domain; unknown keys are dropped. */
internal object ConsentCatalogMapper : Mapper<Pair<String, String>, ConsentDocument?> {
    override fun map(input: Pair<String, String>): ConsentDocument? {
        val id = ConsentDocumentId.entries.firstOrNull { it.key == input.first } ?: return null
        return ConsentDocument(id = id, version = input.second)
    }
}
