package com.grexid.securityexplorer.app

import androidx.lifecycle.ViewModel
import com.grexid.securityexplorer.data.*
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.core.network.ConnectionProbe
import com.grexid.securityexplorer.features.alerts.data.AlertUpdates
import com.grexid.securityexplorer.features.settings.model.*
import com.grexid.securityexplorer.features.testing.TestScenarios
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant

internal class AppViewModel(private val source: SnapshotSource,
    private val store: SnapshotStore = MemorySnapshotStore(),
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val probe: ConnectionProbe? = null,
    private val preferencesStore: PreferencesStore = MemoryPreferencesStore(),
    private val onAccessChanged: (AppPreferences) -> Unit = {},
    private val alertUpdates: AlertUpdates? = null) : ViewModel() {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val mutableState = MutableStateFlow(AppUiState(preferences = preferencesStore.read()))
    val state = mutableState.asStateFlow()
    private val cacheWrites = Mutex()
    private var request: Job? = null
    private var credentialsChanging = false
    private var monitor: Job? = null
    private var check: Job? = null
    init { onAccessChanged(mutableState.value.preferences); refresh() }
    fun updatePreferences(value: AppPreferences) {
        val old = mutableState.value.preferences
        preferencesStore.write(value)
        onAccessChanged(value)
        if (old.apiAllowed != value.apiAllowed || old.testEnabled != value.testEnabled || old.scenario != value.scenario || old.seed != value.seed) {
            request?.cancel(); check?.cancel()
            mutableState.value = AppUiState(preferences = value)
            refresh()
        } else mutableState.value = mutableState.value.copy(preferences = value)
    }
    fun pauseConnection() { credentialsChanging = true; request?.cancel(); request = null; cancelCheck() }
    fun resetConnection() {
        pauseConnection()
        mutableState.value = AppUiState(preferences = mutableState.value.preferences)
        credentialsChanging = false
        refresh()
    }
    fun refresh() {
        if (credentialsChanging || request?.isActive == true) return
        cancelCheck()
        val options = mutableState.value.preferences
        request = scope.launch {
            var warning: String? = null
            if (options.testEnabled) {
                mutableState.value = AppUiState(loading = false, snapshot = TestScenarios.snapshot(options), preferences = mutableState.value.preferences)
                return@launch
            }
            val previous = mutableState.value.snapshot ?: try { withContext(ioDispatcher) { store.read() } }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { warning = "No se pudo leer la copia local."; null }
            mutableState.value = AppUiState(loading = true, snapshot = previous, storageWarning = warning, preferences = mutableState.value.preferences)
            if (!options.apiAllowed) {
                val reason = "API desactivada por el usuario. Solo datos guardados."
                val failed = GrexSnapshot(Fetch(error = reason), Fetch(error = reason), Fetch(error = reason),
                    Fetch(error = reason), Fetch(error = reason), Instant.now(),compliance=Fetch(error=reason))
                mutableState.value = AppUiState(loading = false, snapshot = mergeSnapshots(failed, previous),
                    storageWarning = warning, preferences = mutableState.value.preferences)
                return@launch
            }
            try {
                val merged = mergeSnapshots(source.load(), previous)
                try { withContext(ioDispatcher) { cacheWrites.withLock { ensureActive(); store.write(merged) } } }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { warning = "No se pudo guardar la copia local." }
                mutableState.value = AppUiState(loading = false, snapshot = merged, storageWarning = warning, preferences = mutableState.value.preferences)
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) {
                mutableState.value = AppUiState(loading = false, snapshot = previous,
                    loadError = "No se pudieron cargar los datos. Vuelve a intentarlo.", storageWarning = warning, preferences = mutableState.value.preferences)
            }
        }
    }
    private fun cancelCheck() {
        check?.cancel(); check = null
        mutableState.value = mutableState.value.copy(updatingAlerts = false)
    }
    fun startMonitoring() {
        if ((probe == null && alertUpdates == null) || monitor?.isActive == true) return
        monitor = scope.launch { while (isActive) { delay(60_000); checkConnection() } }
    }
    fun stopMonitoring() { monitor?.cancel(); monitor = null; cancelCheck() }
    fun checkConnection() {
        val options = mutableState.value.preferences
        if (credentialsChanging || !options.apiAllowed || options.testEnabled || (probe == null && alertUpdates == null) || mutableState.value.loading || check?.isActive == true) return
        check = scope.launch {
            mutableState.value = mutableState.value.copy(updatingAlerts = alertUpdates != null)
            try {
            if (alertUpdates == null) {
                val reason = probe!!.check()
                mutableState.value = mutableState.value.copy(lastCheckedAt = Instant.now())
                if (reason != null) mutableState.value = mutableState.value.copy(loadError = reason)
                else if (mutableState.value.needsWarning) refresh()
                return@launch
            }
            val fresh = try { alertUpdates.load() }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (failure: Exception) { Fetch(error = failure.message ?: "No se pudieron actualizar las alertas.") }
            val now = Instant.now()
            val current = mutableState.value
            val previous = current.snapshot
            if (previous == null) {
                mutableState.value = current.copy(lastCheckedAt = now, loadError = fresh.error)
                if (fresh.error == null) refresh()
                return@launch
            }
            val alerts = if (fresh.error != null && previous.alerts.value != null)
                Fetch(value = previous.alerts.value, error = fresh.error, stale = true, fetchedAt = previous.alerts.fetchedAt)
                else fresh
            val updated = previous.copy(alerts = alerts, fetchedAt = now)
            var warning = current.storageWarning
            try { withContext(ioDispatcher) { cacheWrites.withLock { ensureActive(); store.write(updated) } } }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { warning = "No se pudo guardar la copia local." }
            mutableState.value = mutableState.value.copy(snapshot = updated, lastCheckedAt = now,
                loadError = fresh.error, storageWarning = warning)
            // Other module errors stay visible; an alerts success does not mark them refreshed.
            } finally {
                if (currentCoroutineContext().isActive) {
                    mutableState.value = mutableState.value.copy(updatingAlerts = false)
                }
            }
        }
    }
    override fun onCleared() { scope.cancel() }
}


