package org.tlife.electronicpolicy.feature.notification.presentation.inbox

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.feature.notification.domain.model.NoticeTarget
import org.tlife.electronicpolicy.feature.notification.domain.model.NoticeType

/** V6 16: the notification inbox. */
interface InboxStore : Store<InboxStore.Intent, InboxStore.State, InboxStore.Label> {
    sealed interface Intent {
        data object Refresh : Intent

        data class Open(val id: Long) : Intent

        data object ReadAll : Intent

        /** Close the promotion sheet. */
        data object CloseDetail : Intent

        /** "View details" in the promotion sheet: close it and go to the message's screen. */
        data object OpenDetailTarget : Intent
    }

    data class State(
        val isLoading: Boolean = true,
        val error: ErrorUi? = null,
        val items: List<NoticeUi> = emptyList(),
        /** Promotion whose sheet is open. */
        val detail: NoticeUi? = null,
    ) {
        val hasUnread: Boolean get() = items.any { !it.read }
        val showSkeleton: Boolean get() = isLoading && items.isEmpty()
        val isEmpty: Boolean get() = !isLoading && error == null && items.isEmpty()
    }

    sealed interface Label {
        /** The message was opened: go to its screen ([target] null = stay in the inbox). */
        data class OpenTarget(val target: NoticeTarget?) : Label
    }
}

/** A message ready to draw: the date is already formatted (CLAUDE.md: formatting happens in the Executor). */
data class NoticeUi(
    val id: Long,
    val type: NoticeType,
    val title: String,
    val body: String,
    val dateText: String,
    val read: Boolean,
    val imageUrl: String? = null,
    val hasTarget: Boolean = false,
) {
    val isPromo: Boolean get() = type == NoticeType.Promo
}

internal sealed interface InboxMsg {
    data object Loading : InboxMsg

    data object Refreshed : InboxMsg

    data class Failed(val error: ErrorUi) : InboxMsg

    data class Loaded(val items: List<NoticeUi>) : InboxMsg

    data class DetailShown(val item: NoticeUi) : InboxMsg

    data object DetailHidden : InboxMsg
}

internal object InboxReducer : Reducer<InboxStore.State, InboxMsg> {
    override fun InboxStore.State.reduce(msg: InboxMsg): InboxStore.State =
        when (msg) {
            InboxMsg.Loading -> {
                copy(isLoading = true, error = null)
            }

            InboxMsg.Refreshed -> {
                copy(isLoading = false, error = null)
            }

            is InboxMsg.Failed -> {
                copy(isLoading = false, error = msg.error)
            }

            is InboxMsg.Loaded -> {
                copy(
                    items = msg.items,
                    detail =
                        detail?.let { open ->
                            msg.items.firstOrNull {
                                it.id ==
                                    open.id
                            }
                        },
                )
            }

            is InboxMsg.DetailShown -> {
                copy(detail = msg.item)
            }

            InboxMsg.DetailHidden -> {
                copy(detail = null)
            }
        }
}
