package org.tlife.electronicpolicy.feature.auth.presentation.pin

import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import org.tlife.electronicpolicy.core.common.result.flatMap
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.pin_error_mismatch
import org.tlife.electronicpolicy.core.resources.pin_error_weak
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.core.security.biometric.BiometricAvailability
import org.tlife.electronicpolicy.feature.auth.domain.model.PinPolicy
import org.tlife.electronicpolicy.feature.auth.domain.model.RegistrationDraft
import org.tlife.electronicpolicy.feature.auth.domain.usecase.CompleteOnboardingUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.GetBiometricSupportUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.SetPinUseCase
import kotlin.coroutines.CoroutineContext

internal class PinSetupStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val setPin: SetPinUseCase,
    private val completeOnboarding: CompleteOnboardingUseCase,
    private val getBiometricSupport: GetBiometricSupportUseCase,
    private val draft: RegistrationDraft = RegistrationDraft(),
) {
    fun create(): PinSetupStore =
        object :
            PinSetupStore,
            Store<PinSetupStore.Intent, PinSetupStore.State, PinSetupStore.Label> by storeFactory.create(
                name = "PinSetupStore",
                initialState = PinSetupStore.State(),
                executorFactory = ::ExecutorImpl,
                reducer = PinSetupReducer,
            ) {}

    private inner class ExecutorImpl :
        BaseExecutor<PinSetupStore.Intent, Nothing, PinSetupStore.State, PinMsg, PinSetupStore.Label>(
            session,
            mainContext,
        ) {
        // Kept out of State on purpose: the PIN never reaches the UI model or the logs.
        private var entered = ""
        private var firstPin: String? = null

        override fun executeIntent(intent: PinSetupStore.Intent) {
            if (!state().inputEnabled) return
            when (intent) {
                is PinSetupStore.Intent.EnterDigit -> {
                    enterDigit(intent.digit)
                }

                PinSetupStore.Intent.DeleteDigit -> {
                    if (entered.isNotEmpty()) {
                        entered = entered.dropLast(1)
                        dispatch(PinMsg.Entered(entered.length))
                    }
                }
            }
        }

        private fun enterDigit(digit: Int) {
            if (entered.length >= PinPolicy.LENGTH || digit !in DIGITS) return
            entered += digit.toString()
            dispatch(PinMsg.Entered(entered.length))
            if (entered.length < PinPolicy.LENGTH) return

            val pin = entered
            entered = ""
            val first = firstPin
            when {
                first == null && !PinPolicy.isAcceptable(pin, draft.birthDate) -> {
                    dispatch(PinMsg.Rejected(ErrorUi(Res.string.pin_error_weak)))
                }

                first == null -> {
                    firstPin = pin
                    dispatch(PinMsg.ConfirmPhase)
                }

                first != pin -> {
                    firstPin = null
                    dispatch(PinMsg.Rejected(ErrorUi(Res.string.pin_error_mismatch)))
                }

                else -> {
                    save(pin)
                }
            }
        }

        /**
         * Saving the PIN finishes onboarding right away (the session becomes Active, so auto-lock applies
         * even while the 05b offer is on screen). Only then is the device asked about biometrics.
         * completeOnboarding and getBiometricSupport never fail, so onError always means "PIN not saved".
         */
        private fun save(pin: String) {
            launchResult(
                onStart = { dispatch(PinMsg.Saving) },
                onError = { error ->
                    firstPin = null
                    dispatch(PinMsg.SaveFailed(error.toErrorUi()))
                },
                block = {
                    setPin(pin)
                        .flatMap { completeOnboarding(Unit) }
                        .flatMap { getBiometricSupport(Unit) }
                },
            ) { availability ->
                draft.clear()
                // NotEnrolled is offered too: the offer can send the user to the device settings to enrol.
                val offer = availability != BiometricAvailability.Unavailable
                publish(if (offer) PinSetupStore.Label.OfferBiometric else PinSetupStore.Label.Finished)
            }
        }
    }
}

private val DIGITS = 0..9
