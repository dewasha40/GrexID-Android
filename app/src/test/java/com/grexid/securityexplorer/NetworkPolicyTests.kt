package com.grexid.securityexplorer

import com.grexid.securityexplorer.core.network.*
import com.grexid.securityexplorer.core.ui.UiTranslations
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import org.junit.Assert.*
import org.junit.Test

class NetworkPolicyTests {
    @Test fun disabledTransportMakesNoRequestAndPreservesMeasuredHeadersWhenEnabled() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        var requests = 0
        val events = mutableListOf<RequestEvent>()
        server.createContext("/companies") { exchange ->
            requests++
            val bytes = "{\"data\":[],\"meta\":{}}".toByteArray()
            exchange.responseHeaders.add("X-GrexID-Duration-Ms", "25.5") // Synthetic contract header.
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        try {
            val api = BackendApi("http://127.0.0.1:${server.address.port}", events::add)
            api.setEnabled(false)
            assertThrows(IllegalStateException::class.java) { api.get("companies") }
            assertEquals(0, requests)
            api.setEnabled(true)
            api.get("companies")
            assertEquals(1, requests)
            assertEquals(25.5, events.single().upstreamDurationMs!!, 0.001)
            assertTrue(events.single().durationMs >= 0)
        } finally { server.stop(0) }
    }
    @Test fun englishErrorsKeepHttpStatusAndTranslateTheMessage() {
        val translated = UiTranslations.translate("La alerta o el recurso no existe o no está disponible para esta clave. (HTTP 404)", "en")
        assertTrue(translated.contains("does not exist"))
        assertTrue(translated.endsWith("(HTTP 404)"))
        assertTrue(UiTranslations.translate("Secciones afectadas: Alertas, Usuarios", "en").contains("Alerts, Users"))
    }
}

