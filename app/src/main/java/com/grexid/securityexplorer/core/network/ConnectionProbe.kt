package com.grexid.securityexplorer.core.network
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException

internal fun interface ConnectionProbe { suspend fun check(): String? }
internal class BackendConnectionProbe(private val api: JsonApi) : ConnectionProbe {
    override suspend fun check(): String? = withContext(Dispatchers.IO) {
        try {
            api.paged("alerts"); null
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (failure: Exception) { failure.message ?: "No hay conexión con la API." }
    }
}
