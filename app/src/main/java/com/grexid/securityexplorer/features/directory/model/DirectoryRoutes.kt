package com.grexid.securityexplorer.features.directory.model
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.features.graph.model.*
internal data class DirectoryRoute(val query:GraphQuery?=null,val result:Fetch<AttackGraph>?=null,val unavailable:String?=null)
internal data class DirectoryRoutes(val da:DirectoryRoute,val tierZero:DirectoryRoute)
/** AD SIDs identify the domain independently of translated or renamed group names. */
internal fun directoryRouteQueries(detail:DirectoryDetail):Pair<GraphQuery,GraphQuery>? {
    val record=detail.record
    if(record.companyId.isBlank() || record.ingestionId.isBlank()) return null
    val match=Regex("^(S-1-5-21-[0-9]+-[0-9]+-[0-9]+)-[0-9]+$",RegexOption.IGNORE_CASE).matchEntire(record.id) ?: return null
    val domain=match.groupValues[1]
    fun query(target:String)=GraphQuery(record.companyId,record.id,target,ingestionId=record.ingestionId)
    return query("$domain-512") to query(domain)
}
