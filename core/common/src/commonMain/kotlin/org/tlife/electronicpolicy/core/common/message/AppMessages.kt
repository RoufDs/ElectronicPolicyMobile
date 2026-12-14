package org.tlife.electronicpolicy.core.common.message

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** A simulated push notification (mock backend only). Contains no personal data beyond a demo OTP. */
data class AppPush(val title: String, val body: String, val imageUrl: String? = null)

/**
 * App-wide one-shot messages shown above every screen: toasts, and simulated SMS pushes while the mock backend
 * is in use. The root collects these flows; anything may emit.
 */
class AppMessages {
    private val toastFlow = MutableSharedFlow<String>(extraBufferCapacity = BUFFER)
    private val pushFlow = MutableSharedFlow<AppPush>(extraBufferCapacity = BUFFER)

    val toasts: SharedFlow<String> = toastFlow.asSharedFlow()
    val pushes: SharedFlow<AppPush> = pushFlow.asSharedFlow()

    fun toast(text: String) {
        toastFlow.tryEmit(text)
    }

    fun push(push: AppPush) {
        pushFlow.tryEmit(push)
    }

    private companion object {
        const val BUFFER = 8
    }
}
