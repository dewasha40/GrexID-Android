package com.grexid.securityexplorer

import com.grexid.securityexplorer.app.*
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.core.network.*
import com.grexid.securityexplorer.data.*
import com.grexid.securityexplorer.features.alerts.data.*
import com.grexid.securityexplorer.features.alerts.model.SecurityAlert
import com.grexid.securityexplorer.features.settings.model.*
import com.grexid.securityexplorer.features.solutions.model.SolutionsData
import kotlinx.coroutines.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class AlertStatusTests {
    private val old=Instant.parse("2026-01-01T00:00:00Z")
    private val fresh=old.plusSeconds(60)
    private fun snapshot()=GrexSnapshot(Fetch(value=listOf(SecurityAlert("Old","","ALTO","old-id")),fetchedAt=old),
        Fetch(value=emptyList(),fetchedAt=old),Fetch(value=emptyList(),fetchedAt=old),
        Fetch(value=SolutionsData(emptyList(),0),fetchedAt=old),Fetch(value=emptyList(),fetchedAt=old),old)
    @Test fun statusUsesAllAlertPagesWithoutCompanies()=runBlocking {
        val paths=mutableListOf<String>()
        val updates=ApiAlertUpdates(AlertsRepository(JsonApi{path->paths.add(path)
            val id=if(paths.size==1)"a" else "b"
            JSONObject("""{"data":[{"id":"$id","rule_name":"Fixture"}],"meta":{"total":2}}""")
        }))
        val result=updates.load()
        assertEquals(listOf("a","b"),result.value!!.map{it.id})
        assertEquals(listOf("alerts?limit=200&offset=0","alerts?limit=200&offset=1"),paths)
    }
    @Test fun emptyAlertsAreAValidConnectionAndReplaceTheOldList()=runBlocking {
        var fullCalls=0;val store=MemorySnapshotStore();val before=snapshot()
        val model=AppViewModel(SnapshotSource{fullCalls++;before},store,Dispatchers.Unconfined,Dispatchers.Unconfined,
            alertUpdates=AlertUpdates{Fetch(value=emptyList(),fetchedAt=fresh)})
        model.checkConnection()
        assertEquals(1,fullCalls);assertTrue(model.state.value.connected)
        assertTrue(model.state.value.snapshot!!.alerts.value!!.isEmpty())
        assertEquals(fresh,store.read()!!.alerts.fetchedAt)
        assertEquals(old,model.state.value.snapshot!!.users.fetchedAt)
        assertNotNull(model.state.value.lastCheckedAt)
    }
    @Test fun failurePreservesOldAlertsAndOriginalTimestampThenRecoveryReplacesThem()=runBlocking {
        var fail=true;val model=AppViewModel(SnapshotSource{snapshot()},dispatcher=Dispatchers.Unconfined,ioDispatcher=Dispatchers.Unconfined,
            alertUpdates=AlertUpdates{if(fail)Fetch(error="offline") else Fetch(value=emptyList(),fetchedAt=fresh)})
        model.checkConnection();val failed=model.state.value.snapshot!!.alerts
        assertEquals("old-id",failed.value!!.single().id);assertTrue(failed.stale);assertEquals(old,failed.fetchedAt)
        assertFalse(model.state.value.connected)
        fail=false;model.checkConnection();assertTrue(model.state.value.connected);assertNull(model.state.value.loadError)
        assertTrue(model.state.value.snapshot!!.alerts.value!!.isEmpty())
    }
    @Test fun alertsSuccessDoesNotHideAnotherModulesFailure()=runBlocking {
        val before=snapshot().copy(groups=Fetch(value=emptyList(),error="groups denied",stale=true,fetchedAt=old))
        val model=AppViewModel(SnapshotSource{before},dispatcher=Dispatchers.Unconfined,ioDispatcher=Dispatchers.Unconfined,
            alertUpdates=AlertUpdates{Fetch(value=emptyList(),fetchedAt=fresh)})
        model.checkConnection();assertFalse(model.state.value.connected)
        assertEquals("groups denied",model.state.value.snapshot!!.groups.error)
        assertEquals(old,model.state.value.snapshot!!.groups.fetchedAt)
        assertNull(model.state.value.snapshot!!.alerts.error)
    }
    @Test fun testAndManualOfflineMakeNoStatusCalls()=runBlocking {
        for(options in listOf(AppPreferences(apiAllowed=false),AppPreferences(testEnabled=true))){
            var calls=0;val prefs=MemoryPreferencesStore().apply{write(options)}
            val model=AppViewModel(SnapshotSource{snapshot()},dispatcher=Dispatchers.Unconfined,ioDispatcher=Dispatchers.Unconfined,
                preferencesStore=prefs,alertUpdates=AlertUpdates{calls++;Fetch(value=emptyList(),fetchedAt=fresh)})
            model.checkConnection();assertEquals(0,calls)
        }
    }
    @Test fun fullRefreshCancelsStatusBeforeItCanOverwriteNewerData()=runBlocking {
        val gate=CompletableDeferred<Unit>();var fullCalls=0
        val model=AppViewModel(SnapshotSource{fullCalls++;snapshot()},dispatcher=Dispatchers.Unconfined,ioDispatcher=Dispatchers.Unconfined,
            alertUpdates=AlertUpdates{gate.await();Fetch(value=emptyList(),fetchedAt=fresh)})
        model.checkConnection();model.refresh();gate.complete(Unit);yield()
        assertEquals(2,fullCalls);assertEquals("old-id",model.state.value.snapshot!!.alerts.value!!.single().id)
    }
    @Test fun updatingFlagCoversTheRequestAndClearsOnSuccessOrFailure()=runBlocking {
        for(fail in listOf(false,true)) {
            val gate=CompletableDeferred<Unit>()
            val model=AppViewModel(SnapshotSource{snapshot()},dispatcher=Dispatchers.Unconfined,ioDispatcher=Dispatchers.Unconfined,
                alertUpdates=AlertUpdates{gate.await();if(fail)Fetch(error="offline") else Fetch(value=emptyList(),fetchedAt=fresh)})
            assertFalse(model.state.value.updatingAlerts)
            model.checkConnection();assertTrue(model.state.value.updatingAlerts)
            gate.complete(Unit);yield();assertFalse(model.state.value.updatingAlerts)
            assertEquals(!fail,model.state.value.connected)
        }
    }
    @Test fun cancelledCheckCannotKeepTheUpdatingIndicatorActive()=runBlocking {
        val gate=CompletableDeferred<Unit>()
        val model=AppViewModel(SnapshotSource{snapshot()},dispatcher=Dispatchers.Unconfined,ioDispatcher=Dispatchers.Unconfined,
            alertUpdates=AlertUpdates{gate.await();Fetch(value=emptyList(),fetchedAt=fresh)})
        model.checkConnection();assertTrue(model.state.value.updatingAlerts)
        model.stopMonitoring();assertFalse(model.state.value.updatingAlerts)
        gate.complete(Unit);yield();assertFalse(model.state.value.updatingAlerts)
        assertEquals("old-id",model.state.value.snapshot!!.alerts.value!!.single().id)
    }

}
