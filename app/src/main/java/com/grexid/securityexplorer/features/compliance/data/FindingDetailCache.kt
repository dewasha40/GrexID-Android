package com.grexid.securityexplorer.features.compliance.data
import com.grexid.securityexplorer.features.compliance.model.*
import com.grexid.securityexplorer.features.directory.model.DirectoryKey
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.security.MessageDigest
internal data class IdentityFindingEvidence(val finding:ComplianceFinding,val objectEnabled:Boolean?,val consultedAt:Instant)
internal interface FindingDetailCache {
    fun read(query:FindingQuery):Pair<FindingDetail,Instant>?
    fun save(query:FindingQuery,json:JSONObject,at:Instant)
    fun remove(key:FindingKey)
}
internal class FileFindingDetailCache(private val directory:File):FindingDetailCache {
    private fun hash(s:String)=MessageDigest.getInstance("SHA-256").digest(s.toByteArray(Charsets.UTF_8)).joinToString(""){"%02x".format(it)}
    private fun folder(k:FindingKey)=File(directory,hash("${k.companyId}|${k.ingestionId}|${k.source}|${k.id}"))
    private fun file(q:FindingQuery)=File(folder(q.key),hash(q.cacheIdentity())+".json")
    override fun read(query:FindingQuery):Pair<FindingDetail,Instant>?=try {
        val f=file(query);if(!f.exists() || f.length()>8_000_000)null else {
            val j=JSONObject(f.readText(Charsets.UTF_8));require(j.getInt("version")==1)
            mapFindingDetail(j.getJSONObject("data"),query) to Instant.parse(j.getString("at"))
        }
    } catch(_:Exception){null}
    override fun save(query:FindingQuery,json:JSONObject,at:Instant) {
        mapFindingDetail(json,query);val f=file(query);f.parentFile?.mkdirs();val tmp=File(f.parentFile,f.name+".tmp")
        tmp.writeText(JSONObject().put("version",1).put("at",at.toString()).put("data",json).put("offset",query.offset).put("limit",query.limit).put("enabled",query.enabled?:JSONObject.NULL).toString(),Charsets.UTF_8)
        java.nio.file.Files.move(tmp.toPath(),f.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING)
    }
    override fun remove(key:FindingKey){folder(key).listFiles()?.filter{it.isFile && it.extension=="json"}?.forEach{check(it.delete())}}
    fun related(key:DirectoryKey):List<IdentityFindingEvidence> {
        if(key.ingestionId.isBlank())return emptyList()
        val found=mutableListOf<IdentityFindingEvidence>()
        directory.listFiles()?.filter{it.isDirectory}?.take(2000)?.forEach{folder->
            folder.listFiles()?.filter{it.extension=="json" && it.length()<=8_000_000}?.take(1000)?.forEach{f->
                runCatching {
                    val j=JSONObject(f.readText(Charsets.UTF_8));require(j.getInt("version")==1);val data=j.getJSONObject("data");val r=mapComplianceFinding(data)
                    if(r.companyId==key.companyId && r.ingestionId==key.ingestionId) {
                        val q=FindingQuery(FindingKey(r.id,r.companyId,r.ingestionId,r.source),j.getInt("offset"),if(j.isNull("enabled"))null else j.getBoolean("enabled"),j.getInt("limit"))
                        val detail=mapFindingDetail(data,q)
                        val obj=detail.window.objects.singleOrNull{it.id==key.id && (it.type.isBlank() || it.type.equals(if(key.group)"group" else "user",true))}
                        if(obj!=null)found+=IdentityFindingEvidence(r,obj.enabled,Instant.parse(j.getString("at")))
                    }
                }
            }
        }
        return found.groupBy{it.finding.id}.values.map{rows->rows.maxBy{it.consultedAt}}
    }
}
