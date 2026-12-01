package com.grexid.securityexplorer

import com.grexid.securityexplorer.app.AppUiState
import com.grexid.securityexplorer.core.model.*
import com.grexid.securityexplorer.core.network.*
import com.grexid.securityexplorer.data.*
import com.grexid.securityexplorer.features.alerts.data.*
import com.grexid.securityexplorer.features.companies.data.CompaniesRepository
import com.grexid.securityexplorer.features.directory.data.*
import com.grexid.securityexplorer.features.solutions.data.*
import kotlinx.coroutines.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

/** Synthetic contract fixtures only: no credentials or real directory records. */
class RepositoryTests {
    private fun page(vararg names: String, total: Int = names.size): JSONObject = JSONObject()
        .put("data", org.json.JSONArray(names.map { JSONObject().put("id", it) }))
        .put("meta", JSONObject().put("total", total))

    @Test fun paginationReadsEveryPageUsingActualOffset() {
        val calls = mutableListOf<String>()
        val api = JsonApi { path -> calls.add(path)
            if (calls.size == 1) page("a", "b", total = 3) else page("c", total = 3) }
        assertEquals(3, api.paged("alerts").size)
        assertEquals(listOf("alerts?limit=200&offset=0", "alerts?limit=200&offset=2"), calls)
    }
    @Test fun emptyDatasetIsSuccessful() {
        assertTrue(JsonApi { page() }.paged("users").isEmpty())
    }
    @Test fun truncatedPageIsAnErrorAndNotPartialSuccess() {
        var call = 0
        val result = fetch { JsonApi { if (call++ == 0) page("a", total = 2) else page(total = 2) }.paged("users") }
        assertNull(result.value)
        assertTrue(result.error!!.contains("incompleta"))
    }
    @Test fun pageLimitStopsUnboundedRequests() {
        var calls = 0
        val result = fetch { JsonApi { calls++; page("a", total = 200) }.paged("groups", maxPages = 2) }
        assertEquals(2, calls)
        assertNull(result.value)
        assertNotNull(result.error)
    }
    @Test fun alertsMapSeverityAndDoNotDisplayLiteralNull() {
        val alert = mapAlert(JSONObject("""{"id":"fixture","rule_name":null,"criticality":"HIGH","company_name":null,"status":"new"}"""))
        assertEquals("Alerta sin nombre", alert.title)
        assertEquals("ALTO", alert.severity)
        assertEquals("new", alert.description)
        assertEquals("fixture", alert.id)
    }
    @Test fun unknownSeverityRemainsVisible() {
        assertEquals("FUTURE", severity("FUTURE"))
        assertEquals("Sin nivel", severity(""))
    }
    @Test fun missingDirectoryAnalysisIsNotFalseOrZero() {
        val record = mapDirectory(JSONObject("""{"object_id":"fixture","overall_risk":null,"has_da_path":null}"""), true)
        assertNull(record.hasPath)
        assertNull(record.tierZero)
        assertEquals("No disponible", record.risk)
        assertEquals("fixture", record.name)
    }
    @Test fun missingSolutionImpactDoesNotBecomeZero() {
        val solution = mapSolution(JSONObject("""{"name":"fixture","impact_score":null,"targets_tier_zero":null}"""))
        assertEquals("No disponible", solution.impact)
        assertEquals("No disponible", solution.blocked)
        assertNull(solution.tierZero)
    }
    @Test fun solutionsUseBoundedLimitAndDoNotConfuseReturnedCountWithTotal() {
        val api = JsonApi { path ->
            assertEquals("solutions?limit=100", path)
            JSONObject("""{"data":[{"name":"fixture","priority":"HIGH"}],"meta":{"total_high_impact_objects":130}}""") }
        val result = SolutionsRepository(api).load()
        assertEquals(1, result.records.size)
        assertEquals(130, result.total)
    }
    @Test fun solutionsWithoutTotalLeaveItUnknown() {
        val result = SolutionsRepository(JsonApi { JSONObject("""{"data":[],"meta":{}}""") }).load()
        assertNull(result.total)
        assertTrue(result.records.isEmpty())
    }
    @Test fun permissionFailureDoesNotHideOtherModules() = runBlocking {
        val api = JsonApi { path -> when {
            path.startsWith("alerts") -> throw IllegalStateException(httpErrorMessage(403))
            path.startsWith("solutions") -> JSONObject("""{"data":[],"meta":{}}""")
            else -> page()
        } }
        val result = SnapshotRepository(AlertsRepository(api), DirectoryRepository(api),
            SolutionsRepository(api), CompaniesRepository(api), Dispatchers.Unconfined).load()
        assertNull(result.alerts.value)
        assertNotNull(result.alerts.error)
        assertNotNull(result.users.value)
        assertNotNull(result.solutions.value)
        assertFalse(AppUiState(false, result).connected)
        assertEquals(1, AppUiState(false, result).errors.size)
    }
    @Test fun cancellationIsNeverConvertedIntoAnError() {
        assertThrows(CancellationException::class.java) { fetch<String> { throw CancellationException() } }
    }
    @Test fun resultCannotBeBothSuccessAndFailure() {
        assertThrows(IllegalArgumentException::class.java) { Fetch(value = "x", error = "failure") }
        assertThrows(IllegalArgumentException::class.java) { Fetch<String>() }
    }
    @Test fun disconnectedStateNeverClaimsLiveData() {
        assertFalse(AppUiState(loading = false).connected)
        assertTrue(AppUiState(loading = false).needsWarning)
        assertTrue(AppUiState().loading)
    }
    @Test fun errorsExplainRateLimitAndMissingConfiguration() {
        assertTrue(httpErrorMessage(429).contains("Espera"))
        assertTrue(httpErrorMessage(503).contains("clave"))
    }
}
