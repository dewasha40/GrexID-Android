package com.grexid.securityexplorer
import com.grexid.securityexplorer.features.compliance.model.*
import com.grexid.securityexplorer.features.compliance.data.*
import com.grexid.securityexplorer.features.directory.model.DirectoryKey
import com.grexid.securityexplorer.features.settings.model.*
import com.grexid.securityexplorer.core.network.*
import kotlinx.coroutines.*
import org.json.*
import org.junit.Test
import org.junit.Assert.*
import java.nio.file.Files
import java.time.Instant
class FindingDetailTests {
 private val q=FindingQuery(FindingKey("f/1","c","i"))
 private fun json(query:FindingQuery=q)=JSONObject().put("id",query.key.id).put("check_id","check").put("check_name","Password Never Expires").put("category","password")
  .put("status","fail").put("severity","critical").put("affected_count",216).put("total_checked",219).put("percentage",98.6).put("company_id",query.key.companyId).put("company_name","TEST").put("ingestion_id",query.key.ingestionId).put("source","ad")
  .put("description","Description").put("impact","Impact").put("remediation","Remediation")
  .put("affected_objects",JSONObject().put("data",JSONArray().put(JSONObject().put("object_id","u").put("type","user").put("enabled",query.enabled?:true)))
   .put("meta",JSONObject().put("total",200).put("offset",query.offset).put("limit",query.limit).put("stored",200).put("affected_count",216).put("has_more",true).put("complete",false)))
 @Test fun queryEncodesFindingAndKeepsPageFilterAndScope() {
  assertEquals("findings/f%2F1?company_id=c&limit=50&offset=50&enabled=false",q.copy(offset=50,enabled=false).path())
  assertNotEquals(q.cacheIdentity(),q.copy(key=q.key.copy(ingestionId="other")).cacheIdentity())
 }
 @Test fun partialStorageDoesNotBecomeFullAffectedCount() {
  val d=mapFindingDetail(json(),q);assertEquals(216,d.window.affectedCount);assertEquals(200,d.window.total);assertFalse(d.window.complete);assertEquals(1,d.window.objects.size)
 }
 @Test fun wrongCompanySnapshotFindingOrSourceIsRejected() {
  for(field in listOf("id","company_id","ingestion_id","source"))assertThrows(IllegalArgumentException::class.java){mapFindingDetail(json().put(field,"wrong"),q)}
 }
 @Test fun pageAndEnabledFilterMustMatchTheResponse() {
  assertThrows(IllegalArgumentException::class.java){mapFindingDetail(json(),q.copy(offset=50))}
  assertThrows(IllegalArgumentException::class.java){mapFindingDetail(json(),q.copy(enabled=false))}
 }
 @Test fun cacheSeparatesFiltersPagesAndSnapshotsAndEnrichesOnlyMatchingIdentity() {
  val dir=Files.createTempDirectory("finding-test").toFile()
  try {val c=FileFindingDetailCache(dir);c.save(q,json(),Instant.EPOCH)
   assertNotNull(c.read(q));assertNull(c.read(q.copy(offset=50)));assertNull(c.read(q.copy(enabled=false)));assertNull(c.read(q.copy(key=q.key.copy(ingestionId="other"))))
   val key=DirectoryKey(false,"u","c","i");assertEquals(true,c.related(key).single().objectEnabled)
   for(k in listOf(key.copy(group=true),key.copy(companyId="x"),key.copy(ingestionId="x"),key.copy(id="x")))assertTrue(c.related(k).isEmpty())
  }finally{dir.deleteRecursively()}
 }
 @Test fun transientFailureUsesSavedPageButForbiddenInvalidatesAllItsPages()=runBlocking {
  val dir=Files.createTempDirectory("finding-test").toFile()
  try {val c=FileFindingDetailCache(dir);val prefs=MemoryPreferencesStore();c.save(q,json(),Instant.EPOCH)
   assertTrue(FindingDetailRepository(JsonApi{throw ApiHttpException(503,"Offline")},c,prefs).load(q).stale)
   for(code in listOf(401,403,404)){c.save(q,json(),Instant.EPOCH);assertNull(FindingDetailRepository(JsonApi{throw ApiHttpException(code,"Denied")},c,prefs).load(q).value);assertNull(c.read(q))}
  }finally{dir.deleteRecursively()}
 }
 @Test fun offlineAndTestModeNeverCallNetwork()=runBlocking {
  val dir=Files.createTempDirectory("finding-test").toFile()
  try {val c=FileFindingDetailCache(dir);c.save(q,json(),Instant.EPOCH);val prefs=MemoryPreferencesStore().apply{write(AppPreferences(apiAllowed=false))}
   assertTrue(FindingDetailRepository(JsonApi{error("Network")},c,prefs).load(q).stale)
   prefs.write(AppPreferences(testEnabled=true));assertNull(FindingDetailRepository(JsonApi{error("Network")},c,prefs).load(q).value)
  }finally{dir.deleteRecursively()}
 }
 @Test fun cancellationDoesNotSaveOrReturnStaleData()=runBlocking {
  val dir=Files.createTempDirectory("finding-test").toFile()
  try {val c=FileFindingDetailCache(dir);val r=FindingDetailRepository(JsonApi{throw CancellationException()},c,MemoryPreferencesStore())
   try{r.load(q);fail("Cancellation expected")}catch(_:CancellationException){};assertNull(c.read(q))
  }finally{dir.deleteRecursively()}
 }
}
