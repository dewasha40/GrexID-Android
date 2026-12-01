package com.grexid.securityexplorer.features.directory.model
import org.json.JSONObject
internal data class ObservedPermission(val targetId:String,val targetName:String,val targetType:String,val relation:String,
    val inherited:Boolean?,val seenInDa:Boolean,val seenInTierZero:Boolean,val stale:Boolean,val bounded:Boolean)
/** Only confirmed ACEs leaving this identity; downstream edges are not its own permissions. */
internal fun observedPermissions(detail:DirectoryDetail,routes:DirectoryRoutes?):List<ObservedPermission> {
    val record=detail.record
    val rows=mutableListOf<ObservedPermission>()
    listOf(routes?.da to true,routes?.tierZero to false).forEach{(route,da)->
        val graph=route?.result?.value ?: return@forEach
        if(graph.companyId!=record.companyId || graph.ingestionId!=record.ingestionId || graph.sourceId!=record.id) return@forEach
        val source=graph.nodes.singleOrNull{it.objectId==record.id || it.id==record.id} ?: return@forEach
        graph.edges.filter{it.source==source.id}.forEach edgeLoop@{edge->
            val metadata=runCatching{JSONObject(edge.properties)}.getOrNull() ?: return@edgeLoop
            if(!metadata.optString("kind").equals("ace",true)) return@edgeLoop
            val target=graph.nodes.singleOrNull{it.id==edge.target} ?: return@edgeLoop
            rows+=ObservedPermission(target.objectId,target.label,target.type,edge.label,
                metadata.opt("inherited") as? Boolean,da,!da,route.result.stale,graph.bounded || graph.truncated || !graph.answered)
        }
    }
    return rows.groupBy{it.targetId to it.relation}.values.map{duplicates->
        duplicates.first().copy(inherited=duplicates.map{it.inherited}.distinct().singleOrNull(),
            seenInDa=duplicates.any{it.seenInDa},seenInTierZero=duplicates.any{it.seenInTierZero},
            stale=duplicates.any{it.stale},bounded=duplicates.any{it.bounded})
    }
}
