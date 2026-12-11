package org.tlife.electronicpolicy.feature.consent

import org.tlife.electronicpolicy.core.resources.ErrorUi
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.consent_error_load
import org.tlife.electronicpolicy.feature.consent.domain.model.ConsentDocument
import org.tlife.electronicpolicy.feature.consent.domain.model.ConsentDocumentId
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ConsentMsg
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ConsentReducer
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ConsentStore
import org.tlife.electronicpolicy.feature.consent.presentation.consent.toUi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ConsentReducerTest {
    private val docs =
        listOf(
            toUi(ConsentDocument(ConsentDocumentId.TermsAndPrivacy, "1.1")),
            toUi(ConsentDocument(ConsentDocumentId.TermsAndPrivacy, "1.2")),
        )

    private fun ConsentStore.State.apply(vararg msgs: ConsentMsg): ConsentStore.State =
        msgs.fold(this) { state, msg -> with(ConsentReducer) { state.reduce(msg) } }

    private val loaded = ConsentStore.State().apply(ConsentMsg.Loaded(docs))

    @Test
    fun loadedSelectsFirstDocument() {
        assertFalse(loaded.isLoading)
        assertEquals(0, loaded.selectedIndex)
        assertEquals(2, loaded.documents.size)
    }

    @Test
    fun checkboxStaysLockedUntilReadToEnd() {
        assertFalse(loaded.canCheck)
        val read = loaded.apply(ConsentMsg.ReadToEnd(0))
        assertTrue(read.canCheck)
        assertFalse(read.canAccept)
        assertTrue(read.apply(ConsentMsg.Checked(0, true)).canAccept)
    }

    @Test
    fun acceptingMovesToNextPendingDocument() {
        val state =
            loaded.apply(
                ConsentMsg.ReadToEnd(0),
                ConsentMsg.Checked(0, true),
                ConsentMsg.Accepting,
                ConsentMsg.Accepted(0),
            )
        assertFalse(state.isAccepting)
        assertEquals(1, state.selectedIndex)
        assertTrue(state.documents[0].accepted)
        assertTrue(state.isLastPending)
    }

    @Test
    fun loadFailureKeepsErrorForRetry() {
        val error = ErrorUi(Res.string.consent_error_load, reference = "c3623b7c")
        val state = ConsentStore.State().apply(ConsentMsg.LoadFailed(error))
        assertFalse(state.isLoading)
        assertEquals(error, state.loadError)
        assertEquals(null, state.apply(ConsentMsg.Loading).loadError)
    }

    @Test
    fun acceptFailureClearsAcceptingFlag() {
        val error = ErrorUi(Res.string.consent_error_load)
        val state = loaded.apply(ConsentMsg.Accepting, ConsentMsg.AcceptFailed(error))
        assertFalse(state.isAccepting)
        assertEquals(error, state.acceptError)
    }
}
