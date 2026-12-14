package org.tlife.electronicpolicy.feature.policy.presentation

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.mvikotlin.core.store.StoreFactory
import org.tlife.electronicpolicy.core.common.message.AppMessages
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.navigation.MainNav
import org.tlife.electronicpolicy.feature.policy.domain.usecase.GetPolicyDocumentUseCase
import org.tlife.electronicpolicy.feature.policy.domain.usecase.ObservePoliciesUseCase
import org.tlife.electronicpolicy.feature.policy.domain.usecase.ObservePolicyDetailUseCase
import org.tlife.electronicpolicy.feature.policy.presentation.card.PolicyCardComponent
import org.tlife.electronicpolicy.feature.policy.presentation.card.PolicyCardStoreFactory
import org.tlife.electronicpolicy.feature.policy.presentation.info.PolicyInfoComponent
import org.tlife.electronicpolicy.feature.policy.presentation.info.PolicyInfoStoreFactory
import org.tlife.electronicpolicy.feature.policy.presentation.policies.PoliciesComponent
import org.tlife.electronicpolicy.feature.policy.presentation.policies.PoliciesStoreFactory
import kotlin.coroutines.CoroutineContext

/** The feature's public entry point: :shared creates every policy screen through this (bound in Koin). */
interface PolicyComponentFactory {
    fun policies(componentContext: ComponentContext, nav: MainNav): PoliciesComponent

    fun card(componentContext: ComponentContext, nav: MainNav, policyId: String): PolicyCardComponent

    fun info(componentContext: ComponentContext, nav: MainNav, policyId: String, initialTab: Int): PolicyInfoComponent
}

internal class DefaultPolicyComponentFactory(
    private val storeFactory: StoreFactory,
    private val session: SessionManager,
    private val mainContext: CoroutineContext,
    private val messages: AppMessages,
    private val observePolicies: ObservePoliciesUseCase,
    private val observeDetail: ObservePolicyDetailUseCase,
    private val getDocument: GetPolicyDocumentUseCase,
) : PolicyComponentFactory {
    override fun policies(componentContext: ComponentContext, nav: MainNav): PoliciesComponent =
        PoliciesComponent(
            componentContext,
            PoliciesStoreFactory(storeFactory, session, mainContext, observePolicies),
            nav,
            messages,
        )

    override fun card(componentContext: ComponentContext, nav: MainNav, policyId: String): PolicyCardComponent =
        PolicyCardComponent(
            componentContext,
            PolicyCardStoreFactory(storeFactory, session, mainContext, observeDetail, policyId),
            policyId,
            nav,
        )

    override fun info(
        componentContext: ComponentContext,
        nav: MainNav,
        policyId: String,
        initialTab: Int,
    ): PolicyInfoComponent =
        PolicyInfoComponent(
            componentContext,
            PolicyInfoStoreFactory(
                storeFactory,
                session,
                mainContext,
                observeDetail,
                getDocument,
                policyId,
                initialTab,
            ),
            nav,
            messages,
        )
}
