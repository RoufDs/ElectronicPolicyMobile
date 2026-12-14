package org.tlife.electronicpolicy.feature.payment.presentation

import com.arkivanov.decompose.ComponentContext
import org.tlife.electronicpolicy.core.common.message.AppMessages
import org.tlife.electronicpolicy.core.navigation.PayNav
import org.tlife.electronicpolicy.feature.payment.presentation.history.PayHistoryComponent
import org.tlife.electronicpolicy.feature.payment.presentation.history.PayHistoryStoreFactory
import org.tlife.electronicpolicy.feature.payment.presentation.list.PayListComponent
import org.tlife.electronicpolicy.feature.payment.presentation.list.PayListStoreFactory
import org.tlife.electronicpolicy.feature.payment.presentation.qr.PayQrComponent
import org.tlife.electronicpolicy.feature.payment.presentation.qr.PayQrStoreFactory

/** Builds the payment screens for `RootComponent`, which owns the navigation between them. */
interface PaymentComponentFactory {
    fun list(context: ComponentContext, nav: PayNav): PayListComponent

    fun qr(context: ComponentContext, nav: PayNav, policyNo: String): PayQrComponent

    fun history(context: ComponentContext, nav: PayNav): PayHistoryComponent
}

internal class DefaultPaymentComponentFactory(
    private val list: PayListStoreFactory,
    private val qr: PayQrStoreFactory,
    private val history: PayHistoryStoreFactory,
    private val messages: AppMessages,
) : PaymentComponentFactory {
    override fun list(context: ComponentContext, nav: PayNav) = PayListComponent(context, list, nav)

    override fun qr(context: ComponentContext, nav: PayNav, policyNo: String) =
        PayQrComponent(context, qr, nav, messages, policyNo)

    override fun history(context: ComponentContext, nav: PayNav) =
        PayHistoryComponent(context, history, nav, messages)
}
