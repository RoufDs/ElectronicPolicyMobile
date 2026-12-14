package org.tlife.electronicpolicy.feature.change.presentation.address.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import org.jetbrains.compose.resources.stringResource
import org.tlife.electronicpolicy.core.designsystem.component.AttachmentBox
import org.tlife.electronicpolicy.core.designsystem.component.LabeledTextField
import org.tlife.electronicpolicy.core.designsystem.component.OptionDialog
import org.tlife.electronicpolicy.core.designsystem.component.SegmentedControl
import org.tlife.electronicpolicy.core.designsystem.component.SelectField
import org.tlife.electronicpolicy.core.designsystem.component.TLifeCard
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeSpacing
import org.tlife.electronicpolicy.core.designsystem.theme.TLifeTheme
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.change_add_file
import org.tlife.electronicpolicy.core.resources.change_address_current_contact
import org.tlife.electronicpolicy.core.resources.change_address_current_registered
import org.tlife.electronicpolicy.core.resources.change_address_current_title
import org.tlife.electronicpolicy.core.resources.change_doc_hint
import org.tlife.electronicpolicy.core.resources.change_field_building
import org.tlife.electronicpolicy.core.resources.change_field_district
import org.tlife.electronicpolicy.core.resources.change_field_document
import org.tlife.electronicpolicy.core.resources.change_field_house_no
import org.tlife.electronicpolicy.core.resources.change_field_moo
import org.tlife.electronicpolicy.core.resources.change_field_postal
import org.tlife.electronicpolicy.core.resources.change_field_postal_hint
import org.tlife.electronicpolicy.core.resources.change_field_province
import org.tlife.electronicpolicy.core.resources.change_field_road
import org.tlife.electronicpolicy.core.resources.change_field_soi
import org.tlife.electronicpolicy.core.resources.change_field_subdistrict
import org.tlife.electronicpolicy.core.resources.change_field_type
import org.tlife.electronicpolicy.core.resources.change_pick_option
import org.tlife.electronicpolicy.core.resources.change_type_contact
import org.tlife.electronicpolicy.core.resources.change_type_hint
import org.tlife.electronicpolicy.core.resources.change_type_registered
import org.tlife.electronicpolicy.feature.change.domain.model.AddressType
import org.tlife.electronicpolicy.feature.change.domain.validation.AddressField
import org.tlife.electronicpolicy.feature.change.domain.validation.MAX_DOCUMENTS
import org.tlife.electronicpolicy.feature.change.presentation.address.AddressEdit
import org.tlife.electronicpolicy.feature.change.presentation.address.ChangeAddressStore

/** Which list the cascading selects have open. */
private enum class Picker { Province, District, Subdistrict }

@Composable
internal fun AddressFormBody(
    state: ChangeAddressStore.State,
    onIntent: (ChangeAddressStore.Intent) -> Unit,
    onPick: () -> Unit,
) {
    val edit: (AddressEdit) -> Unit = { onIntent(ChangeAddressStore.Intent.Edit(it)) }
    CurrentAddressCard(state)
    TypeToggle(state, edit)
    TextFields(state, edit)
    AreaSelects(state, edit)
    LabeledTextField(
        label = stringResource(Res.string.change_field_postal),
        value = state.form.postalCode,
        onValueChange = { edit(AddressEdit.PostalCode(it)) },
        required = true,
        helper = stringResource(Res.string.change_field_postal_hint),
        error = state.errorText(AddressField.PostalCode),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
    AttachmentBox(
        label = stringResource(Res.string.change_field_document),
        files = state.files,
        onAdd = onPick,
        onRemove = { onIntent(ChangeAddressStore.Intent.RemoveFile(it)) },
        addLabel = stringResource(Res.string.change_add_file),
        required = true,
        hint = stringResource(Res.string.change_doc_hint),
        error = state.errorText(AddressField.Document),
        busy = state.picking,
        canAdd = state.files.size < MAX_DOCUMENTS,
    )
}

@Composable
private fun CurrentAddressCard(state: ChangeAddressStore.State) {
    val current = state.current ?: return
    val colors = TLifeTheme.colors
    TLifeCard {
        Column(verticalArrangement = Arrangement.spacedBy(TLifeSpacing.sm)) {
            Text(
                stringResource(Res.string.change_address_current_title),
                style = TLifeTheme.typography.label,
                color = colors.textMuted,
            )
            AddressLine(stringResource(Res.string.change_address_current_registered), current.registered)
            AddressLine(stringResource(Res.string.change_address_current_contact), current.contact)
        }
    }
}

@Composable
private fun AddressLine(title: String, value: String) {
    val colors = TLifeTheme.colors
    Column {
        Text(title, style = TLifeTheme.typography.caption, color = colors.textSecondary)
        Text(value, style = TLifeTheme.typography.body, color = colors.text)
    }
}

@Composable
private fun TypeToggle(state: ChangeAddressStore.State, edit: (AddressEdit) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(TLifeSpacing.xs)) {
        Text(
            stringResource(Res.string.change_field_type),
            style = TLifeTheme.typography.label,
            color = TLifeTheme.colors.text,
        )
        SegmentedControl(
            labels =
                listOf(
                    stringResource(Res.string.change_type_registered),
                    stringResource(Res.string.change_type_contact),
                ),
            selectedIndex = state.form.type.ordinal,
            onSelect = { edit(AddressEdit.Type(AddressType.entries[it])) },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            stringResource(Res.string.change_type_hint),
            style = TLifeTheme.typography.caption,
            color = TLifeTheme.colors.textMuted,
        )
    }
}

@Composable
private fun TextFields(state: ChangeAddressStore.State, edit: (AddressEdit) -> Unit) {
    val form = state.form
    LabeledTextField(
        label = stringResource(Res.string.change_field_house_no),
        value = form.houseNo,
        onValueChange = { edit(AddressEdit.HouseNo(it)) },
        required = true,
        error = state.errorText(AddressField.HouseNo),
    )
    LabeledTextField(
        label = stringResource(Res.string.change_field_moo),
        value = form.moo,
        onValueChange = { edit(AddressEdit.Moo(it)) },
    )
    LabeledTextField(
        label = stringResource(Res.string.change_field_soi),
        value = form.soi,
        onValueChange = { edit(AddressEdit.Soi(it)) },
    )
    LabeledTextField(
        label = stringResource(Res.string.change_field_building),
        value = form.building,
        onValueChange = { edit(AddressEdit.Building(it)) },
    )
    LabeledTextField(
        label = stringResource(Res.string.change_field_road),
        value = form.road,
        onValueChange = { edit(AddressEdit.Road(it)) },
    )
}

@Composable
private fun AreaSelects(state: ChangeAddressStore.State, edit: (AddressEdit) -> Unit) {
    val form = state.form
    val catalog = state.catalog ?: return
    var picker by remember { mutableStateOf<Picker?>(null) }
    val choose = stringResource(Res.string.change_pick_option)
    SelectField(
        label = stringResource(Res.string.change_field_province),
        value = form.province,
        placeholder = choose,
        onClick = { picker = Picker.Province },
        required = true,
        error = state.errorText(AddressField.Province),
    )
    SelectField(
        label = stringResource(Res.string.change_field_district),
        value = form.district,
        placeholder = choose,
        onClick = { picker = Picker.District },
        required = true,
        enabled = form.province.isNotEmpty(),
        error = state.errorText(AddressField.District),
    )
    SelectField(
        label = stringResource(Res.string.change_field_subdistrict),
        value = form.subdistrict,
        placeholder = choose,
        onClick = { picker = Picker.Subdistrict },
        required = true,
        enabled = form.district.isNotEmpty(),
        error = state.errorText(AddressField.Subdistrict),
    )
    val close = { picker = null }
    when (picker) {
        Picker.Province -> {
            OptionDialog(
                title = stringResource(Res.string.change_field_province),
                options = catalog.provinces.map { it.name },
                selected = form.province.ifEmpty { null },
                onSelect = {
                    edit(AddressEdit.Province(it))
                    close()
                },
                onDismiss = close,
            )
        }

        Picker.District -> {
            OptionDialog(
                title = stringResource(Res.string.change_field_district),
                options = catalog.districtsOf(form.province).map { it.name },
                selected = form.district.ifEmpty { null },
                onSelect = {
                    edit(AddressEdit.District(it))
                    close()
                },
                onDismiss = close,
            )
        }

        Picker.Subdistrict -> {
            OptionDialog(
                title = stringResource(Res.string.change_field_subdistrict),
                options = catalog.subdistrictsOf(form.province, form.district).map { it.name },
                selected = form.subdistrict.ifEmpty { null },
                onSelect = {
                    edit(AddressEdit.Subdistrict(it))
                    close()
                },
                onDismiss = close,
            )
        }

        null -> {
            Unit
        }
    }
}
