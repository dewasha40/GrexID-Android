package com.grexid.securityexplorer.features.directory.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.features.directory.model.*

@Composable internal fun DirectoryIdentityHeader(record:DirectoryRecord,group:Boolean) {
    val palette=LocalGrexPalette.current
    Column(Modifier.fillMaxWidth().testTag("directory-identity-header")
        .background(Panel,RoundedCornerShape(14.dp))
        .border(1.dp,Muted.copy(alpha=.2f),RoundedCornerShape(14.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Text(if(group) tr("GRUPO","GROUP") else tr("USUARIO","USER"),color=Muted,fontSize=10.sp)
        Text(record.name,color=MainText,style=MaterialTheme.typography.titleLarge)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f).padding(end=12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                Text(tr("Análisis de la identidad y su situación de seguridad","Identity and security posture analysis"),color=Muted,fontSize=12.sp)
                IdentityRiskBadge(record.risk)
                if(record.priority in listOf("CRÍTICO","ALTO","MEDIO","BAJO")) {
                    val tone=when(record.priority){"CRÍTICO","ALTO"->palette.red;"MEDIO"->palette.orange;else->palette.green}
                    Text(tr("Prioridad: ","Priority: ")+tr(record.priority),color=tone,fontSize=11.sp,
                        modifier=Modifier.background(tone.copy(alpha=.12f),RoundedCornerShape(14.dp))
                            .border(1.dp,tone.copy(alpha=.3f),RoundedCornerShape(14.dp)).padding(horizontal=10.dp,vertical=4.dp))
                }
            }
            Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text(tr("PUNTUACIÓN","SCORE"),color=Muted,fontSize=10.sp)
                Text(directoryNumber(record.risk,"en")?:"—",color=if(palette.isDark) Color(0xFFFACC15) else Color(0xFF946000),style=MaterialTheme.typography.headlineSmall)
            }
        }
    }
}

@Composable private fun IdentityRiskBadge(rawScore:String) {
    val score=rawScore.toDoubleOrNull()?.takeIf{it.isFinite() && it in 0.0..100.0} ?: return
    val palette=LocalGrexPalette.current
    var explain by remember {mutableStateOf(false)}
    val tint=when {score>80->palette.red;score>50->palette.orange;else->palette.green}
    val label=when {score>80->tr("Riesgo alto","High risk");score>50->tr("Riesgo medio","Medium risk");else->tr("Riesgo bajo","Low risk")}
    Row(Modifier.testTag("identity-risk-badge").background(tint.copy(alpha=.1f),RoundedCornerShape(18.dp))
        .border(1.dp,tint.copy(alpha=.4f),RoundedCornerShape(18.dp)).clickable{explain=true}
        .padding(horizontal=10.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.size(16.dp)) {
            val shield=Path().apply {
                moveTo(size.width*.5f,size.height*.08f)
                lineTo(size.width*.86f,size.height*.23f)
                lineTo(size.width*.84f,size.height*.55f)
                cubicTo(size.width*.8f,size.height*.74f,size.width*.64f,size.height*.86f,size.width*.5f,size.height*.94f)
                cubicTo(size.width*.36f,size.height*.86f,size.width*.2f,size.height*.74f,size.width*.16f,size.height*.55f)
                lineTo(size.width*.14f,size.height*.23f);close()
            }
            drawPath(shield,tint,style=Stroke(1.5.dp.toPx()))
        }
        Text(label,color=tint,fontSize=12.sp)
    }
    if(explain) AlertDialog(onDismissRequest={explain=false},title={Text(tr("Indicador visual de riesgo","Visual risk indicator"))},
        text={Text(tr("La puntuación procede de GrexID. Esta etiqueta usa el criterio visual de la app: bajo de 0 a 50; medio por encima de 50 y hasta 80; alto por encima de 80 y hasta 100. La API no proporciona una clasificación textual oficial.","The score comes from GrexID. This label uses the app's visual rule: low from 0 to 50; medium above 50 up to 80; high above 80 up to 100. The API does not provide an official textual classification."))},
        confirmButton={TextButton(onClick={explain=false}){Text(tr("Cerrar","Close"))}})
}
