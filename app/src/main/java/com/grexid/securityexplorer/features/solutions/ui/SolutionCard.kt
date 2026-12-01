package com.grexid.securityexplorer.features.solutions.ui
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.core.model.flagText
import com.grexid.securityexplorer.features.solutions.model.*
@Composable internal fun SolutionCard(record:SolutionRecord,onOpen:(SolutionKey)->Unit={}) {
    Card(colors=CardDefaults.cardColors(containerColor=Panel),modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            record.rank?.let{Text(tr("Prioridad del servidor #","Server rank #")+it,color=Accent)}
            Text(record.name,color=MainText,style=MaterialTheme.typography.titleMedium)
            Text(record.company,color=Muted)
            Text(tr("Prioridad: ","Priority: ")+tr(record.priority)+tr(" · Impacto: "," · Impact: ")+tr(record.impact),color=MainText)
            Text(tr("Usuarios cuya única ruta se interrumpe: ","Users whose only path is interrupted: ")+tr(record.blocked),color=Muted)
            Text(tr("Usuarios en ruta: ","Users in path: ")+tr(record.inPath),color=Muted)
            Text(tr("Afecta Tier 0: ","Affects Tier 0: ")+tr(flagText(record.tierZero)),color=Muted)
            Text(recommendationText(record.recommendation,LocalLanguage.current),color=MainText)
            val key=record.detailKey()
            Button(onClick={key?.let(onOpen)},enabled=key!=null,modifier=Modifier.testTag("solution-open-${record.objectId}")){
                Text(tr("Ver solución","View solution"))
            }
            if(key==null)Text(tr("Actualiza los datos para obtener el identificador del detalle.","Refresh data to obtain the detail identifier."),color=Muted)
        }
    }
}
