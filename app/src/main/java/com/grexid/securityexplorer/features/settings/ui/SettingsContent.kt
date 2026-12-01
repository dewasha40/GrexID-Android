package com.grexid.securityexplorer.features.settings.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.data.GrexSnapshot
import com.grexid.securityexplorer.core.network.NetworkDiagnostics
internal fun LazyListScope.settingsContent(snapshot: GrexSnapshot?, loading: Boolean, loadError: String?) {
    item { SectionTitle("CONEXIÓN Y EMPRESAS") }
    item { InfoPanel(tr("Conexión"), if (LocalDataMode.current == "TEST") tr("Todos los datos son simulados. No se consulta GrexID.") else tr("Conexión HTTPS directa con la API oficial de GrexID.\nLa clave se guarda cifrada en este dispositivo.\nAlcance: todas las empresas accesibles con la clave.", "Direct HTTPS connection to the official GrexID API.\nYour key is stored encrypted on this device.\nScope: all companies reachable by this key.")) }
    item { DatasetStatus(snapshot?.companies, loading, "empresas") }
    items(snapshot?.companies?.value.orEmpty()) { InfoPanel(it.name, tr("Empresa accesible")) }
    item {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Alertas" to snapshot?.alerts?.error, "Usuarios" to snapshot?.users?.error,
                "Grupos" to snapshot?.groups?.error, "Soluciones" to snapshot?.solutions?.error)
                .forEach { (name, error) ->
                    UiText("$name: " + when { loading -> "consultando"; loadError != null -> "sin conexión";
                        error != null -> error; else -> "consulta completada" },
                        color = if (error != null) Red else Muted, fontSize = 12.sp)
                }
        }
    }
                
    item {
        val events = NetworkDiagnostics.recent()
        val names = mapOf("alerts" to tr("Alertas", "Alerts"), "alerts/{alert_id}" to tr("Detalle de alerta", "Alert detail"),
            "users" to tr("Usuarios", "Users"), "groups" to tr("Grupos", "Groups"), "solutions" to tr("Soluciones", "Solutions"),
            "companies" to tr("Empresas", "Companies"), "attack-paths" to tr("Grafo", "Graph"))
        val time = java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss").withZone(java.time.ZoneId.systemDefault())
        val language = LocalLanguage.current
        fun label(es: String, en: String = "") = if (language == "en" && en.isNotBlank()) en else UiTranslations.translate(es, language)
        val body = if (events.isEmpty()) label("Todavía no hay consultas registradas.") else events.groupBy { it.route }.entries.joinToString("\n\n") { (route, calls) ->
            val last = calls.last()
            val failures = calls.count { it.status != 200 }
            "${names[route] ?: route} · ${calls.size} " + label("consulta(s)", "request(s)") +
                "\n" + label("Última: ", "Latest: ") + time.format(last.occurredAt) + " · " + (last.status?.let { "HTTP $it" } ?: label("sin respuesta")) + " · ${last.durationMs} ms" +
                (if (failures > 0) "\n" + label("Fallos en este historial: $failures", "Failures in this history: $failures") else "") +
                (last.reason?.let { "\n" + label(it) } ?: "")
        }
        InfoPanel(tr("Diagnóstico de conexión"), tr("Historial de las últimas 5 peticiones. Incluye comprobaciones de conexión; no son registros duplicados.",
            "History of the last 5 requests. Includes connection checks; these are not duplicate records.") + "\n\n" + body)
    }
}

