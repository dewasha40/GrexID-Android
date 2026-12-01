package com.grexid.securityexplorer.features.graph.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.data.GrexSnapshot
import com.grexid.securityexplorer.features.graph.model.*
import com.grexid.securityexplorer.features.directory.model.DirectoryRecord
import com.grexid.securityexplorer.features.settings.model.AppPreferences
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable internal fun GraphPanel(snapshot:GrexSnapshot?,options:AppPreferences,state:GraphUiState,onLoad:(GraphQuery)->Unit) {
    val companies=snapshot?.companies?.value.orEmpty()
    var company by rememberSaveable { mutableStateOf(state.query?.companyId.orEmpty()) }
    LaunchedEffect(companies.map{it.id}){if(companies.none{it.id==company})company=companies.singleOrNull()?.id.orEmpty()}
    var source by rememberSaveable(company){mutableStateOf(state.query?.takeIf{it.companyId==company}?.sourceId.orEmpty())};var target by rememberSaveable(company){mutableStateOf(state.query?.takeIf{it.companyId==company}?.targetId.orEmpty())}
    var depth by rememberSaveable{mutableIntStateOf(6)};var limit by rememberSaveable{mutableIntStateOf(10)}
    var ingestion by rememberSaveable(company){mutableStateOf(state.query?.takeIf{it.companyId==company}?.ingestionId.orEmpty())};var advanced by rememberSaveable{mutableStateOf(false)}
    var expanded by remember{mutableStateOf(false)};var full by remember{mutableStateOf(false)}
    val records=(snapshot?.users?.value.orEmpty()+snapshot?.groups?.value.orEmpty())
        .filter{it.companyId==company || (options.testEnabled && it.company=="TEST Company")}.distinctBy{it.id}
    Column(verticalArrangement=Arrangement.spacedBy(12.dp),modifier=Modifier.testTag("graph-panel")){
        SectionTitle(tr("GRAFO DE RUTAS DE ATAQUE","ATTACK PATH GRAPH"))
        Text(tr("Consulta las rutas entre dos objetos de una misma empresa. Solo se dibujan relaciones devueltas por GrexID.",
            "Explore paths between two objects in one company. Only relationships returned by GrexID are drawn."),color=Muted)
        Box {
            OutlinedButton(onClick={expanded=true},enabled=!state.loading,modifier=Modifier.testTag("graph-company")){
                Text(companies.firstOrNull{it.id==company}?.name?:tr("Seleccionar empresa","Select company"))
            }
            DropdownMenu(expanded,onDismissRequest={expanded=false}){companies.forEach { c ->
                DropdownMenuItem(text={Text(c.name)},onClick={company=c.id;expanded=false})
            }}
        }
        EntityPicker(tr("Origen","Source"),source,{source=it},records,!state.loading,"graph-source")
        EntityPicker(tr("Destino","Target"),target,{target=it},records.sortedByDescending{it.tierZero==true},!state.loading,"graph-target")
        TextButton(onClick={advanced=!advanced}){Text(tr("Límites y snapshot","Limits and snapshot"),color=Accent)}
        if(advanced){
            Text(tr("Profundidad máxima","Maximum depth"),color=Muted)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf(3,6,10).forEach{d->FilterChip(depth==d,{depth=d},enabled=!state.loading,label={Text(d.toString())})}}
            Text(tr("Máximo de ramas","Maximum branches"),color=Muted)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf(5,10,25,50).forEach{n->FilterChip(limit==n,{limit=n},enabled=!state.loading,label={Text(n.toString())})}}
            GraphField(ingestion,{ingestion=it},tr("ID del snapshot (opcional)","Snapshot ID (optional)"),!state.loading,"graph-ingestion")
            Text(tr("Vacío: último snapshot completado de la empresa.","Empty: the company's latest completed snapshot."),color=Muted)
        }
        Button(onClick={onLoad(GraphQuery(company,source.trim(),target.trim(),depth,limit,ingestion.trim()))},
            enabled=!state.loading && company.isNotBlank() && source.isNotBlank() && target.isNotBlank() && source.length<=256 && target.length<=256 && ingestion.length<=256,
            modifier=Modifier.testTag("graph-load")){
            Text(if(state.loading)tr("Consultando…","Loading…") else if(options.testEnabled)tr("Dibujar TEST","Draw TEST") else if(!options.apiAllowed)tr("Abrir copia guardada","Open saved copy") else tr("Consultar rutas","Explore paths"))
        }
        if(state.loading)CircularProgressIndicator(color=Accent)
        val result=state.result
        result?.error?.let{UiText(it,color=Red)}
        val graph=result?.value
        if(graph!=null){
            // The result always identifies the submitted pair, even while the next query is being edited.
            Text(tr("Resultado de la última consulta","Last submitted query result"),color=MainText)
            val sourceName=graph.nodes.firstOrNull{it.objectId==graph.sourceId}?.label?:graph.sourceId
            val targetName=graph.nodes.firstOrNull{it.objectId==graph.targetId}?.label?:graph.targetId
            Text("$sourceName → $targetName",color=Muted)
            if(advanced)Text("${graph.sourceId} → ${graph.targetId}",color=Muted)
            graph.storageWarning?.let{Text(tr("No se pudo guardar el grafo para uso offline.","Could not save the graph for offline use."),color=Orange)}
            if(result.stale)Text(tr("COPIA GUARDADA · Los datos podrían estar desactualizados.","SAVED COPY · Data may be outdated."),color=Orange)
            if(graph.truncated || graph.bounded || !graph.answered)Text(tr("RESULTADO LIMITADO · No representa todas las rutas posibles.","BOUNDED RESULT · This does not represent all possible paths."),color=Orange,modifier=Modifier.testTag("graph-bounded"))
            if(!graph.storedAvailable)Text(tr("GrexID no dispone del grafo almacenado para este snapshot.","GrexID has no stored graph for this snapshot."),color=Orange)
            Text(when{!graph.answered->tr("GrexID no pudo responder con estos límites.","GrexID could not answer within these limits.")
                !graph.hasPath->tr("No se encontraron rutas con los límites consultados.","No paths were found within the requested bounds.")
                else->tr("${graph.nodes.size} nodos · ${graph.edges.size} relaciones · ${graph.pathCount} ${if(graph.pathCount==1) "rama" else "ramas"}",
                    "${graph.nodes.size} nodes · ${graph.edges.size} relationships · ${graph.pathCount} ${if(graph.pathCount==1) "branch" else "branches"}")},color=MainText)
            result.fetchedAt?.let{at->Text(tr("Consulta guardada: ","Query saved: ")+DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ZoneId.systemDefault()).format(at),color=Muted)}
            if(advanced)Text(tr("Snapshot de GrexID: ","GrexID snapshot: ")+graph.ingestionId,color=Muted)
            graph.message?.let{Text(tr("Mensaje original de la API: ","Original API message: ")+it,color=Muted)}
            if(graph.nodes.isNotEmpty()){
                GraphViewer(graph,Modifier.fillMaxWidth(),canvasHeight=420.dp)
                OutlinedButton(onClick={full=true},modifier=Modifier.testTag("graph-fullscreen")){Text(tr("Pantalla completa","Full screen"))}
            }
        }
        if(state.query==null && !state.loading)Text(tr("Selecciona origen y destino o pega sus identificadores del directorio. No se consulta al escribir.",
            "Select source and target, or paste their directory IDs. Typing does not send requests."),color=Muted)
    }
    if(full && state.result?.value!=null)Dialog(onDismissRequest={full=false},properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)){
        val view=LocalView.current
        val light=options.theme==com.grexid.securityexplorer.features.settings.model.AppTheme.LIGHT
        SideEffect { (view.parent as? DialogWindowProvider)?.window?.let{window ->
            val bars=WindowCompat.getInsetsController(window,view);bars.isAppearanceLightStatusBars=light;bars.isAppearanceLightNavigationBars=light
        } }
        Surface(color=Background,modifier=Modifier.fillMaxSize()){
            Column(Modifier.fillMaxSize().systemBarsPadding().padding(12.dp)){
                TextButton(onClick={full=false}){Text(tr("Volver","Back"),color=Accent)}
                if(state.result.stale || state.result.value.bounded || state.result.value.truncated)
                    Text(tr("Copia guardada o resultado limitado: revisa el aviso de la consulta.","Saved copy or bounded result: check the query notice."),color=Orange)
                GraphViewer(state.result.value,Modifier.fillMaxWidth().weight(1f))
            }
        }
    }
}
@Composable private fun GraphField(value:String,onChange:(String)->Unit,label:String,enabled:Boolean,tag:String){
    OutlinedTextField(value,onValueChange=onChange,label={Text(label)},singleLine=true,enabled=enabled,
        modifier=Modifier.fillMaxWidth().testTag(tag),colors=OutlinedTextFieldDefaults.colors(focusedTextColor=MainText,unfocusedTextColor=MainText))
}
@Composable private fun EntityPicker(label:String,value:String,onChange:(String)->Unit,records:List<DirectoryRecord>,enabled:Boolean,tag:String){
    var open by remember{mutableStateOf(false)};var search by remember{mutableStateOf("")}
    Column{
        GraphField(value,onChange,label+tr(" · ID"," · ID"),enabled,tag)
        records.firstOrNull{it.id==value}?.let{Text(it.name,color=Accent)}
        TextButton(onClick={open=true;search=""},enabled=enabled,modifier=Modifier.testTag("$tag-picker")){Text(tr("Elegir del directorio","Choose from directory"),color=Accent)}
    }
    if(open)AlertDialog(onDismissRequest={open=false},containerColor=Panel,
        title={Text(label,color=MainText)},text={Column(Modifier.heightIn(max=420.dp)){
            GraphField(search,{search=it},tr("Buscar por nombre o ID","Search by name or ID"),true,"$tag-search")
            Column(Modifier.verticalScroll(rememberScrollState())){
                val matches=records.filter{search.isBlank() || it.name.contains(search,true) || it.id.contains(search,true)}
                if(matches.isEmpty())Text(tr("No hay objetos coincidentes en la copia del directorio.","No matching objects in the directory copy."),color=Muted)
                matches.take(40).forEach{record->TextButton(onClick={onChange(record.id);open=false}){Text(record.name+(if(record.tierZero==true)" · Tier 0" else ""),color=MainText)}}
                if(matches.size>40)Text(tr("Refina la búsqueda para ver los demás resultados.","Refine the search to see the remaining results."),color=Muted)
            }
        }},confirmButton={TextButton(onClick={open=false}){Text(tr("Cerrar","Close"),color=Accent)}})
}

