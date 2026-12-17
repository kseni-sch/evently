package ru.schigreva.evently

import io.ktor.http.Url
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SharedCommonTest {
    @Test
    fun mobileAuthorizationUsesTheRegisteredRedirectAndS256() {
        val verifier = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"
        val challenge = urlSafe(sha256(verifier.encodeToByteArray()))
        assertEquals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM", challenge)

        val api = EventlyApi()
        try {
            val url = Url(api.authorizationUrl("https://login.example.org/realms/evently/protocol/openid-connect/auth", "state", challenge))
            assertEquals("login.example.org", url.host)
            assertEquals("S256", url.parameters["code_challenge_method"])
            assertEquals(challenge, url.parameters["code_challenge"])
            assertEquals("state", url.parameters["state"])
            assertEquals(redirectUri, url.parameters["redirect_uri"])
            assertEquals("login", url.parameters["prompt"])
            val registration = Url(api.authorizationUrl(url.toString().substringBefore('?'), "state", challenge, register = true))
            assertEquals("create", registration.parameters["prompt"])
        } finally {
            api.close()
        }
    }

    @Test
    fun connectionSettingsAcceptHttpAndHttpsOrigins() {
        assertTrue(isServerUrl("http://10.0.2.2:8080"))
        assertTrue(isServerUrl("https://evently.example.org"))
        assertFalse(isServerUrl("ftp://evently.example.org"))
        assertFalse(isServerUrl("https://evently.example.org?unwanted=value"))
    }
}
