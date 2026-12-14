package org.tlife.electronicpolicy.feature.contact.presentation.contact

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.feature.contact.domain.model.ContactChannels

/** V6 34: contact channels from Back Office. Works before and after login (it needs no session). */
internal interface ContactStore : Store<ContactStore.Intent, ContactStore.State, ContactStore.Label> {
    sealed interface Intent {
        data object Refresh : Intent

        /** [url] is a validated `https:` or `tel:` URI taken from a [ChannelUi]. */
        data class Open(val url: String) : Intent
    }

    data class State(
        val channels: List<ChannelUi> = emptyList(),
        val isLoading: Boolean = true,
        val error: ErrorUi? = null,
    ) {
        val showSkeleton: Boolean get() = isLoading && channels.isEmpty()
        val isEmpty: Boolean get() = !isLoading && error == null && channels.isEmpty()
    }

    sealed interface Label {
        data class OpenLink(val url: String) : Label
    }
}

internal enum class ChannelKind { Call, Web, Line, Complaint }

/**
 * A tappable channel. [url] is what a tap opens; [phone] is the number shown on the call card, [hoursText] the
 * opening hours from the backend (null = default text). The complaint card also has [hotlineText]/[hotlineUrl].
 */
internal data class ChannelUi(
    val kind: ChannelKind,
    val url: String,
    val phone: String? = null,
    val hoursText: String? = null,
    val hotlineText: String? = null,
    val hotlineUrl: String? = null,
)

internal sealed interface ContactMsg {
    data object Loading : ContactMsg

    data class Failed(val error: ErrorUi) : ContactMsg

    data class Loaded(val channels: List<ChannelUi>) : ContactMsg
}

internal fun ContactChannels.toUi(): List<ChannelUi> =
    listOfNotNull(
        callCenter?.let { ChannelUi(ChannelKind.Call, it.uri, phone = it.display, hoursText = it.hoursText) },
        contactUrl?.let { ChannelUi(ChannelKind.Web, it) },
        lineUrl?.let { ChannelUi(ChannelKind.Line, it) },
        complaintUrl?.let {
            ChannelUi(
                ChannelKind.Complaint,
                it,
                hotlineText = regulatorPhone?.display,
                hotlineUrl = regulatorPhone?.uri,
            )
        },
    )

internal object ContactReducer : Reducer<ContactStore.State, ContactMsg> {
    override fun ContactStore.State.reduce(msg: ContactMsg): ContactStore.State =
        when (msg) {
            ContactMsg.Loading -> copy(isLoading = true, error = null)
            is ContactMsg.Failed -> copy(isLoading = false, error = msg.error)
            is ContactMsg.Loaded -> copy(isLoading = false, error = null, channels = msg.channels)
        }
}
