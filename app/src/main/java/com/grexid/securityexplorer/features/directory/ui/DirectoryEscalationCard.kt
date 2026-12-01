package com.grexid.securityexplorer.features.directory.ui
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.features.directory.model.*
import com.grexid.securityexplorer.features.graph.model.GraphQuery

@Composable internal fun DirectoryEscalationCard(detail:DirectoryDetail,routes:DirectoryRoutes?,loading:Boolean,onPath:((GraphQuery)->Unit)?) {
    Column(Modifier.fillMaxWidth().testTag("directory-escalation-card").background(Panel,RoundedCornerShape(14.dp))
        .border(1.dp,Muted.copy(alpha=.2f),RoundedCornerShape(14.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        SectionTitle(tr("RUTAS DE ESCALACIÓN","ESCALATION PATHS"))
        if(loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        RouteSection(tr("Administrador del dominio (DA)","Domain Admin (DA)"),routes?.da,loading,
            tr("Ver ruta DA","View DA path"),Green,"directory-da-path",onPath)
        HorizontalDivider(color=Muted.copy(alpha=.15f))
        RouteSection(tr("Tier 0: dominio de esta identidad","Tier 0: identity's domain"),routes?.tierZero,loading,
            tr("Ver ruta Tier 0","View Tier 0 path"),Color(0xFF38BDF8),"directory-tier0-path",onPath)
        Text(tr("Consultas al grupo Domain Admins y al dominio AD de esta identidad, dentro de la misma empresa y análisis. Otros destinos Tier 0 pueden tener rutas distintas.","Queries to this identity's Domain Admins group and AD domain, within the same company and snapshot. Other Tier 0 targets may have different paths."),color=Muted,fontSize=11.sp)
    }
}
@Composable private fun RouteSection(title:String,route:DirectoryRoute?,loading:Boolean,button:String,tone:Color,tag:String,onPath:((GraphQuery)->Unit)?) {
    val graph=route?.result?.value
    val valid=graph?.answered==true && graph.hasPath
    Text(title,color=MainText,style=MaterialTheme.typography.titleSmall)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
        Text(tr("Ruta encontrada","Path found"),color=Muted,fontSize=12.sp)
        Text(when {loading->tr("Consultando…","Checking…");graph?.hasPath==true->tr("Sí","Yes");graph?.answered==true && !graph.bounded && !graph.truncated->tr("No en esta consulta","Not in this query");else->tr("No confirmado","Not confirmed")},color=if(valid) tone else Muted,fontSize=12.sp)
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
        Text(tr("Camino más corto","Shortest path"),color=Muted,fontSize=12.sp)
        Text(if(valid && graph?.minPathLength!=null) tr("${graph.minPathLength} saltos","${graph.minPathLength} hops") else "—",color=MainText,fontSize=12.sp,modifier=Modifier.testTag("$tag-hops"))
    }
    route?.unavailable?.let{Text(tr(it),color=Muted,fontSize=11.sp)}
    route?.result?.error?.let{Text(tr(it),color=Orange,fontSize=11.sp)}
    if(route?.result?.stale==true) Text(tr("Ruta guardada; puede estar desactualizada.","Saved path; it may be outdated."),color=Orange,fontSize=11.sp)
    if(graph?.bounded==true || graph?.truncated==true) Text(tr("Resultado limitado por la consulta.","Result bounded by query limits."),color=Orange,fontSize=11.sp)
    OutlinedButton(onClick={route?.query?.let{onPath?.invoke(it)}},enabled=valid && !loading && onPath!=null,
        modifier=Modifier.fillMaxWidth().testTag(tag),colors=ButtonDefaults.outlinedButtonColors(contentColor=tone)) {Text(button)}
}
