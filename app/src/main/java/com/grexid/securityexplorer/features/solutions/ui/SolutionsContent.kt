package com.grexid.securityexplorer.features.solutions.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.features.solutions.model.*

internal fun LazyListScope.solutionsContent(source:Fetch<SolutionsData>?,loading:Boolean,
    onOpen:(SolutionKey)->Unit={},filter:String="all",onFilter:(String)->Unit={}) {
    item { SectionTitle("SOLUCIONES DE REMEDIACIÓN") }
    item {
        when {
            loading -> UiText("Cargando soluciones…",color=Muted)
            source?.error!=null -> StatusMessage(source.error)
        }
        source?.value?.let { value ->
            UiText("${value.records.size} soluciones recibidas"+(value.total?.let{" · $it objetos de alto impacto"}?:""),color=Muted,fontSize=12.sp)
            UiText("La API devuelve hasta 100 soluciones por consulta.",color=Muted,fontSize=11.sp)
            if(source.stale)Text(tr("COPIA GUARDADA · Los datos podrían estar desactualizados.","SAVED COPY · Data may be outdated."),color=Orange)
            if(value.records.isEmpty())UiText("No hay soluciones accesibles.",color=MainText)
        }
        Text(tr("Orden de GrexID. Consulta el detalle antes de decidir una corrección.","GrexID order. Review the detail before deciding on a fix."),color=Muted)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            FilterChip(filter=="all",{onFilter("all")},label={Text(tr("Todas","All"))},modifier=Modifier.testTag("solutions-filter-all"))
            FilterChip(filter=="critical",{onFilter("critical")},label={Text(tr("Críticas","Critical"))},modifier=Modifier.testTag("solutions-filter-critical"))
            FilterChip(filter=="tier0",{onFilter("tier0")},label={Text("Tier 0")},modifier=Modifier.testTag("solutions-filter-tier0"))
        }
    }
    val records=source?.value?.records.orEmpty().filter{when(filter){"critical"->it.priority in listOf("CRÍTICO","CRITICAL");"tier0"->it.tierZero==true;else->true}}
    if(records.isEmpty() && !source?.value?.records.isNullOrEmpty())item { Text(tr("No hay soluciones con este filtro en la lista recibida.","No solutions match this filter in the received list."),color=Muted) }
    items(records) { SolutionCard(it,onOpen) }
}
