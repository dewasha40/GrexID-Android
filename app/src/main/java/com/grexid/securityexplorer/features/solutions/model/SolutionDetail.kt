package com.grexid.securityexplorer.features.solutions.model

import java.net.URLEncoder
import com.grexid.securityexplorer.features.graph.model.GraphQuery

internal data class SolutionKey(val type:String,val id:String,val companyId:String,val ingestionId:String="") {
    fun path():String {
        require(type in setOf("ace","membership") && id.isNotBlank() && id.length<=512)
        require(companyId.isNotBlank() && companyId.length<=64 && ingestionId.length<=256)
        fun enc(s:String)=URLEncoder.encode(s,"UTF-8").replace("+","%20")
        return "solutions/${enc(type)}/${enc(id)}?company_id=${enc(companyId)}"+
            if(ingestionId.isNotBlank()) "&ingestion_id=${enc(ingestionId)}" else ""
    }
}
internal data class SolutionEndpoint(val id:String,val name:String,val type:String)
internal data class AffectedIdentity(val id:String,val name:String,val type:String,val outcome:String)
internal data class RemediationAccount(val verdict:String,val whatChanges:String,val securityBenefit:String,
    val operationalCost:String,val usageEvidence:String,val unaffected:String,val judgement:String,
    val caveats:List<String>,val lostRights:String,val summary:String)
internal data class SolutionDetail(val key:SolutionKey,val record:SolutionRecord,val source:SolutionEndpoint?,
    val target:SolutionEndpoint?,val relationship:String,val blocked:List<AffectedIdentity>,val inPath:List<AffectedIdentity>,
    val blockedTotal:Int?,val inPathTotal:Int?,val truncated:Boolean,val operationalAssessed:Boolean?,
    val account:RemediationAccount?,val storageWarning:Boolean=false) {
    fun graphQuery():GraphQuery? = if(source?.id.isNullOrBlank() || target?.id.isNullOrBlank()) null
        else runCatching { GraphQuery(key.companyId,source!!.id,target!!.id,ingestionId=record.ingestionId.ifBlank{key.ingestionId}).also { it.path() } }.getOrNull()
}
