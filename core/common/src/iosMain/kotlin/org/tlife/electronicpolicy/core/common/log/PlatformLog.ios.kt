package org.tlife.electronicpolicy.core.common.log

internal actual fun platformLog(level: LogLevel, tag: String, message: String) {
    println("[${level.name.uppercase()}] $tag: $message")
}
