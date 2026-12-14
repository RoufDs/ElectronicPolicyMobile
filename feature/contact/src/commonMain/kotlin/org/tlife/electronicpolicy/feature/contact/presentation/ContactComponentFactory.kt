package org.tlife.electronicpolicy.feature.contact.presentation

import com.arkivanov.decompose.ComponentContext
import org.tlife.electronicpolicy.core.navigation.ContactNav
import org.tlife.electronicpolicy.core.navigation.ExternalLinkLauncher
import org.tlife.electronicpolicy.feature.contact.presentation.contact.ContactComponent
import org.tlife.electronicpolicy.feature.contact.presentation.contact.ContactStoreFactory

/** Builds the contact screen for `RootComponent` (signed-in and from Welcome before login). */
interface ContactComponentFactory {
    fun contact(context: ComponentContext, nav: ContactNav): ContactComponent
}

internal class DefaultContactComponentFactory(
    private val store: ContactStoreFactory,
    private val launcher: ExternalLinkLauncher,
) : ContactComponentFactory {
    override fun contact(context: ComponentContext, nav: ContactNav) = ContactComponent(context, store, nav, launcher)
}
