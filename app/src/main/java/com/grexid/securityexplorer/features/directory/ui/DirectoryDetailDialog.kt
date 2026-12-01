package com.grexid.securityexplorer.features.directory.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.grexid.securityexplorer.features.graph.model.GraphQuery
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.core.model.flagText
import com.grexid.securityexplorer.features.directory.model.*
import com.grexid.securityexplorer.features.alerts.model.SecurityAlert
import com.grexid.securityexplorer.features.alerts.ui.AlertCard
import com.grexid.securityexplorer.features.solutions.ui.SolutionCard
import com.grexid.securityexplorer.features.solutions.model.SolutionKey
import java.time.ZoneId
import java.time.format.DateTimeFormatter
@Composable internal fun DirectoryDetailDialog(state:DirectoryDetailState,alerts:Fetch<List<SecurityAlert>>?,
    onClose:()->Unit,onRetry:()->Unit,onAlert:(String)->Unit,onSolution:(SolutionKey)->Unit,onGraph:(DirectoryKey)->Unit,groups:List<DirectoryRecord> = emptyList(),
    namesStale:Boolean=false,onIdentity:((DirectoryKey)->Unit)?=null,onPath:((GraphQuery)->Unit)?=null,halosEnabled:Boolean=true,onFinding:((com.grexid.securityexplorer.features.compliance.model.FindingKey)->Unit)?=null){
    val key=state.key?:return
    val listState=rememberLazyListState()
    LaunchedEffect(key){listState.scrollToItem(0)}
    Dialog(onDismissRequest=onClose,properties=DialogProperties(usePlatformDefaultWidth=false)){
        Surface(color=Background,modifier=Modifier.fillMaxSize().systemBarsPadding().testTag("directory-detail")){
            Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                    TextButton(onClick=onClose,modifier=Modifier.testTag("directory-close")){Text(tr("Volver","Back"))}
                    OutlinedButton(onClick=onRetry,enabled=!state.loading){Text(tr("Actualizar","Refresh"))}
                }
                if(state.loading)CircularProgressIndicator(color=Accent)
                LazyColumn(Modifier.weight(1f).testTag("directory-detail-content"),state=listState,verticalArrangement=Arrangement.spacedBy(14.dp)){
                    state.result?.error?.let{item{UiText(it,color=Orange)}}
                    if(state.result?.stale==true)item{Text(tr("COPIA GUARDADA · Los datos podrían estar desactualizados.","SAVED COPY · Data may be outdated."),color=Orange)}
                    state.result?.fetchedAt?.let{at->item{Text(tr("Detalle consultado: ","Detail fetched: ")+DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ZoneId.systemDefault()).format(at),color=Muted)}}
                    state.result?.value?.let{d->
                        val v=d.record
                        item{DirectoryIdentityHeader(v,key.group)}
                        item{DirectoryBasicInformation(d)}
                        if(d.findingEvidence.isNotEmpty())item{DirectoryFindingEvidence(d,onFinding)}
                        if(d.storageWarning)item{Text(tr("No se pudo guardar este detalle para uso offline.","Could not save this detail for offline use."),color=Orange)}
                        item{DirectorySecurityCard(d,halosEnabled)}
                        item{DirectoryEscalationCard(d,state.routes,state.routesLoading,onPath)}
                        item{DirectoryVerifiedMetrics(d,state.routes)}
                        item{DirectoryObservedPermissions(d,state.routes,state.routesLoading,onIdentity)}
                        if(key.group)item{InfoPanel(tr("GRUPO Y MIEMBROS","GROUP AND MEMBERS"),"Tier 0: ${tr(flagText(v.tierZero))}\n${tr("Miembros: ","Members: ")}${v.members.ifBlank{tr("No disponible","Unavailable")}}")}
                        if(d.tags.isNotEmpty())item{InfoPanel(tr("Etiquetas técnicas","Technical tags"),d.tags.joinToString(" · "))}
                        item{SectionTitle(tr("EXPOSICIÓN Y RUTAS DE ATAQUE","EXPOSURE AND ATTACK PATHS"))}
                        val e=d.exposure
                        if(e==null)item{Text(tr("GrexID no ha enviado este análisis. No equivale a ausencia de riesgo.","GrexID has not provided this analysis. This does not mean there is no risk."),color=Muted)}
                        else{
                            item{ExposureHeader(tr("Relaciones de escalación de privilegios","Privilege escalation relationships"),e.escalation,e.escalationTotal,e.escalationTruncated)}
                            items(e.escalation.orEmpty()){id->
                                val solution=resolveExposureSolution(id,key.copy(ingestionId=v.ingestionId),d.relatedSolutions)
                                ExposureReference(solution?.name,id,solution!=null,false)
                                solution?.detailKey()?.let{solutionKey->OutlinedButton(onClick={onSolution(solutionKey)}){Text(tr("Ver solución","View solution"))}}
                            }
                            item{ExposureHeader(tr("Grupos en rutas a administrador del dominio","Groups in paths to Domain Admin"),e.viaGroups,e.viaGroupsTotal,e.viaGroupsTruncated)
                                Text(tr("Estos grupos forman parte de rutas de ataque; no implican pertenencia directa.","These groups are part of attack paths; they do not imply direct membership."),color=Muted)}
                            items(e.viaGroups.orEmpty()){id->
                                val group=resolveExposureGroup(id,key.copy(ingestionId=v.ingestionId),groups)
                                ExposureReference(group?.name,id,group!=null,namesStale)
                                if(group!=null){
                                    val target=DirectoryKey(true,group.id,group.companyId,group.ingestionId)
                                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                        if(onIdentity!=null)OutlinedButton(onClick={onIdentity(target)},modifier=Modifier.testTag("exposure-open-${group.id}")){Text(tr("Ver grupo","View group"))}
                                        if(onPath!=null && v.id!=group.id)OutlinedButton(onClick={onPath(GraphQuery(target.companyId,v.id,group.id,ingestionId=target.ingestionId))},modifier=Modifier.testTag("exposure-path-${group.id}")){Text(tr("Ver ruta","View path"))}
                                    }
                                }
                            }
                        }
                        item{Text(tr("La API proporciona recuentos y exposición; no ofrece aquí la lista completa de miembros o pertenencias directas.","The API provides counts and exposure; it does not offer a full list of members or direct memberships here."),color=Muted)}
                        item{Button(onClick={onGraph(key.copy(ingestionId=v.ingestionId))},enabled=v.ingestionId.isNotBlank(),modifier=Modifier.testTag("directory-open-graph")){Text(tr("Explorar rutas desde esta identidad","Explore paths from this identity"))}
                            Text(tr("Selecciona el destino en el grafo para consultar una ruta. Se conserva la empresa y el análisis.","Select a target in the graph to query a path. Company and snapshot are preserved."),color=Muted)}
                        item{SectionTitle(tr("ALERTAS RELACIONADAS","RELATED ALERTS"))
                            Text(tr("Coincidencias exactas en las alertas cargadas; no es un historial completo.","Exact matches in loaded alerts; this is not a complete history."),color=Muted)
                            alerts?.fetchedAt?.let{Text(tr("Alertas consultadas: ","Alerts fetched: ")+DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ZoneId.systemDefault()).format(it),color=Muted)}
                            if(alerts?.stale==true || alerts?.error!=null)Text(tr("Las alertas podrían estar desactualizadas o incompletas.","Alerts may be outdated or incomplete."),color=Orange)}
                        val matches=relatedAlerts(key,alerts?.value.orEmpty())
                        if(matches.isEmpty())item{Text(tr("No hay coincidencias en las alertas disponibles.","No matches in the available alerts."),color=Muted)}
                        items(matches){AlertCard(it,onAlert)}
                        item{SectionTitle(tr("SOLUCIONES CONSULTADAS RELACIONADAS","RELATED CONSULTED SOLUTIONS"))
                            Text(tr("Solo se incluyen detalles consultados que confirman esta identidad como origen o destino, dentro de la misma empresa y análisis. La API no ofrece un listado completo por identidad.","Only consulted details confirming this identity as source or target in the same company and snapshot are included. The API offers no complete per-identity list."),color=Muted)}
                        if(d.relatedSolutions.isEmpty())item{Text(tr("No hay coincidencias entre los detalles consultados.","No matches among consulted details."),color=Muted)}
                        items(d.relatedSolutions){SolutionCard(it,onSolution)}
                        item{Text(tr("Análisis: ","Snapshot: ")+v.ingestionId.ifBlank{tr("No disponible","Unavailable")},color=Muted)}
                    }
                }
            }
        }
    }
}
@Composable private fun ExposureHeader(title:String,rows:List<String>?,total:Int?,truncated:Boolean){
    InfoPanel(title,if(rows==null)tr("No evaluado","Not assessed") else
        tr("Total: ","Total: ")+(total?.toString()?:tr("No disponible","Unavailable"))+"\n"+
        if(rows.isEmpty())tr("Ningún elemento en la lista recibida.","No entries in the returned list.") else tr("Elementos recibidos: ","Returned entries: ")+rows.size)
    if(rows!=null && truncated)Text(tr("LISTA LIMITADA · No se han recibido todos los elementos.","LIMITED LIST · Not all entries were returned."),color=Orange)
}

@Composable private fun ExposureReference(name:String?,id:String,resolved:Boolean,stale:Boolean){
    InfoPanel(name?:tr("Referencia del análisis","Analysis reference"),
        "ID: $id"+if(!resolved)"\n"+tr("Nombre no disponible en los datos de este análisis.","Name unavailable in the data for this analysis.")
        else if(stale)"\n"+tr("Nombre obtenido de la copia guardada del directorio.","Name obtained from the saved directory copy.") else "")
}
