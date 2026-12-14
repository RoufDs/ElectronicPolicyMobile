package org.tlife.electronicpolicy.core.testing

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.tlife.electronicpolicy.core.common.dispatcher.DispatcherProvider
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.error.BiometricFailure
import org.tlife.electronicpolicy.core.common.log.AppLogger
import org.tlife.electronicpolicy.core.common.result.AppResult
import org.tlife.electronicpolicy.core.media.AttachmentStore
import org.tlife.electronicpolicy.core.media.FilePicker
import org.tlife.electronicpolicy.core.media.PickSource
import org.tlife.electronicpolicy.core.media.PickedFile
import org.tlife.electronicpolicy.core.security.biometric.BiometricAuthenticator
import org.tlife.electronicpolicy.core.security.biometric.BiometricAvailability
import org.tlife.electronicpolicy.core.security.biometric.BiometricPromptText
import org.tlife.electronicpolicy.core.security.biometric.DeviceSettingsLauncher
import org.tlife.electronicpolicy.core.security.pin.PinStore
import org.tlife.electronicpolicy.core.security.storage.SecureStorage
import org.tlife.electronicpolicy.core.security.token.AuthTokens
import org.tlife.electronicpolicy.core.security.token.TokenStore

/** Every dispatcher is the same test dispatcher, so runTest controls virtual time. */
@OptIn(ExperimentalCoroutinesApi::class)
class TestDispatcherProvider(dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : DispatcherProvider {
    override val main: CoroutineDispatcher = dispatcher
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
}

class FakeSecureStorage : SecureStorage {
    val values = mutableMapOf<String, String>()

    override suspend fun get(key: String): String? = values[key]

    override suspend fun put(key: String, value: String) {
        values[key] = value
    }

    override suspend fun remove(key: String) {
        values.remove(key)
    }

    override suspend fun clear() = values.clear()
}

class FakeTokenStore(var tokens: AuthTokens? = null) : TokenStore {
    override suspend fun load(): AuthTokens? = tokens

    override suspend fun save(tokens: AuthTokens) {
        this.tokens = tokens
    }

    override suspend fun clear() {
        tokens = null
    }
}

/** Stores the PIN in plain text: test only. */
class FakePinStore(var pin: String? = null) : PinStore {
    var saveError: Throwable? = null

    override suspend fun isSet(): Boolean = pin != null

    override suspend fun save(pin: String) {
        saveError?.let { throw it }
        this.pin = pin
    }

    override suspend fun verify(pin: String): Boolean = this.pin == pin

    override suspend fun clear() {
        pin = null
    }
}

class FakeBiometricAuthenticator(
    var availability: BiometricAvailability = BiometricAvailability.Available,
    var result: AppResult<Unit> = AppResult.Success(Unit),
) : BiometricAuthenticator {
    var prompts = 0
        private set

    override suspend fun availability(): BiometricAvailability = availability

    override suspend fun authenticate(prompt: BiometricPromptText): AppResult<Unit> {
        prompts++
        return result
    }

    companion object {
        val Cancelled: AppResult<Unit> = AppResult.Failure(AppError.Biometric(BiometricFailure.Cancelled))
    }
}

/** Counts how often the device's biometric settings were opened; [result] is what the launcher reports. */
class FakeDeviceSettingsLauncher(var result: Boolean = true) : DeviceSettingsLauncher {
    var opened = 0
        private set

    override fun openBiometricSettings(): Boolean {
        opened++
        return result
    }
}

class RecordingLogger : AppLogger {
    val lines = mutableListOf<String>()

    override fun d(tag: String, message: String) {
        lines += "D/$tag: $message"
    }

    override fun w(tag: String, message: String) {
        lines += "W/$tag: $message"
    }

    override fun e(tag: String, message: String, throwable: Throwable?) {
        lines += "E/$tag: $message"
    }
}

/** In-memory [AttachmentStore]: files are byte arrays keyed by id. */
class FakeAttachmentStore : AttachmentStore {
    val files = mutableMapOf<String, ByteArray>()

    override suspend fun read(id: String): ByteArray? = files[id]

    override suspend fun delete(id: String) {
        files.remove(id)
    }

    override suspend fun retain(keep: Set<String>) {
        files.keys.retainAll(keep)
    }

    override suspend fun clearAll() {
        files.clear()
    }
}

/** A [FilePicker] that returns [next] (null = the customer cancelled). */
class FakeFilePicker(
    private val store: FakeAttachmentStore = FakeAttachmentStore(),
) : FilePicker {
    var next: AppResult<PickedFile?> =
        AppResult.Success(null)

    override suspend fun pick(
        source: PickSource,
    ): AppResult<PickedFile?> {
        val result = next
        if (result is AppResult.Success) {
            result.data?.let { store.files[it.id] = ByteArray(it.sizeBytes.toInt()) }
        }
        return result
    }
}
