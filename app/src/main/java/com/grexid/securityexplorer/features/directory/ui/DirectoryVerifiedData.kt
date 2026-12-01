package com.grexid.securityexplorer.features.directory.ui
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.features.directory.model.*
import com.grexid.securityexplorer.features.graph.model.*
import com.grexid.securityexplorer.features.graph.ui.graphTypeLabel
import com.grexid.securityexplorer.features.graph.ui.graphRelationLabel

@Composable internal fun DirectoryBasicInformation(detail:DirectoryDetail) {
    val v=detail.record
    VerifiedCard(tr("INFORMACIÓN BÁSICA","BASIC INFORMATION"),"directory-basic-information") {
        VerifiedValue(tr("Nombre","Name"),v.name)
        VerifiedValue(tr("Identificador del objeto","Object identifier"),v.id)
        if(v.company.isNotBlank()) VerifiedValue(tr("Empresa","Company"),v.company)
        if(v.domain.isNotBlank()) VerifiedValue(tr("Dominio","Domain"),v.domain)
        VerifiedValue(tr("Tipo","Type"),if(detail.key.group)tr("Grupo","Group") else tr("Usuario","User"))
        if(v.detail.isNotBlank()) VerifiedValue(if(detail.key.group)tr("Descripción","Description") else tr("Correo","Email"),v.detail)
        if(detail.role.isNotBlank()) VerifiedValue(tr("Cargo","Job title"),detail.role)
    }
}
@Composable internal fun DirectoryVerifiedMetrics(detail:DirectoryDetail,routes:DirectoryRoutes?) {
    val e=detail.exposure
    VerifiedCard(tr("MÉTRICAS DEL ANÁLISIS","ANALYSIS METRICS"),"directory-verified-metrics") {
        VerifiedValue(tr("Riesgo individual (0–100)","Identity risk (0–100)"),directoryNumber(detail.record.risk,"en")?:tr("No disponible","Unavailable"))
        VerifiedValue(tr("Pertenencias","Memberships"),e?.memberships?.toString()?:tr("No evaluado","Not assessed"))
        VerifiedValue(tr("Referencias de escalación","Escalation references"),e?.escalationTotal?.toString()?:tr("No evaluado","Not assessed"))
        VerifiedValue(tr("Grupos en rutas DA","Groups in DA paths"),e?.viaGroupsTotal?.toString()?:tr("No evaluado","Not assessed"))
        VerifiedValue(tr("Objetos Tier 0 en las rutas del análisis","Tier 0 objects in the analysis paths"),e?.tierZeroInPath?.toString()?:tr("No evaluado","Not assessed"))
        routes?.da?.result?.value?.let{g->VerifiedValue(tr("Nodos en el grafo DA consultado","Nodes in the queried DA graph"),g.nodes.size.toString())}
        routes?.tierZero?.result?.value?.let{g->VerifiedValue(tr("Nodos en el grafo Tier 0 consultado","Nodes in the queried Tier 0 graph"),g.nodes.size.toString())}
        Text(tr("Recuentos de la API. Las referencias de escalación no son necesariamente rutas distintas. Los nodos corresponden solo a los grafos consultados.","API counts. Escalation references are not necessarily distinct paths. Node counts refer only to queried graphs."),color=Muted,fontSize=11.sp)
    }
}
@Composable internal fun DirectoryObservedPermissions(detail:DirectoryDetail,routes:DirectoryRoutes?,loading:Boolean,onIdentity:((DirectoryKey)->Unit)?) {
    val permissions=observedPermissions(detail,routes)
    VerifiedCard(tr("PERMISOS OBSERVADOS EN LAS RUTAS","PERMISSIONS OBSERVED IN PATHS"),"directory-observed-permissions") {
        Text(tr("LISTA PARCIAL · Solo entradas ACE que salen de esta identidad en los grafos consultados. No es el inventario completo de permisos.","PARTIAL LIST · Only ACEs leaving this identity in queried graphs. This is not the complete permission inventory."),color=Orange,fontSize=11.sp)
        if(loading) Text(tr("Consultando rutas…","Querying paths…"),color=Muted)
        else if(permissions.isEmpty()) Text(tr("No hay entradas ACE confirmadas en los grafos disponibles. No significa que esta identidad no tenga permisos.","No ACEs confirmed in available graphs. This does not mean the identity has no permissions."),color=Muted)
        permissions.forEachIndexed{index,p->
            if(index>0) HorizontalDivider(color=Muted.copy(alpha=.2f))
            Text(p.targetName,color=Accent,style=MaterialTheme.typography.titleSmall)
            Text("ID: ${p.targetId}",color=Muted,fontSize=11.sp)
            VerifiedValue(tr("Tipo de destino","Target type"),graphTypeLabel(p.targetType,LocalLanguage.current))
            VerifiedValue(tr("Permiso","Permission"),graphRelationLabel(p.relation,LocalLanguage.current)+" (${p.relation})")
            VerifiedValue(tr("Heredado","Inherited"),when(p.inherited){true->tr("Sí","Yes");false->tr("No","No");null->tr("No informado","Not provided")})
            val origins=listOfNotNull(if(p.seenInDa)"DA" else null,if(p.seenInTierZero)"Tier 0" else null).joinToString(" / ")
            Text(tr("Observado en: ","Observed in: ")+origins,color=Muted,fontSize=11.sp)
            if(p.stale) Text(tr("Permiso observado en una ruta guardada; puede estar desactualizado.","Permission observed in a saved path; it may be outdated."),color=Orange,fontSize=11.sp)
            if(p.bounded) Text(tr("El grafo tiene límites de consulta.","The graph has query limits."),color=Orange,fontSize=11.sp)
            if(onIdentity!=null && p.targetType.lowercase() in listOf("user","group")) OutlinedButton(onClick={onIdentity(DirectoryKey(p.targetType.equals("group",true),p.targetId,detail.record.companyId,detail.record.ingestionId))}){Text(tr("Ver ficha del destino","View target profile"))}
        }
    }
}
@Composable private fun VerifiedCard(title:String,tag:String,content:@Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxWidth().testTag(tag).background(Panel,RoundedCornerShape(14.dp))
        .border(1.dp,Muted.copy(alpha=.2f),RoundedCornerShape(14.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        SectionTitle(title);content()
    }
}
@Composable private fun VerifiedValue(label:String,value:String) {
    Column(Modifier.fillMaxWidth().background(Muted.copy(alpha=.04f),RoundedCornerShape(6.dp)).padding(10.dp),verticalArrangement=Arrangement.spacedBy(3.dp)) {
        Text(label,color=Muted,fontSize=11.sp)
        Text(value,color=MainText,fontSize=14.sp)
    }
}
