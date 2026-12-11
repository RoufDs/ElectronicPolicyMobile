package org.tlife.electronicpolicy.feature.consent.domain.model

/** A T&C document the user must accept; [version] changes when legal publishes a new edition. */
data class ConsentDocument(val id: ConsentDocumentId, val version: String)

enum class ConsentDocumentId(val key: String) {
    /** The V6 single document: terms of service and privacy notice read and accepted together. */
    TermsAndPrivacy("terms_privacy"),
}
