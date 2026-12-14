package org.tlife.electronicpolicy.feature.change

import kotlinx.coroutines.test.runTest
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.feature.change.data.mapper.toChangeItem
import org.tlife.electronicpolicy.feature.change.data.mapper.toChangeStatus
import org.tlife.electronicpolicy.feature.change.data.mapper.toDomain
import org.tlife.electronicpolicy.feature.change.data.mapper.toRequest
import org.tlife.electronicpolicy.feature.change.data.remote.dto.ChangeRequestDto
import org.tlife.electronicpolicy.feature.change.domain.model.AddressCatalog
import org.tlife.electronicpolicy.feature.change.domain.model.AddressForm
import org.tlife.electronicpolicy.feature.change.domain.model.AddressType
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeAttachment
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeItem
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeRequest
import org.tlife.electronicpolicy.feature.change.domain.model.ChangeStatus
import org.tlife.electronicpolicy.feature.change.domain.model.District
import org.tlife.electronicpolicy.feature.change.domain.model.Province
import org.tlife.electronicpolicy.feature.change.domain.model.Subdistrict
import org.tlife.electronicpolicy.feature.change.domain.usecase.SubmitAddressChangeUseCase
import org.tlife.electronicpolicy.feature.change.domain.validation.AddressError
import org.tlife.electronicpolicy.feature.change.domain.validation.AddressField
import org.tlife.electronicpolicy.feature.change.domain.validation.AddressValidator
import org.tlife.electronicpolicy.feature.change.presentation.address.AddressEdit
import org.tlife.electronicpolicy.feature.change.presentation.address.clears
import org.tlife.electronicpolicy.feature.change.presentation.address.edit
import org.tlife.electronicpolicy.feature.change.presentation.common.formatFileSize
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ChangeDomainTest {
    private val catalog =
        AddressCatalog(
            listOf(
                Province(
                    "กรุงเทพมหานคร",
                    listOf(District("เขตจตุจักร", listOf(Subdistrict("แขวงจตุจักร", "10900")))),
                ),
            ),
        )
    private val file = ChangeAttachment("f1", "house.pdf", "application/pdf", 1000)
    private val validForm =
        AddressForm(
            policyId = "P1",
            houseNo = "99/9",
            province = "กรุงเทพมหานคร",
            district = "เขตจตุจักร",
            subdistrict = "แขวงจตุจักร",
            postalCode = "10900",
            documents = listOf(file),
        )

    @Test
    fun aCompleteFormHasNoErrors() {
        assertTrue(AddressValidator.validate(validForm).isEmpty())
    }

    @Test
    fun emptyFormRejectsEveryRequiredField() {
        val errors = AddressValidator.validate(AddressForm(policyId = null))
        assertEquals(
            setOf(
                AddressField.HouseNo,
                AddressField.Province,
                AddressField.District,
                AddressField.Subdistrict,
                AddressField.PostalCode,
                AddressField.Document,
            ),
            errors.keys,
        )
        assertTrue(errors.values.all { it == AddressError.Required })
    }

    @Test
    fun optionalFieldsMayStayEmpty() {
        val form = validForm.copy(moo = "", soi = "", building = "", road = "")
        assertTrue(AddressValidator.validate(form).isEmpty())
    }

    @Test
    fun postalCodeMustBeFiveDigits() {
        assertEquals(
            AddressError.PostalCode,
            AddressValidator.validate(validForm.copy(postalCode = "109"))[AddressField.PostalCode],
        )
        assertEquals(
            AddressError.PostalCode,
            AddressValidator.validate(validForm.copy(postalCode = "10a00"))[AddressField.PostalCode],
        )
        assertEquals(
            AddressError.Required,
            AddressValidator.validate(validForm.copy(postalCode = " "))[AddressField.PostalCode],
        )
    }

    @Test
    fun blankHouseNumberIsRequired() {
        assertEquals(
            AddressError.Required,
            AddressValidator.validate(validForm.copy(houseNo = "  "))[AddressField.HouseNo],
        )
    }

    @Test
    fun provinceChangeClearsTheCascade() {
        val form = validForm.edit(AddressEdit.Province("นนทบุรี"), catalog)
        assertEquals("", form.district)
        assertEquals("", form.subdistrict)
        assertEquals("", form.postalCode)
        // The same province keeps what was chosen.
        assertEquals(validForm, validForm.edit(AddressEdit.Province("กรุงเทพมหานคร"), catalog))
    }

    @Test
    fun districtChangeClearsSubdistrictAndPostalCode() {
        val form = validForm.edit(AddressEdit.District("เขตบางรัก"), catalog)
        assertEquals("", form.subdistrict)
        assertEquals("", form.postalCode)
        assertEquals("กรุงเทพมหานคร", form.province)
    }

    @Test
    fun subdistrictFillsThePostalCodeButItStaysEditable() {
        val base = validForm.copy(subdistrict = "", postalCode = "")
        val filled = base.edit(AddressEdit.Subdistrict("แขวงจตุจักร"), catalog)
        assertEquals("10900", filled.postalCode)
        assertEquals("10901", filled.edit(AddressEdit.PostalCode("10901"), catalog).postalCode)
    }

    @Test
    fun postalCodeKeepsFiveDigitsOnly() {
        assertEquals("10900", validForm.edit(AddressEdit.PostalCode("10-900 99"), catalog).postalCode)
    }

    @Test
    fun editingAFieldClearsOnlyItsError() {
        assertEquals(setOf(AddressField.HouseNo), AddressEdit.HouseNo("1").clears())
        assertTrue(AddressField.PostalCode in AddressEdit.Subdistrict("x").clears())
        assertTrue(AddressEdit.Moo("1").clears().isEmpty())
    }

    @Test
    fun theSubmitUseCaseRefusesAnInvalidFormWithoutCallingTheRepository() =
        runTest {
            val repository = FakeChangeRepository()
            val useCase = SubmitAddressChangeUseCase(repository, kotlinx.coroutines.Dispatchers.Unconfined)
            val result = useCase(AddressForm(policyId = null))
            assertIs<AppError.Validation>((result as AppResult.Failure).error)
            assertTrue(repository.submitted.isEmpty())
            assertIs<AppResult.Success<ChangeRequest>>(useCase(validForm))
            assertEquals(1, repository.submitted.size)
        }

    @Test
    fun requestMapperReadsItemsAndStatusesLeniently() {
        val request =
            ChangeRequestDto(
                "EN1",
                "address_registered",
                "5100012345",
                "2026-12-11T12:58:00",
                "COMPLETED",
            ).toDomain()
        assertEquals(ChangeItem.AddressRegistered, request.item)
        assertEquals(ChangeStatus.Completed, request.status)
        assertEquals("5100012345", request.policyNumber)
        // An unknown item or status from a newer backend never breaks the list.
        assertEquals(ChangeItem.Unknown, "SOMETHING_NEW".toChangeItem())
        assertEquals(ChangeStatus.InProgress, "SOMETHING_NEW".toChangeStatus())
        assertEquals(ChangeItem.Email, "EMAIL".toChangeItem())
    }

    @Test
    fun requestBodyCarriesTheTrimmedFormAndTheType() {
        val body =
            validForm
                .copy(
                    houseNo = " 99/9 ",
                    type = AddressType.Contact,
                    policyId = null,
                ).toRequest(emptyList())
        assertEquals("99/9", body.houseNo)
        assertEquals("CONTACT", body.addressType)
        assertEquals(null, body.policyId)
        assertEquals("REGISTERED", validForm.toRequest(emptyList()).addressType)
    }

    @Test
    fun fileSizesAreShortAndLanguageNeutral() {
        assertEquals("1 KB", formatFileSize(1))
        assertEquals("850 KB", formatFileSize(850 * 1024L))
        assertEquals("1.4 MB", formatFileSize(1_500_000))
    }
}
