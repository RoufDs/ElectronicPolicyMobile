package org.tlife.electronicpolicy.feature.auth.presentation.biometric

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store

/**
 * 05b: offer face / fingerprint unlock once, right after the first PIN is saved.
 *
 * The offer is also shown when the device has the hardware but nothing enrolled: "เปิดใช้งาน" then asks to
 * open the device's biometric settings, and when the user comes back the prompt runs if they enrolled one.
 */
interface BiometricSetupStore :
    Store<BiometricSetupStore.Intent, BiometricSetupStore.State, BiometricSetupStore.Label> {
    sealed interface Intent {
        /** "เปิดใช้งาน": show the system prompt, or the "set it up in Settings" dialog when none is enrolled. */
        data object Enable : Intent

        /** "ไว้ทีหลัง" (and system Back): leave biometrics off. Always leaves, cancelling a pending prompt. */
        data object Later : Intent

        /** Dialog "ไปตั้งค่า": open the device's biometric settings. */
        data object ConfirmOpenSettings : Intent

        /** Dialog "ยกเลิก": stay on the offer. */
        data object DismissSettingsDialog : Intent

        /** The app is back in the foreground (sent on resume). Ignored unless the user was sent to the settings. */
        data object ReturnedFromSettings : Intent
    }

    data class State(
        /** The system prompt was requested: "เปิดใช้งาน" shows a spinner and ignores further taps. */
        val isEnabling: Boolean = false,
        /** Nothing is enrolled on the device: asks whether to go to the device settings. */
        val showSettingsDialog: Boolean = false,
        /** The user was sent to the device settings and has not come back yet. */
        val isAwaitingSettings: Boolean = false,
    )

    sealed interface Label {
        /** Answered either way (on, cancelled, failed or later): go to Main. */
        data object Finished : Label
    }
}

internal sealed interface BiometricSetupMsg {
    data object Enabling : BiometricSetupMsg

    data object EnablingStopped : BiometricSetupMsg

    data object ShowSettingsDialog : BiometricSetupMsg

    data object HideSettingsDialog : BiometricSetupMsg

    data object OpenedSettings : BiometricSetupMsg

    data object ReturnedFromSettings : BiometricSetupMsg
}

internal object BiometricSetupReducer : Reducer<BiometricSetupStore.State, BiometricSetupMsg> {
    override fun BiometricSetupStore.State.reduce(msg: BiometricSetupMsg): BiometricSetupStore.State =
        when (msg) {
            BiometricSetupMsg.Enabling -> copy(isEnabling = true)
            BiometricSetupMsg.EnablingStopped -> copy(isEnabling = false)
            BiometricSetupMsg.ShowSettingsDialog -> copy(showSettingsDialog = true)
            BiometricSetupMsg.HideSettingsDialog -> copy(showSettingsDialog = false)
            BiometricSetupMsg.OpenedSettings -> copy(showSettingsDialog = false, isAwaitingSettings = true)
            BiometricSetupMsg.ReturnedFromSettings -> copy(isAwaitingSettings = false)
        }
}
