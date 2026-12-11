package org.tlife.electronicpolicy.feature.auth.presentation.registerdone

import com.arkivanov.decompose.ComponentContext
import org.tlife.electronicpolicy.core.navigation.AuthNav

/**
 * V6 "ลงทะเบียนสำเร็จ": shown once after the PIN (and the biometric offer). Static, so no Store; the session is
 * already active, so continuing locks it and shows the PIN login (as the V6 flow does). Back does nothing
 * special (it is the root of its stack).
 */
class RegisterDoneComponent internal constructor(
    componentContext: ComponentContext,
    private val nav: AuthNav,
) : ComponentContext by componentContext {
    fun onContinue() = nav.openLogin()
}
