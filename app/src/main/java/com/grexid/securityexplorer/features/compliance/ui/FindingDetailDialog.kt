package com.grexid.securityexplorer.features.compliance.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.core.model.severity
import com.grexid.securityexplorer.features.compliance.model.*
import com.grexid.securityexplorer.features.directory.model.DirectoryKey
import com.grexid.securityexplorer.features.graph.ui.graphTypeLabel
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable internal fun FindingDetailDialog(state:FindingDetailState,close:()->Unit,retry:()->Unit,change:(FindingQuery)->Unit,onIdentity:(DirectoryKey)->Unit) {
    val q=state.query?:return
    val list=rememberLazyListState()
    LaunchedEffect(q,state.result?.value) {
        val d=state.result?.value
        if(d!=null && (q.offset>0 || q.enabled!=null)) {
            val sectionIndex=listOf(state.result?.error!=null,state.result?.stale==true,state.result?.fetchedAt!=null,true,d.storageWarning,
                d.description.isNotBlank(),d.impact.isNotBlank(),d.remediation.isNotBlank(),d.technical!=null,d.mitre!=null,d.references.isNotEmpty()).count{it}
            list.scrollToItem(sectionIndex)
        } else list.scrollToItem(0)
    }
    Dialog(onDismissRequest=close,properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Surface(color=Background,modifier=Modifier.fillMaxSize().systemBarsPadding().testTag("finding-detail")) {
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                    TextButton(onClick=close){Text(tr("Volver","Back"))}
                    OutlinedButton(onClick=retry,enabled=!state.loading){Text(tr("Actualizar","Refresh"))}
                }
                if(state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                LazyColumn(Modifier.weight(1f).testTag("finding-detail-content"),state=list,verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    state.result?.error?.let{item{Text(tr(it),color=Orange)}}
                    if(state.result?.stale==true)item{Text(tr("COPIA GUARDADA · El control y sus afectados podrían estar desactualizados.","SAVED COPY · The check and affected objects may be outdated."),color=Orange)}
                    state.result?.fetchedAt?.let{at->item{Text(tr("Detalle consultado: ","Detail fetched: ")+DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ZoneId.systemDefault()).format(at),color=Muted,fontSize=11.sp)}}
                    state.result?.value?.let{d->
                        val r=d.finding;val w=d.window
                        item {
                            Text(complianceTitle(r.name,LocalLanguage.current),color=MainText,style=MaterialTheme.typography.titleLarge)
                            Text(r.companyName,color=Muted)
                            Text(tr("Gravedad: ","Severity: ")+tr(severity(r.severity)),color=if(r.status=="fail")Red else Muted)
                            Text(tr("${r.affected} objetos afectados de ${r.checked} comprobados","${r.affected} affected objects of ${r.checked} checked"),color=MainText)
                        }
                        if(d.storageWarning)item{Text(tr("No se pudo guardar esta página para uso offline.","Could not save this page for offline use."),color=Orange)}
                        if(d.description.isNotBlank())item{InfoPanel(tr("DESCRIPCIÓN","DESCRIPTION"),findingGuidance(d.description,LocalLanguage.current))}
                        if(d.impact.isNotBlank())item{InfoPanel(tr("IMPACTO","IMPACT"),findingGuidance(d.impact,LocalLanguage.current))}
                        if(d.remediation.isNotBlank())item{InfoPanel(tr("CORRECCIÓN RECOMENDADA","RECOMMENDED REMEDIATION"),findingGuidance(d.remediation,LocalLanguage.current))}
                        d.technical?.let{item{InfoPanel(tr("DETALLES TÉCNICOS","TECHNICAL DETAILS"),findingGuidance(it,LocalLanguage.current))}}
                        d.mitre?.let{item{InfoPanel("MITRE ATT&CK",it)}}
                        if(d.references.isNotEmpty())item{InfoPanel(tr("REFERENCIAS","REFERENCES"),d.references.joinToString("\n"))}
                        item {
                            SectionTitle(tr("OBJETOS AFECTADOS","AFFECTED OBJECTS"))
                            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                FilterChip(q.enabled==null,{change(q.copy(offset=0,enabled=null))},enabled=!state.loading,label={Text(tr("Todos","All"))},modifier=Modifier.testTag("finding-filter-all"))
                                FilterChip(q.enabled==true,{change(q.copy(offset=0,enabled=true))},enabled=!state.loading,label={Text(tr("Habilitados","Enabled"))},modifier=Modifier.testTag("finding-filter-enabled"))
                                FilterChip(q.enabled==false,{change(q.copy(offset=0,enabled=false))},enabled=!state.loading,label={Text(tr("Deshabilitados","Disabled"))},modifier=Modifier.testTag("finding-filter-disabled"))
                            }
                            val range=if(w.objects.isEmpty())"0" else "${w.offset+1}–${w.offset+w.objects.size}"
                            Text(tr("Mostrando $range de ${w.total} disponibles para este filtro.","Showing $range of ${w.total} available for this filter."),color=Muted,modifier=Modifier.testTag("finding-page-range"))
                            Text(tr("Almacenados informados: ${w.stored} · Afectados del análisis: ${w.affectedCount}","Reported stored objects: ${w.stored} · Affected in assessment: ${w.affectedCount}"),color=Muted,fontSize=11.sp)
                            if(!w.complete)Text(tr("LISTA PARCIAL · GrexID no conserva todos los afectados de este análisis.","PARTIAL LIST · GrexID does not retain all affected objects from this assessment."),color=Orange)
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                                OutlinedButton(onClick={change(q.copy(offset=(q.offset-q.limit).coerceAtLeast(0)))},enabled=!state.loading && w.offset>0){Text(tr("Anterior","Previous"))}
                                OutlinedButton(onClick={change(q.copy(offset=w.offset+w.objects.size))},enabled=!state.loading && w.hasMore && w.objects.isNotEmpty(),modifier=Modifier.testTag("finding-next-top")){Text(tr("Siguiente","Next"))}
                            }
                            if(w.objects.isEmpty())Text(tr("No hay objetos en esta página y filtro.","No objects in this page and filter."),color=Muted)
                        }
                        items(w.objects){obj->Card(colors=CardDefaults.cardColors(containerColor=Panel)) {
                            Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                                Text(obj.name,color=MainText,style=MaterialTheme.typography.titleSmall)
                                Text("ID: ${obj.id}",color=Muted,fontSize=11.sp)
                                Text(if(obj.type.isBlank())tr("Tipo no informado","Type not provided") else graphTypeLabel(obj.type,LocalLanguage.current),color=Muted)
                                Text(when(obj.enabled){true->tr("Cuenta habilitada","Account enabled");false->tr("Cuenta deshabilitada","Account disabled");null->tr("Estado no informado","Status not provided")},color=Muted,fontSize=12.sp)
                                if(obj.type.lowercase() in listOf("user","group"))OutlinedButton(onClick={onIdentity(DirectoryKey(obj.type.equals("group",true),obj.id,r.companyId,r.ingestionId))},modifier=Modifier.testTag("finding-open-${obj.id}")){Text(tr("Ver ficha","View profile"))}
                            }
                        }}
                        item{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                            OutlinedButton(onClick={change(q.copy(offset=(q.offset-q.limit).coerceAtLeast(0)))},enabled=!state.loading && w.offset>0,modifier=Modifier.testTag("finding-prev")){Text(tr("Anterior","Previous"))}
                            OutlinedButton(onClick={change(q.copy(offset=w.offset+w.objects.size))},enabled=!state.loading && w.hasMore && w.objects.isNotEmpty(),modifier=Modifier.testTag("finding-next")){Text(tr("Siguiente","Next"))}
                        }}
                        item{Text(tr("Solo consulta. No modifica cuentas, permisos ni excepciones.","Read only. Does not change accounts, permissions or overrides."),color=Muted,fontSize=11.sp)}
                    }
                }
            }
        }
    }
}
/** Exact server text translations are added after reviewing real responses; unknown text is preserved. */
internal fun findingGuidance(text:String,language:String):String = if(language=="en")text else findingSpanishGuidance[text.trim()]?:("Texto original de GrexID:\n"+text)
internal val findingSpanishGuidance:Map<String,String> = mapOf(
"User accounts configured with 'Password never expires' do not require periodic password changes, increasing the risk of long-term credential compromise." to "Las cuentas configuradas con «La contraseña nunca caduca» no requieren cambios periódicos de contraseña, lo que aumenta el riesgo de que sus credenciales permanezcan comprometidas durante mucho tiempo.",
"Accounts with passwords that never expire may use the same password indefinitely. If compromised, attackers have unlimited time to use the credentials. This is especially dangerous for service and privileged accounts." to "Estas cuentas pueden mantener la misma contraseña indefinidamente. Si se compromete, un atacante dispone de tiempo ilimitado para utilizarla. Resulta especialmente peligroso en cuentas de servicio y privilegiadas.",
"1. Review all accounts with this setting and determine if it's necessary\n2. For service accounts, migrate to Managed Service Accounts (gMSA) which rotate passwords automatically\n3. For user accounts, remove this flag and enforce password expiration\n4. For accounts requiring this setting, ensure very strong passwords and regular manual rotation" to "1. Revise todas las cuentas con esta opción y determine si es necesaria.\n2. Para las cuentas de servicio, migre a cuentas de servicio administradas de grupo (gMSA), que rotan las contraseñas automáticamente.\n3. Para las cuentas de usuario, quite esta opción y aplique la caducidad de contraseñas.\n4. Cuando la opción sea necesaria, utilice contraseñas muy robustas y rótelas manualmente con regularidad.",
"This check examines the 'pwdneverexpires' attribute (userAccountControl flag DONT_EXPIRE_PASSWD 0x10000). When set to true, the account's password will never expire regardless of domain password policy.\n\nVerification:\n- PowerShell: Get-ADUser -Filter {PasswordNeverExpires -eq ${'$'}true} -Properties PasswordNeverExpires\n- LDAP: Search for (userAccountControl:1.2.840.113556.1.4.803:=65536)" to "Este control examina el atributo 'pwdneverexpires' (indicador DONT_EXPIRE_PASSWD 0x10000 de userAccountControl). Si está activado, la contraseña no caduca, independientemente de la directiva del dominio.\n\nComprobación:\n- PowerShell: Get-ADUser -Filter {PasswordNeverExpires -eq ${'$'}true} -Properties PasswordNeverExpires\n- LDAP: (userAccountControl:1.2.840.113556.1.4.803:=65536)"
)
