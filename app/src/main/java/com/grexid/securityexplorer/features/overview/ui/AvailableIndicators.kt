package com.grexid.securityexplorer.features.overview.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.data.GrexSnapshot
import java.util.Locale

@Composable internal fun AvailableIndicators(snapshot: GrexSnapshot?) {
    Column(Modifier.fillMaxWidth(), verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Column(Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(20.dp)).padding(20.dp),
            verticalArrangement=Arrangement.spacedBy(10.dp)) {
            SectionTitle(tr("DISTRIBUCIÓN DE ALERTAS","ALERT DISTRIBUTION"))
            val source=snapshot?.alerts
            val alerts=source?.value
            if(alerts==null) UiText(tr("Sin datos de alertas disponibles.","Alert data unavailable."),color=Muted)
            else {
                val total=alerts.size
                val levels=listOf("CRÍTICO" to tr("Críticas","Critical"),"ALTO" to tr("Altas","High"),
                    "MEDIO" to tr("Medias","Medium"),"BAJO" to tr("Bajas","Low"))
                levels.forEachIndexed { index,(key,label) ->
                    IndicatorBar(label,alerts.count{it.severity==key},total,
                        listOf(Red,Orange,Color(0xFFEAB308),Green)[index])
                }
                val other=alerts.count{a->levels.none{it.first==a.severity}}
                if(other>0) IndicatorBar(tr("Otras o sin clasificar","Other or unclassified"),other,total,Muted)
                UiText(tr("$total alertas en total. Se incluyen todos los estados.","$total total alerts. All statuses included."),color=Muted,fontSize=11.sp)
                if(source.stale) UiText(tr("Datos guardados: no se han podido actualizar.","Saved data: refresh failed."),color=Orange,fontSize=11.sp)
            }
        }
        Column(Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(20.dp)).padding(20.dp),
            verticalArrangement=Arrangement.spacedBy(10.dp)) {
            SectionTitle(tr("EXPOSICIÓN A ADMINISTRADOR DEL DOMINIO","DOMAIN ADMIN EXPOSURE"))
            val source=snapshot?.users
            val users=source?.value
            when {
                users==null -> UiText(tr("Sin datos de usuarios disponibles.","User data unavailable."),color=Muted)
                users.isEmpty() -> UiText(tr("No hay usuarios en el directorio consultado. Porcentaje no aplicable.","No users in the queried directory. Percentage not applicable."),color=Muted)
                users.any{it.hasPath==null} -> UiText(tr("No se puede calcular: hay usuarios sin información sobre su ruta DA.","Cannot calculate: some users lack DA path information."),color=Muted)
                else -> {
                    val exposed=users.count{it.hasPath==true}
                    val percentage=String.format(if(LocalLanguage.current=="en") Locale.US else Locale.forLanguageTag("es-ES"),"%.1f",100.0*exposed/users.size)
                    UiText("$percentage %",color=if(exposed==0) Green else Red,fontSize=30.sp,modifier=Modifier.testTag("da-exposure-percentage"))
                    IndicatorBar(tr("Usuarios con camino a DA","Users with a path to DA"),exposed,users.size,if(exposed==0) Green else Red)
                    UiText(tr("$exposed de ${users.size} usuarios. Cuenta usuarios, no caminos de ataque.","$exposed of ${users.size} users. Counts users, not attack paths."),color=Muted,fontSize=11.sp)
                }
            }
            UiText(tr("Ámbito: directorio accesible con esta clave; último análisis disponible de cada empresa.","Scope: directory accessible with this key; latest available analysis per company."),color=Muted,fontSize=11.sp)
            if(source?.stale==true) UiText(tr("Datos guardados: no se han podido actualizar.","Saved data: refresh failed."),color=Orange,fontSize=11.sp)
        }
    }
}

@Composable private fun IndicatorBar(label:String,count:Int,total:Int,color:Color) {
    Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            UiText(label,color=MainText,fontSize=12.sp)
            UiText(count.toString(),color=color,fontSize=12.sp)
        }
        LinearProgressIndicator(progress={if(total>0) count.toFloat()/total else 0f},
            modifier=Modifier.fillMaxWidth().height(7.dp),color=color,trackColor=Muted.copy(alpha=.15f))
    }
}
