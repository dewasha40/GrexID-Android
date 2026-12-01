package com.grexid.securityexplorer.features.graph.model

import java.net.URLEncoder

internal data class GraphQuery(val companyId: String, val sourceId: String, val targetId: String,
    val depth: Int = 6, val pathLimit: Int = 10, val ingestionId: String = "") {
    fun path(): String {
        require(companyId.isNotBlank() && companyId.length <= 64 && sourceId.isNotBlank() && targetId.isNotBlank()) { "Selecciona empresa, origen y destino." }
        require(sourceId.length <= 256 && targetId.length <= 256 && depth in 2..10 && pathLimit in 1..50 && ingestionId.length <= 256)
        val params=linkedMapOf("company_id" to companyId,"source_id" to sourceId,"target_id" to targetId,
            "max_depth" to depth.toString(),"path_limit" to pathLimit.toString())
        if(ingestionId.isNotBlank()) params["ingestion_id"]=ingestionId
        return "attack-paths?"+params.entries.joinToString("&") { URLEncoder.encode(it.key,"UTF-8")+"="+URLEncoder.encode(it.value,"UTF-8") }
    }
}
internal data class GraphNode(val id:String,val label:String,val type:String,val objectId:String,val properties:String = "")
internal data class GraphEdge(val id:String,val source:String,val target:String,val label:String,val properties:String = "")
internal data class AttackGraph(val companyId:String,val ingestionId:String,val sourceId:String,val targetId:String,
    val answered:Boolean,val hasPath:Boolean,val pathCount:Int,val truncated:Boolean,val bounded:Boolean,
    val storedAvailable:Boolean,val nodes:List<GraphNode>,val edges:List<GraphEdge>,val message:String?=null,val storageWarning:String?=null, val minPathLength:Int?=null, val fanOutCount:Int?=null, val excludedCount:Int?=null)
internal data class GraphPoint(val x:Float,val y:Float)
internal data class GraphLayout(val points:Map<String,GraphPoint>,val width:Float,val height:Float)

// Layout only: breadth-first levels arrange API nodes; they never add relationships.
internal fun layoutGraph(graph:AttackGraph):GraphLayout {
    if(graph.nodes.isEmpty())return GraphLayout(emptyMap(),300f,200f)
    val adjacency=graph.edges.groupBy { it.source }
    val levels=linkedMapOf<String,Int>(); val queue=ArrayDeque<String>()
    val start=graph.nodes.firstOrNull { it.objectId==graph.sourceId || it.id==graph.sourceId } ?: graph.nodes.first()
    levels[start.id]=0;queue.add(start.id)
    while(queue.isNotEmpty()) { val id=queue.removeFirst(); adjacency[id].orEmpty().forEach { edge ->
        if(edge.target !in levels){levels[edge.target]=levels.getValue(id)+1;queue.add(edge.target)}
    } }
    val last=(levels.values.maxOrNull()?:0)+1
    graph.nodes.forEach { if(it.id !in levels)levels[it.id]=last }
    val grouped=graph.nodes.groupBy { levels.getValue(it.id) }
    val points=linkedMapOf<String,GraphPoint>();var maxRows=1
    grouped.forEach { (level,nodes)->maxRows=maxOf(maxRows,nodes.size);nodes.forEachIndexed { index,node ->
        points[node.id]=GraphPoint(130f+level*280f,90f+index*150f)
    } }
    return GraphLayout(points,260f+(levels.values.maxOrNull()?:0)*280f,180f+(maxRows-1)*150f)
}

internal fun orientGraph(layout:GraphLayout,portrait:Boolean):GraphLayout = if(!portrait)layout else GraphLayout(
    layout.points.mapValues { (_,p)->GraphPoint(p.y+40f,p.x) },layout.height+80f,layout.width)
