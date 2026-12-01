package com.grexid.securityexplorer.features.overview.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.features.solutions.model.*

@Composable internal fun TopSolutionsSummary(source:Fetch<SolutionsData>?,loading:Boolean,onOpen:((SolutionKey)->Unit)?,onAll:(()->Unit)?) {
    Card(Modifier.fillMaxWidth().testTag("top-solutions-summary"),shape=RoundedCornerShape(18.dp),colors=CardDefaults.cardColors(containerColor=Panel)) {
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            SectionTitle(tr("TOP 3 DE SOLUCIONES","TOP 3 SOLUTIONS"))
            Text(tr("Primeras soluciones en el orden de prioridad de GrexID.","First solutions in GrexID priority order."),color=Muted,fontSize=11.sp)
            val rows=source?.value?.records
            when {
                rows==null && loading->Text(tr("Cargando soluciones…","Loading solutions…"),color=Muted)
                rows==null->Text(tr("No hay datos de soluciones disponibles.","Solution data unavailable."),color=Muted)
                rows.isEmpty()->Text(tr("No hay soluciones en la respuesta recibida.","No solutions in the received response."),color=Muted)
                else->rows.take(3).forEachIndexed{index,row->
                    if(index>0) HorizontalDivider(color=Muted.copy(alpha=.15f))
                    val tone=when(row.priority){"CRÍTICO","CRITICAL","ALTO","HIGH"->Red;"MEDIO","MEDIUM"->Orange;else->Muted}
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        Text(row.rank?.let{tr("Prioridad #$it","Priority #$it")}?:tr("Posición #${index+1}","Position #${index+1}"),color=Accent,fontSize=11.sp)
                        Text(tr(row.priority),color=tone,fontSize=11.sp)
                    }
                    Text(row.name,color=MainText,style=MaterialTheme.typography.titleSmall,maxLines=2,overflow=TextOverflow.Ellipsis)
                    if(row.company.isNotBlank()) Text(row.company,color=Muted,fontSize=11.sp)
                    Text(tr("Impacto: ","Impact: ")+row.impact+tr(" · Identidades sin ruta alternativa: "," · Identities without an alternative path: ")+row.blocked,color=Muted,fontSize=11.sp)
                    val key=row.detailKey()
                    OutlinedButton(onClick={key?.let{onOpen?.invoke(it)}},enabled=key!=null && onOpen!=null,modifier=Modifier.testTag("top-solution-${index+1}")) {Text(tr("Ver solución","View solution"))}
                }
            }
            if(source?.stale==true) Text(tr("COPIA GUARDADA · Las prioridades podrían estar desactualizadas.","SAVED COPY · Priorities may be outdated."),color=Orange,fontSize=11.sp)
            source?.error?.let{Text(tr(it),color=Orange,fontSize=11.sp)}
            Text(tr("Resumen de la lista recibida; no se suman los afectados de distintas soluciones.","Summary of the received list; affected identities across solutions are not added together."),color=Muted,fontSize=11.sp)
            Button(onClick={onAll?.invoke()},enabled=onAll!=null,modifier=Modifier.fillMaxWidth().testTag("top-solutions-view-all")) {Text(tr("Ver todas las soluciones","View all solutions"))}
        }
    }
}
