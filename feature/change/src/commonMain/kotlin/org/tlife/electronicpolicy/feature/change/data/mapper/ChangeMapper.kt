@file:Suppress("TooManyFunctions") // one mapper per DTO

package org.tlife.electronicpolicy.feature.change.data.mapper

import org.tlife.electronicpolicy.feature.change.data.remote.dto.AddressCatalogDto
import org.tlife.electronicpolicy.feature.change.data.remote.dto.AttachmentRefDto
import org.tlife.electronicpolicy.feature.change.data.remote.dto.ChangeRequestDto
import org.tlife.electronicpolicy.feature.change.data.remote.dto.ChangeablePolicyDto
import org.tlife.electronicpolicy.feature.change.data.remote.dto.CurrentAddressDto
import org.tlife.electronicpolicy.feature.change.data.remote.dto.SubmitAddressRequestDto
import org.tlife.electronicpolicy.feature.change.domain.model.AddressCatalog
import org.tlife.electronicpolicy.feature.change.domain.model.AddressForm
import org.tlife.electronicpolicy.feature.change.domain.model.AddressType
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeItem
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeRequest
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeStatus
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeablePolicy
import org.tlife.electronicpolicy.feature.change.domain.model.CurrentAddress
import org.tlife.electronicpolicy.feature.change.domain.model.District
import org.tlife.electronicpolicy.feature.change.domain.model.Province
import org.tlife.electronicpolicy.feature.change.domain.model.Subdistrict

internal const val SLOT_HOUSE_REGISTRATION = "HOUSE_REGISTRATION"

internal fun ChangeablePolicyDto.toDomain() = ChangeablePolicy(id, number, plan)

internal fun AddressCatalogDto.toDomain() =
    AddressCatalog(
        provinces.map { province ->
            Province(
                province.name,
                province.districts.map { district ->
                    District(district.name, district.subdistricts.map { Subdistrict(it.name, it.postalCode) })
                },
            )
        },
    )

internal fun CurrentAddressDto.toDomain() = CurrentAddress(policyLabel, registered, contact)

// An unknown item or status from a newer backend must not break the list.
internal fun String.toChangeItem(): ChangeItem =
    when (uppercase()) {
        "NAME" -> ChangeItem.Name
        "ADDRESS_REGISTERED" -> ChangeItem.AddressRegistered
        "ADDRESS_CONTACT" -> ChangeItem.AddressContact
        "MOBILE" -> ChangeItem.Mobile
        "EMAIL" -> ChangeItem.Email
        "REFUND_ACCOUNT" -> ChangeItem.RefundAccount
        "CONSENT" -> ChangeItem.Consent
        else -> ChangeItem.Unknown
    }

internal fun String.toChangeStatus(): ChangeStatus =
    when (uppercase()) {
        "COMPLETED", "DONE" -> ChangeStatus.Completed
        else -> ChangeStatus.InProgress
    }

internal fun ChangeRequestDto.toDomain() =
    ChangeRequest(refNo, item.toChangeItem(), policyNumber, submittedAt, status.toChangeStatus())

internal fun AddressType.wire(): String = if (this == AddressType.Registered) "REGISTERED" else "CONTACT"

internal fun AddressForm.toRequest(refs: List<AttachmentRefDto>) =
    SubmitAddressRequestDto(
        policyId = policyId,
        addressType = type.wire(),
        houseNo = houseNo.trim(),
        moo = moo.trim(),
        soi = soi.trim(),
        building = building.trim(),
        road = road.trim(),
        province = province,
        district = district,
        subdistrict = subdistrict,
        postalCode = postalCode,
        attachments = refs,
    )
