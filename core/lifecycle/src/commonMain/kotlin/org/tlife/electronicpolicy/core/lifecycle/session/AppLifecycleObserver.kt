package org.tlife.electronicpolicy.core.lifecycle.session

import com.arkivanov.essenty.lifecycle.Lifecycle
import com.arkivanov.essenty.lifecycle.subscribe

/** Feeds foreground/background events of the root lifecycle into [SessionManager] (auto-lock). */
class AppLifecycleObserver(lifecycle: Lifecycle, session: SessionManager) {
    init {
        lifecycle.subscribe(
            onStart = session::onForeground,
            onStop = session::onBackground,
        )
    }
}
