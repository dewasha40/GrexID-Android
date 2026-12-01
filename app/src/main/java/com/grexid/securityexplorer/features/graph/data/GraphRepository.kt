package com.grexid.securityexplorer.features.graph.data

import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.core.network.*
import com.grexid.securityexplorer.features.graph.model.*
import com.grexid.securityexplorer.features.settings.model.*
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.time.Instant

internal fun mapGraph(json:JSONObject,query:GraphQuery):AttackGraph {
    require(json.getString("source_id")==query.sourceId && json.getString("target_id")==query.targetId) { "El grafo recibido no corresponde a esta consulta." }
    require(json.optString("company_id")==query.companyId) { "El grafo recibido corresponde a otra empresa." }
    if(query.ingestionId.isNotBlank())require(json.getString("ingestion_id")==query.ingestionId)
    val ns=json.getJSONArray("nodes");val es=json.getJSONArray("edges")
    require(ns.length()<=2000 && es.length()<=10000){"El grafo es demasiado grande. Reduce los límites de consulta."}
    val nodes=List(ns.length()){ val n=ns.getJSONObject(it);GraphNode(n.getString("id"),n.getString("label"),n.getString("type"),n.getString("object_id"),n.optJSONObject("properties")?.toString(2).orEmpty()) }
    val edges=List(es.length()){ val e=es.getJSONObject(it);GraphEdge(e.getString("id"),e.getString("source"),e.getString("target"),e.getString("label"),e.optJSONObject("properties")?.toString(2).orEmpty()) }
    val ids=nodes.map{it.id}.toSet()
    require(ids.size==nodes.size && ids.none{it.isBlank()} && edges.map{it.id}.toSet().size==edges.size)
    require(edges.all { it.source in ids && it.target in ids }) { "El grafo contiene relaciones sin sus nodos." }
    val sources=json.getJSONObject("graph");require(!sources.optBoolean("live_consulted",false))
    val answered=json.getBoolean("answered");val hasPath=json.getBoolean("has_path");val count=json.getInt("path_count")
    require(count>=0 && (!hasPath || nodes.isNotEmpty()))
    return AttackGraph(query.companyId,json.getString("ingestion_id"),query.sourceId,query.targetId,
        answered,hasPath,count,json.getBoolean("truncated"),json.getBoolean("answer_bounded"),
        sources.getBoolean("stored_available"),nodes,edges,json.optString("message").takeIf{it.isNotBlank() && it!="null"},
        minPathLength=if(json.has("min_path_length")) json.getInt("min_path_length") else null,
        fanOutCount=if(json.has("fan_out_count")) json.getInt("fan_out_count") else null,
        excludedCount=if(json.has("excluded_count")) json.getInt("excluded_count") else null)
}
internal interface GraphCache { fun read(query:GraphQuery):Pair<JSONObject,Instant>?;fun save(query:GraphQuery,json:JSONObject,at:Instant);fun remove(query:GraphQuery) }
internal class FileGraphCache(private val directory:File):GraphCache {
    private fun file(q:GraphQuery):File { val hash=MessageDigest.getInstance("SHA-256").digest(q.path().toByteArray()).joinToString(""){"%02x".format(it)};return File(directory,"$hash.json") }
    override fun read(query:GraphQuery):Pair<JSONObject,Instant>? = try {
        val f=file(query); if(!f.exists() || f.length()>8_000_000)null else { val j=JSONObject(f.readText());require(j.getInt("version")==1); j.getJSONObject("data") to Instant.parse(j.getString("at")) }
    } catch(failure:Exception){null}
    override fun save(query:GraphQuery,json:JSONObject,at:Instant){directory.mkdirs();val f=file(query);val tmp=File(directory,f.name+".tmp");tmp.writeText(JSONObject().put("version",1).put("at",at.toString()).put("data",json).toString());java.nio.file.Files.move(tmp.toPath(),f.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING)}
    override fun remove(query:GraphQuery){val f=file(query);check(!f.exists() || f.delete())}
}
internal fun interface GraphSource { suspend fun load(query:GraphQuery):Fetch<AttackGraph> }
internal class GraphRepository(private val api:JsonApi,private val cache:GraphCache,private val preferences:PreferencesStore):GraphSource {
    override suspend fun load(query:GraphQuery):Fetch<AttackGraph> = withContext(Dispatchers.IO) {
        query.path();val options=preferences.read()
        if(options.testEnabled)return@withContext GraphFixtures.result(query,options)
        fun cached(reason:String):Fetch<AttackGraph> {val old=cache.read(query);return if(old==null)Fetch(error=reason) else try{Fetch(value=mapGraph(old.first,query),error=reason,stale=true,fetchedAt=old.second)}catch(failure:Exception){Fetch(error=reason)} }
        if(!options.apiAllowed)return@withContext cached("API desactivada por el usuario. Solo datos guardados.")
        try { val raw=api.get(query.path());val graph=mapGraph(raw,query);val at=Instant.now()
            currentCoroutineContext().ensureActive()
            val warning=try{cache.save(query,raw,at);null}catch(failure:Exception){ "No se pudo guardar el grafo para uso offline." }
            Fetch(value=graph.copy(storageWarning=warning),fetchedAt=at)
        } catch(cancelled:CancellationException){throw cancelled}
        catch(failure:Exception){
            val reason=failure.message?:"No se pudo cargar el grafo."
            if(failure is ApiHttpException && failure.statusCode in listOf(401,403,404)){
                try{cache.remove(query)}catch(ignored:Exception){};Fetch(error=reason)
            } else cached(reason)
        }
    }
}
internal object GraphFixtures {
    fun result(q:GraphQuery,options:AppPreferences):Fetch<AttackGraph>{
        val error=when(options.scenario){TestScenario.CONNECTION_FAILURE->"TEST · Simulación: backend sin conexión.";TestScenario.PERMISSION_DENIED->"TEST · Simulación: permiso denegado (HTTP 403).";TestScenario.RATE_LIMIT->"TEST · Simulación: límite de peticiones (HTTP 429).";else->null}
        if(error!=null)return Fetch(error=error)
        val empty=options.scenario==TestScenario.EMPTY
        val count=if(options.scenario==TestScenario.RANDOM)kotlin.random.Random(options.seed).nextInt(3,8) else 4
        val nodes=if(empty)emptyList() else List(count){i->GraphNode("test-node-$i","TEST · ${i+1}",if(i==0)"User" else "Group",when(i){0->q.sourceId;count-1->q.targetId;else->"test-object-$i"},"{\"TEST\": true}")}
        val edges=(0 until (nodes.size-1).coerceAtLeast(0)).map{i->GraphEdge("test-edge-$i",nodes[i].id,nodes[i+1].id,if(i==0)"MemberOf" else "GenericAll")}
        return Fetch(value=AttackGraph(q.companyId,"TEST-ingestion",q.sourceId,q.targetId,true,!empty,if(empty)0 else 1,false,false,true,nodes,edges),fetchedAt=Instant.now())
    }
}
