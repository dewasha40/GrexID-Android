package com.grexid.securityexplorer.core.network

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI

internal class ApiHttpException(val statusCode: Int, message: String) : IllegalStateException(message)
internal fun interface JsonApi { fun get(path: String): JSONObject }
internal data class RequestEvent(val route: String, val status: Int?, val durationMs: Long,
    val reason: String?, val requestId: String?, val upstreamDurationMs: Double? = null, val occurredAt: java.time.Instant = java.time.Instant.now())
internal object NetworkDiagnostics {
    private val events = ArrayDeque<RequestEvent>()
    @Synchronized fun record(event: RequestEvent) {
        if (events.size >= 30) events.removeFirst()
        events.addLast(event)
    }
    @Synchronized fun clear() { events.clear() }
    @Synchronized fun recent(): List<RequestEvent> = events.toList().takeLast(5)
}
internal class BackendApi(private val baseUrl: String,
    private val record: (RequestEvent) -> Unit = NetworkDiagnostics::record) : JsonApi {
    @Volatile private var enabled = true
    private val active = java.util.concurrent.ConcurrentHashMap.newKeySet<HttpURLConnection>()
    fun setEnabled(value: Boolean) { enabled = value; if (!value) active.forEach { it.disconnect() } }
    override fun get(path: String): JSONObject {
        check(enabled) { "API desactivada por el usuario. Solo datos guardados." }
        val started = System.nanoTime()
        val connection = URI("${baseUrl.trimEnd('/')}/$path").toURL().openConnection() as HttpURLConnection
        var status: Int? = null
        var reason: String? = null
        var requestId: String? = null
        var upstream: Double? = null
        active.add(connection)
        try {
            check(enabled) { "API desactivada por el usuario. Solo datos guardados." }
            connection.connectTimeout = 10_000
            connection.readTimeout = 25_000
            connection.setRequestProperty("Accept", "application/json")
            val code = connection.responseCode
            status = code
            requestId = connection.getHeaderField("X-Request-ID")
            upstream = connection.getHeaderField("X-GrexID-Duration-Ms")?.toDoubleOrNull()
            if (code != 200) {
                val detail = try { connection.errorStream?.bufferedReader()?.use {
                    JSONObject(it.readText()).optString("detail").takeIf { text -> text.isNotBlank() }
                } } catch (_: Exception) { null }
                val retry = connection.getHeaderField("Retry-After")
                throw ApiHttpException(code, (detail ?: httpErrorMessage(code)) + " (HTTP $code)" +
                    if (code == 429 && retry != null) " · Reintento indicado por el servidor: $retry" else "")
            }
            return connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
        } catch (failure: Exception) {
            reason = when (failure) {
                is java.net.ConnectException -> "No se puede conectar con el backend del PC. Comprueba que esté abierto y el enlace del emulador esté activo."
                is java.net.SocketTimeoutException -> "La conexión ha agotado el tiempo de espera. Comprueba la red y el backend."
                is java.net.UnknownHostException -> "No se pudo resolver la dirección del servidor."
                is org.json.JSONException -> "El backend devolvió una respuesta JSON no válida."
                is IllegalStateException -> failure.message ?: "Error de conexión."
                else -> "No se pudo comunicar con el backend. Comprueba la conexión."
            }
            if (failure is ApiHttpException) throw failure
            throw IllegalStateException(reason, failure)
        } finally {
            active.remove(connection)
            connection.disconnect()
            record(RequestEvent(if (path.startsWith("alerts/")) "alerts/{alert_id}" else path.substringBefore('?'), status, (System.nanoTime() - started) / 1_000_000,
                reason, requestId, upstream))
        }
    }
}
internal fun httpErrorMessage(code: Int): String = when (code) {
    403 -> "La clave no tiene permiso para esta consulta."
    429 -> "Límite de peticiones alcanzado. Espera antes de actualizar."
    503 -> "Falta configurar la clave en el backend."
    504 -> "GrexID ha tardado demasiado."
    else -> "No se pudo obtener esta sección."
}
internal fun JSONObject.text(field: String): String =
    if (!has(field) || isNull(field)) "" else get(field).toString()
internal fun JSONObject.flag(field: String): Boolean? =
    if (!has(field) || isNull(field)) null else getBoolean(field)
