package org.tlife.electronicpolicy.feature.auth.presentation.login

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.feature.auth.domain.model.PinPolicy
import org.tlife.electronicpolicy.feature.auth.domain.usecase.GetBiometricUnlockUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.ResetRegistrationUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.UnlockUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.UnlockWithBiometricUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.VerifyPinUseCase
import org.tlife.electronicpolicy.feature.auth.presentation.biometric.BiometricPromptProvider
import kotlin.coroutines.CoroutineContext

internal class LoginStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val verifyPin: VerifyPinUseCase,
    private val unlock: UnlockUseCase,
    private val getBiometricUnlock: GetBiometricUnlockUseCase,
    private val unlockWithBiometric: UnlockWithBiometricUseCase,
    private val resetRegistration: ResetRegistrationUseCase,
    private val promptProvider: BiometricPromptProvider,
) {
    fun create(): LoginStore =
        object :
            LoginStore,
            Store<LoginStore.Intent, LoginStore.State, LoginStore.Label> by storeFactory.create(
                name = "LoginStore",
                initialState = LoginStore.State(),
                bootstrapper = SimpleBootstrapper(Unit),
                executorFactory = ::ExecutorImpl,
                reducer = LoginReducer,
            ) {}

    private inner class ExecutorImpl :
        BaseExecutor<LoginStore.Intent, Unit, LoginStore.State, LoginMsg, LoginStore.Label>(session, mainContext) {
        // Kept out of State on purpose: the PIN never reaches the UI model or the logs.
        private var entered = ""
        private var wrongPins = 0

        override fun executeIntent(intent: LoginStore.Intent) {
            when (intent) {
                is LoginStore.Intent.EnterDigit -> {
                    if (state().inputEnabled) enterDigit(intent.digit)
                }

                LoginStore.Intent.DeleteDigit -> {
                    if (state().inputEnabled && entered.isNotEmpty()) {
                        entered = entered.dropLast(1)
                        dispatch(LoginMsg.Entered(entered.length))
                    }
                }

                LoginStore.Intent.UseBiometric -> {
                    if (state().inputEnabled) biometric()
                }

                LoginStore.Intent.ForgotPin, LoginStore.Intent.ConfirmLockout -> {
                    resetAndRegisterAgain()
                }
            }
        }

        override fun executeAction(action: Unit) {
            launchResult(block = { getBiometricUnlock(Unit) }) { dispatch(LoginMsg.BiometricUsable(it)) }
        }

        private fun enterDigit(digit: Int) {
            if (entered.length >= PinPolicy.LENGTH || digit !in DIGITS) return
            entered += digit.toString()
            dispatch(LoginMsg.Entered(entered.length))
            if (entered.length < PinPolicy.LENGTH) return
            val pin = entered
            entered = ""
            check(pin)
        }

        private fun check(pin: String) {
            launchResult(
                onStart = { dispatch(LoginMsg.Verifying) },
                // Storage unreadable: nothing to count against the customer, let them try again.
                onError = {
                    dispatch(LoginMsg.VerifyStopped)
                    dispatch(LoginMsg.Entered(0))
                },
                block = { verifyPin(pin) },
            ) { matches ->
                if (matches) {
                    unlockNow()
                } else {
                    wrongPins++
                    val left = PinPolicy.MAX_ATTEMPTS - wrongPins
                    if (left > 0) dispatch(LoginMsg.WrongPin(left)) else dispatch(LoginMsg.LockedOut)
                }
            }
        }

        private fun unlockNow() {
            launchResult(block = { unlock(Unit) }) { publish(LoginStore.Label.Unlocked) }
        }

        private fun biometric() {
            launchResult(
                onStart = { dispatch(LoginMsg.Verifying) },
                onError = { dispatch(LoginMsg.BiometricFailed) },
                block = { unlockWithBiometric(promptProvider.prompt()) },
            ) { publish(LoginStore.Label.Unlocked) }
        }

        private fun resetAndRegisterAgain() {
            // The session turns Expired: the root clears the stack back to Welcome.
            launchResult(block = { resetRegistration(Unit) }) {}
        }
    }
}

private val DIGITS = 0..9
