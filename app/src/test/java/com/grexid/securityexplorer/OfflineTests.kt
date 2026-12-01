package com.grexid.securityexplorer

import com.grexid.securityexplorer.app.*
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.core.network.ConnectionProbe
import com.grexid.securityexplorer.data.*
import com.grexid.securityexplorer.features.alerts.model.SecurityAlert
import com.grexid.securityexplorer.features.solutions.model.SolutionsData
import kotlinx.coroutines.*
import java.io.File
import java.time.Instant
import org.junit.Assert.*
import org.junit.Test

class OfflineTests {
    private val at = Instant.parse("2026-01-01T12:00:00Z")
    private fun success() = GrexSnapshot(
        Fetch(value = listOf(SecurityAlert("fixture", "synthetic", "ALTO", "fixture-id")), fetchedAt = at),
        Fetch(value = emptyList(), fetchedAt = at), Fetch(value = emptyList(), fetchedAt = at),
        Fetch(value = SolutionsData(emptyList(), null), fetchedAt = at),
        Fetch(value = emptyList(), fetchedAt = at), at)
    private fun failure() = GrexSnapshot(Fetch(error = "sin conexión"), Fetch(error = "sin conexión"),
        Fetch(error = "sin conexión"), Fetch(error = "sin conexión"), Fetch(error = "sin conexión"), at.plusSeconds(60))

    @Test fun offlineMergePreservesDataAndOriginalTimestamp() {
        val data = mergeSnapshots(failure(), success())
        assertEquals("fixture", data.alerts.value!!.single().title)
        assertTrue(data.alerts.stale)
        assertEquals(at, data.alerts.fetchedAt)
        val state = AppUiState(false, data)
        assertFalse(state.connected)
        assertTrue(state.needsWarning)
        assertTrue(state.hasStoredData)
        assertEquals(at, state.lastDataAt)
    }
    @Test fun noCacheIsNotAZeroCount() {
        assertNull(mergeSnapshots(failure(), null).users.value)
    }
    @Test fun successfulRefreshReplacesStaleDataAndClearsError() {
        val old = mergeSnapshots(failure(), success())
        val refreshed = mergeSnapshots(success(), old)
        assertFalse(refreshed.alerts.stale)
        assertNull(refreshed.alerts.error)
        assertTrue(AppUiState(false, refreshed).connected)
    }
    @Test fun cacheRoundTripPreservesNullsAndTimestamps() {
        val decoded = SnapshotCodec.decode(SnapshotCodec.encode(success()))
        assertEquals(success(), decoded)
        assertNull(decoded.solutions.value!!.total)
    }
    @Test fun persistenceWorksAcrossNewStoreInstances() {
        val directory = java.nio.file.Files.createTempDirectory("grex-cache-test").toFile()
        val file = File(directory, "snapshot.json")
        try {
            FileSnapshotStore(file).write(success())
            assertEquals(success(), FileSnapshotStore(file).read())
            FileSnapshotStore(file).clear()
            assertNull(FileSnapshotStore(file).read())
        } finally { directory.deleteRecursively() }
    }
    @Test fun unknownCacheVersionIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            SnapshotCodec.decode("""{"version":999}""") }
    }
    @Test fun viewModelLoadsSavedDataWhenNetworkFails() {
        val store = MemorySnapshotStore().apply { write(success()) }
        val model = AppViewModel(SnapshotSource { failure() }, store, Dispatchers.Unconfined, Dispatchers.Unconfined)
        assertFalse(model.state.value.connected)
        assertEquals(1, model.state.value.snapshot!!.alerts.value!!.size)
        assertTrue(model.state.value.snapshot!!.alerts.stale)
    }
    @Test fun corruptedCacheDoesNotPreventLiveLoad() {
        val store = object : SnapshotStore {
            override fun read(): GrexSnapshot? = throw IllegalStateException("corrupt fixture")
            override fun write(snapshot: GrexSnapshot) {}
            override fun clear() {}
        }
        val model = AppViewModel(SnapshotSource { success() }, store, Dispatchers.Unconfined, Dispatchers.Unconfined)
        assertTrue(model.state.value.connected)
        assertNotNull(model.state.value.storageWarning)
    }
    @Test fun healthFailureChangesStateWithoutDeletingData() {
        val model = AppViewModel(SnapshotSource { success() }, MemorySnapshotStore(), Dispatchers.Unconfined,
            Dispatchers.Unconfined, ConnectionProbe { "El backend no responde" })
        assertTrue(model.state.value.connected)
        model.checkConnection()
        assertFalse(model.state.value.connected)
        assertTrue(model.state.value.hasStoredData)
        assertEquals("El backend no responde", model.state.value.connectionReason)
    }
    @Test fun simultaneousRefreshesDoNotOverlap() = runBlocking {
        val gate = CompletableDeferred<GrexSnapshot>()
        var calls = 0
        val model = AppViewModel(SnapshotSource { calls++; gate.await() }, MemorySnapshotStore(),
            Dispatchers.Unconfined, Dispatchers.Unconfined)
        model.refresh()
        assertEquals(1, calls)
        gate.complete(success())
        assertTrue(model.state.value.connected)
    }
}
