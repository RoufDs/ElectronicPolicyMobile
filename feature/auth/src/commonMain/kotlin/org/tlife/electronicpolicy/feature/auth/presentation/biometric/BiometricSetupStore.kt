package org.tlife.electronicpolicy.feature.auth.presentation.biometric

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store

/** 05b: offer face / fingerprint unlock once, right after the first PIN is saved. */
interface BiometricSetupStore :
    Store<BiometricSetupStore.Intent, BiometricSetupStore.State, BiometricSetupStore.Label> {
    sealed interface Intent {
        /** "เปิดใช้งาน": show the system prompt. */
        data object Enable : Intent

        /** "ไว้ทีหลัง" (and system Back): leave biometrics off. Always leaves, cancelling a pending prompt. */
        data object Later : Intent
    }

    data class State(
        /** The system prompt was requested: "เปิดใช้งาน" shows a spinner and ignores further taps. */
        val isEnabling: Boolean = false,
    )

    sealed interface Label {
        /** Answered either way (on, cancelled, failed or later): go to Main. */
        data object Finished : Label
    }
}

internal sealed interface BiometricSetupMsg {
    data object Enabling : BiometricSetupMsg
}

internal object BiometricSetupReducer : Reducer<BiometricSetupStore.State, BiometricSetupMsg> {
    override fun BiometricSetupStore.State.reduce(msg: BiometricSetupMsg): BiometricSetupStore.State =
        when (msg) {
            BiometricSetupMsg.Enabling -> copy(isEnabling = true)
        }
}
