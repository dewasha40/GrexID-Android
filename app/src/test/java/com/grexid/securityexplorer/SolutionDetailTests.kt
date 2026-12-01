package com.grexid.securityexplorer

import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.core.network.*
import com.grexid.securityexplorer.features.settings.model.*
import com.grexid.securityexplorer.features.solutions.data.*
import com.grexid.securityexplorer.features.solutions.model.*
import com.grexid.securityexplorer.features.solutions.ui.*
import com.grexid.securityexplorer.data.*
import com.grexid.securityexplorer.features.testing.TestScenarios
import kotlinx.coroutines.*
import org.json.JSONObject
import org.junit.Test
import org.junit.Assert.*
import java.nio.file.Files
import java.time.Instant

class SolutionDetailTests {
    private val key=SolutionKey("ace","edge/with space","company-a","snapshot-a")
    private fun payload(k:SolutionKey=key)=JSONObject("""{"object_id":"${k.id}","object_type":"${k.type}",
        "company_id":"${k.companyId}","ingestion_id":"${k.ingestionId}","name":"Permission",
        "source":{"id":"source","name":"Source","type":"user"},"target":{"id":"target","name":"Target","type":"group"},
        "relationship":"GenericWrite","operational_assessed":false,
        "affected":{"uniquely_blocked":[{"object_id":"affected"}],"also_in_path":[],"uniquely_blocked_total":50,"in_path_total":70,"truncated":true}}""")
    private class Cache:SolutionDetailCache {
        val values=mutableMapOf<SolutionKey,Pair<JSONObject,Instant>>()
        override fun read(key:SolutionKey)=values[key]
        override fun save(key:SolutionKey,json:JSONObject,at:Instant){values[key]=json to at}
        override fun remove(key:SolutionKey){values.remove(key)}
    }
    @Test fun pathEncodesIdsAndPreservesCompanyAndSnapshot(){
        assertEquals("solutions/ace/edge%2Fwith%20space?company_id=company-a&ingestion_id=snapshot-a",key.path())
        assertTrue(runCatching{key.copy(type="user").path()}.isFailure)
    }
    @Test fun rejectsDetailsFromAnotherCompanyOrSnapshot(){
        for(wrong in listOf(payload().put("company_id","other"),payload().put("ingestion_id","other"),payload().put("object_id","other"))){
            assertTrue(runCatching{mapSolutionDetail(wrong,key)}.isFailure)
        }
    }
    @Test fun unknownFieldsDoNotBecomeZeroAndTruncationIsPreserved(){
        val result=mapSolutionDetail(payload(),key)
        assertEquals(50,result.blockedTotal);assertEquals(1,result.blocked.size);assertTrue(result.truncated)
        assertEquals(false,result.operationalAssessed);assertNull(result.account)
        assertEquals("No disponible",result.record.impact)
        assertEquals(key.companyId,result.graphQuery()!!.companyId)
        assertEquals(key.ingestionId,result.graphQuery()!!.ingestionId)
        assertNull(mapSolutionDetail(payload().put("source",JSONObject.NULL),key).graphQuery())
    }
    @Test fun offlineOnlyReadsTheExactSavedScope()= runBlocking {
        val cache=Cache();cache.save(key,payload(),Instant.EPOCH)
        val prefs=MemoryPreferencesStore().apply{write(AppPreferences(apiAllowed=false))}
        val repo=SolutionDetailRepository(JsonApi{error("Network must not be used")},cache,prefs)
        val saved=repo.load(key);assertTrue(saved.stale);assertEquals(Instant.EPOCH,saved.fetchedAt)
        assertNull(repo.load(key.copy(companyId="other")).value)
        assertNull(repo.load(key.copy(ingestionId="other")).value)
    }
    @Test fun transientFailureUsesCacheButAuthAndNotFoundInvalidateIt()= runBlocking {
        val cache=Cache();cache.save(key,payload(),Instant.EPOCH)
        val prefs=MemoryPreferencesStore()
        val unavailable=SolutionDetailRepository(JsonApi{throw ApiHttpException(503,"Unavailable")},cache,prefs).load(key)
        assertTrue(unavailable.stale);assertNotNull(unavailable.value)
        for(code in listOf(401,403,404)){
            cache.save(key,payload(),Instant.EPOCH)
            val result=SolutionDetailRepository(JsonApi{throw ApiHttpException(code,"Denied")},cache,prefs).load(key)
            assertNull(result.value);assertNull(cache.read(key))
        }
    }
    @Test fun diskCacheSeparatesScopesAndRejectsTampering(){
        val dir=Files.createTempDirectory("solution-detail").toFile()
        try{
            val cache=FileSolutionDetailCache(dir);cache.save(key,payload(),Instant.EPOCH)
            assertNotNull(cache.read(key));assertNull(cache.read(key.copy(companyId="other")))
            val file=dir.listFiles()!!.single()
            file.writeText(file.readText().replace("company-a","company-b"))
            assertNull(cache.read(key))
        }finally{dir.deleteRecursively()}
    }
    @Test fun testModeNeverReadsApiOrRealCache()= runBlocking {
        val cache=object:SolutionDetailCache {
            override fun read(key:SolutionKey):Pair<JSONObject,Instant>?=error("Real cache read")
            override fun save(key:SolutionKey,json:JSONObject,at:Instant)=error("Real cache write")
            override fun remove(key:SolutionKey)=error("Real cache remove")
        }
        val prefs=MemoryPreferencesStore().apply{write(AppPreferences(testEnabled=true))}
        val result=SolutionDetailRepository(JsonApi{error("Real API read")},cache,prefs)
            .load(SolutionKey("ace","test-solution","test-company","TEST-ingestion"))
        assertTrue(result.value!!.record.name.startsWith("TEST"))
    }
    @Test fun snapshotRoundTripKeepsSolutionNavigationIds(){
        val source=TestScenarios.snapshot(AppPreferences(testEnabled=true))
        val decoded=SnapshotCodec.decode(SnapshotCodec.encode(source))
        assertEquals(source.solutions.value!!.records.first().detailKey(),decoded.solutions.value!!.records.first().detailKey())
        assertNotNull(decoded.solutions.value!!.records.first().detailKey())
    }
    @Test fun cancelledDetailCannotOverwriteTheNextSelection()=runBlocking {
        val first=CompletableDeferred<Fetch<SolutionDetail>>()
        val second=key.copy(id="second")
        val model=SolutionDetailViewModel(SolutionDetailSource { k ->
            if(k==key)withContext(NonCancellable){first.await()} else Fetch(value=mapSolutionDetail(payload(k),k))
        },Dispatchers.Unconfined)
        model.open(key);model.open(second)
        first.complete(Fetch(value=mapSolutionDetail(payload(),key)))
        yield()
        assertEquals(second,model.state.value.key)
        assertEquals(second,model.state.value.result!!.value!!.key)
        model.close();assertNull(model.state.value.key)
    }
}
