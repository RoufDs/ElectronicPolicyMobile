package org.tlife.electronicpolicy.feature.auth.presentation.welcome

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.common.message.AppMessages
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import org.tlife.electronicpolicy.core.lifecycle.session.SessionState
import org.tlife.electronicpolicy.core.navigation.AuthNav
import org.tlife.electronicpolicy.core.resources.AppLanguage
import org.tlife.electronicpolicy.core.resources.AppLocale
import org.tlife.electronicpolicy.core.resources.LanguageStore
import org.tlife.electronicpolicy.feature.auth.domain.usecase.ResetRegistrationUseCase

/**
 * 01 Welcome. No form and no loading/error state of its own, so no Store (CLAUDE.md rule for static screens).
 * [registered] comes from the session restored while Splash loads storage: a PIN exists, so the screen offers
 * "sign in" (back to Login) and "register again" instead of "register".
 */
class WelcomeComponent internal constructor(
    componentContext: ComponentContext,
    private val nav: AuthNav,
    private val messages: AppMessages,
    session: SessionManager,
    private val resetRegistration: ResetRegistrationUseCase,
    val versionName: String = "",
    private val locale: AppLocale = AppLocale(store = NoLanguageStore),
    private val scope: CoroutineScope = componentContext.coroutineScope(),
) : ComponentContext by componentContext {
    val registered: StateFlow<Boolean> =
        session.state
            .map(::isRegistered)
            .stateIn(scope, SharingStarted.Eagerly, isRegistered(session.state.value))

    val language: StateFlow<AppLanguage> = locale.language

    fun onLanguage(language: AppLanguage) {
        scope.launch { locale.select(language) }
    }

    fun onStart() = nav.openConsent()

    fun onContact() = nav.openContact()

    /** Registered: back to the PIN screen. Otherwise nobody can sign in yet: say so (V6 toast). */
    fun onLogin(notRegisteredMessage: String) {
        if (registered.value) nav.back() else messages.toast(notRegisteredMessage)
    }

    /** Links whose screens come in a later stage (partner hospitals, buy online). */
    fun onComingSoon(message: String) = messages.toast(message)

    /** Wipes the registration; the session turns Expired and the root shows the unregistered Welcome. */
    fun onRegisterAgain() {
        scope.launch { resetRegistration(Unit) }
    }

    private fun isRegistered(state: SessionState) = state == SessionState.Locked || state == SessionState.Active
}

/** Used when no language store is wired (previews, tests): the choice is not persisted. */
private object NoLanguageStore : LanguageStore {
    override suspend fun load(): String? = null

    override suspend fun save(code: String) = Unit
}
