package org.tlife.electronicpolicy.feature.change.domain.validation

import org.tlife.electronicpolicy.feature.change.domain.model.AddressForm

internal const val POSTAL_CODE_LENGTH = 5
internal const val MAX_DOCUMENTS = 3

/** The inputs the address form can reject. */
internal enum class AddressField { HouseNo, Province, District, Subdistrict, PostalCode, Document }

internal sealed interface AddressError {
    data object Required : AddressError

    /** The postal code is not 5 digits. */
    data object PostalCode : AddressError
}

/** Pure rules of the address form (V6 27); the fields marked * must be filled. */
internal object AddressValidator {
    fun validate(form: AddressForm): Map<AddressField, AddressError> =
        buildMap {
            if (form.houseNo.isBlank()) put(AddressField.HouseNo, AddressError.Required)
            if (form.province.isBlank()) put(AddressField.Province, AddressError.Required)
            if (form.district.isBlank()) put(AddressField.District, AddressError.Required)
            if (form.subdistrict.isBlank()) put(AddressField.Subdistrict, AddressError.Required)
            when {
                form.postalCode.isBlank() -> {
                    put(AddressField.PostalCode, AddressError.Required)
                }

                form.postalCode.length != POSTAL_CODE_LENGTH || !form.postalCode.all(Char::isDigit) -> {
                    put(AddressField.PostalCode, AddressError.PostalCode)
                }
            }
            if (form.documents.isEmpty()) put(AddressField.Document, AddressError.Required)
        }
}
