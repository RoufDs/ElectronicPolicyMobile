package org.tlife.electronicpolicy.feature.settings.presentation.changepin

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.tlife.electronicpolicy.core.resources.ErrorUi

/** V6 36: change the PIN in three steps on one PIN pad. The digits never enter the State (only how many). */
internal interface ChangePinStore : Store<ChangePinStore.Intent, ChangePinStore.State, ChangePinStore.Label> {
    sealed interface Intent {
        data class EnterDigit(val digit: Int) : Intent

        data object DeleteDigit : Intent

        /** The lock-out dialog was answered: lock the session. */
        data object ConfirmLockout : Intent
    }

    enum class Step { Old, New, Confirm }

    sealed interface Message {
        /** The old PIN was wrong; [attemptsLeft] tries remain before the session is locked. */
        data class WrongOld(val attemptsLeft: Int) : Message

        /** Repeated or sequential digits. */
        data object Weak : Message

        data object SameAsOld : Message

        data object Mismatch : Message
    }

    data class State(
        val step: Step = Step.Old,
        val enteredCount: Int = 0,
        val message: Message? = null,
        /** Bumps on every rejected PIN so the screen can replay the shake even for the same message. */
        val rejectedCount: Int = 0,
        /** Verifying the old PIN or saving the new one. */
        val isBusy: Boolean = false,
        /** Too many wrong old PINs: only the lock-out dialog is left. */
        val lockedOut: Boolean = false,
        /** The new PIN could not be saved. */
        val error: ErrorUi? = null,
    ) {
        val inputEnabled: Boolean get() = !isBusy && !lockedOut
    }

    sealed interface Label {
        /** The new PIN is saved: toast and back. */
        data object Changed : Label
    }
}

internal sealed interface ChangePinMsg {
    data class Entered(val count: Int) : ChangePinMsg

    data object Busy : ChangePinMsg

    /** The old PIN matched: ask for the new one. */
    data object OldAccepted : ChangePinMsg

    data class WrongOld(val attemptsLeft: Int) : ChangePinMsg

    data object LockedOut : ChangePinMsg

    /** The new PIN was refused (weak or same as the old one): ask again. */
    data class NewRejected(val message: ChangePinStore.Message) : ChangePinMsg

    data object NewAccepted : ChangePinMsg

    /** The confirmation differed: start again from the new PIN. */
    data object Mismatch : ChangePinMsg

    data class SaveFailed(val error: ErrorUi) : ChangePinMsg

    /** The old PIN could not be read from storage: nothing counted against the customer. */
    data object VerifyStopped : ChangePinMsg
}

internal object ChangePinReducer : Reducer<ChangePinStore.State, ChangePinMsg> {
    override fun ChangePinStore.State.reduce(msg: ChangePinMsg): ChangePinStore.State =
        when (msg) {
            is ChangePinMsg.Entered -> {
                // A rule message stays until the first new digit; the remaining attempts stay on screen.
                copy(
                    enteredCount = msg.count,
                    error = null,
                    message = message.takeIf { it is ChangePinStore.Message.WrongOld },
                )
            }

            ChangePinMsg.Busy -> {
                copy(isBusy = true, error = null)
            }

            ChangePinMsg.OldAccepted -> {
                copy(step = ChangePinStore.Step.New, enteredCount = 0, isBusy = false, message = null)
            }

            is ChangePinMsg.WrongOld -> {
                copy(
                    enteredCount = 0,
                    isBusy = false,
                    message = ChangePinStore.Message.WrongOld(msg.attemptsLeft),
                    rejectedCount = rejectedCount + 1,
                )
            }

            ChangePinMsg.LockedOut -> {
                copy(enteredCount = 0, isBusy = false, message = null, lockedOut = true)
            }

            is ChangePinMsg.NewRejected -> {
                copy(enteredCount = 0, message = msg.message, rejectedCount = rejectedCount + 1)
            }

            ChangePinMsg.NewAccepted -> {
                copy(step = ChangePinStore.Step.Confirm, enteredCount = 0, message = null)
            }

            ChangePinMsg.Mismatch -> {
                copy(
                    step = ChangePinStore.Step.New,
                    enteredCount = 0,
                    message = ChangePinStore.Message.Mismatch,
                    rejectedCount = rejectedCount + 1,
                )
            }

            is ChangePinMsg.SaveFailed -> {
                copy(step = ChangePinStore.Step.New, enteredCount = 0, isBusy = false, error = msg.error)
            }

            ChangePinMsg.VerifyStopped -> {
                copy(enteredCount = 0, isBusy = false)
            }
        }
}
