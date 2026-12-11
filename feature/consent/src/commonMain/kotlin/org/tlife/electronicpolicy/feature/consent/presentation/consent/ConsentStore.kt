package org.tlife.electronicpolicy.feature.consent.presentation.consent

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.Store
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.StringResource
import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.feature.consent.domain.model.ConsentDocument

interface ConsentStore : Store<ConsentStore.Intent, ConsentStore.State, ConsentStore.Label> {
    sealed interface Intent {
        data class SelectDocument(val index: Int) : Intent

        /** The document card was scrolled to its end (or fits without scrolling). */
        data class ScrolledToEnd(val index: Int) : Intent

        data class ToggleAccepted(val checked: Boolean) : Intent

        data class ToggleMarketing(val checked: Boolean) : Intent

        data object Accept : Intent

        data object Retry : Intent
    }

    data class State(
        val documents: ImmutableList<ConsentDocumentUi> = persistentListOf(),
        val selectedIndex: Int = 0,
        val isLoading: Boolean = true,
        val isAccepting: Boolean = false,
        val loadError: ErrorUi? = null,
        val acceptError: ErrorUi? = null,
        val marketingOptIn: Boolean = false,
    ) {
        val selected: ConsentDocumentUi? get() = documents.getOrNull(selectedIndex)

        /** The checkbox unlocks only after the document was read to the end. */
        val canCheck: Boolean get() = selected?.let { it.readToEnd && !it.accepted } == true && !isAccepting

        val canAccept: Boolean get() = selected?.let { it.checked && !it.accepted } == true && !isAccepting

        val isLastPending: Boolean get() = documents.count { !it.accepted } <= 1
    }

    sealed interface Label {
        /** Every pending document is accepted (or none was pending): continue onboarding. */
        data object AllAccepted : Label
    }
}

/** Immutable UI model of one document; texts are resolved by the UI from these resources. */
data class ConsentDocumentUi(
    val document: ConsentDocument,
    val shortName: StringResource,
    val blocks: List<ConsentBlock>,
    val acceptLabel: List<LabelPart>,
    val readToEnd: Boolean = false,
    val checked: Boolean = false,
    val accepted: Boolean = false,
)

enum class ConsentBlockKind { Heading, Paragraph, Muted }

/** One block of the document text. [arg] fills the single `%1$s` of [text] (the end line shows the version). */
data class ConsentBlock(val kind: ConsentBlockKind, val text: StringResource, val arg: String? = null)

/** A piece of the accept-checkbox label; [bold] pieces name the documents. */
data class LabelPart(val text: StringResource, val bold: Boolean = false)

internal sealed interface ConsentMsg {
    data object Loading : ConsentMsg

    data class Loaded(val documents: List<ConsentDocumentUi>) : ConsentMsg

    data class LoadFailed(val error: ErrorUi) : ConsentMsg

    data class Selected(val index: Int) : ConsentMsg

    data class ReadToEnd(val index: Int) : ConsentMsg

    data class Checked(val index: Int, val checked: Boolean) : ConsentMsg

    data object Accepting : ConsentMsg

    data class Accepted(val index: Int) : ConsentMsg

    data class AcceptFailed(val error: ErrorUi) : ConsentMsg

    data class MarketingChanged(val optIn: Boolean) : ConsentMsg
}

internal object ConsentReducer : Reducer<ConsentStore.State, ConsentMsg> {
    override fun ConsentStore.State.reduce(msg: ConsentMsg): ConsentStore.State =
        when (msg) {
            ConsentMsg.Loading -> {
                copy(isLoading = true, loadError = null)
            }

            is ConsentMsg.Loaded -> {
                copy(
                    documents = msg.documents.toImmutableList(),
                    selectedIndex = 0,
                    isLoading = false,
                    loadError = null,
                )
            }

            is ConsentMsg.LoadFailed -> {
                copy(isLoading = false, loadError = msg.error)
            }

            is ConsentMsg.Selected -> {
                copy(selectedIndex = msg.index.coerceIn(0, (documents.size - 1).coerceAtLeast(0)), acceptError = null)
            }

            is ConsentMsg.ReadToEnd -> {
                updateDocument(msg.index) { it.copy(readToEnd = true) }
            }

            is ConsentMsg.Checked -> {
                updateDocument(msg.index) { it.copy(checked = msg.checked) }
            }

            ConsentMsg.Accepting -> {
                copy(isAccepting = true, acceptError = null)
            }

            is ConsentMsg.Accepted -> {
                val updated = updateDocument(msg.index) { it.copy(accepted = true) }
                val next = updated.documents.indexOfFirst { !it.accepted }
                updated.copy(isAccepting = false, selectedIndex = if (next >= 0) next else msg.index)
            }

            is ConsentMsg.AcceptFailed -> {
                copy(isAccepting = false, acceptError = msg.error)
            }

            is ConsentMsg.MarketingChanged -> {
                copy(marketingOptIn = msg.optIn)
            }
        }

    private fun ConsentStore.State.updateDocument(
        index: Int,
        transform: (ConsentDocumentUi) -> ConsentDocumentUi,
    ): ConsentStore.State =
        copy(
            documents = documents.mapIndexed { i, doc -> if (i == index) transform(doc) else doc }.toImmutableList(),
        )
}
