package com.grexid.securityexplorer.features.graph.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.features.graph.model.AttackGraph

@Composable internal fun GraphStatistics(graph:AttackGraph) {
    val palette=LocalGrexPalette.current
    Column(Modifier.fillMaxWidth().testTag("graph-statistics"),verticalArrangement=Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(tr("RELACIONES DIRECTAS","DIRECT RELATIONSHIPS"),color=palette.muted,fontSize=10.sp)
                Text(graph.fanOutCount?.toString() ?: "—",color=palette.green,fontSize=14.sp)
            }
            Column(Modifier.weight(1f)) {
                Text(tr("EXCLUIDOS DEL RESULTADO","EXCLUDED FROM RESULT"),color=palette.muted,fontSize=10.sp)
                Text(graph.excludedCount?.toString() ?: "—",color=palette.orange,fontSize=14.sp)
            }
            Column(Modifier.weight(1f)) {
                Text(tr("CAMINO MÁS CORTO","SHORTEST PATH"),color=palette.muted,fontSize=10.sp)
                Text(if(graph.hasPath && graph.minPathLength!=null) tr("${graph.minPathLength} saltos","${graph.minPathLength} hops") else "—",color=palette.mainText,fontSize=14.sp)
            }
        }
        Row(horizontalArrangement=Arrangement.spacedBy(20.dp)) {
            Text(tr("Nodos: ${graph.nodes.size}","Nodes: ${graph.nodes.size}"),color=palette.mainText,fontSize=12.sp)
            Text(tr("Relaciones: ${graph.edges.size}","Edges: ${graph.edges.size}"),color=palette.mainText,fontSize=12.sp)
        }
    }
}
