package org.tlife.electronicpolicy.feature.policy

import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.resources.toErrorUi
import org.tlife.electronicpolicy.feature.policy.presentation.PolicyCardUi
import org.tlife.electronicpolicy.feature.policy.presentation.card.CardAction
import org.tlife.electronicpolicy.feature.policy.presentation.card.PolicyCardMsg
import org.tlife.electronicpolicy.feature.policy.presentation.card.PolicyCardReducer
import org.tlife.electronicpolicy.feature.policy.presentation.card.PolicyCardStore
import org.tlife.electronicpolicy.feature.policy.presentation.info.DownloadState
import org.tlife.electronicpolicy.feature.policy.presentation.info.PolicyInfoMsg
import org.tlife.electronicpolicy.feature.policy.presentation.info.PolicyInfoReducer
import org.tlife.electronicpolicy.feature.policy.presentation.info.PolicyInfoStore
import org.tlife.electronicpolicy.feature.policy.presentation.policies.PoliciesMsg
import org.tlife.electronicpolicy.feature.policy.presentation.policies.PoliciesReducer
import org.tlife.electronicpolicy.feature.policy.presentation.policies.PoliciesStore
import org.tlife.electronicpolicy.feature.policy.presentation.toCardUi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PolicyReducersTest {
    private val card: PolicyCardUi = testPolicy().toCardUi()
    private val error = AppError.NoInternet.toErrorUi()

    private fun PoliciesStore.State.reduce(msg: PoliciesMsg) = with(PoliciesReducer) { reduce(msg) }

    private fun PolicyCardStore.State.reduce(msg: PolicyCardMsg) = with(PolicyCardReducer) { reduce(msg) }

    private fun PolicyInfoStore.State.reduce(msg: PolicyInfoMsg) = with(PolicyInfoReducer) { reduce(msg) }

    @Test
    fun listLoadsThenFails() {
        val loaded = PoliciesStore.State().reduce(PoliciesMsg.Loaded(listOf(card), "14/12/2569"))
        assertFalse(loaded.isLoading)
        assertEquals(listOf(card), loaded.items)
        assertEquals("14/12/2569", loaded.asOf)
        // A failed refresh keeps the cached list on screen.
        val failed = loaded.reduce(PoliciesMsg.Failed(error))
        assertEquals(listOf(card), failed.items)
        assertNotNull(failed.error)
        assertNull(failed.reduce(PoliciesMsg.Loading).error)
    }

    @Test
    fun cardLoadsAndTogglesLandscape() {
        val loaded = PolicyCardStore.State().reduce(PolicyCardMsg.Loaded(card, listOf(CardAction.Info)))
        assertEquals(card, loaded.card)
        assertTrue(loaded.reduce(PolicyCardMsg.Landscape(true)).showLandscape)
        assertFalse(loaded.reduce(PolicyCardMsg.Landscape(true)).reduce(PolicyCardMsg.Landscape(false)).showLandscape)
        assertNotNull(PolicyCardStore.State().reduce(PolicyCardMsg.Failed(error)).error)
    }

    @Test
    fun infoSelectsTabAndWalksTheDownloadDialog() {
        var state = PolicyInfoStore.State()
        state = state.reduce(PolicyInfoMsg.TabSelected(2))
        assertEquals(2, state.selectedTab)
        state = state.reduce(PolicyInfoMsg.DownloadPreparing)
        assertEquals(DownloadState.Preparing, state.download)
        state = state.reduce(PolicyInfoMsg.DownloadReady("e-policy.pdf", "ddMMyyyy"))
        assertEquals(DownloadState.Ready("e-policy.pdf", "ddMMyyyy"), state.download)
        state = state.reduce(PolicyInfoMsg.DownloadFailed(error))
        assertTrue(state.download is DownloadState.Failed)
        assertEquals(DownloadState.Hidden, state.reduce(PolicyInfoMsg.DownloadDismissed).download)
    }
}
