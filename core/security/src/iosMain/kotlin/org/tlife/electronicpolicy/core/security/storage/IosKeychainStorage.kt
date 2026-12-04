package org.tlife.electronicpolicy.core.security.storage

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.CFTypeRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSUserDefaults
import platform.Foundation.create
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.SecItemUpdate
import platform.Security.errSecItemNotFound
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleWhenUnlockedThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import platform.posix.memcpy

/**
 * Generic-password Keychain items scoped to [service]; this-device-only, readable while unlocked.
 *
 * Keychain items survive an app uninstall while NSUserDefaults do not, so on the first access after a
 * (re)install every leftover item is deleted: a reinstall must not bring back the old session.
 * A read error other than "not found" throws, so it is never mistaken for an empty value (which
 * would, for example, regenerate the database key).
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal class IosKeychainStorage(
    private val service: String,
    private val io: CoroutineDispatcher,
) : SecureStorage {
    private val installCheck = Mutex()
    private var installChecked = false

    override suspend fun get(key: String): String? =
        withContext(io) {
            ensureFreshInstallIsClean()
            withRefs(service, key) { (serviceRef, accountRef) ->
                withQuery(
                    kSecClass to kSecClassGenericPassword,
                    kSecAttrService to serviceRef,
                    kSecAttrAccount to accountRef,
                    kSecReturnData to kCFBooleanTrue,
                    kSecMatchLimit to kSecMatchLimitOne,
                ) { query ->
                    memScoped {
                        val result = alloc<CFTypeRefVar>()
                        when (val status = SecItemCopyMatching(query, result.ptr)) {
                            errSecSuccess -> (CFBridgingRelease(result.value) as? NSData)?.toUtf8String()
                            errSecItemNotFound -> null
                            else -> error("Keychain read failed: $status")
                        }
                    }
                }
            }
        }

    override suspend fun put(key: String, value: String) =
        withContext(io) {
            ensureFreshInstallIsClean()
            withRefs(service, key, value.toNSData()) { (serviceRef, accountRef, dataRef) ->
                // Update in place first, so a failed write never loses the previous value.
                val updated =
                    withQuery(
                        kSecClass to kSecClassGenericPassword,
                        kSecAttrService to serviceRef,
                        kSecAttrAccount to accountRef,
                    ) { query ->
                        withQuery(kSecValueData to dataRef) { changes -> SecItemUpdate(query, changes) }
                    }
                val status =
                    if (updated == errSecItemNotFound) {
                        withQuery(
                            kSecClass to kSecClassGenericPassword,
                            kSecAttrService to serviceRef,
                            kSecAttrAccount to accountRef,
                            kSecValueData to dataRef,
                            kSecAttrAccessible to kSecAttrAccessibleWhenUnlockedThisDeviceOnly,
                        ) { attributes -> SecItemAdd(attributes, null) }
                    } else {
                        updated
                    }
                check(status == errSecSuccess) { "Keychain write failed: $status" }
            }
        }

    override suspend fun remove(key: String) =
        withContext(io) {
            ensureFreshInstallIsClean()
            withRefs(service, key) { (serviceRef, accountRef) ->
                withQuery(
                    kSecClass to kSecClassGenericPassword,
                    kSecAttrService to serviceRef,
                    kSecAttrAccount to accountRef,
                ) { query -> SecItemDelete(query) }
                Unit
            }
        }

    override suspend fun clear() =
        withContext(io) {
            ensureFreshInstallIsClean()
            deleteAllItems()
        }

    private suspend fun ensureFreshInstallIsClean() {
        installCheck.withLock {
            if (installChecked) return
            val defaults = NSUserDefaults.standardUserDefaults
            if (!defaults.boolForKey(INSTALL_MARKER)) {
                deleteAllItems()
                defaults.setBool(true, forKey = INSTALL_MARKER)
            }
            installChecked = true
        }
    }

    private fun deleteAllItems() {
        withRefs(service) { (serviceRef) ->
            withQuery(kSecClass to kSecClassGenericPassword, kSecAttrService to serviceRef) { query ->
                SecItemDelete(query)
            }
            Unit
        }
    }

    /** Retains the Kotlin/ObjC values as CF refs for the duration of [block], then releases them. */
    private inline fun <T> withRefs(vararg values: Any?, block: (List<CFTypeRef?>) -> T): T {
        val refs = values.map { CFBridgingRetain(it) }
        try {
            return block(refs)
        } finally {
            refs.forEach { CFBridgingRelease(it) }
        }
    }

    /** Builds a CF dictionary for one Security call and releases it afterwards. */
    private inline fun <T> withQuery(vararg pairs: Pair<CFStringRef?, CFTypeRef?>, block: (CFDictionaryRef?) -> T): T {
        val dict = CFDictionaryCreateMutable(null, pairs.size.convert(), null, null)
        pairs.forEach { (k, v) -> CFDictionaryAddValue(dict, k, v) }
        try {
            return block(dict)
        } finally {
            CFRelease(dict)
        }
    }

    private fun String.toNSData(): NSData {
        val bytes = encodeToByteArray()
        if (bytes.isEmpty()) return NSData()
        return bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.convert()) }
    }

    private fun NSData.toUtf8String(): String {
        val length = this.length.toInt()
        if (length == 0) return ""
        val bytes = ByteArray(length)
        bytes.usePinned { memcpy(it.addressOf(0), this.bytes, this.length) }
        return bytes.decodeToString()
    }

    private companion object {
        const val INSTALL_MARKER = "org.tlife.electronicpolicy.keychain_installed"
    }
}
