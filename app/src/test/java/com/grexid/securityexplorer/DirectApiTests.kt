package com.grexid.securityexplorer
import com.grexid.securityexplorer.core.network.*
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.io.ByteArrayInputStream
import org.junit.Assert.*
import org.junit.Test
import kotlinx.coroutines.runBlocking

class DirectApiTests {
    private val fixtureKey = "grx_fixture.not_a_real_api_key"
    private class FakeConnection(val result: Int = 200, val payload: String = "{\"data\":[]}") : HttpURLConnection(URL("https://portal.grexid.eu/api/v1/companies")) {
        var disconnected = false
        override fun connect() {}
        override fun disconnect() { disconnected = true }
        override fun usingProxy() = false
        override fun getResponseCode() = result
        override fun getInputStream() = ByteArrayInputStream(payload.toByteArray())
    }
    @Test fun directlyUsesOfficialHttpsHostAndBearerWithMeasuredDuration() {
        val c = FakeConnection(); val events=mutableListOf<RequestEvent>(); var destination: URI?=null
        DirectGrexApi(ApiCredential { fixtureKey }, events::add) { destination=it; c }.get("companies")
        assertEquals("https://portal.grexid.eu/api/v1/companies", destination.toString())
        assertEquals("Bearer $fixtureKey", c.getRequestProperty("Authorization"))
        assertFalse(c.instanceFollowRedirects); assertTrue(c.disconnected)
        assertNull(events.single().upstreamDurationMs); assertTrue(events.single().durationMs >= 0)
    }
    @Test fun offlineGateDoesNotReadSecretOrOpenConnection() {
        var reads=0; var opens=0
        val api=DirectGrexApi(ApiCredential { reads++; fixtureKey }, connect={ opens++; FakeConnection() })
        api.setEnabled(false)
        assertThrows(IllegalStateException::class.java) { api.get("companies") }
        assertEquals(0, reads); assertEquals(0, opens)
    }
    @Test fun missingKeyDoesNotOpenConnection() {
        var opens=0
        val api=DirectGrexApi(ApiCredential { null }, connect={ opens++; FakeConnection() })
        val failure=assertThrows(IllegalStateException::class.java) { api.get("companies") }
        assertTrue(failure.message!!.contains("Ajustes")); assertEquals(0, opens)
    }
    @Test fun rejectsTraversalAndUnknownRoutesBeforeReadingSecret() {
        var reads=0
        val api=DirectGrexApi(ApiCredential { reads++; fixtureKey })
        listOf("../logout", "alerts/../../logout", "https://evil.example/", "health", "companies#fragment").forEach {
            assertThrows(IllegalArgumentException::class.java) { api.get(it) }
        }
        assertEquals(0, reads)
    }
    @Test fun unauthorizedAndRedirectNeverExposeBodyOrCredentialInDiagnostics() {
        listOf(401,403,404,429,302,500).forEach { code ->
            val c=FakeConnection(code, fixtureKey); val events=mutableListOf<RequestEvent>()
            val api=DirectGrexApi(ApiCredential { fixtureKey }, events::add) { c }
            val failure=assertThrows(ApiHttpException::class.java) { api.get("alerts/private-id?secret=query") }
            assertEquals(code,failure.statusCode); assertFalse(failure.message!!.contains(fixtureKey))
            assertEquals("alerts/{alert_id}",events.single().route)
            assertFalse(events.single().toString().contains(fixtureKey)); assertFalse(c.instanceFollowRedirects)
        }
    }
    @Test fun directProbeOnlyUsesAlertsNotCompaniesOrLocalHealth() = runBlocking {
        val paths=mutableListOf<String>()
        assertNull(DirectConnectionProbe(JsonApi { paths.add(it); org.json.JSONObject("{\"data\":[],\"meta\":{\"total\":0}}") }).check())
        assertEquals(listOf("alerts?limit=200&offset=0"),paths)
    }
    @Test fun invalidKeyCannotInjectHttpHeaders() {
        assertThrows(IllegalArgumentException::class.java) { validateApiKey(fixtureKey+"\r\nAnother: header") }
        assertThrows(IllegalArgumentException::class.java) { validateApiKey("short") }
        assertEquals(fixtureKey,validateApiKey("  $fixtureKey  "))
    }
}
