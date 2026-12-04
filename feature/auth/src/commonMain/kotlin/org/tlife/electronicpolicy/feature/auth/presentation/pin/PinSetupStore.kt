package org.tlife.electronicpolicy.feature.auth.presentation.pin

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.tlife.electronicpolicy.core.resources.ErrorUi

interface PinSetupStore : Store<PinSetupStore.Intent, PinSetupStore.State, PinSetupStore.Label> {
    sealed interface Intent {
        data class EnterDigit(val digit: Int) : Intent

        data object DeleteDigit : Intent
    }

    enum class Phase { Enter, Confirm }

    /** The digits themselves never enter the State (only how many were typed). */
    data class State(
        val phase: Phase = Phase.Enter,
        val enteredCount: Int = 0,
        val error: ErrorUi? = null,
        val isSaving: Boolean = false,
    ) {
        val inputEnabled: Boolean get() = !isSaving
    }

    sealed interface Label {
        /** PIN saved and onboarding finished, on a device without usable biometrics: go to Main. */
        data object Finished : Label

        /** PIN saved and onboarding finished; biometrics are available: offer them (05b). */
        data object OfferBiometric : Label
    }
}

internal sealed interface PinMsg {
    data class Entered(val count: Int) : PinMsg

    data object ConfirmPhase : PinMsg

    /** Weak PIN or mismatch: back to the first entry with a message. */
    data class Rejected(val error: ErrorUi) : PinMsg

    data object Saving : PinMsg

    data class SaveFailed(val error: ErrorUi) : PinMsg
}

internal object PinSetupReducer : Reducer<PinSetupStore.State, PinMsg> {
    override fun PinSetupStore.State.reduce(msg: PinMsg): PinSetupStore.State =
        when (msg) {
            is PinMsg.Entered -> {
                copy(enteredCount = msg.count, error = if (msg.count > 0) null else error)
            }

            PinMsg.ConfirmPhase -> {
                copy(phase = PinSetupStore.Phase.Confirm, enteredCount = 0, error = null)
            }

            is PinMsg.Rejected -> {
                copy(phase = PinSetupStore.Phase.Enter, enteredCount = 0, error = msg.error)
            }

            PinMsg.Saving -> {
                copy(isSaving = true, error = null)
            }

            is PinMsg.SaveFailed -> {
                copy(
                    isSaving = false,
                    phase = PinSetupStore.Phase.Enter,
                    enteredCount = 0,
                    error = msg.error,
                )
            }
        }
}
