package com.grexid.securityexplorer.features.alerts.ui

import androidx.lifecycle.ViewModel
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.features.alerts.model.AlertDetail
import com.grexid.securityexplorer.features.alerts.data.AlertDetailSource
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class AlertDetailState(val id: String? = null, val loading: Boolean = false,
    val result: Fetch<AlertDetail>? = null)
internal class AlertDetailViewModel(private val source: AlertDetailSource,
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate) : ViewModel() {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val mutable = MutableStateFlow(AlertDetailState())
    val state = mutable.asStateFlow()
    private var request: Job? = null
    fun open(id: String) {
        request?.cancel()
        mutable.value = AlertDetailState(id, true)
        request = scope.launch {
            try { mutable.value = AlertDetailState(id, false, source.load(id)) }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { mutable.value = AlertDetailState(id, false, Fetch(error = "No se pudo cargar el detalle.")) }
        }
    }
    fun retry() { mutable.value.id?.let(::open) }
    fun close() { request?.cancel(); mutable.value = AlertDetailState() }
    override fun onCleared() { scope.cancel() }
}
