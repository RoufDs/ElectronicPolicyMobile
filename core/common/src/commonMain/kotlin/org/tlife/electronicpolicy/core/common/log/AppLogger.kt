package org.tlife.electronicpolicy.core.common.log

/**
 * App-wide logger. Never pass personal data (citizen id, phone, token, OTP, PIN) unmasked:
 * use [org.tlife.electronicpolicy.core.common.mask.Masking].
 */
interface AppLogger {
    fun d(tag: String, message: String)

    fun w(tag: String, message: String)

    fun e(tag: String, message: String, throwable: Throwable? = null)
}

enum class LogLevel { Debug, Warn, Error }

/** Logs to Logcat / the iOS console. Debug messages are dropped unless [debugEnabled]. */
class PlatformLogger(private val debugEnabled: Boolean) : AppLogger {
    override fun d(tag: String, message: String) {
        if (debugEnabled) platformLog(LogLevel.Debug, tag, message)
    }

    override fun w(tag: String, message: String) = platformLog(LogLevel.Warn, tag, message)

    override fun e(tag: String, message: String, throwable: Throwable?) {
        val suffix = throwable?.let { " (${it::class.simpleName})" }.orEmpty()
        platformLog(LogLevel.Error, tag, message + suffix)
    }
}

object NoOpLogger : AppLogger {
    override fun d(tag: String, message: String) = Unit

    override fun w(tag: String, message: String) = Unit

    override fun e(tag: String, message: String, throwable: Throwable?) = Unit
}

internal expect fun platformLog(level: LogLevel, tag: String, message: String)
