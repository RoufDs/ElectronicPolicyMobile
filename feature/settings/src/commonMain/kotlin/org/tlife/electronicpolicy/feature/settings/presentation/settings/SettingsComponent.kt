package org.tlife.electronicpolicy.feature.settings.presentation.settings

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.essenty.lifecycle.doOnResume
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.navigation.SettingsNav
import org.tlife.electronicpolicy.core.resources.AppLanguage
import org.tlife.electronicpolicy.core.resources.AppLocale
import org.tlife.electronicpolicy.core.resources.ErrorUi

/** V6 35: settings. */
class SettingsComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: SettingsStoreFactory,
    private val nav: SettingsNav,
    private val locale: AppLocale,
    internal val versionName: String,
    internal val isDemo: Boolean,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create() }
    private val scope = coroutineScope()
    private var firstResume = true
    private val failures = MutableSharedFlow<ErrorUi>(extraBufferCapacity = FAILURE_BUFFER)

    internal val state: StateFlow<SettingsStore.State> = store.stateFlow(lifecycle)
    internal val language: StateFlow<AppLanguage> = locale.language

    /** Save and biometric failures, shown by the screen as a snackbar. */
    internal val failuresFlow: SharedFlow<ErrorUi> = failures

    init {
        // The store reads the biometric state once when it starts. After that, coming back to the screen (e.g. from
        // the device settings after enrolling a face) reads it again.
        lifecycle.doOnResume {
            if (firstResume) firstResume = false else store.accept(SettingsStore.Intent.RefreshBiometric)
        }
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    is SettingsStore.Label.Failed -> failures.tryEmit(label.error)
                    SettingsStore.Label.OpenChangePin -> nav.openChangePin()
                    SettingsStore.Label.OpenCancelAccount -> nav.openCancelAccount()
                    SettingsStore.Label.OpenChangeInfo -> nav.openChangeInfo()
                    SettingsStore.Label.OpenTerms -> nav.openTerms()
                }
            }
        }
    }

    internal fun onIntent(intent: SettingsStore.Intent) = store.accept(intent)

    internal fun onLanguage(language: AppLanguage) {
        scope.launch { locale.select(language) }
    }

    fun onBack() = nav.back()

    private companion object {
        const val FAILURE_BUFFER = 4
    }
}
