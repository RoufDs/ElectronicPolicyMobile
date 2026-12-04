package org.tlife.electronicpolicy.feature.auth.presentation.welcome

import com.arkivanov.decompose.ComponentContext
import org.tlife.electronicpolicy.core.navigation.AuthNav

/**
 * 01 Welcome. A static screen (no form, no async work), so it has no Store and no state
 * (CLAUDE.md rule for static screens); it only forwards its two actions.
 */
class WelcomeComponent internal constructor(
    componentContext: ComponentContext,
    private val nav: AuthNav,
) : ComponentContext by componentContext {
    fun onStart() = nav.openConsent()

    fun onContact() = nav.openContact()
}
