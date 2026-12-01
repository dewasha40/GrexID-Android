package com.grexid.securityexplorer.core.network

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

internal fun interface ApiCredential { fun read(): String? }
internal fun validateApiKey(value: String): String {
    val key = value.trim()
    require(key.startsWith("grx_") && key.length in 20..4096 && key.none { it.isWhitespace() || it.isISOControl() }) {
        "Introduce una clave API de GrexID válida."
    }
    return key
}
internal class DirectGrexApi(private val credential: ApiCredential,
    private val record: (RequestEvent) -> Unit = NetworkDiagnostics::record,
    private val connect: (URI) -> HttpURLConnection = { it.toURL().openConnection() as HttpURLConnection }) : JsonApi {
    @Volatile private var enabled = true
    private val generation = AtomicLong()
    private val active = ConcurrentHashMap.newKeySet<HttpURLConnection>()
    fun setEnabled(value: Boolean) {
        enabled = value
        if (!value) { generation.incrementAndGet(); active.forEach { it.disconnect() } }
    }
    override fun get(path: String): JSONObject {
        check(enabled) { "API desactivada por el usuario. Solo datos guardados." }
        val epoch = generation.get()
        val uri = URI("https://portal.grexid.eu/api/v1/$path")
        require(uri.scheme == "https" && uri.host == "portal.grexid.eu" && uri.fragment == null &&
            uri.normalize().rawPath == uri.rawPath && uri.path.split('/').none { it == ".." || it == "." } && uri.rawPath.startsWith("/api/v1/") &&
            path.substringBefore('/').substringBefore('?') in setOf("alerts", "users", "groups", "solutions", "companies", "attack-paths", "findings")) {
            "Consulta API no permitida."
        }
        val key = credential.read()?.let(::validateApiKey)
            ?: throw IllegalStateException("Falta configurar la clave API en Ajustes.")
        check(enabled && epoch == generation.get()) { "La consulta se ha cancelado." }
        val started = System.nanoTime()
        val connection = connect(uri)
        var status: Int? = null
        var reason: String? = null
        active.add(connection)
        try {
            check(enabled && epoch == generation.get()) { "La consulta se ha cancelado." }
            connection.instanceFollowRedirects = false // Credentials never follow redirects.
            connection.requestMethod = "GET"
            connection.connectTimeout = 10_000
            connection.readTimeout = 25_000
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("Authorization", "Bearer $key")
            status = connection.responseCode
            if (status != 200) throw ApiHttpException(status, when (status) {
                401 -> "GrexID rechazó la clave API. Compruébala en Ajustes."
                403 -> "La clave no tiene permiso para esta consulta."
                404 -> "La alerta o el recurso no existe o no está disponible para esta clave."
                429 -> "Límite de peticiones alcanzado. Espera antes de actualizar."
                in 300..399 -> "GrexID ha redirigido la consulta. Por seguridad no se envía la clave a otra dirección."
                else -> "GrexID no pudo completar la consulta."
            } + " (HTTP $status)") // Never display server bodies that could echo credentials.
            val json = connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
            check(enabled && epoch == generation.get()) { "La consulta se ha cancelado." }
            return json
        } catch (failure: Exception) {
            reason = when (failure) {
                is ApiHttpException -> failure.message
                is java.net.SocketTimeoutException -> "GrexID ha tardado demasiado. Comprueba la conexión."
                is java.net.UnknownHostException -> "No se pudo resolver la dirección de GrexID."
                is javax.net.ssl.SSLException -> "No se pudo establecer una conexión segura con GrexID."
                is org.json.JSONException -> "GrexID devolvió una respuesta JSON no válida."
                is IllegalStateException -> "La consulta se ha cancelado."
                else -> "No se pudo conectar con GrexID. Comprueba Internet."
            }
            if (failure is ApiHttpException) throw failure
            throw IllegalStateException(reason)
        } finally {
            active.remove(connection)
            connection.disconnect()
            record(RequestEvent(if (path.startsWith("alerts/")) "alerts/{alert_id}" else if(path.startsWith("solutions/")) "solutions/{object_type}/{object_id}" else if(path.startsWith("findings/")) "findings/{finding_id}" else if(path.startsWith("users/")) "users/{object_id}" else if(path.startsWith("groups/")) "groups/{object_id}" else path.substringBefore('?'),
                status, (System.nanoTime() - started) / 1_000_000, reason, null))
        }
    }
}
internal class DirectConnectionProbe(private val api: JsonApi) : ConnectionProbe {
    override suspend fun check(): String? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try { api.paged("alerts"); null }
        catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
        catch (failure: Exception) { failure.message ?: "No hay conexión con la API." }
    }
}
