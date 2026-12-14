package org.tlife.electronicpolicy.feature.change.presentation.address

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.tlife.electronicpolicy.core.designsystem.component.AttachmentFileUi
import org.tlife.electronicpolicy.core.media.PickSource
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.feature.change.domain.model.AddressCatalog
import org.tlife.electronicpolicy.feature.change.domain.model.AddressForm
import org.tlife.electronicpolicy.feature.change.domain.model.CurrentAddress
import org.tlife.electronicpolicy.feature.change.domain.validation.AddressError
import org.tlife.electronicpolicy.feature.change.domain.validation.AddressField

/** V6 27: the address change form. The whole form lives in the state, so it survives a rotation. */
internal interface ChangeAddressStore :
    Store<ChangeAddressStore.Intent, ChangeAddressStore.State, ChangeAddressStore.Label> {
    sealed interface Intent {
        data object Retry : Intent

        /** Leaves the form (the files picked so far are dropped). Ignored while the request is being sent. */
        data object Back : Intent

        data class Edit(val edit: AddressEdit) : Intent

        data class Pick(val source: PickSource) : Intent

        data class RemoveFile(val id: String) : Intent

        data object Submit : Intent

        data object DismissNotice : Intent
    }

    data class State(
        val phase: Phase = Phase.Loading,
        val error: ErrorUi? = null,
        /** Null = the request is for all policies (the label is then a string resource). */
        val policyLabel: String? = null,
        val current: CurrentAddress? = null,
        val catalog: AddressCatalog? = null,
        val form: AddressForm = AddressForm(policyId = null),
        val errors: Map<AddressField, AddressError> = emptyMap(),
        val files: List<AttachmentFileUi> = emptyList(),
        /** A file is being copied into the store. */
        val picking: Boolean = false,
        val submitting: Boolean = false,
        val notice: ErrorUi? = null,
    )

    enum class Phase { Loading, Failed, Ready }

    sealed interface Label {
        data object Leave : Label

        data class Submitted(val refNo: String) : Label
    }
}

internal sealed interface ChangeAddressMsg {
    data object Loading : ChangeAddressMsg

    data class Failed(val error: ErrorUi) : ChangeAddressMsg

    data class Loaded(val form: AddressForm, val current: CurrentAddress, val catalog: AddressCatalog) :
        ChangeAddressMsg

    data class Form(val form: AddressForm, val files: List<AttachmentFileUi>, val clearedErrors: Set<AddressField>) :
        ChangeAddressMsg

    data class Errors(val errors: Map<AddressField, AddressError>) : ChangeAddressMsg

    data class Picking(val picking: Boolean) : ChangeAddressMsg

    data class Submitting(val submitting: Boolean) : ChangeAddressMsg

    data class Notice(val error: ErrorUi?) : ChangeAddressMsg
}

internal object ChangeAddressReducer : Reducer<ChangeAddressStore.State, ChangeAddressMsg> {
    override fun ChangeAddressStore.State.reduce(msg: ChangeAddressMsg): ChangeAddressStore.State =
        when (msg) {
            ChangeAddressMsg.Loading -> {
                copy(phase = ChangeAddressStore.Phase.Loading, error = null)
            }

            is ChangeAddressMsg.Failed -> {
                copy(phase = ChangeAddressStore.Phase.Failed, error = msg.error)
            }

            is ChangeAddressMsg.Loaded -> {
                copy(
                    phase = ChangeAddressStore.Phase.Ready,
                    error = null,
                    policyLabel = msg.current.policyLabel,
                    current = msg.current,
                    catalog = msg.catalog,
                    form = msg.form,
                )
            }

            is ChangeAddressMsg.Form -> {
                copy(form = msg.form, files = msg.files, errors = errors - msg.clearedErrors)
            }

            is ChangeAddressMsg.Errors -> {
                copy(errors = msg.errors)
            }

            is ChangeAddressMsg.Picking -> {
                copy(picking = msg.picking)
            }

            is ChangeAddressMsg.Submitting -> {
                copy(submitting = msg.submitting)
            }

            is ChangeAddressMsg.Notice -> {
                copy(notice = msg.error)
            }
        }
}
