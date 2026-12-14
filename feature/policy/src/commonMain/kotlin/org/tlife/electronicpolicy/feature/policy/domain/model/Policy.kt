package org.tlife.electronicpolicy.feature.policy.domain.model

enum class PolicyType {
    /** Individual, ordinary life. */
    OL,

    /** Individual, personal accident / health. */
    IPA,

    /** Group life / health (certificate holders). */
    GL,

    /** Group mortgage-reducing term cover. */
    GMRTA,
    ;

    val isGroup: Boolean get() = this == GL || this == GMRTA
}

enum class PolicyStatus { InForce, Ended }

/**
 * A policy as shown on its card. Dates are ISO `yyyy-MM-dd` as sent by the backend; display formatting belongs to
 * the presentation layer. [billPayment] is true when premiums are paid by Bill Payment (QR).
 */
internal data class Policy(
    val id: String,
    val type: PolicyType,
    val typeName: String,
    val plan: String,
    val number: String,
    val certificate: String?,
    val insuredName: String,
    val holder: String?,
    val coverages: List<String>,
    val sumAssured: Double,
    val medicalLimit: String?,
    val startDate: String,
    val endDate: String,
    val status: PolicyStatus,
    val billPayment: Boolean,
) {
    val isInForce: Boolean get() = status == PolicyStatus.InForce
}

internal data class Beneficiary(val name: String, val relation: String, val percent: Int)

internal data class Rider(val name: String, val sumAssured: Double, val premium: Double?, val endDate: String)

internal data class PolicyPayment(val premium: Double, val mode: String, val channel: String, val nextDue: String)

internal data class PolicyDetail(
    val policy: Policy,
    val term: String,
    val payTerm: String,
    val taxRight: String,
    val agentName: String,
    val payer: String?,
    val family: List<String>,
    val beneficiaries: List<Beneficiary>,
    val riders: List<Rider>,
    val payment: PolicyPayment?,
)

/** A value together with when it was fetched from the core system ("ข้อมูล ณ วันที่ ..."). */
internal data class Cached<T>(val value: T, val fetchedAtMillis: Long)

/** The E-Policy / E-Certificate file of a policy. [passwordExample] shows the format of the password. */
internal data class PolicyDocument(val fileName: String, val passwordExample: String)

/** Which service buttons a policy's card menu shows (V6 12). */
internal data class PolicyActions(val claim: Boolean, val changeInfo: Boolean, val pay: Boolean) {
    companion object {
        fun of(policy: Policy): PolicyActions {
            val inForce = policy.isInForce
            return PolicyActions(
                claim = inForce && (policy.type == PolicyType.IPA || policy.type == PolicyType.GL),
                changeInfo = inForce && policy.type != PolicyType.GL,
                pay = inForce && (policy.type == PolicyType.OL || policy.type == PolicyType.IPA) && policy.billPayment,
            )
        }
    }
}

/** Active policies first, then the newest cover start first (V6 11). */
internal fun List<Policy>.sortedForCards(): List<Policy> =
    sortedWith(compareByDescending<Policy> { it.isInForce }.thenByDescending { it.startDate })
