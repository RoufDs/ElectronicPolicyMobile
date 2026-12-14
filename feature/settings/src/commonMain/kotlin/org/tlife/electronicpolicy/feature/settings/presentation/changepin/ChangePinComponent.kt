package org.tlife.electronicpolicy.feature.settings.presentation.changepin

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.coroutines.coroutineScope
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.stateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.tlife.electronicpolicy.core.common.message.AppMessages
import org.tlife.electronicpolicy.core.navigation.SettingsNav
import org.tlife.electronicpolicy.core.resources.Res
import org.tlife.electronicpolicy.core.resources.settings_pin_changed_toast

/** V6 36: change PIN. Back on any step leaves the screen. */
class ChangePinComponent internal constructor(
    componentContext: ComponentContext,
    storeFactory: ChangePinStoreFactory,
    private val nav: SettingsNav,
    private val messages: AppMessages,
) : ComponentContext by componentContext {
    private val store = instanceKeeper.getStore { storeFactory.create() }
    private val scope = coroutineScope()

    internal val state: StateFlow<ChangePinStore.State> = store.stateFlow(lifecycle)

    init {
        scope.launch {
            store.labels.collect { label ->
                when (label) {
                    ChangePinStore.Label.Changed -> {
                        messages.toast(getString(Res.string.settings_pin_changed_toast))
                        nav.back()
                    }
                }
            }
        }
    }

    internal fun onIntent(intent: ChangePinStore.Intent) = store.accept(intent)

    fun onBack() = nav.back()
}
