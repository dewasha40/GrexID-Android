package com.grexid.securityexplorer.features.alerts.data

import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.core.model.severity
import com.grexid.securityexplorer.core.network.*
import com.grexid.securityexplorer.features.alerts.model.AlertDetail
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.security.MessageDigest
import java.time.Instant

internal fun interface AlertDetailSource { suspend fun load(id: String): Fetch<AlertDetail> }
internal interface AlertDetailCache {
    fun read(id: String): Fetch<AlertDetail>?
    fun save(id: String, json: JSONObject, at: Instant)
}
internal class MemoryAlertDetailCache : AlertDetailCache {
    private val values = mutableMapOf<String, Fetch<AlertDetail>>()
    override fun read(id: String) = values[id]
    override fun save(id: String, json: JSONObject, at: Instant) {
        values[id] = Fetch(value = mapAlertDetail(json), fetchedAt = at)
    }
}
internal class FileAlertDetailCache(private val directory: File) : AlertDetailCache {
    private fun file(id: String): File {
        val hash = MessageDigest.getInstance("SHA-256").digest(id.toByteArray()).joinToString("") { "%02x".format(it) }
        return File(directory, "$hash.json")
    }
    override fun read(id: String): Fetch<AlertDetail>? = try {
        val file = file(id)
        if (!file.exists() || file.length() > 2_000_000) null else {
            val root = JSONObject(file.readText())
            require(root.getInt("version") == 1)
            val detail = mapAlertDetail(root.getJSONObject("data"))
            require(detail.id == id)
            Fetch(value = detail, fetchedAt = Instant.parse(root.getString("at")))
        }
    } catch (_: Exception) { null }
    override fun save(id: String, json: JSONObject, at: Instant) {
        directory.mkdirs()
        val target = file(id)
        val temp = File(directory, target.name + ".tmp")
        temp.writeText(JSONObject().put("version", 1).put("at", at.toString()).put("data", json).toString())
        java.nio.file.Files.move(temp.toPath(), target.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING)
    }
}
internal class AlertDetailRepository(private val api: JsonApi, private val cache: AlertDetailCache) : AlertDetailSource {
    override suspend fun load(id: String): Fetch<AlertDetail> = withContext(Dispatchers.IO) {
        try {
            require(id.isNotBlank())
            val json = api.get("alerts/" + URLEncoder.encode(id, "UTF-8").replace("+", "%20"))
            val detail = mapAlertDetail(json)
            require(detail.id == id) { "El detalle recibido no corresponde a esta alerta." }
            val at = Instant.now()
            try { cache.save(id, json, at) } catch (_: Exception) { /* Live result remains usable. */ }
            Fetch(value = detail, fetchedAt = at)
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (failure: Exception) {
            val old = if (failure is ApiHttpException && failure.statusCode in listOf(401, 403, 404)) null else cache.read(id)
            val reason = failure.message ?: "No se pudo cargar el detalle."
            if (old?.value != null) Fetch(value = old.value, error = reason, stale = true, fetchedAt = old.fetchedAt)
            else Fetch(error = reason)
        }
    }
}
internal fun mapAlertDetail(item: JSONObject): AlertDetail {
    fun optional(key: String) = item.text(key).takeIf { it.isNotBlank() }
    val tags = item.optJSONArray("entity_tags")
    return AlertDetail(item.getString("id"), item.text("rule_name").ifBlank { "Alerta sin nombre" },
        item.text("company_name"), severity(item.text("criticality")), item.text("status"), item.text("rule_type"),
        item.text("matched_entity_name"), item.text("matched_entity_type"), optional("assigned_to"),
        optional("created_at"), optional("acknowledged_at"), optional("resolved_at"),
        item.optJSONObject("matched_conditions")?.toString(2), item.optJSONObject("context")?.toString(2),
        if (tags == null) emptyList() else List(tags.length()) { tags.get(it).toString() }, optional("notes"))
}
