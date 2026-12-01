package com.grexid.securityexplorer
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.features.directory.model.*
import com.grexid.securityexplorer.features.graph.model.*
import org.junit.Assert.*
import org.junit.Test
class ObservedPermissionsTests {
    private val d=DirectoryDetail(DirectoryKey(false,"u","c","i"),DirectoryRecord("u","User","C","D","","95","ALTO",true,null,"","c","i"),"","0",emptyList(),null)
    private fun graph()=AttackGraph("c","i","u","end",true,true,1,false,false,true,
        listOf(GraphNode("u","User","user","u"),GraphNode("g","Target group","group","g"),GraphNode("end","End","group","end")),
        listOf(GraphEdge("ug","u","g","GenericWrite","""{"kind":"ace"}"""),GraphEdge("ge","g","end","GenericAll","""{"kind":"ace"}""")))
    private fun route(g:AttackGraph,stale:Boolean=false)=DirectoryRoute(result=if(stale)Fetch(value=g,error="Offline",stale=true) else Fetch(value=g))
    @Test fun mergesSamePermissionAcrossPathsAndExcludesDownstreamEdges() {
        val rows=observedPermissions(d,DirectoryRoutes(route(graph()),route(graph())))
        assertEquals(1,rows.size);assertEquals("g",rows.single().targetId)
        assertTrue(rows.single().seenInDa);assertTrue(rows.single().seenInTierZero)
    }
    @Test fun otherScopeOrSnapshotCannotSupplyPermissions() {
        assertTrue(observedPermissions(d,DirectoryRoutes(route(graph().copy(companyId="other")),route(graph().copy(ingestionId="other")))).isEmpty())
    }
    @Test fun unknownKindAndMembershipAreNotPresentedAsAce() {
        val g=graph().copy(edges=listOf(GraphEdge("m","u","g","MemberOf","""{"kind":"membership"}"""),GraphEdge("x","u","g","GenericWrite","{}")))
        assertTrue(observedPermissions(d,DirectoryRoutes(route(g),DirectoryRoute())).isEmpty())
        assertNull(observedPermissions(d,DirectoryRoutes(route(graph()),DirectoryRoute())).single().inherited)
    }
    @Test fun conflictingInheritanceAndSavedDataRemainExplicit() {
        val first=graph().copy(edges=listOf(graph().edges.first().copy(properties="""{"kind":"ace","inherited":true}""")))
        val second=first.copy(edges=listOf(first.edges.first().copy(properties="""{"kind":"ace","inherited":false}""")))
        val row=observedPermissions(d,DirectoryRoutes(route(first),route(second,true))).single()
        assertNull(row.inherited);assertTrue(row.stale)
    }
}
