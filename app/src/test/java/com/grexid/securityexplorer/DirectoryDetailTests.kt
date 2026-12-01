package com.grexid.securityexplorer
import com.grexid.securityexplorer.core.network.*
import com.grexid.securityexplorer.features.directory.data.*
import com.grexid.securityexplorer.features.directory.model.*
import com.grexid.securityexplorer.features.directory.ui.*
import com.grexid.securityexplorer.features.settings.model.*
import com.grexid.securityexplorer.features.alerts.data.mapAlert
import com.grexid.securityexplorer.features.alerts.model.SecurityAlert
import com.grexid.securityexplorer.features.solutions.data.*
import com.grexid.securityexplorer.features.solutions.model.*
import com.grexid.securityexplorer.features.testing.TestScenarios
import com.grexid.securityexplorer.data.*
import kotlinx.coroutines.*
import org.json.JSONObject
import org.junit.Test
import org.junit.Assert.*
import java.nio.file.Files
import java.time.Instant
class DirectoryDetailTests {
    private val key=DirectoryKey(false,"object/with space","company-a","snapshot-a")
    private fun payload(k:DirectoryKey=key)=JSONObject().put("object_id",k.id).put("company_id",k.companyId).put("ingestion_id",k.ingestionId)
    @Test fun pathsEncodeScopeAndRejectMissingCompany(){
        assertEquals("users/object%2Fwith%20space?company_id=company-a&ingestion_id=snapshot-a",key.path())
        assertTrue(key.copy(group=true).path().startsWith("groups/"))
        assertTrue(runCatching{key.copy(companyId="").path()}.isFailure)
    }
    @Test fun payloadCannotChangeIdentityCompanyOrSnapshot(){
        for(field in listOf("object_id","company_id","ingestion_id"))assertTrue(runCatching{mapDirectoryDetail(payload().put(field,"wrong"),key)}.isFailure)
    }
    @Test fun exposureDistinguishesMissingZeroAndTruncatedLists(){
        assertNull(mapDirectoryDetail(payload(),key).exposure)
        val j=payload().put("exposure",JSONObject("""{"memberships":0,"da_path_via_groups":["GROUP"],"da_path_via_groups_total":40,"da_path_via_groups_truncated":true}"""))
        val e=mapDirectoryDetail(j,key).exposure!!
        assertNull(e.escalation);assertNull(e.escalationTotal);assertEquals(0,e.memberships);assertEquals(40,e.viaGroupsTotal);assertEquals(1,e.viaGroups!!.size);assertTrue(e.viaGroupsTruncated)
    }
    @Test fun offlineCacheIsScopedByKindCompanyAndSnapshot()=runBlocking{
        val dir=Files.createTempDirectory("directory-cache").toFile()
        try{
            val cache=FileDirectoryDetailCache(dir);cache.save(key,payload(),Instant.EPOCH)
            val prefs=MemoryPreferencesStore().apply{write(AppPreferences(apiAllowed=false))}
            val repo=DirectoryDetailRepository(JsonApi{error("No network")},cache,prefs)
            assertTrue(repo.load(key).stale);assertEquals(Instant.EPOCH,repo.load(key).fetchedAt)
            for(k in listOf(key.copy(group=true),key.copy(companyId="other"),key.copy(ingestionId="other")))assertNull(repo.load(k).value)
        }finally{dir.deleteRecursively()}
    }
    @Test fun authFailuresInvalidateAndTransientFailuresUseSavedDetail()=runBlocking{
        val dir=Files.createTempDirectory("directory-cache").toFile()
        try{
            val cache=FileDirectoryDetailCache(dir);val prefs=MemoryPreferencesStore()
            cache.save(key,payload(),Instant.EPOCH)
            assertTrue(DirectoryDetailRepository(JsonApi{throw ApiHttpException(503,"Unavailable")},cache,prefs).load(key).stale)
            for(code in listOf(401,403,404)){
                cache.save(key,payload(),Instant.EPOCH)
                assertNull(DirectoryDetailRepository(JsonApi{throw ApiHttpException(code,"Denied")},cache,prefs).load(key).value)
                assertNull(cache.read(key))
            }
        }finally{dir.deleteRecursively()}
    }
    @Test fun testModeDoesNotUseRealApiCacheOrSolutionIndex()=runBlocking{
        val cache=object:DirectoryDetailCache{
            override fun read(key:DirectoryKey):Pair<JSONObject,Instant>?=error("Real read")
            override fun save(key:DirectoryKey,json:JSONObject,at:Instant)=error("Real write")
            override fun remove(key:DirectoryKey)=error("Real remove")
        }
        val prefs=MemoryPreferencesStore().apply{write(AppPreferences(testEnabled=true))}
        val repo=DirectoryDetailRepository(JsonApi{error("Real API")},cache,prefs){error("Real index")}
        assertNotNull(repo.load(DirectoryKey(false,"test-user-0","test-company","TEST-ingestion")).value)
        assertNull(repo.load(key).value)
    }
    @Test fun alertMatchingUsesIdsAndCompanyRatherThanDisplayName(){
        val a=mapAlert(JSONObject().put("id","a").put("company_id",key.companyId).put("matched_entity_id",key.id).put("matched_entity_type","User"))
        assertEquals(listOf(a),relatedAlerts(key,listOf(a,a.copy(companyId="other"),a.copy(entityId="other"),a.copy(entityType="group"))))
        assertTrue(relatedAlerts(key,listOf(SecurityAlert("same name","",""))).isEmpty())
    }
    @Test fun solutionIndexRequiresExplicitEndpointAndSameSnapshot(){
        val dir=Files.createTempDirectory("solution-index").toFile()
        try{
            val cache=FileSolutionDetailCache(dir);val k=SolutionKey("ace","edge",key.companyId,key.ingestionId)
            val j=JSONObject().put("object_type","ace").put("object_id","edge").put("company_id",key.companyId).put("ingestion_id",key.ingestionId)
                .put("name",key.id).put("source",JSONObject().put("id",key.id))
            cache.save(k,j,Instant.EPOCH)
            assertEquals(1,cache.related(key).size)
            for(wrong in listOf(key.copy(id="other"),key.copy(companyId="other"),key.copy(ingestionId="other"),key.copy(ingestionId="")))assertTrue(cache.related(wrong).isEmpty())
        }finally{dir.deleteRecursively()}
    }
    @Test fun snapshotRoundTripKeepsAssociationIdsAndOldSnapshotsRemainReadable(){
        val original=TestScenarios.snapshot(AppPreferences(testEnabled=true))
        val user=original.users.value!!.first().copy(companyId="test-company",ingestionId="TEST-ingestion")
        val alert=original.alerts.value!!.first().copy(entityId=user.id,entityType="user")
        val saved=original.copy(users=original.users.copy(value=listOf(user)),alerts=original.alerts.copy(value=listOf(alert)))
        val json=SnapshotCodec.encode(saved);val decoded=SnapshotCodec.decode(json)
        assertEquals(user,decoded.users.value!!.single());assertEquals(alert,decoded.alerts.value!!.single())
        val old=JSONObject(json);old.getJSONObject("users").getJSONArray("value").getJSONObject(0).remove("ingestionId")
        assertEquals("",SnapshotCodec.decode(old.toString()).users.value!!.single().ingestionId)
    }
    @Test fun closingSelectionPreventsLateResponse()=runBlocking{
        val started=CompletableDeferred<Unit>();val release=CompletableDeferred<Unit>()
        val vm=DirectoryDetailViewModel(DirectoryDetailSource{started.complete(Unit);withContext(NonCancellable){release.await()};com.grexid.securityexplorer.core.model.Fetch(value=mapDirectoryDetail(payload(),key))},Dispatchers.Unconfined)
        vm.open(key);started.await();vm.close();release.complete(Unit);yield();assertNull(vm.state.value.key)
    }
}
