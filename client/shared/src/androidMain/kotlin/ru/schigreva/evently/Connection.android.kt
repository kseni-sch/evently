package ru.schigreva.evently

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest
import java.security.SecureRandom

private const val defaultApi = "http://10.0.2.2:8080"
private const val defaultLogin = "http://10.0.2.2:8081"

object AndroidConnection {
    internal var preferences: SharedPreferences? = null
        private set

    fun initialize(context: Context) {
        preferences = context.applicationContext.getSharedPreferences("evently", Context.MODE_PRIVATE)
    }
}

internal actual fun loadServerSettings(): ServerSettings = ServerSettings(
    AndroidConnection.preferences?.getString("api", defaultApi) ?: defaultApi,
    AndroidConnection.preferences?.getString("login", defaultLogin) ?: defaultLogin,
)

internal actual fun storeServerSettings(settings: ServerSettings) {
    AndroidConnection.preferences?.edit()?.putString("api", settings.api)
        ?.putString("login", settings.login)?.apply()
}

internal actual fun randomBytes(size: Int): ByteArray = ByteArray(size).also(SecureRandom()::nextBytes)

internal actual fun sha256(bytes: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(bytes)
