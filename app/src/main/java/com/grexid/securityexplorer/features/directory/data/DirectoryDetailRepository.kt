package com.grexid.securityexplorer.features.directory.data
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.core.network.*
import com.grexid.securityexplorer.features.directory.model.*
import com.grexid.securityexplorer.features.settings.model.*
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.security.MessageDigest
internal fun mapDirectoryDetail(j:JSONObject,key:DirectoryKey):DirectoryDetail {
    require(j.getString("object_id")==key.id && j.getString("company_id")==key.companyId){"El detalle recibido no corresponde a esta identidad."}
    if(key.ingestionId.isNotBlank())require(j.getString("ingestion_id")==key.ingestionId){"El análisis recibido no corresponde a esta consulta."}
    fun strings(j:JSONObject,name:String):List<String>?=j.optJSONArray(name)?.let{a->require(a.length()<=1000);List(a.length()){a.getString(it)}}
    fun number(j:JSONObject,name:String):Int?=if(!j.has(name)||j.isNull(name))null else j.getInt(name).also{require(it>=0)}
    val exposure=j.optJSONObject("exposure")?.let{e->DirectoryExposure(strings(e,"escalation"),number(e,"escalation_total"),e.flag("escalation_truncated")?:true,
        strings(e,"da_path_via_groups"),number(e,"da_path_via_groups_total"),e.flag("da_path_via_groups_truncated")?:true,number(e,"memberships"),number(e,"tier_zero_in_path"))}
    return DirectoryDetail(key,mapDirectory(j,key.group),j.text("title"),j.text("cascade_impact_score"),strings(j,"system_tags").orEmpty(),exposure)
}
internal interface DirectoryDetailCache {
    fun read(key:DirectoryKey):Pair<JSONObject,Instant>?
    fun save(key:DirectoryKey,json:JSONObject,at:Instant)
    fun remove(key:DirectoryKey)
}
internal class FileDirectoryDetailCache(private val directory:File):DirectoryDetailCache {
    private fun file(key:DirectoryKey):File {
        val hash=MessageDigest.getInstance("SHA-256").digest(key.path().toByteArray(Charsets.UTF_8)).joinToString(""){"%02x".format(it)}
        return File(directory,"$hash.json")
    }
    override fun read(key:DirectoryKey):Pair<JSONObject,Instant>? = try {
        val f=file(key)
        if(!f.exists() || f.length()>4_000_000) null else {
            val j=JSONObject(f.readText(Charsets.UTF_8));require(j.getInt("version")==1)
            val data=j.getJSONObject("data");mapDirectoryDetail(data,key)
            data to Instant.parse(j.getString("at"))
        }
    } catch(_:Exception){null}
    override fun save(key:DirectoryKey,json:JSONObject,at:Instant) {
        mapDirectoryDetail(json,key);directory.mkdirs();val f=file(key);val tmp=File(directory,f.name+".tmp")
        tmp.writeText(JSONObject().put("version",1).put("at",at.toString()).put("data",json).toString(),Charsets.UTF_8)
        java.nio.file.Files.move(tmp.toPath(),f.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING)
    }
    override fun remove(key:DirectoryKey){val f=file(key);check(!f.exists() || f.delete())}
}
internal fun interface DirectoryDetailSource { suspend fun load(key:DirectoryKey):Fetch<DirectoryDetail> }
internal class DirectoryDetailRepository(private val api:JsonApi,private val cache:DirectoryDetailCache,
    private val preferences:PreferencesStore,private val related:(DirectoryKey)->List<com.grexid.securityexplorer.features.solutions.model.SolutionRecord> = {emptyList()},private val findings:(DirectoryKey)->List<com.grexid.securityexplorer.features.compliance.data.IdentityFindingEvidence> = {emptyList()}):DirectoryDetailSource {
    override suspend fun load(key:DirectoryKey):Fetch<DirectoryDetail> = withContext(Dispatchers.IO) {
        fun stored(reason:String):Fetch<DirectoryDetail> {
            val old=cache.read(key)
            return if(old==null) Fetch(error=reason) else try { Fetch(value=mapDirectoryDetail(old.first,key).copy(relatedSolutions=related(key),findingEvidence=findings(key.copy(ingestionId=mapDirectoryDetail(old.first,key).record.ingestionId))),error=reason,stale=true,fetchedAt=old.second) }
            catch(_:Exception){Fetch(error=reason)}
        }
        try {
            key.path()
            val options=preferences.read()
            if(options.testEnabled) return@withContext directoryFixture(key,options)
            if(!options.apiAllowed) return@withContext stored("API desactivada por el usuario. Solo datos guardados.")
            val json=api.get(key.path());ensureActive()
            val detail=mapDirectoryDetail(json,key);val at=Instant.now()
            val warning=try { cache.save(key,json,at);false } catch(_:Exception){true}
            Fetch(value=detail.copy(storageWarning=warning,relatedSolutions=related(key.copy(ingestionId=detail.record.ingestionId)),findingEvidence=findings(key.copy(ingestionId=detail.record.ingestionId))),fetchedAt=at)
        } catch(cancelled:CancellationException){throw cancelled}
        catch(failure:Exception) {
            if(failure is ApiHttpException && failure.statusCode in listOf(401,403,404)) {
                runCatching{cache.remove(key)}
                Fetch(error=failure.message ?: "No se pudo cargar el detalle.")
            } else stored(failure.message ?: "No se pudo cargar el detalle.")
        }
    }
}

private fun directoryFixture(key:DirectoryKey,options:AppPreferences):Fetch<DirectoryDetail>{
    if(key.companyId!="test-company" || !key.id.startsWith(if(key.group)"test-group-" else "test-user-"))return Fetch(error="TEST · Identidad simulada no disponible.")
    if(options.scenario in setOf(TestScenario.PERMISSION_DENIED,TestScenario.RATE_LIMIT,TestScenario.CONNECTION_FAILURE))return Fetch(error="TEST · Error de conexión simulado.")
    val j=JSONObject().put("object_id",key.id).put("company_id",key.companyId).put("ingestion_id","TEST-ingestion")
        .put("display_name","TEST · ${key.id}").put("company_name","TEST Company").put("domain","test.invalid").put("has_da_path",true)
        .put("exposure",JSONObject().put("memberships",2).put("tier_zero_in_path",1).put("da_path_via_groups",org.json.JSONArray().put("test-group-0"))
            .put("da_path_via_groups_total",4).put("da_path_via_groups_truncated",true))
    return Fetch(value=mapDirectoryDetail(j,key),fetchedAt=Instant.now())
}
