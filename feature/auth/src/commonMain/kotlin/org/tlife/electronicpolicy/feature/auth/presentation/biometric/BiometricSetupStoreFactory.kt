package org.tlife.electronicpolicy.feature.auth.presentation.biometric

import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import kotlinx.coroutines.Job
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.security.biometric.BiometricAvailability
import org.tlife.electronicpolicy.feature.auth.domain.usecase.EnableBiometricUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.GetBiometricSupportUseCase
import org.tlife.electronicpolicy.feature.auth.domain.usecase.OpenBiometricSettingsUseCase
import kotlin.coroutines.CoroutineContext

internal class BiometricSetupStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val enableBiometric: EnableBiometricUseCase,
    private val getBiometricSupport: GetBiometricSupportUseCase,
    private val openBiometricSettings: OpenBiometricSettingsUseCase,
    private val promptProvider: BiometricPromptProvider,
) {
    fun create(): BiometricSetupStore =
        object :
            BiometricSetupStore,
            Store<BiometricSetupStore.Intent, BiometricSetupStore.State, BiometricSetupStore.Label> by storeFactory
                .create(
                    name = "BiometricSetupStore",
                    initialState = BiometricSetupStore.State(),
                    executorFactory = ::ExecutorImpl,
                    reducer = BiometricSetupReducer,
                ) {}

    private inner class ExecutorImpl :
        BaseExecutor<
            BiometricSetupStore.Intent,
            Nothing,
            BiometricSetupStore.State,
            BiometricSetupMsg,
            BiometricSetupStore.Label,
        >(session, mainContext) {
        private var enableJob: Job? = null

        override fun executeIntent(intent: BiometricSetupStore.Intent) {
            when (intent) {
                BiometricSetupStore.Intent.Enable -> {
                    if (!state().isEnabling) checkThenEnable()
                }

                BiometricSetupStore.Intent.Later -> {
                    // Always a way out: a prompt request the system dropped (e.g. the activity was recreated
                    // while stopped) would otherwise never return. Cancelling also closes a prompt still open.
                    enableJob?.cancel()
                    enableJob = null
                    publish(BiometricSetupStore.Label.Finished)
                }

                BiometricSetupStore.Intent.ConfirmOpenSettings -> {
                    openSettings()
                }

                BiometricSetupStore.Intent.DismissSettingsDialog -> {
                    dispatch(BiometricSetupMsg.HideSettingsDialog)
                }

                BiometricSetupStore.Intent.ReturnedFromSettings -> {
                    if (state().isAwaitingSettings) returnedFromSettings()
                }
            }
        }

        /** Asks the device again at tap time: the user may have enrolled (or removed) a face since the offer opened. */
        private fun checkThenEnable() {
            enableJob =
                launchResult(
                    onStart = { dispatch(BiometricSetupMsg.Enabling) },
                    onError = { publish(BiometricSetupStore.Label.Finished) },
                    block = { getBiometricSupport(Unit) },
                ) { availability ->
                    when (availability) {
                        BiometricAvailability.Available -> enable()
                        BiometricAvailability.NotEnrolled -> promptForSettings()
                        BiometricAvailability.Unavailable -> publish(BiometricSetupStore.Label.Finished)
                    }
                }
        }

        private fun promptForSettings() {
            dispatch(BiometricSetupMsg.EnablingStopped)
            dispatch(BiometricSetupMsg.ShowSettingsDialog)
        }

        private fun openSettings() {
            launchResult(
                onError = {
                    // No settings screen to open on this device: the offer cannot go any further.
                    dispatch(BiometricSetupMsg.HideSettingsDialog)
                    publish(BiometricSetupStore.Label.Finished)
                },
                block = { openBiometricSettings(Unit) },
            ) { dispatch(BiometricSetupMsg.OpenedSettings) }
        }

        /** Back from the device settings: run the prompt if something was enrolled, otherwise stay on the offer. */
        private fun returnedFromSettings() {
            dispatch(BiometricSetupMsg.ReturnedFromSettings)
            launchResult(
                onError = {},
                block = { getBiometricSupport(Unit) },
            ) { availability ->
                if (availability == BiometricAvailability.Available) enable()
            }
        }

        /**
         * Canvas note s3: success goes to Main with biometrics on; a cancelled or failed scan also goes to
         * Main, with biometrics left off (the flag is only written after a successful scan).
         */
        private fun enable() {
            enableJob =
                launchResult(
                    onStart = { dispatch(BiometricSetupMsg.Enabling) },
                    onError = { publish(BiometricSetupStore.Label.Finished) },
                    block = { enableBiometric(promptProvider.prompt()) },
                ) { publish(BiometricSetupStore.Label.Finished) }
        }
    }
}
