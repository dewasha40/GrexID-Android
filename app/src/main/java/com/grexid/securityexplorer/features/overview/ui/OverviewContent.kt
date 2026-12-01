package com.grexid.securityexplorer.features.overview.ui
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.grexid.securityexplorer.features.overview.model.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.data.GrexSnapshot
import com.grexid.securityexplorer.features.alerts.model.SecurityAlert
import com.grexid.securityexplorer.features.alerts.ui.AlertCard
internal fun LazyListScope.overviewContent(snapshot: GrexSnapshot?, loading: Boolean, onAlertOpen: ((String) -> Unit)? = null, halosEnabled: Boolean = true, onSolutionOpen: ((com.grexid.securityexplorer.features.solutions.model.SolutionKey)->Unit)? = null, onAllSolutions: (()->Unit)? = null, onFindingOpen: ((com.grexid.securityexplorer.features.compliance.model.FindingKey)->Unit)? = null, onDirectoryOpen: ((String) -> Unit)? = null) {
    item { SectionTitle(tr("RESUMEN DE SEGURIDAD", "SECURITY OVERVIEW")) }
    item { AlertSummary(snapshot?.alerts, halosEnabled) }
    item { AvailableIndicators(snapshot) }
    item { TopSolutionsSummary(snapshot?.solutions,loading,onSolutionOpen,onAllSolutions) }
    item { com.grexid.securityexplorer.features.compliance.ui.ComplianceSummary(snapshot?.compliance,loading,onFindingOpen) }
    item { SectionTitle("ENTORNO ANALIZADO") }
    item {
        val users = snapshot?.users?.value
        val groups = snapshot?.groups?.value
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Usuarios", users?.size?.toString() ?: "—", Accent, Modifier.weight(1f).testTag("metric-users"), onClick = { onDirectoryOpen?.invoke("users") }, enabled = users != null)
                MetricCard("Grupos", groups?.size?.toString() ?: "—", Green, Modifier.weight(1f).testTag("metric-groups"), onClick = { onDirectoryOpen?.invoke("groups") }, enabled = groups != null)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Grupos Tier 0", groups?.takeIf { it.all { row -> row.tierZero != null } }
                    ?.count { it.tierZero == true }?.toString() ?: "—", Orange, Modifier.weight(1f).testTag("metric-tier0"), onClick = { onDirectoryOpen?.invoke("tier0") }, enabled = groups != null)
                MetricCard("Usuarios con ruta DA", users?.takeIf { it.all { row -> row.hasPath != null } }
                    ?.count { it.hasPath == true }?.toString() ?: "—", Red, Modifier.weight(1f).testTag("metric-da"), onClick = { onDirectoryOpen?.invoke("da") }, enabled = users != null)
            }
        }
    }
    item {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            snapshot?.users?.error?.let { StatusMessage("Usuarios: $it") }
            snapshot?.groups?.error?.let { StatusMessage("Grupos: $it") }
            UiText(if (LocalDataMode.current == "TEST") tr("Recuentos sintéticos de prueba. Sin conexión a GrexID.", "Synthetic test counts. No GrexID connection.") else "Recuentos del directorio accesible con esta clave. Ruta DA indica usuarios con ruta de ataque, no el número de rutas.", color = Muted, fontSize = 11.sp)
        }
    }
    item { UiText("Alertas de GrexID", color = MainText, fontSize = 19.sp, fontWeight = FontWeight.Bold) }
    item { DatasetStatus(snapshot?.alerts, loading, "alertas") }
    items(snapshot?.alerts?.value.orEmpty()) { AlertCard(it, onAlertOpen) }
                
}
@Composable
internal fun AlertSummary(source: Fetch<List<SecurityAlert>>?, halosEnabled: Boolean = true) {
    val noAlerts = source?.value?.isEmpty() == true
    val previewScore = 96.4
    val tone = riskHaloTone(source?.value?.size, previewScore)
    val alertColor = if (noAlerts) Green else Red
    val haloColor = when(tone) {
        RiskHaloTone.GREEN -> Green
        RiskHaloTone.YELLOW -> Color(0xFFFACC15)
        RiskHaloTone.RED -> Color(0xFFFF314E)
        RiskHaloTone.UNKNOWN -> Muted
    }
    val haloPulsing = tone == RiskHaloTone.YELLOW || tone == RiskHaloTone.RED
    Column(modifier = Modifier.fillMaxWidth().riskPreviewHalo(color = haloColor, pulsing = haloPulsing, enabled = halosEnabled).background(Panel, RoundedCornerShape(20.dp)).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("ALERTAS DE SEGURIDAD")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GlowingRiskValue(source?.value?.size?.toString() ?: "—", color = alertColor, fontSize = 48.sp,
                    lineHeight = 52.sp, enabled = halosEnabled)
                source?.value?.let { alerts ->
                    val critical = alerts.count { it.severity == "CRÍTICO" }
                    val high = alerts.count { it.severity == "ALTO" }
                    val criticalLabel = tr("$critical críticas", "$critical critical")
                    val highLabel = tr("$high altas", "$high high")
                    Text(AnnotatedString.Builder().apply {
                        pushStyle(SpanStyle(color = if (noAlerts) Green else Orange)); append(criticalLabel); pop()
                        pushStyle(SpanStyle(color = Muted)); append(" · "); pop()
                        pushStyle(SpanStyle(color = if (noAlerts) Green else Red)); append(highLabel); pop()
                    }.toAnnotatedString(), fontSize = 12.sp)
                }
            }
            GlobalRiskIndicator(score = previewScore, preview = true, haloColor = haloColor, haloPulsing = haloPulsing, halosEnabled = halosEnabled, valueColor = haloColor)
        }
        UiText("Índice global de riesgo: no disponible en la API consultada.", color = Muted, fontSize = 11.sp)
    }
}
