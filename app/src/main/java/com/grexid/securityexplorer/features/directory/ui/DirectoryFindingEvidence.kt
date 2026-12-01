package com.grexid.securityexplorer.features.directory.ui
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.features.directory.model.DirectoryDetail
import com.grexid.securityexplorer.features.compliance.model.*
import com.grexid.securityexplorer.features.compliance.ui.complianceTitle
import java.time.ZoneId
import java.time.format.DateTimeFormatter
@Composable internal fun DirectoryFindingEvidence(d:DirectoryDetail,onFinding:((FindingKey)->Unit)?) {
 Card(colors=CardDefaults.cardColors(containerColor=Panel)) { Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
  SectionTitle(tr("CONTROLES CONSULTADOS QUE AFECTAN A ESTA IDENTIDAD","CONSULTED CHECKS AFFECTING THIS IDENTITY"))
  Text(tr("Coincidencias del mismo análisis en las páginas consultadas. No es una revisión completa del usuario.","Matches from the same assessment in consulted pages. This is not a complete user assessment."),color=Muted)
  val states=d.findingEvidence.mapNotNull{it.objectEnabled}.distinct()
  if(states.size==1)Text(if(states.single())tr("Cuenta habilitada según estos controles","Account enabled according to these checks")else tr("Cuenta deshabilitada según estos controles","Account disabled according to these checks"),color=MainText)
  if(states.size>1)Text(tr("Estado de cuenta no concluyente: las evidencias difieren.","Account status inconclusive: evidence differs."),color=Orange)
  d.findingEvidence.forEach{e->
   Text(complianceTitle(e.finding.name,LocalLanguage.current),color=MainText)
   Text(tr("Consultado: ","Fetched: ")+DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault()).format(e.consultedAt),color=Muted)
   val findingKey=e.finding.detailKey()
   if(onFinding!=null && findingKey!=null)TextButton(onClick={onFinding(findingKey)}){Text(tr("Ver control y afectados","View check and affected objects"))}
  }
 }}
}
