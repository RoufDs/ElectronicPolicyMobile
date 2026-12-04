package org.tlife.electronicpolicy.core.mvi

import com.arkivanov.mvikotlin.core.store.StoreEventType
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.arkivanov.mvikotlin.logging.logger.DefaultLogFormatter
import com.arkivanov.mvikotlin.logging.logger.LogFormatter
import com.arkivanov.mvikotlin.logging.logger.Logger
import com.arkivanov.mvikotlin.logging.store.LoggingStoreFactory
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import org.tlife.electronicpolicy.core.common.log.AppLogger
import org.tlife.electronicpolicy.core.common.mask.Masking

/**
 * Debug builds log every Intent / Msg / State / Label, masked so citizen id, phone, OTP and PIN
 * never reach the log. Release builds use the plain factory.
 */
fun provideStoreFactory(isDebug: Boolean, logger: AppLogger): StoreFactory =
    if (isDebug) {
        LoggingStoreFactory(
            delegate = DefaultStoreFactory(),
            logger =
                object : Logger {
                    override fun log(text: String) = logger.d("MVI", text)
                },
            logFormatter = MaskingLogFormatter(),
        )
    } else {
        DefaultStoreFactory()
    }

/**
 * Wraps MVIKotlin's formatter and hides every digit: PINs and OTPs are entered one digit per intent,
 * so masking only long digit runs would still leak them key by key.
 */
class MaskingLogFormatter(
    private val delegate: LogFormatter = DefaultLogFormatter(),
) : LogFormatter {
    override fun format(storeName: String, eventType: StoreEventType, value: Any?): String? =
        delegate.format(storeName, eventType, value)?.let(Masking::allDigits)
}
