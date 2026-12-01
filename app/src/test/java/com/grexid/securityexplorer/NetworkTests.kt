package com.grexid.securityexplorer

import com.grexid.securityexplorer.core.network.BackendApi
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import org.junit.Assert.*
import org.junit.Test

class NetworkTests {
    @Test fun transportUsesGetWithoutApiKeyAndParsesJson() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        var method: String? = null
        var authorization: String? = null
        server.createContext("/alerts") { exchange ->
            method = exchange.requestMethod
            authorization = exchange.requestHeaders.getFirst("Authorization")
            val bytes = "{\"data\":[],\"meta\":{\"total\":0}}".toByteArray()
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        try {
            val api = BackendApi("http://127.0.0.1:${server.address.port}")
            assertEquals(0, api.get("alerts").getJSONObject("meta").getInt("total"))
            assertEquals("GET", method)
            assertNull(authorization)
        } finally { server.stop(0) }
    }
    @Test fun transportRejectsForbiddenResponses() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/alerts") { exchange ->
            exchange.sendResponseHeaders(403, -1)
            exchange.close()
        }
        server.start()
        try {
            val error = assertThrows(IllegalStateException::class.java) {
                BackendApi("http://127.0.0.1:${server.address.port}").get("alerts") }
            assertTrue(error.message!!.contains("permiso"))
        } finally { server.stop(0) }
    }
}
