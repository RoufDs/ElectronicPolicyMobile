package org.tlife.electronicpolicy.feature.consent.domain.model

/** A T&C document the user must accept; [version] changes when legal publishes a new edition. */
data class ConsentDocument(val id: ConsentDocumentId, val version: String)

enum class ConsentDocumentId(val key: String) {
    AppUsage("app_usage"),
    Claim("claim"),
}
