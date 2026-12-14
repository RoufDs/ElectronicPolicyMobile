package org.tlife.electronicpolicy.feature.change.domain.model

/** A policy a change of personal data can be requested on (V6 26). */
internal data class ChangeablePolicy(val id: String, val number: String, val plan: String)

/** What a change request is about. [Unknown] covers a type a newer backend adds. */
internal enum class ChangeItem {
    Name,
    AddressRegistered,
    AddressContact,
    Mobile,
    Email,
    RefundAccount,
    Consent,
    Unknown,
}

internal enum class ChangeStatus { InProgress, Completed }

/**
 * A change request. [policyNumber] null = the request covers every policy of the customer.
 * [submittedAt] is an ISO date-time.
 */
internal data class ChangeRequest(
    val refNo: String,
    val item: ChangeItem,
    val policyNumber: String?,
    val submittedAt: String,
    val status: ChangeStatus,
)

internal enum class AddressType { Registered, Contact }

/** The addresses held in the core system (read only). [policyLabel] is null when the request is for all policies. */
internal data class CurrentAddress(val policyLabel: String?, val registered: String, val contact: String)

internal data class Subdistrict(val name: String, val postalCode: String)

internal data class District(val name: String, val subdistricts: List<Subdistrict>)

internal data class Province(val name: String, val districts: List<District>)

/** Province > district > subdistrict lists the backend owns. */
internal data class AddressCatalog(val provinces: List<Province>) {
    fun districtsOf(
        province: String,
    ): List<District> = provinces.firstOrNull { it.name == province }?.districts.orEmpty()

    fun subdistrictsOf(province: String, district: String): List<Subdistrict> =
        districtsOf(province).firstOrNull { it.name == district }?.subdistricts.orEmpty()

    fun postalCodeOf(province: String, district: String, subdistrict: String): String? =
        subdistrictsOf(province, district).firstOrNull { it.name == subdistrict }?.postalCode
}

/** A file picked for the request. The bytes stay in the attachment store under [id]. */
internal data class ChangeAttachment(val id: String, val name: String, val mimeType: String, val sizeBytes: Long)

/** The address form. Text stays as typed; the validator decides what is acceptable. [policyId] null = all policies. */
internal data class AddressForm(
    val policyId: String?,
    val type: AddressType = AddressType.Registered,
    val houseNo: String = "",
    val moo: String = "",
    val soi: String = "",
    val building: String = "",
    val road: String = "",
    val province: String = "",
    val district: String = "",
    val subdistrict: String = "",
    val postalCode: String = "",
    val documents: List<ChangeAttachment> = emptyList(),
)
