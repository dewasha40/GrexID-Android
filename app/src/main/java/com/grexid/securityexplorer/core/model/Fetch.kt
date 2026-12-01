package com.grexid.securityexplorer.core.model
import java.time.Instant
import kotlinx.coroutines.CancellationException

internal data class Fetch<T>(val value: T? = null, val error: String? = null,
    val stale: Boolean = false, val fetchedAt: Instant? = null) {
    init {
        require(value != null || error != null) { "A result must contain data or an error" }
        require(stale == (value != null && error != null)) { "Cached data with an error must be explicitly stale" }
    }
}
internal fun <T> fetch(block: () -> T): Fetch<T> = try { Fetch(value = block(), fetchedAt = Instant.now()) }
catch (cancelled: CancellationException) { throw cancelled }
catch (failure: Exception) {
    Fetch(error = if (failure is IllegalStateException) failure.message ?: "Error de lectura."
        else "No se pudo obtener una respuesta válida de la API. Vuelve a intentarlo.")
}

