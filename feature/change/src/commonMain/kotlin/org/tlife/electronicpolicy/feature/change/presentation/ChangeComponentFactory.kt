package org.tlife.electronicpolicy.feature.change.presentation

import com.arkivanov.decompose.ComponentContext
import org.tlife.electronicpolicy.core.navigation.ChangeNav
import org.tlife.electronicpolicy.feature.change.presentation.address.ChangeAddressComponent
import org.tlife.electronicpolicy.feature.change.presentation.address.ChangeAddressStoreFactory
import org.tlife.electronicpolicy.feature.change.presentation.done.ChangeDoneComponent
import org.tlife.electronicpolicy.feature.change.presentation.done.ChangeDoneStoreFactory
import org.tlife.electronicpolicy.feature.change.presentation.history.ChangeHistoryComponent
import org.tlife.electronicpolicy.feature.change.presentation.history.ChangeHistoryStoreFactory
import org.tlife.electronicpolicy.feature.change.presentation.select.ChangeSelectComponent
import org.tlife.electronicpolicy.feature.change.presentation.select.ChangeSelectStoreFactory

/** Builds the change-of-data screens for `RootComponent`, which owns the navigation between them. */
interface ChangeComponentFactory {
    fun select(context: ComponentContext, nav: ChangeNav): ChangeSelectComponent

    /** [policyId] null = the request covers all policies. */
    fun address(context: ComponentContext, nav: ChangeNav, policyId: String?): ChangeAddressComponent

    fun done(context: ComponentContext, nav: ChangeNav, refNo: String): ChangeDoneComponent

    fun history(context: ComponentContext, nav: ChangeNav): ChangeHistoryComponent
}

internal class DefaultChangeComponentFactory(
    private val select: ChangeSelectStoreFactory,
    private val address: ChangeAddressStoreFactory,
    private val done: ChangeDoneStoreFactory,
    private val history: ChangeHistoryStoreFactory,
) : ChangeComponentFactory {
    override fun select(context: ComponentContext, nav: ChangeNav) = ChangeSelectComponent(context, select, nav)

    override fun address(context: ComponentContext, nav: ChangeNav, policyId: String?) =
        ChangeAddressComponent(context, address, nav, policyId)

    override fun done(context: ComponentContext, nav: ChangeNav, refNo: String) =
        ChangeDoneComponent(context, done, nav, refNo)

    override fun history(context: ComponentContext, nav: ChangeNav) = ChangeHistoryComponent(context, history, nav)
}
