package org.tlife.electronicpolicy.feature.claim.presentation

import com.arkivanov.decompose.ComponentContext
import org.tlife.electronicpolicy.core.navigation.ClaimNav
import org.tlife.electronicpolicy.feature.claim.presentation.detail.ClaimDetailComponent
import org.tlife.electronicpolicy.feature.claim.presentation.detail.ClaimDetailStoreFactory
import org.tlife.electronicpolicy.feature.claim.presentation.done.ClaimDoneComponent
import org.tlife.electronicpolicy.feature.claim.presentation.done.ClaimDoneStoreFactory
import org.tlife.electronicpolicy.feature.claim.presentation.history.ClaimHistoryComponent
import org.tlife.electronicpolicy.feature.claim.presentation.history.ClaimHistoryStoreFactory
import org.tlife.electronicpolicy.feature.claim.presentation.select.ClaimSelectComponent
import org.tlife.electronicpolicy.feature.claim.presentation.select.ClaimSelectStoreFactory
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.ClaimWizardComponent
import org.tlife.electronicpolicy.feature.claim.presentation.wizard.ClaimWizardStoreFactory

/** Builds the claim screens for `RootComponent`, which owns the navigation between them. */
interface ClaimComponentFactory {
    fun select(context: ComponentContext, nav: ClaimNav): ClaimSelectComponent

    /** [policyId] starts a new claim on that policy; [resume] continues the saved draft. */
    fun wizard(context: ComponentContext, nav: ClaimNav, policyId: String?, resume: Boolean): ClaimWizardComponent

    fun done(context: ComponentContext, nav: ClaimNav, claimNo: String): ClaimDoneComponent

    fun history(context: ComponentContext, nav: ClaimNav): ClaimHistoryComponent

    fun detail(context: ComponentContext, nav: ClaimNav, claimNo: String): ClaimDetailComponent
}

internal class DefaultClaimComponentFactory(
    private val select: ClaimSelectStoreFactory,
    private val wizard: ClaimWizardStoreFactory,
    private val done: ClaimDoneStoreFactory,
    private val history: ClaimHistoryStoreFactory,
    private val detail: ClaimDetailStoreFactory,
) : ClaimComponentFactory {
    override fun select(context: ComponentContext, nav: ClaimNav) = ClaimSelectComponent(context, select, nav)

    override fun wizard(context: ComponentContext, nav: ClaimNav, policyId: String?, resume: Boolean) =
        ClaimWizardComponent(context, wizard, nav, policyId, resume)

    override fun done(context: ComponentContext, nav: ClaimNav, claimNo: String) =
        ClaimDoneComponent(
            context,
            done,
            nav,
            claimNo,
        )

    override fun history(context: ComponentContext, nav: ClaimNav) = ClaimHistoryComponent(context, history, nav)

    override fun detail(context: ComponentContext, nav: ClaimNav, claimNo: String) =
        ClaimDetailComponent(
            context,
            detail,
            nav,
            claimNo,
        )
}
