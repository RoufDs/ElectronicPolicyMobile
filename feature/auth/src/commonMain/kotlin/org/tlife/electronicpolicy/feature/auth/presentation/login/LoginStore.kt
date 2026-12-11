package org.tlife.electronicpolicy.feature.auth.presentation.login

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store

/** V6 Login: unlock a registered app with the PIN, or face / fingerprint when the customer turned it on. */
interface LoginStore : Store<LoginStore.Intent, LoginStore.State, LoginStore.Label> {
    sealed interface Intent {
        data class EnterDigit(val digit: Int) : Intent

        data object DeleteDigit : Intent

        /** The face / fingerprint key. */
        data object UseBiometric : Intent

        /** "ลืมรหัส PIN?" confirmed: register again. */
        data object ForgotPin : Intent

        /** The lockout dialog was answered: register again. */
        data object ConfirmLockout : Intent
    }

    /** The digits themselves never enter the State (only how many were typed). */
    data class State(
        val enteredCount: Int = 0,
        /** Null until a wrong PIN; then how many tries remain. */
        val attemptsLeft: Int? = null,
        /** Bumps on every wrong PIN so the screen can replay the shake even for the same message. */
        val wrongCount: Int = 0,
        val isVerifying: Boolean = false,
        /** Show the face / fingerprint key. */
        val biometricUsable: Boolean = false,
        /** The biometric prompt failed or was cancelled: ask for the PIN. */
        val biometricFailed: Boolean = false,
        /** Too many wrong PINs: only "register again" is left. */
        val lockedOut: Boolean = false,
    ) {
        val inputEnabled: Boolean get() = !isVerifying && !lockedOut
    }

    sealed interface Label {
        /** Unlocked (the session is active): go to Main. */
        data object Unlocked : Label
    }
}

internal sealed interface LoginMsg {
    data class Entered(val count: Int) : LoginMsg

    data object Verifying : LoginMsg

    data class WrongPin(val attemptsLeft: Int) : LoginMsg

    data class BiometricUsable(val usable: Boolean) : LoginMsg

    data object BiometricFailed : LoginMsg

    data object VerifyStopped : LoginMsg

    data object LockedOut : LoginMsg
}

internal object LoginReducer : Reducer<LoginStore.State, LoginMsg> {
    override fun LoginStore.State.reduce(msg: LoginMsg): LoginStore.State =
        when (msg) {
            is LoginMsg.Entered -> {
                copy(enteredCount = msg.count, biometricFailed = false)
            }

            LoginMsg.Verifying -> {
                copy(isVerifying = true)
            }

            LoginMsg.VerifyStopped -> {
                copy(isVerifying = false)
            }

            LoginMsg.LockedOut -> {
                copy(enteredCount = 0, isVerifying = false, attemptsLeft = null, lockedOut = true)
            }

            is LoginMsg.WrongPin -> {
                copy(
                    enteredCount = 0,
                    isVerifying = false,
                    attemptsLeft = msg.attemptsLeft,
                    wrongCount = wrongCount + 1,
                )
            }

            is LoginMsg.BiometricUsable -> {
                copy(biometricUsable = msg.usable)
            }

            LoginMsg.BiometricFailed -> {
                copy(biometricFailed = true, isVerifying = false)
            }
        }
}
