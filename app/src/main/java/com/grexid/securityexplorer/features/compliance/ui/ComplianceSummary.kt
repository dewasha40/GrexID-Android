package com.grexid.securityexplorer.features.compliance.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.features.compliance.model.*
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable internal fun ComplianceSummary(source:Fetch<List<ComplianceFinding>>?,loading:Boolean,onOpen:((FindingKey)->Unit)?=null) {
    var details by remember{mutableStateOf(false)}
    val rows=source?.value
    Card(Modifier.fillMaxWidth().testTag("compliance-summary"),shape=RoundedCornerShape(18.dp),colors=CardDefaults.cardColors(containerColor=Panel)) {
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            SectionTitle(tr("RESUMEN DE CUMPLIMIENTO · AD","COMPLIANCE SUMMARY · AD"))
            when {
                rows==null && loading->Text(tr("Consultando controles…","Checking controls…"),color=Muted)
                rows==null->Text(tr("Sin datos de cumplimiento disponibles.","Compliance data unavailable."),color=Muted)
                rows.isEmpty()->Text(tr("No se han recibido controles de Active Directory.","No Active Directory checks were returned."),color=Muted)
                else->{
                    val c=complianceCounts(rows)
                    Text(tr("${c.passed} de ${c.total} controles superados","${c.passed} of ${c.total} checks passed"),color=MainText,style=MaterialTheme.typography.titleMedium,modifier=Modifier.testTag("compliance-passed-count"))
                    LinearProgressIndicator(progress={c.passed.toFloat()/c.total},modifier=Modifier.fillMaxWidth().height(8.dp),color=Green,trackColor=Muted.copy(alpha=.15f))
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        Text(tr("Superados: ${c.passed}","Passed: ${c.passed}"),color=Green,fontSize=12.sp)
                        Text(tr("Fallidos: ${c.failed}","Failed: ${c.failed}"),color=if(c.failed==0) Green else Red,fontSize=12.sp)
                    }
                    Text(tr("Fallos críticos: ${c.critical} · Altos: ${c.high}","Critical failures: ${c.critical} · High: ${c.high}"),color=if(c.critical+c.high==0) Green else Orange,fontSize=12.sp)
                    if(c.warnings>0 || c.information>0 || c.other>0) Text(tr("Advertencias: ${c.warnings} · Informativos: ${c.information} · Otros: ${c.other}","Warnings: ${c.warnings} · Information: ${c.information} · Other: ${c.other}"),color=Muted,fontSize=11.sp)
                    if(c.overridden>0) Text(tr("${c.overridden} controles con excepción registrada; se conserva el resultado del análisis.","${c.overridden} checks with a recorded override; assessment status is preserved."),color=Muted,fontSize=11.sp)
                    Text(tr("La barra representa controles superados; no es la puntuación ponderada de cumplimiento de la web.","The bar represents passed checks, not the website's weighted compliance score."),color=Muted,fontSize=11.sp)
                }
            }
            ComplianceDataStatus(source)
            Text(tr("Solo Active Directory. Empresas accesibles con esta clave y último análisis completado de cada una. No se suman objetos afectados entre controles.","Active Directory only. Companies accessible with this key and their latest completed assessment. Affected objects across checks are not added together."),color=Muted,fontSize=11.sp)
            OutlinedButton(onClick={details=true},enabled=!rows.isNullOrEmpty(),modifier=Modifier.fillMaxWidth().testTag("compliance-view-checks")){Text(tr("Ver controles de cumplimiento","View compliance checks"))}
        }
    }
    if(details && rows!=null) ComplianceChecksDialog(rows,source,{details=false}){key->details=false;onOpen?.invoke(key)}
}
@Composable private fun ComplianceDataStatus(source:Fetch<List<ComplianceFinding>>?) {
    source?.fetchedAt?.let{at->Text(tr("Controles consultados: ","Checks fetched: ")+DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ZoneId.systemDefault()).format(at),color=Muted,fontSize=11.sp)}
    if(source?.stale==true) Text(tr("COPIA GUARDADA · Los controles podrían estar desactualizados.","SAVED COPY · Checks may be outdated."),color=Orange,fontSize=11.sp)
    source?.error?.let{Text(tr(it),color=Orange,fontSize=11.sp)}
}
@Composable private fun ComplianceChecksDialog(rows:List<ComplianceFinding>,source:Fetch<List<ComplianceFinding>>,close:()->Unit,onOpen:(FindingKey)->Unit) {
    var failedOnly by remember{mutableStateOf(false)}
    val filtered=if(failedOnly)rows.filter{it.status=="fail"} else rows
    Dialog(onDismissRequest=close,properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Surface(color=Background,modifier=Modifier.fillMaxSize().systemBarsPadding().testTag("compliance-checks-dialog")) {
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                TextButton(onClick=close){Text(tr("Volver","Back"))}
                SectionTitle(tr("CONTROLES DE CUMPLIMIENTO · AD","COMPLIANCE CHECKS · AD"))
                ComplianceDataStatus(source)
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    FilterChip(!failedOnly,{failedOnly=false},label={Text(tr("Todos","All"))})
                    FilterChip(failedOnly,{failedOnly=true},label={Text(tr("Fallidos","Failed"))},modifier=Modifier.testTag("compliance-filter-failed"))
                }
                Text(tr("${filtered.size} controles","${filtered.size} checks"),color=Muted)
                LazyColumn(Modifier.weight(1f).testTag("compliance-checks-list"),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    items(filtered){r->Card(colors=CardDefaults.cardColors(containerColor=Panel)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                            Text(complianceTitle(r.name,LocalLanguage.current),color=MainText,style=MaterialTheme.typography.titleSmall)
                            Text(when(r.status){"pass"->tr("Superado","Passed");"fail"->tr("Fallido","Failed");"warning"->tr("Advertencia","Warning");"info"->tr("Informativo","Information");else->tr("Sin clasificar","Unclassified")},color=if(r.status=="pass") Green else if(r.status=="fail") Red else Orange)
                            Text(tr("Gravedad: ","Severity: ")+tr(com.grexid.securityexplorer.core.model.severity(r.severity)),color=Muted,fontSize=12.sp)
                            if(r.companyName.isNotBlank()) Text(r.companyName,color=Muted,fontSize=11.sp)
                            val percent=String.format(Locale.ROOT,"%.1f",r.percentage)
                            Text(tr("${r.affected} objetos afectados de ${r.checked} comprobados · $percent %","${r.affected} affected objects of ${r.checked} checked · $percent %"),color=MainText,fontSize=12.sp)
                            if(r.overrideType!=null) Text(tr("Excepción registrada: ","Recorded override: ")+when(r.overrideType){"accepted_risk"->tr("Riesgo aceptado","Accepted risk");"not_applicable"->tr("No aplicable","Not applicable");else->r.overrideType},color=Orange,fontSize=11.sp)
                            Text(tr("Código del control: ","Check code: ")+r.checkId,color=Muted,fontSize=10.sp)
                            val key=r.detailKey()
                            OutlinedButton(onClick={key?.let(onOpen)},enabled=key!=null,modifier=Modifier.testTag("finding-open-detail-${r.id}")){Text(tr("Ver detalle y afectados","View detail and affected objects"))}
                        }
                    }}
                }
            }
        }
    }
}
