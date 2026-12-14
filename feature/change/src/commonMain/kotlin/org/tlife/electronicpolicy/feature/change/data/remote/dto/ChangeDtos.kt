package org.tlife.electronicpolicy.feature.change.data.remote.dto

import kotlinx.serialization.Serializable

// Proposed shapes, pending API Core. Values that may be missing have defaults so a newer backend cannot break parsing.

@Serializable
internal data class ChangeablePoliciesDto(val items: List<ChangeablePolicyDto> = emptyList())

@Serializable
internal data class ChangeablePolicyDto(val id: String, val number: String = "", val plan: String = "")

@Serializable
internal data class AddressCatalogDto(val provinces: List<ProvinceDto> = emptyList())

@Serializable
internal data class ProvinceDto(val name: String, val districts: List<DistrictDto> = emptyList())

@Serializable
internal data class DistrictDto(val name: String, val subdistricts: List<SubdistrictDto> = emptyList())

@Serializable
internal data class SubdistrictDto(val name: String, val postalCode: String = "")

@Serializable
internal data class CurrentAddressDto(
    val policyLabel: String? = null,
    val registered: String = "",
    val contact: String = "",
)

@Serializable
internal data class UploadUrlRequestDto(
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val slot: String,
)

/** [url] is a pre-signed storage URL; [blobId] names the stored file in the change request. */
@Serializable
internal data class UploadUrlDto(val blobId: String, val url: String)

@Serializable
internal data class AttachmentRefDto(val blobId: String, val slot: String, val fileName: String, val mimeType: String)

/** [policyId] null = every policy of the customer. [addressType] is REGISTERED or CONTACT. */
@Serializable
internal data class SubmitAddressRequestDto(
    val policyId: String? = null,
    val addressType: String,
    val houseNo: String,
    val moo: String = "",
    val soi: String = "",
    val building: String = "",
    val road: String = "",
    val province: String,
    val district: String,
    val subdistrict: String,
    val postalCode: String,
    val attachments: List<AttachmentRefDto> = emptyList(),
)

/** [item] is e.g. ADDRESS_REGISTERED; [policyNumber] null = all policies; [submittedAt] an ISO date-time. */
@Serializable
internal data class ChangeRequestDto(
    val refNo: String,
    val item: String = "",
    val policyNumber: String? = null,
    val submittedAt: String = "",
    val status: String = "",
)

@Serializable
internal data class ChangeRequestsDto(val items: List<ChangeRequestDto> = emptyList())
