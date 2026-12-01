package com.grexid.securityexplorer
import com.grexid.securityexplorer.core.network.*
import com.grexid.securityexplorer.features.graph.data.*
import com.grexid.securityexplorer.features.graph.model.*
import com.grexid.securityexplorer.features.graph.ui.*
import com.grexid.securityexplorer.features.settings.model.*
import com.grexid.securityexplorer.features.directory.model.*
import com.grexid.securityexplorer.features.solutions.model.recommendationText
import kotlinx.coroutines.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.nio.file.Files

class GraphTests {
    private val q=GraphQuery("company","source","target")
    private val at=Instant.parse("2026-01-01T00:00:00Z")
    private fun json(query:GraphQuery=q)=JSONObject("""{"company_id":"${query.companyId}","ingestion_id":"snapshot","source_id":"${query.sourceId}","target_id":"${query.targetId}","answered":true,"has_path":true,"path_count":1,"truncated":false,"answer_bounded":false,"graph":{"stored_available":true,"live_consulted":false},"nodes":[{"id":"n1","label":"Fixture source","type":"User","object_id":"${query.sourceId}"},{"id":"n2","label":"Fixture target","type":"Group","object_id":"${query.targetId}"}],"edges":[{"id":"e1","source":"n1","target":"n2","label":"MemberOf"}]}""")
    private class Cache:GraphCache {
        val values=mutableMapOf<GraphQuery,Pair<JSONObject,Instant>>()
        var reads=0;var writes=0
        override fun read(query:GraphQuery):Pair<JSONObject,Instant>?{reads++;return values[query]}
        override fun save(query:GraphQuery,json:JSONObject,at:Instant){writes++;values[query]=json to at}
        override fun remove(query:GraphQuery){values.remove(query)}
    }
    @Test fun requestEncodesIdentifiersAndIncludesCompanyAndBounds(){
        val path=GraphQuery("c&1","SID/A+B","target?x=1",3,5,"snapshot 2").path()
        assertTrue(path.contains("company_id=c%261"));assertTrue(path.contains("source_id=SID%2FA%2BB"))
        assertTrue(path.contains("target_id=target%3Fx%3D1"));assertTrue(path.contains("ingestion_id=snapshot+2"))
        assertTrue(path.contains("max_depth=3"));assertTrue(path.contains("path_limit=5"))
    }
    @Test fun invalidBoundsOrCompanyAreRejected(){
        listOf(q.copy(companyId=""),q.copy(sourceId=""),q.copy(depth=11),q.copy(pathLimit=51)).forEach{
            assertThrows(IllegalArgumentException::class.java){it.path()}
        }
    }
    @Test fun rootResponsePreservesRealRelationsAndBoundedSemantics(){
        val raw=json().put("answer_bounded",true).put("truncated",true).put("answered",false)
        val graph=mapGraph(raw,q)
        assertEquals("MemberOf",graph.edges.single().label);assertEquals("snapshot",graph.ingestionId)
        assertFalse(graph.answered);assertTrue(graph.bounded);assertTrue(graph.truncated)
    }
    @Test fun responseFromDifferentCompanyOrQueryCannotBeDisplayed(){
        listOf(json().put("company_id","other"),json().put("source_id","other"),json().put("target_id","other")).forEach{
            assertThrows(IllegalArgumentException::class.java){mapGraph(it,q)}
        }
    }
    @Test fun edgesWithoutTheirNodesAndDuplicateNodesAreRejected(){
        val bad=json();bad.getJSONArray("edges").getJSONObject(0).put("target","missing")
        assertThrows(IllegalArgumentException::class.java){mapGraph(bad,q)}
        val duplicate=json();duplicate.getJSONArray("nodes").getJSONObject(1).put("id","n1")
        assertThrows(IllegalArgumentException::class.java){mapGraph(duplicate,q)}
    }
    @Test fun liveGraphFlagCannotBeMisreportedAsStored(){
        val raw=json();raw.getJSONObject("graph").put("live_consulted",true)
        assertThrows(IllegalArgumentException::class.java){mapGraph(raw,q)}
    }
    @Test fun layoutHandlesCyclesAndDoesNotCreateExtraNodesOrEdges(){
        val raw=json();raw.getJSONArray("edges").put(JSONObject("""{"id":"e2","source":"n2","target":"n1","label":"GenericAll"}"""))
        val graph=mapGraph(raw,q);val layout=layoutGraph(graph)
        assertEquals(graph.nodes.map{it.id}.toSet(),layout.points.keys)
        assertEquals(2,graph.edges.size);assertTrue(layout.points.values.all{it.x.isFinite() && it.y.isFinite()})
    }
    @Test fun successfulQueryIsCachedAndRestoresOfflineWithoutCallingApi()=runBlocking{
        val cache=Cache();val prefs=MemoryPreferencesStore();var calls=0
        val repo=GraphRepository(JsonApi{calls++;json()},cache,prefs)
        assertNotNull(repo.load(q).value);assertEquals(1,cache.writes)
        prefs.write(AppPreferences(apiAllowed=false))
        val result=repo.load(q);assertNotNull(result.value);assertTrue(result.stale);assertEquals(1,calls)
    }
    @Test fun offlineCannotUseAnotherPairsGraph()=runBlocking{
        val cache=Cache();cache.values[q]=json() to at;val prefs=MemoryPreferencesStore().apply{write(AppPreferences(apiAllowed=false))}
        val result=GraphRepository(JsonApi{error("Must not call API")},cache,prefs).load(q.copy(targetId="other"))
        assertNull(result.value);assertNotNull(result.error)
    }
    @Test fun transientFailurePreservesOriginalDate()=runBlocking{
        val cache=Cache();cache.values[q]=json() to at
        val result=GraphRepository(JsonApi{throw IllegalStateException("offline")},cache,MemoryPreferencesStore()).load(q)
        assertTrue(result.stale);assertEquals(at,result.fetchedAt);assertEquals("offline",result.error)
    }
    @Test fun unauthorizedGraphIsRemovedAndCannotReappearOffline()=runBlocking{
        for(code in listOf(401,403,404)){
            val cache=Cache();cache.values[q]=json() to at;val prefs=MemoryPreferencesStore()
            val repo=GraphRepository(JsonApi{throw ApiHttpException(code,"denied")},cache,prefs)
            assertNull(repo.load(q).value);assertTrue(cache.values.isEmpty())
            prefs.write(AppPreferences(apiAllowed=false));assertNull(repo.load(q).value)
        }
    }
    @Test fun testModeDoesNotTouchRealApiOrCacheAndIsSeeded()=runBlocking{
        val cache=Cache();val prefs=MemoryPreferencesStore().apply{write(AppPreferences(testEnabled=true,scenario=TestScenario.RANDOM,seed=17))}
        val repo=GraphRepository(JsonApi{error("Must not call API")},cache,prefs)
        val a=repo.load(q).value!!;val b=repo.load(q).value!!
        assertEquals(a,b);assertTrue(a.nodes.all{it.label.startsWith("TEST")});assertEquals(0,cache.reads);assertEquals(0,cache.writes)
    }
    @Test fun testFailuresAreErrorsAndDoNotInventAConnection()=runBlocking{
        val prefs=MemoryPreferencesStore().apply{write(AppPreferences(testEnabled=true,scenario=TestScenario.PERMISSION_DENIED))}
        val result=GraphRepository(JsonApi{error("API")},Cache(),prefs).load(q)
        assertNull(result.value);assertTrue(result.error!!.contains("403"))
    }
    @Test fun graphFileCacheSurvivesRecreationAndIsolatesSnapshots(){
        val dir=Files.createTempDirectory("grex-graph-test").toFile()
        try{val cache=FileGraphCache(dir);cache.save(q,json(),at)
            assertEquals(at,FileGraphCache(dir).read(q)!!.second)
            assertNull(cache.read(q.copy(ingestionId="other")))
            cache.remove(q);assertNull(cache.read(q))
        }finally{dir.deleteRecursively()}
    }
    @Test fun graphViewModelClearDiscardsAnInFlightResponse()=runBlocking{
        val gate=CompletableDeferred<Unit>()
        val model=GraphViewModel(GraphSource{gate.await();com.grexid.securityexplorer.core.model.Fetch(value=mapGraph(json(),q))},Dispatchers.Unconfined)
        model.load(q);assertTrue(model.state.value.loading);model.clear();gate.complete(Unit);yield()
        assertNull(model.state.value.result);assertFalse(model.state.value.loading)
    }
    @Test fun repeatedSubmitDoesNotRunParallelExpensiveQueries()=runBlocking{
        val gate=CompletableDeferred<Unit>();var calls=0
        val model=GraphViewModel(GraphSource{calls++;gate.await();com.grexid.securityexplorer.core.model.Fetch(value=mapGraph(json(),q))},Dispatchers.Unconfined)
        model.load(q);model.load(q);assertEquals(1,calls);model.clear();gate.complete(Unit);Unit
    }
    private fun row(id:String,tier:Boolean?,path:Boolean?)=DirectoryRecord(id,id,"company","domain","","","",path,tier,"")
    @Test fun metricFiltersUseOnlyTrueFlagsAndRespectSearch(){
        val rows=listOf(row("A",true,true),row("B",false,false),row("C",null,null))
        assertEquals(listOf("A"),filterDirectory(rows,DirectoryFilter.TIER_ZERO,"").map{it.id})
        assertEquals(listOf("A"),filterDirectory(rows,DirectoryFilter.DA_PATH,"a").map{it.id})
        assertEquals(3,filterDirectory(rows,DirectoryFilter.ALL,"").size)
        assertTrue(filterDirectory(rows,DirectoryFilter.TIER_ZERO,"B").isEmpty())
    }
    @Test fun apiRecommendationIsSpanishAndOriginalNamesAreNeverChanged(){
        val membership="Removing this membership blocks 1 user(s) from their only path to Domain Admin."
        assertTrue(recommendationText(membership,"es").contains("1 usuario"))
        val ace="Removing this ace blocks 12 user(s) from their only path to Domain Admin."
        assertTrue(recommendationText(ace,"es").contains("control de acceso (ACE)"));assertTrue(recommendationText(ace,"es").contains("12 usuarios"))
        assertEquals(ace,recommendationText(ace,"en"))
        assertEquals("SALES DEPARTMENT@DOMAIN",recommendationText("SALES DEPARTMENT@DOMAIN","es"))
    }
    @Test fun failedCacheWriteKeepsLiveGraphAndReportsOfflineWarning()=runBlocking {
        val cache=object:GraphCache {
            override fun read(query:GraphQuery):Pair<JSONObject,Instant>?=null
            override fun save(query:GraphQuery,json:JSONObject,at:Instant){throw java.io.IOException("fixture")}
            override fun remove(query:GraphQuery){}
        }
        val result=GraphRepository(JsonApi{json()},cache,MemoryPreferencesStore()).load(q)
        assertNotNull(result.value);assertFalse(result.stale);assertNull(result.error)
        assertNotNull(result.value!!.storageWarning)
    }    @Test fun portraitLayoutUsesAvailableHeightWithoutChangingRelations(){
        val graph=mapGraph(json(),q);val base=layoutGraph(graph);val portrait=orientGraph(base,true)
        assertEquals(base.points.keys,portrait.points.keys)
        assertEquals(base.width,portrait.height)
        assertTrue(portrait.points.getValue("n2").y>portrait.points.getValue("n1").y)
        assertEquals(1,graph.edges.size)
    }}




