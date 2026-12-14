package org.tlife.electronicpolicy.feature.settings.presentation.changepin

import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.core.security.pin.PinRules
import org.tlife.electronicpolicy.feature.settings.domain.usecase.SavePinUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.VerifyPinUseCase
import kotlin.coroutines.CoroutineContext

internal class ChangePinStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val verifyPin: VerifyPinUseCase,
    private val savePin: SavePinUseCase,
) {
    fun create(): ChangePinStore =
        object :
            ChangePinStore,
            Store<ChangePinStore.Intent, ChangePinStore.State, ChangePinStore.Label> by storeFactory.create(
                name = "ChangePinStore",
                initialState = ChangePinStore.State(),
                executorFactory = ::ExecutorImpl,
                reducer = ChangePinReducer,
            ) {}

    private inner class ExecutorImpl :
        BaseExecutor<
            ChangePinStore.Intent,
            Nothing,
            ChangePinStore.State,
            ChangePinMsg,
            ChangePinStore.Label,
        >(session, mainContext) {
        // Kept out of State on purpose: a PIN never reaches the UI model, the logs or any storage but PinStore.
        private var entered = ""
        private var oldPin = ""
        private var newPin = ""
        private var wrongPins = 0

        override fun executeIntent(intent: ChangePinStore.Intent) {
            when (intent) {
                is ChangePinStore.Intent.EnterDigit -> {
                    if (state().inputEnabled) enterDigit(intent.digit)
                }

                ChangePinStore.Intent.DeleteDigit -> {
                    if (state().inputEnabled && entered.isNotEmpty()) {
                        entered = entered.dropLast(1)
                        dispatch(ChangePinMsg.Entered(entered.length))
                    }
                }

                ChangePinStore.Intent.ConfirmLockout -> {
                    clearPins()
                    session.lock()
                }
            }
        }

        override fun dispose() {
            clearPins()
            super.dispose()
        }

        private fun clearPins() {
            entered = ""
            oldPin = ""
            newPin = ""
        }

        private fun enterDigit(digit: Int) {
            if (entered.length >= PinRules.LENGTH || digit !in DIGITS) return
            entered += digit.toString()
            dispatch(ChangePinMsg.Entered(entered.length))
            if (entered.length < PinRules.LENGTH) return
            val pin = entered
            entered = ""
            when (state().step) {
                ChangePinStore.Step.Old -> checkOld(pin)
                ChangePinStore.Step.New -> checkNew(pin)
                ChangePinStore.Step.Confirm -> checkConfirm(pin)
            }
        }

        private fun checkOld(pin: String) {
            launchResult(
                onStart = { dispatch(ChangePinMsg.Busy) },
                // Storage unreadable: nothing to count against the customer, let them try again.
                onError = { dispatch(ChangePinMsg.VerifyStopped) },
                block = { verifyPin(pin) },
            ) { matches ->
                if (matches) {
                    oldPin = pin
                    dispatch(ChangePinMsg.OldAccepted)
                } else {
                    wrongPins++
                    val left = PinRules.MAX_ATTEMPTS - wrongPins
                    if (left > 0) dispatch(ChangePinMsg.WrongOld(left)) else dispatch(ChangePinMsg.LockedOut)
                }
            }
        }

        private fun checkNew(pin: String) {
            when {
                !PinRules.isAcceptable(pin) -> {
                    dispatch(ChangePinMsg.NewRejected(ChangePinStore.Message.Weak))
                }

                pin == oldPin -> {
                    dispatch(ChangePinMsg.NewRejected(ChangePinStore.Message.SameAsOld))
                }

                else -> {
                    newPin = pin
                    dispatch(ChangePinMsg.NewAccepted)
                }
            }
        }

        private fun checkConfirm(pin: String) {
            if (pin != newPin) {
                newPin = ""
                dispatch(ChangePinMsg.Mismatch)
                return
            }
            launchResult(
                onStart = { dispatch(ChangePinMsg.Busy) },
                onError = {
                    newPin = ""
                    dispatch(ChangePinMsg.SaveFailed(it.toErrorUi()))
                },
                block = { savePin(pin) },
            ) {
                clearPins()
                dispatch(ChangePinMsg.Entered(0))
                publish(ChangePinStore.Label.Changed)
            }
        }
    }
}

private val DIGITS = 0..9
