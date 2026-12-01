package com.grexid.securityexplorer

import com.grexid.securityexplorer.app.*
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.core.network.*
import com.grexid.securityexplorer.data.*
import com.grexid.securityexplorer.features.alerts.data.*
import com.grexid.securityexplorer.features.alerts.ui.AlertDetailViewModel
import com.grexid.securityexplorer.features.settings.model.*
import com.grexid.securityexplorer.features.testing.TestScenarios
import com.grexid.securityexplorer.core.ui.UiTranslations
import kotlinx.coroutines.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class AlertOptionsTests {
    private fun json(id: String = "fixture") = JSONObject("""{"id":"$id","rule_name":"Fixture title","criticality":"HIGH","status":"new","matched_entity_name":"Fixture user","matched_entity_type":"user","created_at":"2026-01-01T00:00:00Z","matched_conditions":{"count":2},"notes":null}""")
    @Test fun detailIsRootObjectAndOptionalFieldsRemainUnknown() {
        val detail = mapAlertDetail(json())
        assertEquals("fixture", detail.id)
        assertEquals("Fixture user", detail.entity)
        assertNull(detail.notes)
        assertNull(detail.acknowledgedAt)
        assertTrue(detail.conditions!!.contains("count"))
    }
    @Test fun detailUsesEscapedIdentifierAndCachesSuccess() = runBlocking {
        val cache = MemoryAlertDetailCache()
        val result = AlertDetailRepository(JsonApi { path ->
            assertEquals("alerts/fixture%20id", path); json("fixture id") }, cache).load("fixture id")
        assertNotNull(result.value)
        assertEquals("fixture id", cache.read("fixture id")!!.value!!.id)
    }
    @Test fun wrongAlertIdIsNeverPresented() = runBlocking {
        val result = AlertDetailRepository(JsonApi { json("other") }, MemoryAlertDetailCache()).load("fixture")
        assertNull(result.value)
        assertNotNull(result.error)
    }
    @Test fun transientFailureReturnsPreviouslyOpenedDetailWithOriginalDate() = runBlocking {
        val cache = MemoryAlertDetailCache()
        val at = Instant.parse("2026-01-01T00:00:00Z")
        cache.save("fixture", json(), at)
        val result = AlertDetailRepository(JsonApi { throw IllegalStateException("offline fixture") }, cache).load("fixture")
        assertEquals(at, result.fetchedAt)
        assertTrue(result.stale)
        assertNotNull(result.value)
    }
    @Test fun permissionDeniedOrDeletedAlertDoesNotExposeCachedDetail() = runBlocking {
        val cache = MemoryAlertDetailCache().apply { save("fixture", json(), Instant.now()) }
        for (code in listOf(403, 404)) {
            val result = AlertDetailRepository(JsonApi { throw ApiHttpException(code, "fixture") }, cache).load("fixture")
            assertNull(result.value)
        }
    }
    @Test fun manualOfflineDetailNeverCallsRealSource() = runBlocking {
        var calls = 0
        val preferences = MemoryPreferencesStore().apply { write(AppPreferences(apiAllowed = false)) }
        val source = GatedAlertDetailSource(AlertDetailSource { calls++; Fetch(value = TestScenarios.detail(it)) },
            MemoryAlertDetailCache(), preferences)
        assertNull(source.load("fixture").value)
        assertEquals(0, calls)
    }
    @Test fun testDetailNeverCallsRealSource() = runBlocking {
        var calls = 0
        val preferences = MemoryPreferencesStore().apply { write(AppPreferences(testEnabled = true)) }
        val source = GatedAlertDetailSource(AlertDetailSource { calls++; Fetch(value = TestScenarios.detail(it)) },
            MemoryAlertDetailCache(), preferences)
        assertTrue(source.load("test-1").value!!.title.startsWith("TEST"))
        assertEquals(0, calls)
    }
    @Test fun disabledApiDoesNotLoadSnapshotOrProbe() {
        var calls = 0
        val settings = MemoryPreferencesStore().apply { write(AppPreferences(apiAllowed = false)) }
        val model = AppViewModel(SnapshotSource { calls++; TestScenarios.snapshot(AppPreferences()) }, MemorySnapshotStore(),
            Dispatchers.Unconfined, Dispatchers.Unconfined, ConnectionProbe { calls++; null }, settings)
        model.refresh(); model.checkConnection()
        assertEquals(0, calls)
        assertTrue(model.state.value.manualOffline)
    }
    @Test fun testModeNeverOverwritesRealCacheOrCallsApi() {
        var calls = 0
        val real = TestScenarios.snapshot(AppPreferences(seed = 100)) // Synthetic stand-in for an existing saved snapshot.
        val store = MemorySnapshotStore().apply { write(real) }
        val settings = MemoryPreferencesStore().apply { write(AppPreferences(testEnabled = true, seed = 42)) }
        val model = AppViewModel(SnapshotSource { calls++; real }, store, Dispatchers.Unconfined, Dispatchers.Unconfined,
            ConnectionProbe { calls++; null }, settings)
        model.refresh(); model.checkConnection()
        assertEquals(0, calls)
        assertEquals(real, store.read())
        assertTrue(model.state.value.preferences.testEnabled)
    }
    @Test fun sameSeedReproducesTheSameAlerts() {
        val settings = AppPreferences(testEnabled = true, scenario = TestScenario.RANDOM, seed = 77)
        assertEquals(TestScenarios.snapshot(settings).alerts.value, TestScenarios.snapshot(settings).alerts.value)
    }
    @Test fun languageChangeDoesNotReloadNetworkData() {
        var calls = 0
        val model = AppViewModel(SnapshotSource { calls++; TestScenarios.snapshot(AppPreferences()) },
            MemorySnapshotStore(), Dispatchers.Unconfined, Dispatchers.Unconfined)
        val initial = calls
        model.updatePreferences(model.state.value.preferences.copy(language = "en"))
        assertEquals(initial, calls)
        assertEquals("Settings", UiTranslations.translate("Ajustes", "en"))
        assertEquals("Unknown entity name", UiTranslations.translate("Unknown entity name", "en"))
    }
    @Test fun viewModelClosesAndCancelsDetailRequest() = runBlocking {
        val deferred = CompletableDeferred<Fetch<com.grexid.securityexplorer.features.alerts.model.AlertDetail>>()
        val model = AlertDetailViewModel(AlertDetailSource { deferred.await() }, Dispatchers.Unconfined)
        model.open("fixture")
        assertTrue(model.state.value.loading)
        model.close()
        deferred.complete(Fetch(value = TestScenarios.detail("fixture")))
        assertNull(model.state.value.id)
    }
}
