package org.tlife.electronicpolicy.feature.change.presentation.address

import org.tlife.electronicpolicy.feature.change.domain.model.AddressCatalog
import org.tlife.electronicpolicy.feature.change.domain.model.AddressForm
import org.tlife.electronicpolicy.feature.change.domain.model.AddressType
import org.tlife.electronicpolicy.feature.change.domain.validation.AddressField
import org.tlife.electronicpolicy.feature.change.domain.validation.POSTAL_CODE_LENGTH

private const val MAX_HOUSE_NO = 20
private const val MAX_SHORT = 10
private const val MAX_NAME = 60

/** One change the customer made to the form. Text is cleaned here, so the form never holds a bad character. */
internal sealed interface AddressEdit {
    data class Type(val type: AddressType) : AddressEdit

    data class HouseNo(val text: String) : AddressEdit

    data class Moo(val text: String) : AddressEdit

    data class Soi(val text: String) : AddressEdit

    data class Building(val text: String) : AddressEdit

    data class Road(val text: String) : AddressEdit

    data class Province(val name: String) : AddressEdit

    data class District(val name: String) : AddressEdit

    data class Subdistrict(val name: String) : AddressEdit

    data class PostalCode(val text: String) : AddressEdit
}

/**
 * The cascade of the form: a new province drops the district, subdistrict and postal code; a new district drops the
 * subdistrict and postal code; a subdistrict fills the postal code in from [catalog] (still editable).
 */
@Suppress("CyclomaticComplexMethod") // one branch per kind of edit
internal fun AddressForm.edit(edit: AddressEdit, catalog: AddressCatalog?): AddressForm =
    when (edit) {
        is AddressEdit.Type -> {
            copy(type = edit.type)
        }

        is AddressEdit.HouseNo -> {
            copy(houseNo = edit.text.take(MAX_HOUSE_NO))
        }

        is AddressEdit.Moo -> {
            copy(moo = edit.text.take(MAX_SHORT))
        }

        is AddressEdit.Soi -> {
            copy(soi = edit.text.take(MAX_NAME))
        }

        is AddressEdit.Building -> {
            copy(building = edit.text.take(MAX_NAME))
        }

        is AddressEdit.Road -> {
            copy(road = edit.text.take(MAX_NAME))
        }

        is AddressEdit.Province -> {
            if (edit.name ==
                province
            ) {
                this
            } else {
                copy(province = edit.name, district = "", subdistrict = "", postalCode = "")
            }
        }

        is AddressEdit.District -> {
            if (edit.name == district) this else copy(district = edit.name, subdistrict = "", postalCode = "")
        }

        is AddressEdit.Subdistrict -> {
            copy(
                subdistrict = edit.name,
                postalCode = catalog?.postalCodeOf(province, district, edit.name) ?: postalCode,
            )
        }

        is AddressEdit.PostalCode -> {
            copy(postalCode = edit.text.filter(Char::isDigit).take(POSTAL_CODE_LENGTH))
        }
    }

/** The errors an edit makes obsolete (the field was changed, so its message goes). */
internal fun AddressEdit.clears(): Set<AddressField> =
    when (this) {
        is AddressEdit.Type, is AddressEdit.Moo, is AddressEdit.Soi, is AddressEdit.Building, is AddressEdit.Road -> {
            emptySet()
        }

        is AddressEdit.HouseNo -> {
            setOf(AddressField.HouseNo)
        }

        is AddressEdit.Province -> {
            setOf(AddressField.Province)
        }

        is AddressEdit.District -> {
            setOf(AddressField.District)
        }

        is AddressEdit.Subdistrict -> {
            setOf(AddressField.Subdistrict, AddressField.PostalCode)
        }

        is AddressEdit.PostalCode -> {
            setOf(AddressField.PostalCode)
        }
    }
