package org.tlife.electronicpolicy.feature.settings.presentation

import com.arkivanov.decompose.ComponentContext
import org.tlife.electronicpolicy.core.common.message.AppMessages
import org.tlife.electronicpolicy.core.navigation.SettingsNav
import org.tlife.electronicpolicy.core.resources.AppLocale
import org.tlife.electronicpolicy.feature.settings.presentation.cancel.CancelAccountComponent
import org.tlife.electronicpolicy.feature.settings.presentation.cancel.CancelAccountStoreFactory
import org.tlife.electronicpolicy.feature.settings.presentation.changepin.ChangePinComponent
import org.tlife.electronicpolicy.feature.settings.presentation.changepin.ChangePinStoreFactory
import org.tlife.electronicpolicy.feature.settings.presentation.settings.SettingsComponent
import org.tlife.electronicpolicy.feature.settings.presentation.settings.SettingsStoreFactory

/** Builds the settings screens for `RootComponent`, which owns the navigation between them. */
interface SettingsComponentFactory {
    fun settings(context: ComponentContext, nav: SettingsNav): SettingsComponent

    fun changePin(context: ComponentContext, nav: SettingsNav): ChangePinComponent

    fun cancelAccount(context: ComponentContext, nav: SettingsNav): CancelAccountComponent
}

internal class DefaultSettingsComponentFactory(
    private val settings: SettingsStoreFactory,
    private val changePin: ChangePinStoreFactory,
    private val cancelAccount: CancelAccountStoreFactory,
    private val locale: AppLocale,
    private val messages: AppMessages,
    private val versionName: String,
    private val isDemo: Boolean,
) : SettingsComponentFactory {
    override fun settings(context: ComponentContext, nav: SettingsNav) =
        SettingsComponent(context, settings, nav, locale, versionName, isDemo)

    override fun changePin(context: ComponentContext, nav: SettingsNav) =
        ChangePinComponent(context, changePin, nav, messages)

    override fun cancelAccount(context: ComponentContext, nav: SettingsNav) =
        CancelAccountComponent(context, cancelAccount, nav)
}
