package com.grexid.securityexplorer
import com.grexid.securityexplorer.features.compliance.model.*
import com.grexid.securityexplorer.features.compliance.data.*
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.core.network.JsonApi
import com.grexid.securityexplorer.data.*
import com.grexid.securityexplorer.features.testing.TestScenarios
import com.grexid.securityexplorer.features.settings.model.AppPreferences
import org.json.*
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import kotlinx.coroutines.CancellationException
class ComplianceTests {
    private fun row(id:String="f1",status:String="fail",severity:String="critical")=ComplianceFinding(id,"password_never_expires","Password Never Expires","password",status,severity,2,10,20.0,"c","Company","i")
    private fun json(id:String="f1")=JSONObject().put("id",id).put("check_id","check").put("check_name","Password Never Expires").put("category","password")
        .put("status","fail").put("severity","critical").put("affected_count",2).put("total_checked",10).put("percentage",20.0).put("company_id","c").put("company_name","Company").put("ingestion_id","i").put("source","ad")
    private fun page(rows:List<JSONObject>,total:Int)=JSONObject().put("data",JSONArray(rows)).put("meta",JSONObject().put("total",total))
    @Test fun countsUseComputedStatusesAndDoNotEraseAcceptedRiskFailures() {
        val rows=listOf(row().copy(overrideType="accepted_risk"),row("2","fail","high"),row("3","pass"),row("4","warning"),row("5","info"),row("6","new_status"))
        assertEquals(ComplianceCounts(6,1,2,1,1,1,1,1,1),complianceCounts(rows))
    }
    @Test fun emptyAndUnknownStatesDoNotInventPassedChecks() {
        assertEquals(0,complianceCounts(emptyList()).total)
        assertEquals(0,complianceCounts(listOf(row(status="unknown"))).passed)
        assertEquals(1,complianceCounts(listOf(row(status="unknown"))).other)
    }
    @Test fun paginationKeepsSourceAndCollectsEveryPage() {
        val paths=mutableListOf<String>()
        val r=ComplianceRepository(JsonApi{p->paths+=p;if(paths.size==1)page(listOf(json("1")),2)else page(listOf(json("2")),2)}).load()
        assertEquals(2,r.size)
        assertEquals(listOf("findings?source=ad&limit=200&offset=0","findings?source=ad&limit=200&offset=1"),paths)
    }
    @Test fun duplicateChecksCannotInflateCounts() {
        assertThrows(IllegalArgumentException::class.java){ComplianceRepository(JsonApi{page(listOf(json(),json()),2)}).load()}
    }
    @Test fun invalidNumbersAndMixedSourcesAreRejected() {
        assertThrows(IllegalArgumentException::class.java){mapComplianceFinding(json().put("percentage",101))}
        assertThrows(IllegalArgumentException::class.java){mapComplianceFinding(json().put("affected_count",-1))}
        assertThrows(IllegalArgumentException::class.java){ComplianceRepository(JsonApi{page(listOf(json().put("source","entra")),1)}).load()}
    }
    @Test fun cacheRoundTripAndOldSnapshotsKeepMissingDataUnknown() {
        val snapshot=TestScenarios.snapshot(AppPreferences(testEnabled=true)).copy(compliance=Fetch(value=listOf(row().copy(overrideType="accepted_risk")),fetchedAt=Instant.EPOCH))
        val encoded=SnapshotCodec.encode(snapshot)
        assertEquals(snapshot.compliance.value,SnapshotCodec.decode(encoded).compliance.value)
        val legacy=JSONObject(encoded).also{it.remove("compliance")}
        assertNull(SnapshotCodec.decode(legacy.toString()).compliance.value)
    }
    @Test fun failedRefreshRetainsCachedAssessmentWithItsOwnTimestamp() {
        val old=TestScenarios.snapshot(AppPreferences(testEnabled=true)).copy(compliance=Fetch(value=listOf(row()),fetchedAt=Instant.EPOCH))
        val current=old.copy(compliance=Fetch(error="Offline"))
        val result=mergeSnapshots(current,old).compliance
        assertTrue(result.stale);assertEquals(Instant.EPOCH,result.fetchedAt);assertEquals(1,result.value!!.size)
    }
    @Test fun cancellationIsNotConvertedToAnEmptyAssessment() {
        assertThrows(CancellationException::class.java){ComplianceRepository(JsonApi{throw CancellationException()}).load()}
    }
}
