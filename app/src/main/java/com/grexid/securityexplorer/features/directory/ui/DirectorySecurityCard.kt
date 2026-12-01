package com.grexid.securityexplorer.features.directory.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.features.directory.model.*
import com.grexid.securityexplorer.features.overview.ui.GlobalRiskIndicator

@Composable internal fun DirectorySecurityCard(detail:DirectoryDetail,halosEnabled:Boolean) {
    val v=detail.record
    val language=LocalLanguage.current
    val risk=v.risk.toDoubleOrNull()?.takeIf{it.isFinite() && it in 0.0..100.0}
    val tone=when {risk==null->Muted;risk<=50.0->Green;risk<=80.0->Color(0xFFEAB308);else->Red}
    Column(Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(18.dp)).border(1.dp,Muted.copy(alpha=.2f),RoundedCornerShape(18.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        SectionTitle(tr("ANÁLISIS DE RIESGO","RISK ANALYSIS"))
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(tr("Prioridad: ","Priority: ")+tr(v.priority),color=tone,style=MaterialTheme.typography.titleMedium)
                Text(tr("Riesgo informado por GrexID","Risk reported by GrexID"),color=Muted,fontSize=12.sp)
            }
            if(risk!=null) GlobalRiskIndicator(risk,false,modifier=Modifier.testTag("directory-risk-ring"),
                haloColor=tone,haloPulsing=risk>0.0,halosEnabled=halosEnabled,individual=true,
                scoreText=directoryNumber(v.risk,"en"),valueColor=tone)
            else Text(directoryNumber(v.risk,language)?:tr("No disponible","Unavailable"),color=Muted,modifier=Modifier.testTag("directory-risk-unavailable"))
        }
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            SecurityCount(tr("IMPACTO EN CASCADA","CASCADE IMPACT"),directoryNumber(detail.cascade,language)?:"—",Accent,Modifier.weight(1f))
            SecurityCount(tr("PERTENENCIAS","MEMBERSHIPS"),detail.exposure?.memberships?.toString()?:"—",Green,Modifier.weight(1f))
        }
        val pathLabel=when(v.hasPath) {
            true->tr("Con camino a administrador del dominio","Path to Domain Admin")
            false->tr("Sin camino DA identificado en este análisis","No DA path identified in this analysis")
            null->tr("Camino a administrador del dominio no evaluado","Path to Domain Admin not assessed")
        }
        Column(Modifier.fillMaxWidth().background((if(v.hasPath==true) Orange else Muted).copy(alpha=.08f),RoundedCornerShape(10.dp)).padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Text(tr("RUTAS DE ESCALACIÓN","ESCALATION PATHS"),color=Muted,fontSize=11.sp)
            Text(pathLabel,color=if(v.hasPath==true) Orange else MainText)
            Text(tr("Objetos Tier 0 en la ruta: ","Tier 0 objects in path: ")+(detail.exposure?.tierZeroInPath?.toString()?:tr("No evaluado","Not assessed")),color=MainText,fontSize=12.sp)
        }
        Text(tr("Valores del análisis de GrexID. La ausencia de una ruta DA no descarta otros riesgos. — indica un dato no disponible.","Values from the GrexID analysis. No DA path does not rule out other risks. — indicates unavailable data."),color=Muted,fontSize=11.sp)
    }
}

@Composable private fun SecurityCount(label:String,value:String,tint:Color,modifier:Modifier) {
    Column(modifier.background(tint.copy(alpha=.08f),RoundedCornerShape(10.dp)).border(1.dp,tint.copy(alpha=.25f),RoundedCornerShape(10.dp)).padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
        Text(label,color=tint,fontSize=10.sp)
        Text(value,color=tint,style=MaterialTheme.typography.titleLarge)
    }
}
