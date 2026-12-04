package org.tlife.electronicpolicy.feature.auth.presentation.biometric

import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import kotlinx.coroutines.Job
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.feature.auth.domain.usecase.EnableBiometricUseCase
import kotlin.coroutines.CoroutineContext

internal class BiometricSetupStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val enableBiometric: EnableBiometricUseCase,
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
                    if (!state().isEnabling) enable()
                }

                BiometricSetupStore.Intent.Later -> {
                    // Always a way out: a prompt request the system dropped (e.g. the activity was recreated
                    // while stopped) would otherwise never return. Cancelling also closes a prompt still open.
                    enableJob?.cancel()
                    enableJob = null
                    publish(BiometricSetupStore.Label.Finished)
                }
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
