package com.grexid.securityexplorer
import com.grexid.securityexplorer.features.graph.model.*
import org.junit.Test
import org.junit.Assert.*
class GraphDisplayTests {
    private fun graph(edges:List<GraphEdge>)=AttackGraph("c","i","a","d",true,true,1,false,false,true,
        listOf("a","b","c","d").map{GraphNode(it,it,"user",it)},edges)
    @Test fun shortestIncludesBothEqualBranchesButNotCycleOrLongerPath() {
        val g=graph(listOf(GraphEdge("ab","a","b","x"),GraphEdge("bd","b","d","x"),
            GraphEdge("ac","a","c","x"),GraphEdge("cd","c","d","x"),GraphEdge("bc","b","c","x"),GraphEdge("ba","b","a","x")))
        assertEquals(setOf("ab","bd","ac","cd"),shortestDisplayedEdges(g))
    }
    @Test fun disconnectedGraphHasNoHighlightedPath() {
        assertTrue(shortestDisplayedEdges(graph(listOf(GraphEdge("ab","a","b","x")))).isEmpty())
    }
    @Test fun filtersRespectTypesAndKeepOtherTypes() {
        assertFalse(graphTypeVisible("User",false,true));assertFalse(graphTypeVisible("GROUP",true,false))
        assertTrue(graphTypeVisible("computer",false,false));assertTrue(graphTypeVisible("user",true,false))
    }
    @Test fun groupDestinationFollowsUsersControlWithoutChangingItsType() {
        val original=graph(emptyList())
        val target=original.nodes.last().copy(type="group")
        val g=original.copy(nodes=original.nodes.dropLast(1)+target)
        assertFalse(graphNodeVisible(target,g,false,true))
        assertTrue(graphNodeVisible(target,g,true,false))
        assertEquals("group",target.type)
        assertFalse(graphNodeVisible(g.nodes[1].copy(type="group"),g,true,false))
    }
}
