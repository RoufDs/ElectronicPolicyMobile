package org.tlife.electronicpolicy.core.mvi

import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.lifecycle.session.SessionManager
import kotlin.coroutines.CoroutineContext

/**
 * Base for every Store executor. State changes only through dispatch -> Reducer.
 * [launchResult] standardises loading / success / error, and sends Unauthorized to the session.
 */
abstract class BaseExecutor<in Intent : Any, Action : Any, State : Any, Msg : Any, Label : Any>(
    private val session: SessionManager,
    mainContext: CoroutineContext = Dispatchers.Main.immediate,
) : CoroutineExecutor<Intent, Action, State, Msg, Label>(mainContext) {
    protected fun <T> launchResult(
        onStart: () -> Unit = {},
        onError: (AppError) -> Unit = {},
        block: suspend () -> AppResult<T>,
        onSuccess: (T) -> Unit,
    ): Job =
        scope.launch {
            onStart()
            when (val result = block()) {
                is AppResult.Success -> onSuccess(result.data)
                is AppResult.Failure -> if (!handleUnauthorized(result.error)) onError(result.error)
            }
        }

    /**
     * Returns true when the error ended the session (caller must not show it as a screen error).
     * Before registration (or while re-registering after an expiry) there is no session to end: a 401
     * from an onboarding endpoint goes to onError like any other error, so the screen never stays loading.
     */
    protected fun handleUnauthorized(error: AppError): Boolean {
        if (error !is AppError.Unauthorized || !session.hasSession) return false
        scope.launch { session.endSession() }
        return true
    }
}
