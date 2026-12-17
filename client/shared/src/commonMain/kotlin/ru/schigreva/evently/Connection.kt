package ru.schigreva.evently

import io.ktor.http.parseQueryString
import kotlin.io.encoding.Base64
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

internal expect fun loadServerSettings(): ServerSettings
internal expect fun storeServerSettings(settings: ServerSettings)
internal expect fun randomBytes(size: Int): ByteArray
internal expect fun sha256(bytes: ByteArray): ByteArray

internal fun urlSafe(bytes: ByteArray): String = Base64.UrlSafe.encode(bytes).trimEnd('=')

object EventlyRedirect {
    val scheme = redirectUri.substringBefore(':')
    private val callbacks = Channel<String>(Channel.BUFFERED)
    internal val urls = callbacks.receiveAsFlow()

    fun accept(url: String) {
        if (url.startsWith("$redirectUri?")) callbacks.trySend(url)
    }
}

internal fun callbackParameters(url: String) = parseQueryString(url.substringAfter('?').substringBefore('#'))
