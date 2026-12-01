package com.grexid.securityexplorer.features.solutions.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.features.solutions.model.*
import com.grexid.securityexplorer.features.graph.model.GraphQuery
import com.grexid.securityexplorer.features.graph.ui.graphTypeLabel
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable internal fun SolutionDetailDialog(state:SolutionDetailState,onClose:()->Unit,onRetry:()->Unit,
    onGraph:(GraphQuery)->Unit) {
    if(state.key==null)return
    var blockedLimit by remember(state.key){mutableIntStateOf(25)}
    var pathLimit by remember(state.key){mutableIntStateOf(25)}
    Dialog(onDismissRequest=onClose,properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Surface(color=Background,modifier=Modifier.fillMaxSize().systemBarsPadding().testTag("solution-detail")) {
            Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                    TextButton(onClick=onClose,modifier=Modifier.testTag("solution-close")){Text(tr("Volver","Back"))}
                    OutlinedButton(onClick=onRetry,enabled=!state.loading,modifier=Modifier.testTag("solution-retry")){Text(tr("Actualizar","Refresh"))}
                }
                if(state.loading)CircularProgressIndicator(modifier=Modifier.testTag("solution-loading"),color=Accent)
                LazyColumn(Modifier.weight(1f).testTag("solution-detail-content"),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                    state.result?.error?.let { message -> item { Text(tr(message),color=Orange) } }
                    if(state.result?.stale==true)item { Text(tr("COPIA GUARDADA · Los datos podrían estar desactualizados.","SAVED COPY · Data may be outdated."),color=Orange) }
                    state.result?.fetchedAt?.let { at -> item { Text(tr("Detalle consultado: ","Detail fetched: ")+
                        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ZoneId.systemDefault()).format(at),color=Muted) } }
                    state.result?.value?.let { detail ->
                        item { Text(detail.record.name,color=MainText,style=MaterialTheme.typography.titleLarge)
                            Text(detail.record.company,color=Muted)
                            Text(tr("Prioridad: ","Priority: ")+tr(detail.record.priority),color=when(detail.record.priority){
                                "CRÍTICO","ALTO"->Red;"MEDIO"->Orange;else->MainText}) }
                        if(detail.storageWarning)item { Text(tr("No se pudo guardar este detalle para uso offline.","Could not save this detail for offline use."),color=Orange) }
                        item { InfoPanel(tr("RELACIÓN ANALIZADA","ANALYZED RELATIONSHIP"),
                            "${detail.source?.name?.ifBlank{detail.source.id} ?: tr("Origen no disponible","Source unavailable")} → ${detail.relationship.ifBlank{tr("Relación no disponible","Relationship unavailable")}} → ${detail.target?.name?.ifBlank{detail.target.id} ?: tr("Destino no disponible","Target unavailable")}") }
                        item {
                            val query=detail.graphQuery()
                            Button(onClick={query?.let(onGraph)},enabled=query!=null,modifier=Modifier.testTag("solution-open-graph")){
                                Text(tr("Ver rutas entre estos objetos","View paths between these objects"))
                            }
                            Text(tr("Consulta independiente de rutas; no es el grafo completo del impacto de la solución.",
                                "Separate path query; this is not the complete solution impact graph."),color=Muted)
                        }
                        item {
                            val assessed=detail.operationalAssessed==true
                            val verdict=if(!assessed)tr("Impacto operativo no evaluado","Operational impact not assessed") else when(detail.account?.verdict){
                                "safe"->tr("Evaluación de GrexID: aplicable","GrexID assessment: safe")
                                "care"->tr("Aplicar con precaución","Apply with care")
                                "review"->tr("Requiere revisión","Requires review")
                                else->tr("Evaluación no disponible","Assessment unavailable")
                            }
                            InfoPanel(tr("EVALUACIÓN DE GREXID","GREXID ASSESSMENT"),verdict)
                            Text(tr("Esta pantalla solo informa. No aplica cambios en el directorio.","This screen is read-only. It does not change the directory."),color=Muted)
                        }
                        item { InfoPanel(tr("RECOMENDACIÓN","RECOMMENDATION"),recommendationText(detail.record.recommendation,LocalLanguage.current)) }
                        val account=detail.account
                        if(account!=null){
                            val sections=listOf("Qué cambia" to "What changes" to account.whatChanges,
                                "Beneficio de seguridad" to "Security benefit" to account.securityBenefit,
                                "Coste operativo" to "Operational cost" to account.operationalCost,
                                "Derechos que se pierden" to "Lost rights" to account.lostRights,
                                "Evidencia de uso" to "Usage evidence" to account.usageEvidence,
                                "Objetos no afectados" to "Unaffected objects" to account.unaffected,
                                "Conclusión de GrexID" to "GrexID judgement" to account.judgement)
                            sections.filter{it.second.isNotBlank()}.forEach { section -> item {
                                RemediationSection(tr(section.first.first,section.first.second),section.second,
                                    if(section.first.first=="Derechos que se pierden")lostRightsText(section.second,LocalLanguage.current)
                                    else remediationText(section.second,LocalLanguage.current))
                            } }
                            account.caveats.forEach { caveat -> item { RemediationSection(tr("Advertencia de GrexID","GrexID caveat"),caveat,remediationText(caveat,LocalLanguage.current)) } }
                        }
                        item { SectionTitle(tr("OBJETOS AFECTADOS","AFFECTED OBJECTS"))
                            Text(tr("Identidades cuya única ruta DA se interrumpe: ","Identities whose only DA path is interrupted: ")+(detail.blockedTotal?.toString()?:tr("No disponible","Unavailable")),color=MainText)
                            Text(tr("Identidades en rutas de ataque: ","Identities in attack paths: ")+(detail.inPathTotal?.toString()?:tr("No disponible","Unavailable")),color=MainText)
                            Text(tr("Una identidad es una cuenta de usuario, grupo u otro objeto del directorio. Estos recuentos pueden incluir las mismas identidades; no deben sumarse.","An identity is a user account, group or other directory object. These counts may include the same identities; do not add them together."),color=Muted)
                            if(detail.truncated)Text(tr("LISTA LIMITADA · GrexID no ha enviado todos los objetos afectados.","LIMITED LIST · GrexID has not returned every affected object."),color=Orange,modifier=Modifier.testTag("solution-truncated"))
                        }
                        item { Text(tr("Sin otra ruta a administrador del dominio","No other path to Domain Admin"),color=MainText)
                            Text(affectedListCaption(detail.blocked,LocalLanguage.current),color=Muted) }
                        items(detail.blocked.take(blockedLimit)){ AffectedRow(it,detail.operationalAssessed==true) }
                        if(detail.blocked.size>blockedLimit)item { OutlinedButton(onClick={blockedLimit+=25}){Text(tr("Mostrar más","Show more"))} }
                        item { Text(tr("Otros objetos en rutas","Other objects in paths"),color=MainText)
                            Text(affectedListCaption(detail.inPath,LocalLanguage.current),color=Muted) }
                        items(detail.inPath.take(pathLimit)){ AffectedRow(it,detail.operationalAssessed==true) }
                        if(detail.inPath.size>pathLimit)item { OutlinedButton(onClick={pathLimit+=25}){Text(tr("Mostrar más","Show more"))} }
                        if(detail.blocked.isEmpty() && detail.inPath.isEmpty())item { Text(tr("No se han recibido objetos en las listas de este detalle.","No objects were returned in this detail's lists."),color=Muted) }
                        item { Text(tr("Análisis: ","Snapshot: ")+detail.record.ingestionId.ifBlank{tr("No disponible","Unavailable")},color=Muted) }
                    }
                }
            }
        }
    }
}
@Composable private fun AffectedRow(row:AffectedIdentity,assessed:Boolean){
    val label=if(!assessed)tr("No evaluado","Not assessed") else when(row.outcome){
        "loses"->tr("Pierde acceso","Loses access")
        "retains_via_alternative"->tr("Conserva acceso por otra vía","Retains access via an alternative")
        "out_of_scope"->tr("Fuera del alcance operativo","Outside operational scope")
        else->tr("No evaluado","Not assessed")
    }
    InfoPanel(row.name.ifBlank{row.id},listOf(graphTypeLabel(row.type,LocalLanguage.current),row.id,label).filter{it.isNotBlank()}.joinToString("\n"))
}

@Composable private fun RemediationSection(title:String,original:String,translated:String?){
    var showOriginal by remember(original){mutableStateOf(false)}
    Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
        InfoPanel(title,translated?:tr("Este mensaje de GrexID todavía no tiene traducción. Puedes consultar el texto original.",
            "This GrexID message has no translation yet. You can read the original text."))
        if(LocalLanguage.current=="es"){
            TextButton(onClick={showOriginal=!showOriginal}){Text(if(showOriginal)"Ocultar original" else "Ver texto original (inglés)")}
            if(showOriginal)Text(original,color=Muted)
        }
    }
}
