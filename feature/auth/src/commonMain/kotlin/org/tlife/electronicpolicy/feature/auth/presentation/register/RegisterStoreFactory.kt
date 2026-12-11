package org.tlife.electronicpolicy.feature.auth.presentation.register

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.network.response.ApiErrorCode
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.register_error_birth_date_future
import org.tlife.electronicpolicy.core.resources.register_error_birth_date_invalid
import org.tlife.electronicpolicy.core.resources.register_error_citizen_id_invalid
import org.tlife.electronicpolicy.core.resources.register_error_citizen_id_length
import org.tlife.electronicpolicy.core.resources.register_error_customer_not_found
import org.tlife.electronicpolicy.core.resources.register_error_mobile_invalid
import org.tlife.electronicpolicy.core.resources.register_error_passport_invalid
import org.tlife.electronicpolicy.core.resources.register_locked
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.auth.domain.model.BirthDate
import org.tlife.electronicpolicy.feature.auth.domain.model.BirthDateError
import org.tlife.electronicpolicy.feature.auth.domain.model.BirthDateValidator
import org.tlife.electronicpolicy.feature.auth.domain.model.CitizenIdError
import org.tlife.electronicpolicy.feature.auth.domain.model.CitizenIdValidator
import org.tlife.electronicpolicy.feature.auth.domain.model.CustomerIdentity
import org.tlife.electronicpolicy.feature.auth.domain.model.DocumentType
import org.tlife.electronicpolicy.feature.auth.domain.model.InMemoryRegistrationGuard
import org.tlife.electronicpolicy.feature.auth.domain.model.MobileNumberValidator
import org.tlife.electronicpolicy.feature.auth.domain.model.PassportValidator
import org.tlife.electronicpolicy.feature.auth.domain.model.RegistrationGuard
import org.tlife.electronicpolicy.feature.auth.domain.usecase.VerifyCustomerUseCase
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock

internal class RegisterStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val clock: Clock,
    private val verifyCustomer: VerifyCustomerUseCase,
    private val guard: RegistrationGuard = InMemoryRegistrationGuard(),
) {
    fun create(): RegisterStore =
        object :
            RegisterStore,
            Store<RegisterStore.Intent, RegisterStore.State, RegisterStore.Label> by storeFactory.create(
                name = "RegisterStore",
                initialState = RegisterStore.State(),
                bootstrapper = SimpleBootstrapper(Unit),
                executorFactory = ::ExecutorImpl,
                reducer = RegisterReducer,
            ) {}

    private fun today(): BirthDate = BirthDate.today(clock.now())

    private inner class ExecutorImpl :
        BaseExecutor<RegisterStore.Intent, Unit, RegisterStore.State, RegisterMsg, RegisterStore.Label>(
            session,
            mainContext,
        ) {
        /** Restores the persisted lock and failure count (they outlive this screen). */
        override fun executeAction(action: Unit) {
            scope.launch {
                if (guard.lockedUntil() != null) dispatch(RegisterMsg.Locked(ErrorUi(Res.string.register_locked)))
                dispatch(RegisterMsg.FailureCount(guard.failureCount()))
            }
        }

        override fun executeIntent(intent: RegisterStore.Intent) {
            val state = state()
            when (intent) {
                is RegisterStore.Intent.ChangeDocumentType -> {
                    dispatch(RegisterMsg.DocumentTypeChanged(intent.type))
                }

                is RegisterStore.Intent.ChangeDocumentNo -> {
                    dispatch(RegisterMsg.DocumentNoChanged(normalizeDocumentNo(state.documentType, intent.value)))
                }

                is RegisterStore.Intent.ChangeBirthDate -> {
                    dispatch(RegisterMsg.BirthDateChanged(intent.date, birthDateError(intent.date, today())))
                }

                is RegisterStore.Intent.ChangeMobile -> {
                    dispatch(RegisterMsg.MobileChanged(intent.value.digits(MobileNumberValidator.LENGTH)))
                }

                // Validate when leaving a field the user has started typing in.
                RegisterStore.Intent.DocumentNoFocusLost -> {
                    if (state.documentNo.isNotEmpty()) {
                        dispatch(
                            RegisterMsg.FieldErrors(
                                documentNoError(state.documentType, state.documentNo),
                                state.birthDateError,
                                state.mobileError,
                            ),
                        )
                    }
                }

                RegisterStore.Intent.MobileFocusLost -> {
                    if (state.mobile.isNotEmpty()) {
                        dispatch(
                            RegisterMsg.FieldErrors(
                                state.documentNoError,
                                state.birthDateError,
                                mobileError(state.mobile),
                            ),
                        )
                    }
                }

                RegisterStore.Intent.Submit -> {
                    submit(state)
                }
            }
        }

        private fun submit(state: RegisterStore.State) {
            if (!state.canSubmit) return
            val birthDate = state.birthDate ?: return
            val documentNoError = documentNoError(state.documentType, state.documentNo)
            val birthDateError = birthDateError(birthDate, today())
            val mobileError = mobileError(state.mobile)
            if (documentNoError != null || birthDateError != null || mobileError != null) {
                dispatch(RegisterMsg.FieldErrors(documentNoError, birthDateError, mobileError))
                return
            }
            launchResult(
                onStart = { dispatch(RegisterMsg.Submitting) },
                onError = ::onSubmitError,
                block = {
                    verifyCustomer(CustomerIdentity(state.documentType, state.documentNo, birthDate, state.mobile))
                },
            ) {
                scope.launch { guard.clearFailures() }
                dispatch(RegisterMsg.Submitted)
                publish(RegisterStore.Label.OtpRequested)
            }
        }

        private fun onSubmitError(error: AppError) {
            when {
                error is AppError.AttemptExceeded -> {
                    scope.launch { guard.lock() }
                    dispatch(RegisterMsg.Locked(error.toErrorUi()))
                }

                error is AppError.Api && error.code == ApiErrorCode.CUSTOMER_NOT_FOUND -> {
                    scope.launch { dispatch(RegisterMsg.FailureCount(guard.recordFailure())) }
                    dispatch(RegisterMsg.SubmitFailed(error.toErrorUi(Res.string.register_error_customer_not_found)))
                }

                error is AppError.Validation -> {
                    val state = state()
                    dispatch(RegisterMsg.Submitted)
                    dispatch(
                        RegisterMsg.FieldErrors(
                            documentNoError(state.documentType, state.documentNo),
                            state.birthDate?.let { birthDateError(it, today()) },
                            mobileError(state.mobile),
                        ),
                    )
                }

                else -> {
                    dispatch(RegisterMsg.SubmitFailed(error.toErrorUi()))
                }
            }
        }
    }
}

private fun String.digits(max: Int): String = filter(Char::isDigit).take(max)

/** Citizen id: digits only (13). Passport: letters and digits only, upper-case (12). */
internal fun normalizeDocumentNo(type: DocumentType, raw: String): String =
    when (type) {
        DocumentType.CitizenId -> {
            raw.digits(CitizenIdValidator.LENGTH)
        }

        DocumentType.Passport -> {
            raw
                .filter {
                    it.isLetterOrDigit() && it.code < ASCII_LIMIT
                }.uppercase()
                .take(PassportValidator.MAX_LENGTH)
        }
    }

private const val ASCII_LIMIT = 128

internal fun documentNoError(type: DocumentType, value: String): StringResource? =
    when (type) {
        DocumentType.CitizenId -> {
            when (CitizenIdValidator.validate(value)) {
                null -> null
                CitizenIdError.Length -> Res.string.register_error_citizen_id_length
                CitizenIdError.Checksum -> Res.string.register_error_citizen_id_invalid
            }
        }

        DocumentType.Passport -> {
            if (PassportValidator.isValid(value)) null else Res.string.register_error_passport_invalid
        }
    }

internal fun birthDateError(date: BirthDate, today: BirthDate): StringResource? =
    when (BirthDateValidator.validate(date, today)) {
        null -> null
        BirthDateError.NotARealDate -> Res.string.register_error_birth_date_invalid
        BirthDateError.InFuture -> Res.string.register_error_birth_date_future
    }

internal fun mobileError(mobile: String): StringResource? =
    if (MobileNumberValidator.isValid(mobile)) null else Res.string.register_error_mobile_invalid
