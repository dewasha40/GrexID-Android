package com.grexid.securityexplorer.app

import com.grexid.securityexplorer.data.GrexSnapshot
import java.time.Instant
import com.grexid.securityexplorer.features.settings.model.AppPreferences

internal data class AppUiState(val loading: Boolean = true, val snapshot: GrexSnapshot? = null,
    val loadError: String? = null, val storageWarning: String? = null,
    val preferences: AppPreferences = AppPreferences(), val lastCheckedAt: Instant? = null,
    val updatingAlerts: Boolean = false) {
    val errors: List<Pair<String, String>> get() = snapshot?.let { data -> listOfNotNull(
        data.alerts.error?.let { "Alertas" to it }, data.users.error?.let { "Usuarios" to it },
        data.groups.error?.let { "Grupos" to it }, data.solutions.error?.let { "Soluciones" to it },
        data.companies.error?.let { "Empresas" to it }, data.compliance.error?.takeUnless{it=="No hay copia local de esta sección."}?.let{"Cumplimiento AD" to it}) }.orEmpty()
    val connected: Boolean get() = !preferences.testEnabled && preferences.apiAllowed && !loading && loadError == null && snapshot != null && errors.isEmpty()
    val manualOffline: Boolean get() = !preferences.apiAllowed && !preferences.testEnabled
    val simulatedConnected: Boolean get() = preferences.testEnabled && !loading && errors.isEmpty()
    val needsWarning: Boolean get() = !loading && !manualOffline && !simulatedConnected && !connected
    val lastDataAt: Instant? get() = snapshot?.let { data -> listOfNotNull(data.alerts.fetchedAt,
        data.users.fetchedAt, data.groups.fetchedAt, data.solutions.fetchedAt, data.companies.fetchedAt,data.compliance.fetchedAt).minOrNull() }
    val hasStoredData: Boolean get() = snapshot?.let { data -> listOf(data.alerts.value, data.users.value,
        data.groups.value, data.solutions.value, data.companies.value,data.compliance.value).any { it != null } } == true
    val connectionLabel: String get() = "CONEXIÓN API"
    val connectionReason: String get() = when {
        manualOffline -> "API desactivada por el usuario. Solo datos guardados."
        simulatedConnected -> "Todos los datos son simulados. No se consulta GrexID."
        loading -> "Comprobando conexión…"
        connected -> "Todas las consultas se completaron correctamente."
        loadError != null -> loadError
        errors.isNotEmpty() -> errors.groupBy { it.second }.entries.joinToString("\n\n") { (reason, modules) ->
            "$reason\nSecciones afectadas: ${modules.joinToString(", ") { it.first }}"
        }
        else -> "No hay conexión con la API."
    }
}
