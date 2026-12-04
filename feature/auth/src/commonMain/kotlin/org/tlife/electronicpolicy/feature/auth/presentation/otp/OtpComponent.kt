package org.tlife.electronicpolicy.feature.auth.presentation.otp

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.tlife.electronicpolicy.core.navigation.AuthNav
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.otp_resent

/** 04 OTP: 6-digit code, resend countdown; success replaces the stack with PIN setup. */
class OtpComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: OtpStoreFactory,
    private val nav: AuthNav,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create() }
    private val scope = coroutineScope()
    private val messageChannel = Channel<StringResource>(Channel.BUFFERED)

    val state: StateFlow<OtpStore.State> = store.stateFlow(lifecycle)

    /** One-shot snackbar messages. */
    val messages: Flow<StringResource> = messageChannel.receiveAsFlow()

    init {
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    OtpStore.Label.Verified -> nav.openPinSetup()
                    OtpStore.Label.CodeResent -> messageChannel.trySend(Res.string.otp_resent)
                }
            }
        }
    }

    fun onIntent(intent: OtpStore.Intent) = store.accept(intent)

    fun onBack() = nav.back()
}
