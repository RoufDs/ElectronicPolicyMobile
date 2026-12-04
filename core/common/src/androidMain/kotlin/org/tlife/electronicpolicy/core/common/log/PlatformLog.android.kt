package org.tlife.electronicpolicy.core.common.log

import android.util.Log

internal actual fun platformLog(level: LogLevel, tag: String, message: String) {
    when (level) {
        LogLevel.Debug -> Log.d(tag, message)
        LogLevel.Warn -> Log.w(tag, message)
        LogLevel.Error -> Log.e(tag, message)
    }
}
