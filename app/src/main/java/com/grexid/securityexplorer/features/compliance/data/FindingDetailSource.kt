package com.grexid.securityexplorer.features.compliance.data
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.core.network.*
import com.grexid.securityexplorer.features.compliance.model.*
import com.grexid.securityexplorer.features.settings.model.*
import kotlinx.coroutines.*
import org.json.JSONObject
import java.time.Instant

internal fun mapFindingDetail(j:JSONObject,q:FindingQuery):FindingDetail {
    val finding=mapComplianceFinding(j)
    require(finding.id==q.key.id && finding.companyId==q.key.companyId && finding.ingestionId==q.key.ingestionId && finding.source==q.key.source){"El control recibido no corresponde a la empresa y análisis solicitados."}
    val w=j.getJSONObject("affected_objects");val meta=w.getJSONObject("meta");val data=w.getJSONArray("data")
    val total=meta.getInt("total");val offset=meta.getInt("offset");val limit=meta.getInt("limit");val stored=meta.getInt("stored");val affected=meta.getInt("affected_count");val more=meta.getBoolean("has_more")
    require(total>=0 && offset==q.offset && limit==q.limit && stored>=0 && affected>=0 && data.length()<=limit && (!more || data.length()>0)) {"La página de objetos afectados no es válida."}
    val objects=List(data.length()){i->val r=data.getJSONObject(i);val id=r.getString("object_id");require(id.isNotBlank());FindingObject(id,r.text("name").ifBlank{id},r.text("type"),r.flag("enabled"))}
    require(objects.map{it.id}.distinct().size==objects.size)
    require(q.enabled==null || objects.all{it.enabled==q.enabled}){"La página recibida no respeta el filtro de estado."}
    val refs=j.optJSONArray("references")
    return FindingDetail(finding,j.getString("description"),j.getString("impact"),j.getString("remediation"),j.text("technical_details").takeIf{it.isNotBlank()},j.text("mitre_attack").takeIf{it.isNotBlank()},
        refs?.let{List(it.length()){i->it.getString(i)}}?:emptyList(),FindingWindow(objects,total,offset,limit,more,stored,affected,meta.getBoolean("complete")))
}
internal fun interface FindingDetailSource { suspend fun load(query:FindingQuery):Fetch<FindingDetail> }
internal class FindingDetailRepository(private val api:JsonApi,private val cache:FindingDetailCache,private val preferences:PreferencesStore):FindingDetailSource {
    override suspend fun load(query:FindingQuery):Fetch<FindingDetail> = withContext(Dispatchers.IO) {
        fun saved(reason:String):Fetch<FindingDetail> {
            val old=cache.read(query)
            return if(old==null) Fetch(error=reason) else Fetch(value=old.first,error=reason,stale=true,fetchedAt=old.second)
        }
        try {
            query.path();val options=preferences.read()
            if(options.testEnabled) return@withContext Fetch(error="TEST · Este control no tiene detalle simulado. No se consulta la API.")
            if(!options.apiAllowed) return@withContext saved("API desactivada por el usuario. Solo datos guardados.")
            val json=api.get(query.path());val detail=mapFindingDetail(json,query);ensureActive();val at=Instant.now()
            val warning=try{cache.save(query,json,at);false}catch(_:Exception){true}
            Fetch(value=detail.copy(storageWarning=warning),fetchedAt=at)
        } catch(c:CancellationException){throw c}
        catch(e:Exception){
            val reason=e.message?:"No se pudo cargar el control de cumplimiento."
            if(e is ApiHttpException && e.statusCode in setOf(401,403,404)){runCatching{cache.remove(query.key)};Fetch(error=reason)}
            else saved(reason)
        }
    }
}
