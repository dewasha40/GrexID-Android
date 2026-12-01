package com.grexid.securityexplorer.data

import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.core.network.flag
import com.grexid.securityexplorer.features.alerts.model.SecurityAlert
import com.grexid.securityexplorer.features.companies.model.CompanyRecord
import com.grexid.securityexplorer.features.directory.model.DirectoryRecord
import com.grexid.securityexplorer.features.solutions.model.*
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.Instant
import org.json.JSONArray
import org.json.JSONObject
import com.grexid.securityexplorer.features.compliance.data.mapComplianceFinding

internal interface SnapshotStore {
    fun read(): GrexSnapshot?
    fun write(snapshot: GrexSnapshot)
    fun clear()
}
internal class MemorySnapshotStore : SnapshotStore {
    private var snapshot: GrexSnapshot? = null
    override fun read() = snapshot
    override fun write(snapshot: GrexSnapshot) { this.snapshot = snapshot }
    override fun clear() { snapshot = null }
}

/** Only directory data is stored, under Android noBackupFilesDir; never credentials. */
internal class FileSnapshotStore(private val file: File) : SnapshotStore {
    override fun read(): GrexSnapshot? {
        if (!file.exists()) return null
        require(file.length() <= 10_000_000) { "La copia local supera el límite de tamaño." }
        return SnapshotCodec.decode(file.readText())
    }
    override fun write(snapshot: GrexSnapshot) {
        file.parentFile?.mkdirs()
        val temporary = File(file.parentFile, file.name + ".tmp")
        temporary.writeText(SnapshotCodec.encode(snapshot))
        try {
            Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (unsupported: java.nio.file.AtomicMoveNotSupportedException) {
            Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }
    override fun clear() {
        if (file.exists() && !file.delete()) throw IllegalStateException("No se pudo borrar la copia local.")
    }
}

internal fun mergeSnapshots(current: GrexSnapshot, previous: GrexSnapshot?): GrexSnapshot {
    fun <T> merge(fresh: Fetch<T>, old: Fetch<T>?): Fetch<T> = when {
        fresh.error == null -> fresh
        old?.value != null -> Fetch(value = old.value, error = fresh.error, stale = true, fetchedAt = old.fetchedAt)
        else -> fresh
    }
    return current.copy(alerts = merge(current.alerts, previous?.alerts), users = merge(current.users, previous?.users),
        groups = merge(current.groups, previous?.groups), solutions = merge(current.solutions, previous?.solutions),
        companies = merge(current.companies, previous?.companies),compliance=merge(current.compliance,previous?.compliance))
}

internal object SnapshotCodec {
    private fun json(vararg pairs: Pair<String, Any?>) = JSONObject().apply {
        pairs.forEach { (key, value) -> put(key, value ?: JSONObject.NULL) }
    }
    private fun <T> putResult(root: JSONObject, name: String, result: Fetch<T>, fallback: Instant, encode: (T) -> Any) {
        result.value?.let { root.put(name, json("at" to (result.fetchedAt ?: fallback).toString(), "value" to encode(it))) }
    }
    fun encode(snapshot: GrexSnapshot): String {
        val root = json("version" to 1, "fetchedAt" to snapshot.fetchedAt.toString())
        putResult(root, "alerts", snapshot.alerts, snapshot.fetchedAt) { rows -> JSONArray(rows.map {
            json("title" to it.title, "description" to it.description, "severity" to it.severity,
                "id" to it.id, "companyId" to it.companyId, "status" to it.status, "entityId" to it.entityId,"entityType" to it.entityType) }) }
        fun directory(rows: List<DirectoryRecord>) = JSONArray(rows.map {
            json("id" to it.id, "name" to it.name, "company" to it.company, "domain" to it.domain,
                "detail" to it.detail, "risk" to it.risk, "priority" to it.priority,
                "hasPath" to it.hasPath, "tierZero" to it.tierZero, "members" to it.members, "companyId" to it.companyId,"ingestionId" to it.ingestionId) })
        putResult(root, "users", snapshot.users, snapshot.fetchedAt, ::directory)
        putResult(root, "groups", snapshot.groups, snapshot.fetchedAt, ::directory)
        putResult(root, "companies", snapshot.companies, snapshot.fetchedAt) { rows -> JSONArray(rows.map {
            json("id" to it.id, "name" to it.name) }) }
        putResult(root, "solutions", snapshot.solutions, snapshot.fetchedAt) { data ->
            json("total" to data.total, "records" to JSONArray(data.records.map {
                json("name" to it.name, "company" to it.company, "priority" to it.priority,
                    "impact" to it.impact, "blocked" to it.blocked, "inPath" to it.inPath,
                    "tierZero" to it.tierZero, "recommendation" to it.recommendation,
                    "objectId" to it.objectId,"objectType" to it.objectType,"companyId" to it.companyId,
                    "ingestionId" to it.ingestionId,"rank" to it.rank) })) }
        putResult(root,"compliance",snapshot.compliance,snapshot.fetchedAt){rows->JSONArray(rows.map{r->
            json("id" to r.id,"check_id" to r.checkId,"check_name" to r.name,"category" to r.category,"status" to r.status,"severity" to r.severity,
                "affected_count" to r.affected,"total_checked" to r.checked,"percentage" to r.percentage,"company_id" to r.companyId,"company_name" to r.companyName,"ingestion_id" to r.ingestionId,"source" to r.source,
                "override" to r.overrideType?.let{json("override_type" to it)})})}
        return root.toString()
    }
    fun decode(text: String): GrexSnapshot {
        val root = JSONObject(text)
        require(root.getInt("version") == 1) { "Versión de copia local no compatible." }
        fun <T> result(name: String, decode: (Any) -> T): Fetch<T> {
            val stored = root.optJSONObject(name) ?: return Fetch(error = "No hay copia local de esta sección.")
            return Fetch(value = decode(stored.get("value")), fetchedAt = Instant.parse(stored.getString("at")))
        }
        fun <T> rows(value: Any, map: (JSONObject) -> T): List<T> {
            val array = value as JSONArray
            return List(array.length()) { map(array.getJSONObject(it)) }
        }
        fun directory(value: Any) = rows(value) { item -> DirectoryRecord(item.getString("id"), item.getString("name"),
            item.getString("company"), item.getString("domain"), item.getString("detail"), item.getString("risk"),
            item.getString("priority"), item.flag("hasPath"), item.flag("tierZero"), item.getString("members"), item.optString("companyId"),item.optString("ingestionId")) }
        return GrexSnapshot(
            result("alerts") { rows(it) { item -> SecurityAlert(item.getString("title"), item.getString("description"),
                item.getString("severity"), item.getString("id"), item.getString("companyId"), item.getString("status"),item.optString("entityId"),item.optString("entityType")) } },
            result("users", ::directory), result("groups", ::directory),
            result("solutions") { value -> val item = value as JSONObject
                SolutionsData(rows(item.getJSONArray("records")) { row -> SolutionRecord(row.getString("name"),
                    row.getString("company"), row.getString("priority"), row.getString("impact"), row.getString("blocked"),
                    row.getString("inPath"), row.flag("tierZero"), row.getString("recommendation"),row.optString("objectId"),row.optString("objectType"),
                    row.optString("companyId"),row.optString("ingestionId"),
                    if(row.has("rank") && !row.isNull("rank"))row.getInt("rank") else null) },
                    if (item.isNull("total")) null else item.getInt("total")) },
            result("companies") { rows(it) { item -> CompanyRecord(item.getString("id"), item.getString("name")) } },
            Instant.parse(root.getString("fetchedAt")),compliance=result("compliance"){rows(it,::mapComplianceFinding)})
    }
}
