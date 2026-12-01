package com.grexid.securityexplorer.features.compliance.model
import java.net.URLEncoder
internal data class FindingKey(val id:String,val companyId:String,val ingestionId:String,val source:String="ad") {
    fun valid()=id.isNotBlank() && id.length<=256 && companyId.isNotBlank() && companyId.length<=64 && ingestionId.isNotBlank() && ingestionId.length<=256 && source in setOf("ad","entra")
}
internal fun ComplianceFinding.detailKey()=FindingKey(id,companyId,ingestionId,source).takeIf{it.valid()}
internal data class FindingQuery(val key:FindingKey,val offset:Int=0,val enabled:Boolean?=null,val limit:Int=50) {
    fun path():String {
        require(key.valid() && offset>=0 && limit in 1..1000)
        fun enc(s:String)=URLEncoder.encode(s,"UTF-8").replace("+","%20")
        return "findings/${enc(key.id)}?company_id=${enc(key.companyId)}&limit=$limit&offset=$offset"+(enabled?.let{"&enabled=$it"}?:"")
    }
    fun cacheIdentity()=path()+"|"+key.ingestionId+"|"+key.source
}
internal data class FindingObject(val id:String,val name:String,val type:String,val enabled:Boolean?)
internal data class FindingWindow(val objects:List<FindingObject>,val total:Int,val offset:Int,val limit:Int,val hasMore:Boolean,val stored:Int,val affectedCount:Int,val complete:Boolean)
internal data class FindingDetail(val finding:ComplianceFinding,val description:String,val impact:String,val remediation:String,val technical:String?,val mitre:String?,val references:List<String>,val window:FindingWindow,val storageWarning:Boolean=false)
