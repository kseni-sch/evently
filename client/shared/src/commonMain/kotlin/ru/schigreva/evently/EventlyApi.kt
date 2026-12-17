package ru.schigreva.evently

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.timeout
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.request.forms.submitForm
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.Parameters
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import io.ktor.http.contentType
import io.ktor.http.encodedPath
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class Event(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val sourceUrl: String,
    val startDate: String? = null,
    val endDate: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val location: String? = null,
    val minPrice: Double? = null,
    val priceDescription: String? = null,
)

@Serializable
internal data class EventPage(val items: List<Event>, val total: Long, val page: Int, val size: Int) {
    val hasNext get() = (page.toLong() + 1) * size < total
}

@Serializable
internal data class Category(val code: String, val title: String)

@Serializable
internal data class Profile(val name: String, val interests: String)

@Serializable
internal data class Recommendation(val event: Event, val reason: String)

@Serializable
private data class LoginDiscovery(@SerialName("authorization_endpoint") val authorizationEndpoint: String)

@Serializable
internal data class Tokens(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("expires_in") val expiresIn: Long = 300,
)

internal data class ServerSettings(val api: String, val login: String)
internal data class Filters(val category: String? = null, val maxPrice: String = "", val freeOnly: Boolean = false)
internal class ApiFailure(val status: Int) : Exception()

internal const val redirectUri = "ru.schigreva.evently:/oauth2redirect"

internal class EventlyApi {
    private val json = Json { ignoreUnknownKeys = true }
    private val http = HttpClient {
        followRedirects = false
        install(HttpTimeout) {
            connectTimeoutMillis = 8_000
            requestTimeoutMillis = 100_000
            socketTimeoutMillis = 100_000
        }
    }

    suspend fun events(settings: ServerSettings, day: String, filters: Filters, page: Int): EventPage =
        http.get("${settings.api}/api/events") {
            parameter("dateFrom", day)
            parameter("dateTo", day)
            parameter("category", filters.category)
            parameter("maxPrice", if (filters.freeOnly) "0" else filters.maxPrice.ifBlank { null })
            parameter("page", page)
        }.decoded()

    suspend fun categories(settings: ServerSettings): List<Category> =
        http.get("${settings.api}/api/categories").decoded()

    suspend fun event(settings: ServerSettings, id: String): Event =
        http.get("${settings.api}/api/events/$id").decoded()

    suspend fun favorites(settings: ServerSettings, token: String, page: Int): EventPage =
        http.get("${settings.api}/api/favorites") {
            bearerAuth(token)
            parameter("page", page)
        }.decoded()

    suspend fun setFavorite(settings: ServerSettings, token: String, id: String, saved: Boolean) {
        http.request("${settings.api}/api/favorites/$id") {
            method = if (saved) HttpMethod.Put else HttpMethod.Delete
            bearerAuth(token)
        }.checked()
    }

    suspend fun profile(settings: ServerSettings, token: String): Profile =
        http.get("${settings.api}/api/users/me") { bearerAuth(token) }.decoded()

    suspend fun saveProfile(settings: ServerSettings, token: String, profile: Profile): Profile =
        http.request("${settings.api}/api/users/me") {
            method = HttpMethod.Put
            bearerAuth(token)
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(Profile.serializer(), profile))
        }.decoded()

    suspend fun recommendations(settings: ServerSettings, token: String): List<Recommendation> =
        http.get("${settings.api}/api/recommendations") { bearerAuth(token) }.decoded()

    suspend fun loginEndpoint(settings: ServerSettings): String {
        val discovery = http.get("${settings.login}/realms/evently/.well-known/openid-configuration") {
            timeout { requestTimeoutMillis = 6_000 }
        }.decoded<LoginDiscovery>()
        val endpoint = discovery.authorizationEndpoint
        val path = "/realms/evently/protocol/openid-connect/auth"
        require(isServerUrl(endpoint) && Url(endpoint).encodedPath.endsWith(path))
        return endpoint
    }

    fun authorizationUrl(endpoint: String, state: String, challenge: String, register: Boolean = false): String =
        URLBuilder(endpoint).apply {
            parameters.append("client_id", "evently")
            parameters.append("response_type", "code")
            parameters.append("redirect_uri", redirectUri)
            parameters.append("scope", "openid")
            parameters.append("prompt", if (register) "create" else "login")
            parameters.append("code_challenge", challenge)
            parameters.append("code_challenge_method", "S256")
            parameters.append("state", state)
        }.buildString()

    suspend fun exchange(settings: ServerSettings, code: String, verifier: String): Tokens =
        token(settings, Parameters.build {
            append("grant_type", "authorization_code")
            append("client_id", "evently")
            append("code", code)
            append("code_verifier", verifier)
            append("redirect_uri", redirectUri)
        })

    suspend fun refresh(settings: ServerSettings, refreshToken: String): Tokens =
        token(settings, Parameters.build {
            append("grant_type", "refresh_token")
            append("client_id", "evently")
            append("refresh_token", refreshToken)
        })

    private suspend fun token(settings: ServerSettings, parameters: Parameters): Tokens =
        http.submitForm("${settings.login}/realms/evently/protocol/openid-connect/token", parameters).decoded()

    fun close() = http.close()

    private fun HttpResponse.checked(): HttpResponse {
        if (!status.isSuccess()) throw ApiFailure(status.value)
        return this
    }

    private suspend inline fun <reified T> HttpResponse.decoded(): T =
        json.decodeFromString(checked().bodyAsText())
}

internal fun isServerUrl(value: String): Boolean {
    if (!value.startsWith("http://") && !value.startsWith("https://")) return false
    val url = runCatching { Url(value) }.getOrNull() ?: return false
    return url.host.isNotBlank() && url.user == null && url.password == null &&
        url.parameters.isEmpty() && url.fragment.isEmpty()
}
