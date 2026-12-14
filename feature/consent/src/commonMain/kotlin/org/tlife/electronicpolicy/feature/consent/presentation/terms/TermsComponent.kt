package org.tlife.electronicpolicy.feature.consent.presentation.terms

import com.arkivanov.decompose.ComponentContext
import org.tlife.electronicpolicy.feature.consent.presentation.consent.ConsentDocumentUi

/** Read-only view of the Terms & Conditions / Privacy Notice, opened from Settings. No Store: nothing loads. */
class TermsComponent internal constructor(
    componentContext: ComponentContext,
    internal val document: ConsentDocumentUi,
    private val onBackClick: () -> Unit,
) : ComponentContext by componentContext {
    fun onBack() = onBackClick()
}

/** Exposed to :shared through Koin, so Root never touches the feature's internal classes. */
fun interface TermsComponentFactory {
    fun create(componentContext: ComponentContext, onBack: () -> Unit): TermsComponent
}
