package com.jrb.divishare.data.datasource.local.secure

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.MemScope
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArrayOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.value
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.CoreFoundation.CFDictionaryCreate
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.CFTypeRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFAllocatorDefault
import platform.CoreFoundation.kCFBooleanTrue
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.SecItemUpdate
import platform.Security.errSecItemNotFound
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

private const val SERVICE = "com.jrb.divishare"
private const val ACCOUNT = "session"

/** In the Keychain, only for this device. It can be read with the screen locked, because the pending changes are sent in the background. */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class KeychainSecretStore : SystemSecretStore() {

    override suspend fun load(): String? = withContext(Dispatchers.Default) {
        memScoped {
            val found = alloc<CFTypeRefVar>()
            val status = withItem { item ->
                SecItemCopyMatching(dictionary(item + listOf(kSecReturnData to kCFBooleanTrue, kSecMatchLimit to kSecMatchLimitOne)), found.ptr)
            }
            val data = if (status == errSecSuccess) CFBridgingRelease(found.value) as? NSData else null
            data?.let { NSString.create(data = it, encoding = NSUTF8StringEncoding)?.toString() }
        }
    }

    override suspend fun save(text: String?): Boolean = withContext(Dispatchers.Default) {
        memScoped {
            val status = withItem { item ->
                if (text == null) return@withItem SecItemDelete(dictionary(item))
                val data = CFBridgingRetain(NSString.create(string = text).dataUsingEncoding(NSUTF8StringEncoding))
                try {
                    val content = listOf(kSecValueData to data, kSecAttrAccessible to kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)
                    val updated = SecItemUpdate(dictionary(item), dictionary(content))
                    if (updated == errSecItemNotFound) SecItemAdd(dictionary(item + content), null) else updated
                } finally {
                    CFBridgingRelease(data)
                }
            }
            status == errSecSuccess
        }
    }

    /** What identifies the entry. Kotlin has to give these texts back to the system once they are used. */
    private fun <T> withItem(use: (List<Pair<CFStringRef?, CFTypeRef?>>) -> T): T {
        val service = CFBridgingRetain(NSString.create(string = SERVICE))
        val account = CFBridgingRetain(NSString.create(string = ACCOUNT))
        try {
            return use(listOf(kSecClass to kSecClassGenericPassword, kSecAttrService to service, kSecAttrAccount to account))
        } finally {
            CFBridgingRelease(service)
            CFBridgingRelease(account)
        }
    }

    private fun MemScope.dictionary(entries: List<Pair<CFStringRef?, CFTypeRef?>>): CFDictionaryRef? {
        val keys = allocArrayOf(entries.map { it.first })
        val values = allocArrayOf(entries.map { it.second })
        return CFDictionaryCreate(kCFAllocatorDefault, keys.reinterpret(), values.reinterpret(), entries.size.convert(), null, null)
            ?.also { dictionary -> defer { CFRelease(dictionary) } }
    }
}
