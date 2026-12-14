package org.tlife.electronicpolicy.feature.settings.presentation.settings

import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.error.BiometricFailure
import org.tlife.electronicpolicy.core.common.format.formatThaiDate
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.mvi.BaseExecutor
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.core.security.biometric.BiometricAvailability
import org.tlife.electronicpolicy.feature.settings.domain.model.NotificationKind
import org.tlife.electronicpolicy.feature.settings.domain.model.with
import org.tlife.electronicpolicy.feature.settings.domain.usecase.DisableBiometricUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.EnableBiometricUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.GetBiometricStateUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.GetSettingsUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.OpenBiometricSettingsUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.SaveMarketingConsentUseCase
import org.tlife.electronicpolicy.feature.settings.domain.usecase.SaveNotificationsUseCase
import org.tlife.electronicpolicy.feature.settings.presentation.common.BiometricPromptProvider
import kotlin.coroutines.CoroutineContext

internal class SettingsUseCases(
    val getSettings: GetSettingsUseCase,
    val saveNotifications: SaveNotificationsUseCase,
    val saveMarketing: SaveMarketingConsentUseCase,
    val getBiometricState: GetBiometricStateUseCase,
    val enableBiometric: EnableBiometricUseCase,
    val disableBiometric: DisableBiometricUseCase,
    val openBiometricSettings: OpenBiometricSettingsUseCase,
)

internal class SettingsStoreFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val useCases: SettingsUseCases,
    private val promptProvider: BiometricPromptProvider,
) {
    fun create(): SettingsStore =
        object :
            SettingsStore,
            Store<SettingsStore.Intent, SettingsStore.State, SettingsStore.Label> by storeFactory.create(
                name = "SettingsStore",
                initialState = SettingsStore.State(),
                bootstrapper = SimpleBootstrapper(Unit),
                executorFactory = ::ExecutorImpl,
                reducer = SettingsReducer,
            ) {}

    @Suppress("TooManyFunctions") // one small function per setting
    private inner class ExecutorImpl :
        BaseExecutor<SettingsStore.Intent, Unit, SettingsStore.State, SettingsMsg, SettingsStore.Label>(
            session,
            mainContext,
        ) {
        override fun executeAction(action: Unit) {
            load()
            refreshBiometric()
        }

        override fun executeIntent(intent: SettingsStore.Intent) {
            when (intent) {
                SettingsStore.Intent.Retry -> load()
                is SettingsStore.Intent.ToggleNotification -> toggleNotification(intent.kind, intent.on)
                is SettingsStore.Intent.ToggleMarketing -> toggleMarketing(intent.on)
                is SettingsStore.Intent.ToggleBiometric -> toggleBiometric(intent.on)
                SettingsStore.Intent.RefreshBiometric -> refreshBiometric()
                SettingsStore.Intent.ConfirmOpenBiometricSettings -> openBiometricSettings()
                SettingsStore.Intent.DismissBiometricDialog -> dispatch(SettingsMsg.HideBiometricDialog)
                SettingsStore.Intent.Logout -> session.lock()
                SettingsStore.Intent.OpenChangePin -> publish(SettingsStore.Label.OpenChangePin)
                SettingsStore.Intent.OpenCancelAccount -> publish(SettingsStore.Label.OpenCancelAccount)
                SettingsStore.Intent.OpenChangeInfo -> publish(SettingsStore.Label.OpenChangeInfo)
                SettingsStore.Intent.OpenTerms -> publish(SettingsStore.Label.OpenTerms)
            }
        }

        private fun load() {
            launchResult(
                onStart = { dispatch(SettingsMsg.Loading) },
                onError = { dispatch(SettingsMsg.Failed(it.toErrorUi())) },
                block = { useCases.getSettings(Unit) },
            ) { settings -> dispatch(SettingsMsg.Loaded(settings, formatThaiDate(settings.termsAcceptedAt))) }
        }

        // ---- notifications and consent: optimistic, rolled back when the save fails

        private fun toggleNotification(kind: NotificationKind, on: Boolean) {
            val current = state()
            if (!current.loaded || current.savingNotifications) return
            val previous = current.notifications
            val next = previous.with(kind, on)
            if (next == previous) return
            dispatch(SettingsMsg.NotificationChanged(kind, on))
            launchResult(
                onError = {
                    dispatch(SettingsMsg.NotificationsRolledBack(previous))
                    publish(SettingsStore.Label.Failed(it.toErrorUi()))
                },
                block = { useCases.saveNotifications(next) },
            ) { dispatch(SettingsMsg.NotificationsSaved) }
        }

        private fun toggleMarketing(on: Boolean) {
            val current = state()
            if (!current.loaded || current.savingMarketing || current.marketing == on) return
            val previous = current.marketing
            dispatch(SettingsMsg.MarketingChanged(on))
            launchResult(
                onError = {
                    dispatch(SettingsMsg.MarketingRolledBack(previous))
                    publish(SettingsStore.Label.Failed(it.toErrorUi()))
                },
                block = { useCases.saveMarketing(on) },
            ) { dispatch(SettingsMsg.MarketingSaved) }
        }

        // ---- face / fingerprint

        private fun toggleBiometric(on: Boolean) {
            if (state().biometric.busy) return
            if (on) {
                checkThenEnable()
            } else {
                launchResult(block = { useCases.disableBiometric(Unit) }) { dispatch(SettingsMsg.BiometricDisabled) }
            }
        }

        /** Asks the device again at tap time: the face may have been enrolled or removed since the screen opened. */
        private fun checkThenEnable() {
            launchResult(
                onStart = { dispatch(SettingsMsg.BiometricBusy) },
                onError = {
                    dispatch(SettingsMsg.BiometricIdle)
                    publish(SettingsStore.Label.Failed(it.toErrorUi()))
                },
                block = { useCases.getBiometricState(Unit) },
            ) { biometric ->
                when (biometric.availability) {
                    BiometricAvailability.Available -> {
                        authenticateAndEnable()
                    }

                    BiometricAvailability.NotEnrolled -> {
                        dispatch(SettingsMsg.ShowBiometricDialog)
                    }

                    BiometricAvailability.Unavailable -> {
                        dispatch(SettingsMsg.BiometricStateRead(biometric))
                        dispatch(SettingsMsg.BiometricIdle)
                    }
                }
            }
        }

        /** One system prompt proves it works; a cancelled or failed scan leaves the switch off. */
        private fun authenticateAndEnable() {
            launchResult(
                onStart = { dispatch(SettingsMsg.BiometricBusy) },
                onError = { error ->
                    dispatch(SettingsMsg.BiometricIdle)
                    if (!error.isCancelled()) publish(SettingsStore.Label.Failed(error.toErrorUi()))
                },
                block = { useCases.enableBiometric(promptProvider.prompt()) },
            ) { dispatch(SettingsMsg.BiometricEnabled) }
        }

        private fun openBiometricSettings() {
            launchResult(
                onError = {
                    // No settings screen to open on this device.
                    dispatch(SettingsMsg.HideBiometricDialog)
                    publish(SettingsStore.Label.Failed(it.toErrorUi()))
                },
                block = { useCases.openBiometricSettings(Unit) },
            ) { dispatch(SettingsMsg.OpenedBiometricSettings) }
        }

        /**
         * Reads what the device offers (also on every resume). Back from the device settings, the prompt runs when
         * something was enrolled, otherwise the switch just stays off.
         */
        private fun refreshBiometric() {
            if (state().biometric.busy) return
            launchResult(block = { useCases.getBiometricState(Unit) }) { biometric ->
                dispatch(SettingsMsg.BiometricStateRead(biometric))
                if (state().biometric.awaitingSettings) {
                    dispatch(SettingsMsg.ReturnedFromBiometricSettings)
                    if (biometric.availability == BiometricAvailability.Available && !biometric.enabled) {
                        authenticateAndEnable()
                    }
                }
            }
        }

        private fun AppError.isCancelled(): Boolean = this is AppError.Biometric && reason == BiometricFailure.Cancelled
    }
}
