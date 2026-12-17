package ru.schigreva.evently

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CC_SHA256
import platform.Foundation.NSUserDefaults
import platform.Security.SecRandomCopyBytes
import platform.Security.kSecRandomDefault

internal actual fun loadServerSettings(): ServerSettings = ServerSettings(
    NSUserDefaults.standardUserDefaults.stringForKey("evently.api") ?: "http://localhost:8080",
    NSUserDefaults.standardUserDefaults.stringForKey("evently.login") ?: "http://localhost:8081",
)

internal actual fun storeServerSettings(settings: ServerSettings) {
    NSUserDefaults.standardUserDefaults.setObject(settings.api, "evently.api")
    NSUserDefaults.standardUserDefaults.setObject(settings.login, "evently.login")
}

@OptIn(ExperimentalForeignApi::class)
internal actual fun randomBytes(size: Int): ByteArray = ByteArray(size).apply {
    usePinned { bytes -> check(SecRandomCopyBytes(kSecRandomDefault, size.toULong(), bytes.addressOf(0)) == 0) }
}

@OptIn(ExperimentalForeignApi::class)
internal actual fun sha256(bytes: ByteArray): ByteArray = ByteArray(32).apply {
    usePinned { digest ->
        bytes.usePinned { input ->
            CC_SHA256(input.addressOf(0), bytes.size.toUInt(), digest.addressOf(0).reinterpret())
        }
    }
}
