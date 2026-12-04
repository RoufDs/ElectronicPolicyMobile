package org.tlife.electronicpolicy.feature.auth.presentation.register

import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import org.jetbrains.compose.resources.StringResource
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.network.response.ApiErrorCode
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.register_error_citizen_id_invalid
import org.tlife.electronicpolicy.core.resources.register_error_citizen_id_length
import org.tlife.electronicpolicy.core.resources.register_error_customer_not_found
import org.tlife.electronicpolicy.core.resources.register_error_mobile_invalid
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.auth.domain.model.CitizenIdError
import org.tlife.electronicpolicy.feature.auth.domain.model.CitizenIdValidator
import org.tlife.electronicpolicy.feature.auth.domain.model.CustomerIdentity
import org.tlife.electronicpolicy.feature.auth.domain.model.MobileNumberValidator
import org.tlife.electronicpolicy.feature.auth.domain.usecase.VerifyCustomerUseCase
import kotlin.coroutines.CoroutineContext

internal class RegisterStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val verifyCustomer: VerifyCustomerUseCase,
) {
    fun create(): RegisterStore =
        object :
            RegisterStore,
            Store<RegisterStore.Intent, RegisterStore.State, RegisterStore.Label> by storeFactory.create(
                name = "RegisterStore",
                initialState = RegisterStore.State(),
                executorFactory = ::ExecutorImpl,
                reducer = RegisterReducer,
            ) {}

    private inner class ExecutorImpl :
        BaseExecutor<RegisterStore.Intent, Nothing, RegisterStore.State, RegisterMsg, RegisterStore.Label>(
            session,
            mainContext,
        ) {
        override fun executeIntent(intent: RegisterStore.Intent) {
            val state = state()
            when (intent) {
                is RegisterStore.Intent.ChangeCitizenId -> {
                    dispatch(RegisterMsg.CitizenIdChanged(intent.value.digits(CitizenIdValidator.LENGTH)))
                }

                is RegisterStore.Intent.ChangeMobile -> {
                    dispatch(RegisterMsg.MobileChanged(intent.value.digits(MobileNumberValidator.LENGTH)))
                }

                // Validate when leaving a field the user has started typing in.
                RegisterStore.Intent.CitizenIdFocusLost -> {
                    if (state.citizenId.isNotEmpty()) {
                        dispatch(RegisterMsg.FieldErrors(citizenIdError(state.citizenId), state.mobileError))
                    }
                }

                RegisterStore.Intent.MobileFocusLost -> {
                    if (state.mobile.isNotEmpty()) {
                        dispatch(RegisterMsg.FieldErrors(state.citizenIdError, mobileError(state.mobile)))
                    }
                }

                RegisterStore.Intent.Submit -> {
                    submit(state)
                }
            }
        }

        private fun submit(state: RegisterStore.State) {
            if (!state.canSubmit) return
            val citizenIdError = citizenIdError(state.citizenId)
            val mobileError = mobileError(state.mobile)
            if (citizenIdError != null || mobileError != null) {
                dispatch(RegisterMsg.FieldErrors(citizenIdError, mobileError))
                return
            }
            launchResult(
                onStart = { dispatch(RegisterMsg.Submitting) },
                onError = ::onSubmitError,
                block = { verifyCustomer(CustomerIdentity(state.citizenId, state.mobile)) },
            ) {
                dispatch(RegisterMsg.Submitted)
                publish(RegisterStore.Label.OtpRequested)
            }
        }

        private fun onSubmitError(error: AppError) {
            when {
                error is AppError.AttemptExceeded -> {
                    dispatch(RegisterMsg.Locked(error.toErrorUi()))
                }

                error is AppError.Api && error.code == ApiErrorCode.CUSTOMER_NOT_FOUND -> {
                    dispatch(RegisterMsg.SubmitFailed(error.toErrorUi(Res.string.register_error_customer_not_found)))
                }

                error is AppError.Validation -> {
                    val state = state()
                    dispatch(RegisterMsg.Submitted)
                    dispatch(RegisterMsg.FieldErrors(citizenIdError(state.citizenId), mobileError(state.mobile)))
                }

                else -> {
                    dispatch(RegisterMsg.SubmitFailed(error.toErrorUi()))
                }
            }
        }
    }
}

private fun String.digits(max: Int): String = filter(Char::isDigit).take(max)

internal fun citizenIdError(citizenId: String): StringResource? =
    when (CitizenIdValidator.validate(citizenId)) {
        null -> null
        CitizenIdError.Length -> Res.string.register_error_citizen_id_length
        CitizenIdError.Checksum -> Res.string.register_error_citizen_id_invalid
    }

internal fun mobileError(mobile: String): StringResource? =
    if (MobileNumberValidator.isValid(mobile)) null else Res.string.register_error_mobile_invalid
