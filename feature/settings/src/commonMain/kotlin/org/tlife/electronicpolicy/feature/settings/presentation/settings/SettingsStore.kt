package org.tlife.electronicpolicy.feature.settings.presentation.settings

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.feature.settings.domain.model.BiometricState
import org.tlife.electronicpolicy.feature.settings.domain.model.NotificationKind
import org.tlife.electronicpolicy.feature.settings.domain.model.NotificationPrefs
import org.tlife.electronicpolicy.feature.settings.domain.model.UserSettings
import org.tlife.electronicpolicy.feature.settings.domain.model.with

/** V6 35: profile, security, notification and consent settings, language, cancel account and logout. */
internal interface SettingsStore : Store<SettingsStore.Intent, SettingsStore.State, SettingsStore.Label> {
    sealed interface Intent {
        /** Explicit retry after the first load failed. */
        data object Retry : Intent

        data class ToggleNotification(val kind: NotificationKind, val on: Boolean) : Intent

        data class ToggleMarketing(val on: Boolean) : Intent

        data class ToggleBiometric(val on: Boolean) : Intent

        /** Sent on resume: the customer may have enrolled a face in the device settings meanwhile. */
        data object RefreshBiometric : Intent

        /** Dialog "ไปตั้งค่า". */
        data object ConfirmOpenBiometricSettings : Intent

        data object DismissBiometricDialog : Intent

        /** "ออกจากระบบ" confirmed: lock the session (the root shows the PIN screen). */
        data object Logout : Intent

        data object OpenChangePin : Intent

        data object OpenCancelAccount : Intent

        data object OpenChangeInfo : Intent

        data object OpenTerms : Intent
    }

    data class State(
        val isLoading: Boolean = true,
        /** true once the settings were fetched; before that a load shows the skeleton. */
        val loaded: Boolean = false,
        val error: ErrorUi? = null,
        val profile: ProfileUi = ProfileUi(),
        val notifications: NotificationPrefs = NotificationPrefs(),
        val marketing: Boolean = false,
        val termsVersion: String = "",
        /** Already formatted (Buddhist era dd/MM/yyyy). */
        val termsDate: String = "",
        /** A PUT for the four notification switches is in flight: they stay disabled until it answers. */
        val savingNotifications: Boolean = false,
        val savingMarketing: Boolean = false,
        val biometric: BiometricUi = BiometricUi(),
    ) {
        val showSkeleton: Boolean get() = isLoading && !loaded
    }

    /** Name and masked contact line, ready to draw. */
    data class ProfileUi(val initial: String = "", val name: String = "", val contact: String = "")

    data class BiometricUi(
        /** The device has a biometric feature (enrolled or not): otherwise the whole row is hidden. */
        val visible: Boolean = false,
        val on: Boolean = false,
        /** The availability check or the system prompt is running. */
        val busy: Boolean = false,
        /** Nothing is enrolled on the device: asks whether to go to the device settings. */
        val showSettingsDialog: Boolean = false,
        /** The customer was sent to the device settings and has not come back yet. */
        val awaitingSettings: Boolean = false,
    )

    sealed interface Label {
        /** A save or the biometric step failed; the screen shows it as a snackbar. */
        data class Failed(val error: ErrorUi) : Label

        data object OpenChangePin : Label

        data object OpenCancelAccount : Label

        data object OpenChangeInfo : Label

        data object OpenTerms : Label
    }
}

internal sealed interface SettingsMsg {
    data object Loading : SettingsMsg

    data class Failed(val error: ErrorUi) : SettingsMsg

    data class Loaded(val settings: UserSettings, val termsDate: String) : SettingsMsg

    /** Optimistic: shows the new choice and blocks the switch group until the save answers. */
    data class NotificationChanged(val kind: NotificationKind, val on: Boolean) : SettingsMsg

    data object NotificationsSaved : SettingsMsg

    /** The save failed: back to what the backend still has. */
    data class NotificationsRolledBack(val previous: NotificationPrefs) : SettingsMsg

    data class MarketingChanged(val on: Boolean) : SettingsMsg

    data object MarketingSaved : SettingsMsg

    data class MarketingRolledBack(val previous: Boolean) : SettingsMsg

    data class BiometricStateRead(val state: BiometricState) : SettingsMsg

    data object BiometricBusy : SettingsMsg

    data object BiometricIdle : SettingsMsg

    data object BiometricEnabled : SettingsMsg

    data object BiometricDisabled : SettingsMsg

    data object ShowBiometricDialog : SettingsMsg

    data object HideBiometricDialog : SettingsMsg

    data object OpenedBiometricSettings : SettingsMsg

    data object ReturnedFromBiometricSettings : SettingsMsg
}

internal object SettingsReducer : Reducer<SettingsStore.State, SettingsMsg> {
    override fun SettingsStore.State.reduce(msg: SettingsMsg): SettingsStore.State =
        when (msg) {
            SettingsMsg.Loading -> copy(isLoading = true, error = null)
            is SettingsMsg.Failed -> copy(isLoading = false, error = msg.error)
            is SettingsMsg.Loaded -> loaded(msg)
            else -> reducePreferences(msg)
        }

    private fun SettingsStore.State.loaded(msg: SettingsMsg.Loaded): SettingsStore.State =
        copy(
            isLoading = false,
            loaded = true,
            error = null,
            profile =
                SettingsStore.ProfileUi(
                    initial = msg.settings.firstName.take(1),
                    name = msg.settings.fullName,
                    contact = "${msg.settings.maskedPhone} • ${msg.settings.maskedEmail}",
                ),
            notifications = msg.settings.notifications,
            marketing = msg.settings.marketingConsent,
            termsVersion = msg.settings.termsVersion,
            termsDate = msg.termsDate,
        )

    private fun SettingsStore.State.reducePreferences(msg: SettingsMsg): SettingsStore.State =
        when (msg) {
            is SettingsMsg.NotificationChanged -> {
                copy(notifications = notifications.with(msg.kind, msg.on), savingNotifications = true)
            }

            SettingsMsg.NotificationsSaved -> {
                copy(savingNotifications = false)
            }

            is SettingsMsg.NotificationsRolledBack -> {
                copy(notifications = msg.previous, savingNotifications = false)
            }

            is SettingsMsg.MarketingChanged -> {
                copy(marketing = msg.on, savingMarketing = true)
            }

            SettingsMsg.MarketingSaved -> {
                copy(savingMarketing = false)
            }

            is SettingsMsg.MarketingRolledBack -> {
                copy(marketing = msg.previous, savingMarketing = false)
            }

            else -> {
                copy(biometric = biometric.reduce(msg))
            }
        }

    private fun SettingsStore.BiometricUi.reduce(msg: SettingsMsg): SettingsStore.BiometricUi =
        when (msg) {
            is SettingsMsg.BiometricStateRead -> copy(visible = msg.state.visible, on = msg.state.switchOn)
            SettingsMsg.BiometricBusy -> copy(busy = true)
            SettingsMsg.BiometricIdle -> copy(busy = false)
            SettingsMsg.BiometricEnabled -> copy(visible = true, on = true, busy = false)
            SettingsMsg.BiometricDisabled -> copy(on = false, busy = false)
            SettingsMsg.ShowBiometricDialog -> copy(busy = false, showSettingsDialog = true)
            SettingsMsg.HideBiometricDialog -> copy(showSettingsDialog = false)
            SettingsMsg.OpenedBiometricSettings -> copy(showSettingsDialog = false, awaitingSettings = true)
            SettingsMsg.ReturnedFromBiometricSettings -> copy(awaitingSettings = false)
            else -> this
        }
}
