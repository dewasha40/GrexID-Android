package com.grexid.securityexplorer.features.alerts.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.features.alerts.model.*
import com.grexid.securityexplorer.features.graph.ui.graphTypeLabel
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable internal fun AlertDetailDialog(state: AlertDetailState, onClose: () -> Unit, onRetry: () -> Unit) {
    if (state.id == null) return
    val testMode = LocalDataMode.current == "TEST"
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(color = Background, modifier = Modifier.fillMaxSize()) {
            LazyColumn(modifier = Modifier.fillMaxSize().safeDrawingPadding().testTag("alert-detail"),
                contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                item { TextButton(onClick = onClose) { Text(tr("Volver", "Back"), color = Accent) } }
                item { SectionTitle(tr("DETALLE DE ALERTA", "ALERT DETAIL")) }
                if (testMode) item { Text("TEST · " + tr("Datos simulados", "Simulated data"), color = Orange) }
                state.result?.fetchedAt?.let { at -> item {
                    Text(tr("Detalle consultado: ", "Detail fetched: ") + DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
                        .withZone(ZoneId.systemDefault()).format(at), color = Muted)
                } }
                if (state.loading) item { CircularProgressIndicator(color = Accent) }
                state.result?.error?.let { reason -> item {
                    Text(tr(reason), color = Red)
                    if (state.result.stale) Text(tr("Detalle guardado: podría estar desactualizado.", "Saved detail: it may be outdated."), color = Orange)
                    TextButton(onClick = onRetry) { Text(tr("Reintentar"), color = Accent) }
                } }
                state.result?.value?.let { detail ->
                    item { InfoPanel(alertTitleLabel(detail.title,LocalLanguage.current), "${tr(detail.severity)} · ${alertStatusLabel(detail.status,LocalLanguage.current)}") }
                    item { InfoPanel(tr("Entidad afectada", "Affected entity"), listOf(detail.entity, alertRuleTypeLabel(graphTypeLabel(detail.entityType,LocalLanguage.current),LocalLanguage.current)).filter { it.isNotBlank() }.joinToString(" · ")) }
                    item { DetailField(tr("Empresa", "Company"), detail.company) }
                    item { DetailField(tr("Tipo de regla", "Rule type"), alertRuleTypeLabel(detail.ruleType,LocalLanguage.current)) }
                    item { DetailField(tr("Asignada a", "Assigned to"), detail.assignedTo) }
                    item { DetailField(tr("Creada", "Created"), formatDate(detail.createdAt)) }
                    item { DetailField(tr("Reconocida", "Acknowledged"), formatDate(detail.acknowledgedAt)) }
                    item { DetailField(tr("Resuelta", "Resolved"), formatDate(detail.resolvedAt)) }
                    item { DetailField(tr("Condiciones detectadas", "Matched conditions"), detail.conditions) }
                    item { DetailField(tr("Contexto", "Context"), detail.context) }
                    item { DetailField(tr("Etiquetas", "Tags"), detail.tags.joinToString(", ")) }
                    item { DetailField(tr("Notas", "Notes"), detail.notes) }
                }
            }
        }
    }
}
@Composable private fun DetailField(label: String, value: String?) { InfoPanel(label, value?.takeIf { it.isNotBlank() } ?: tr("No disponible")) }
private fun formatDate(value: String?): String? = value?.let {
    runCatching { OffsetDateTime.parse(it).atZoneSameInstant(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")) }.getOrDefault(it)
}

