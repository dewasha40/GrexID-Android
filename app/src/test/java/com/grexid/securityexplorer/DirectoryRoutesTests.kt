package com.grexid.securityexplorer
import com.grexid.securityexplorer.features.directory.model.*
import com.grexid.securityexplorer.features.directory.data.*
import com.grexid.securityexplorer.features.graph.model.*
import com.grexid.securityexplorer.features.graph.data.GraphSource
import com.grexid.securityexplorer.core.model.Fetch
import kotlinx.coroutines.*
import org.junit.Test
import org.junit.Assert.*
class DirectoryRoutesTests {
    private val sid="S-1-5-21-11-22-33-1183"
    private fun detail(id:String=sid)=DirectoryDetail(DirectoryKey(false,id,"company","snapshot"),
        DirectoryRecord(id,"TEST","Company","test.invalid","","95","ALTO",true,null,"","company","snapshot"),"","0",emptyList(),null)
    private fun graph(q:GraphQuery,type:String)=AttackGraph(q.companyId,q.ingestionId,q.sourceId,q.targetId,true,true,1,false,false,true,
        listOf(GraphNode(q.sourceId,"Source","user",q.sourceId),GraphNode(q.targetId,"Target",type,q.targetId)),emptyList(),minPathLength=if(type=="domain")2 else 3)
    @Test fun derivesTargetsFromSidAndPreservesScope() {
        val (da,tz)=directoryRouteQueries(detail())!!
        assertEquals("S-1-5-21-11-22-33-512",da.targetId);assertEquals("S-1-5-21-11-22-33",tz.targetId)
        assertEquals("company",tz.companyId);assertEquals("snapshot",da.ingestionId);assertEquals(sid,tz.sourceId)
    }
    @Test fun unsupportedIdsOrMissingSnapshotAreNotGuessed() {
        assertNull(directoryRouteQueries(detail("entra-guid")))
        val d=detail();assertNull(directoryRouteQueries(d.copy(record=d.record.copy(ingestionId=""))))
    }
    @Test fun sequentialQueriesConfirmDifferentDestinationTypes()=runBlocking {
        val calls=mutableListOf<GraphQuery>()
        val source=ApiDirectoryRoutesSource(GraphSource{q->calls+=q;Fetch(value=graph(q,if(calls.size==1)"group" else "domain"))})
        val routes=source.load(detail())
        assertEquals(2,calls.size);assertEquals(3,routes.da.result!!.value!!.minPathLength);assertEquals(2,routes.tierZero.result!!.value!!.minPathLength)
    }
    @Test fun wrongDestinationTypeCannotBeOpened()=runBlocking {
        val routes=ApiDirectoryRoutesSource(GraphSource{q->Fetch(value=graph(q,"user"))}).load(detail())
        assertNull(routes.da.result!!.value);assertNotNull(routes.da.result!!.error)
        assertNull(routes.tierZero.result!!.value)
    }
    @Test fun otherSnapshotIsRejected()=runBlocking {
        val routes=ApiDirectoryRoutesSource(GraphSource{q->Fetch(value=graph(q,"group").copy(ingestionId="wrong"))}).load(detail())
        assertNull(routes.da.result!!.value);assertNull(routes.tierZero.result!!.value)
    }
    @Test fun cancellationStopsFurtherQueries() {
        var calls=0
        assertThrows(CancellationException::class.java){runBlocking {
            ApiDirectoryRoutesSource(GraphSource{calls++;throw CancellationException()}).load(detail())
        }}
        assertEquals(1,calls)
    }
}
