package com.grexid.securityexplorer.features.graph.model

/** Shortest directed paths within the returned graph only. Never invents edges. */
internal fun shortestDisplayedEdges(graph:AttackGraph):Set<String> {
    val start=graph.nodes.firstOrNull{it.objectId==graph.sourceId || it.id==graph.sourceId}?.id ?: return emptySet()
    val end=graph.nodes.firstOrNull{it.objectId==graph.targetId || it.id==graph.targetId}?.id ?: return emptySet()
    fun distances(root:String,reverse:Boolean):Map<String,Int> {
        val result=mutableMapOf(root to 0);val queue=ArrayDeque<String>();queue.add(root)
        val adjacency=graph.edges.groupBy{if(reverse)it.target else it.source}
        while(queue.isNotEmpty()) {val id=queue.removeFirst()
            adjacency[id].orEmpty().forEach{e->val next=if(reverse)e.source else e.target
                if(next !in result){result[next]=result.getValue(id)+1;queue.add(next)}
            }
        };return result
    }
    val from=distances(start,false);val to=distances(end,true);val length=from[end] ?: return emptySet()
    return graph.edges.filter{e->val a=from[e.source];val b=to[e.target]
        a!=null && b!=null && a+1+b==length}.map{it.id}.toSet()
}
internal fun graphTypeVisible(type:String,users:Boolean,groups:Boolean):Boolean = when(type.lowercase()) {
    "user" -> users
    "group" -> groups
    else -> true
}

/** The destination follows the Users visibility control, matching the requested portal interaction. */
internal fun graphNodeVisible(node:GraphNode,graph:AttackGraph,users:Boolean,groups:Boolean):Boolean =
    if(node.objectId==graph.targetId || node.id==graph.targetId) users
    else graphTypeVisible(node.type,users,groups)
