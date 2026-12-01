package com.grexid.securityexplorer.features.solutions.data

import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.core.network.*
import com.grexid.securityexplorer.features.solutions.model.*
import com.grexid.securityexplorer.features.settings.model.*
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.security.MessageDigest

internal fun mapSolutionDetail(j:JSONObject,key:SolutionKey):SolutionDetail {
    require(j.getString("object_id")==key.id && j.getString("object_type")==key.type && j.getString("company_id")==key.companyId) {
        "El detalle recibido no corresponde a esta solución."
    }
    if(key.ingestionId.isNotBlank()) require(j.getString("ingestion_id")==key.ingestionId) { "El análisis recibido no corresponde a esta consulta." }
    fun endpoint(name:String)=j.optJSONObject(name)?.let { SolutionEndpoint(it.text("id"),it.text("name"),it.text("type")) }
    val affected=j.optJSONObject("affected")
    fun identities(name:String):List<AffectedIdentity> {
        val rows=affected?.optJSONArray(name) ?: return emptyList()
        require(rows.length()<=5000)
        return List(rows.length()) { val row=rows.getJSONObject(it)
            AffectedIdentity(row.text("object_id"),row.text("name"),row.text("type"),row.text("operational_outcome")) }
    }
    fun total(name:String):Int?=if(affected==null || !affected.has(name) || affected.isNull(name)) null else affected.getInt(name).also { require(it>=0) }
    val account=j.optJSONObject("account")?.let { a ->
        val caveats=a.optJSONArray("caveats")
        RemediationAccount(a.text("verdict"),a.text("what_changes"),a.text("security_benefit"),a.text("operational_cost"),
            a.text("usage_evidence"),a.text("unaffected"),a.text("judgement"),
            if(caveats==null)emptyList() else List(caveats.length()){caveats.getString(it)},a.text("lost_rights"),a.text("summary")) }
    return SolutionDetail(key,mapSolution(j),endpoint("source"),endpoint("target"),j.text("relationship"),
        identities("uniquely_blocked"),identities("also_in_path"),total("uniquely_blocked_total"),total("in_path_total"),
        affected?.flag("truncated") ?: true,j.flag("operational_assessed"),account)
}
internal interface SolutionDetailCache {
    fun read(key:SolutionKey):Pair<JSONObject,Instant>?
    fun save(key:SolutionKey,json:JSONObject,at:Instant)
    fun remove(key:SolutionKey)
}
internal class FileSolutionDetailCache(private val directory:File):SolutionDetailCache {
    private fun file(key:SolutionKey):File {
        val hash=MessageDigest.getInstance("SHA-256").digest(key.path().toByteArray(Charsets.UTF_8)).joinToString(""){"%02x".format(it)}
        return File(directory,"$hash.json")
    }
    override fun read(key:SolutionKey):Pair<JSONObject,Instant>? = try {
        val f=file(key)
        if(!f.exists() || f.length()>4_000_000) null else {
            val j=JSONObject(f.readText(Charsets.UTF_8));require(j.getInt("version")==1)
            val data=j.getJSONObject("data");mapSolutionDetail(data,key)
            data to Instant.parse(j.getString("at"))
        }
    } catch(_:Exception){null}
    override fun save(key:SolutionKey,json:JSONObject,at:Instant) {
        mapSolutionDetail(json,key);directory.mkdirs();val f=file(key);val tmp=File(directory,f.name+".tmp")
        tmp.writeText(JSONObject().put("version",1).put("at",at.toString()).put("data",json).toString(),Charsets.UTF_8)
        java.nio.file.Files.move(tmp.toPath(),f.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING)
    }
    fun related(key:com.grexid.securityexplorer.features.directory.model.DirectoryKey):List<SolutionRecord> {
        if(key.companyId.isBlank() || key.ingestionId.isBlank())return emptyList()
        return directory.listFiles().orEmpty().filter{it.extension=="json" && it.length()<=4_000_000}.mapNotNull { f -> runCatching {
            val j=JSONObject(f.readText(Charsets.UTF_8)).getJSONObject("data")
            val k=SolutionKey(j.getString("object_type"),j.getString("object_id"),j.getString("company_id"),j.getString("ingestion_id"))
            if(k.companyId!=key.companyId || k.ingestionId!=key.ingestionId)return@runCatching null
            val d=mapSolutionDetail(j,k)
            d.record.takeIf{d.source?.id==key.id || d.target?.id==key.id}
        }.getOrNull() }.distinctBy{it.detailKey()}.sortedBy{it.rank?:Int.MAX_VALUE}
    }
    override fun remove(key:SolutionKey){val f=file(key);check(!f.exists() || f.delete())}
}
internal fun interface SolutionDetailSource { suspend fun load(key:SolutionKey):Fetch<SolutionDetail> }
internal class SolutionDetailRepository(private val api:JsonApi,private val cache:SolutionDetailCache,
    private val preferences:PreferencesStore):SolutionDetailSource {
    override suspend fun load(key:SolutionKey):Fetch<SolutionDetail> = withContext(Dispatchers.IO) {
        fun stored(reason:String):Fetch<SolutionDetail> {
            val old=cache.read(key)
            return if(old==null) Fetch(error=reason) else try { Fetch(value=mapSolutionDetail(old.first,key),error=reason,stale=true,fetchedAt=old.second) }
            catch(_:Exception){Fetch(error=reason)}
        }
        try {
            key.path()
            val options=preferences.read()
            if(options.testEnabled) return@withContext SolutionDetailFixtures.result(key,options)
            if(!options.apiAllowed) return@withContext stored("API desactivada por el usuario. Solo datos guardados.")
            val json=api.get(key.path());ensureActive()
            val detail=mapSolutionDetail(json,key);val at=Instant.now()
            val warning=try { cache.save(key,json,at);false } catch(_:Exception){true}
            Fetch(value=detail.copy(storageWarning=warning),fetchedAt=at)
        } catch(cancelled:CancellationException){throw cancelled}
        catch(failure:Exception) {
            if(failure is ApiHttpException && failure.statusCode in listOf(401,403,404)) {
                runCatching{cache.remove(key)}
                Fetch(error=failure.message ?: "No se pudo cargar el detalle.")
            } else stored(failure.message ?: "No se pudo cargar el detalle.")
        }
    }
}
internal object SolutionDetailFixtures {
    fun result(key:SolutionKey,options:AppPreferences):Fetch<SolutionDetail> {
        if(key.id!="test-solution" || key.companyId!="test-company")return Fetch(error="TEST · Solución simulada no disponible.")
        when(options.scenario){
            TestScenario.PERMISSION_DENIED -> return Fetch(error="TEST · Simulación: permiso denegado (HTTP 403).")
            TestScenario.RATE_LIMIT -> return Fetch(error="TEST · Simulación: límite de peticiones (HTTP 429).")
            TestScenario.CONNECTION_FAILURE -> return Fetch(error="TEST · Simulación: backend sin conexión.")
            else -> Unit
        }
        val j=JSONObject().put("object_id",key.id).put("object_type",key.type).put("company_id",key.companyId)
            .put("ingestion_id",key.ingestionId).put("name","TEST · Review permissions").put("company_name","TEST Company")
            .put("priority","HIGH").put("impact_score",25).put("users_uniquely_blocked",2).put("users_in_path",4)
            .put("targets_tier_zero",true).put("recommendation","TEST · Datos simulados / Simulated data")
            .put("relationship","GenericWrite").put("operational_assessed",false)
            .put("source",JSONObject().put("id","test-user-0").put("name","TEST User").put("type","user"))
            .put("target",JSONObject().put("id","test-group-0").put("name","TEST Group").put("type","group"))
            .put("affected",JSONObject().put("uniquely_blocked_total",2).put("in_path_total",4).put("truncated",true)
                .put("uniquely_blocked",org.json.JSONArray().put(JSONObject().put("object_id","test-user-0").put("name","TEST User").put("type","user").put("operational_outcome","not_assessed"))))
        return Fetch(value=mapSolutionDetail(j,key),fetchedAt=Instant.now())
    }
}
