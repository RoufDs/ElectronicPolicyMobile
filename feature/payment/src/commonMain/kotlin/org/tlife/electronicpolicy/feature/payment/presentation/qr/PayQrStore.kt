package org.tlife.electronicpolicy.feature.payment.presentation.qr

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.feature.payment.presentation.common.BillQrUi

/** V6 31: the Bill Payment QR of one due premium. */
internal interface PayQrStore : Store<PayQrStore.Intent, PayQrStore.State, PayQrStore.Label> {
    sealed interface Intent {
        /**
         * Creating the QR is a POST and is never retried automatically: after a failure the customer chooses to
         * try again. Ignored while a request is in flight or when there is nothing to retry.
         */
        data object Retry : Intent

        /** Saving the QR image is simulated: it only asks the screen to show a toast. */
        data object SaveImage : Intent

        /** Mock backend only: pretend the customer paid through a banking app. */
        data object SimulateScan : Intent

        data object DismissNotice : Intent
    }

    data class State(
        val policyNo: String = "",
        val qr: BillQrUi? = null,
        val isLoading: Boolean = true,
        val error: ErrorUi? = null,
        /** The demo caption and the "simulate scan" button exist only with the mock backend. */
        val isMock: Boolean = false,
        val scanning: Boolean = false,
        /** A failed demo scan; the QR stays on screen. */
        val notice: ErrorUi? = null,
    ) {
        val showSkeleton: Boolean get() = isLoading && qr == null
    }

    sealed interface Label {
        data object ImageSaved : Label

        data object Paid : Label
    }
}

internal sealed interface PayQrMsg {
    data object Loading : PayQrMsg

    data class Failed(val error: ErrorUi) : PayQrMsg

    data class Loaded(val qr: BillQrUi) : PayQrMsg

    data class Scanning(val scanning: Boolean) : PayQrMsg

    data class Notice(val error: ErrorUi?) : PayQrMsg
}

internal object PayQrReducer : Reducer<PayQrStore.State, PayQrMsg> {
    override fun PayQrStore.State.reduce(msg: PayQrMsg): PayQrStore.State =
        when (msg) {
            PayQrMsg.Loading -> copy(isLoading = true, error = null)
            is PayQrMsg.Failed -> copy(isLoading = false, error = msg.error)
            is PayQrMsg.Loaded -> copy(isLoading = false, error = null, qr = msg.qr)
            is PayQrMsg.Scanning -> copy(scanning = msg.scanning, notice = null)
            is PayQrMsg.Notice -> copy(scanning = false, notice = msg.error)
        }
}
