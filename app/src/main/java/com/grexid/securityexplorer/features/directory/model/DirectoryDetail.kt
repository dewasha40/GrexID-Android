package com.grexid.securityexplorer.features.directory.model
import java.net.URLEncoder
import com.grexid.securityexplorer.features.alerts.model.SecurityAlert
import com.grexid.securityexplorer.features.solutions.model.SolutionRecord
internal data class DirectoryKey(val group:Boolean,val id:String,val companyId:String,val ingestionId:String=""){
    fun path():String {
        require(id.isNotBlank() && id.length<=256 && companyId.isNotBlank() && companyId.length<=64 && ingestionId.length<=256)
        fun enc(s:String)=URLEncoder.encode(s,"UTF-8").replace("+","%20")
        return "${if(group)"groups" else "users"}/${enc(id)}?company_id=${enc(companyId)}"+
            if(ingestionId.isBlank())"" else "&ingestion_id=${enc(ingestionId)}"
    }
}
internal data class DirectoryExposure(val escalation:List<String>?,val escalationTotal:Int?,val escalationTruncated:Boolean,
    val viaGroups:List<String>?,val viaGroupsTotal:Int?,val viaGroupsTruncated:Boolean,val memberships:Int?,val tierZeroInPath:Int?)
internal data class DirectoryDetail(val key:DirectoryKey,val record:DirectoryRecord,val role:String,val cascade:String,
    val tags:List<String>,val exposure:DirectoryExposure?,val relatedSolutions:List<SolutionRecord> = emptyList(),val storageWarning:Boolean=false,val findingEvidence:List<com.grexid.securityexplorer.features.compliance.data.IdentityFindingEvidence> = emptyList())
internal fun relatedAlerts(key:DirectoryKey,alerts:List<SecurityAlert>) = alerts.filter{
    it.companyId==key.companyId && it.entityId==key.id && it.entityType.equals(if(key.group)"group" else "user",true)
}
