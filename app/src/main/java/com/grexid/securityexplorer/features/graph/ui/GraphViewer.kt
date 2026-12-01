package com.grexid.securityexplorer.features.graph.ui

import android.graphics.Paint
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.draw.drawWithContent
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import android.text.TextPaint
import android.text.TextUtils
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.features.graph.model.*
import kotlin.math.*

@Composable internal fun GraphViewer(graph:AttackGraph,modifier:Modifier=Modifier,canvasHeight:Dp?=null){
    val palette=LocalGrexPalette.current
    val language=LocalLanguage.current
    val sourceColor=if(palette.isDark) Color(0xFF38BDF8) else Color(0xFF0369A1)
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    val capture=rememberGraphicsLayer()
    var pendingExport by remember { mutableStateOf<Bitmap?>(null) }
    var exporting by remember { mutableStateOf(false) }
    var exportMessage by remember { mutableStateOf<String?>(null) }
    val exportPicker=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/jpeg")) { uri ->
        val bitmap=pendingExport;pendingExport=null
        if(uri==null || bitmap==null) { bitmap?.recycle();exporting=false }
        else scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    checkNotNull(context.contentResolver.openOutputStream(uri)).use { out ->
                        check(bitmap.compress(Bitmap.CompressFormat.JPEG,95,out))
                    }
                }
                exportMessage=if(language=="en") "JPEG saved." else "JPEG guardado."
            } catch(cancelled:CancellationException) { throw cancelled }
            catch(failure:Exception) { exportMessage=if(language=="en") "Could not save JPEG." else "No se pudo guardar el JPEG." }
            finally {bitmap.recycle();exporting=false}
        }
    }
    DisposableEffect(Unit) { onDispose { pendingExport?.recycle() } }
    var showUsers by remember(graph){mutableStateOf(true)}
    var showGroups by remember(graph){mutableStateOf(true)}
    val visibleNodes=remember(graph,showUsers,showGroups){graph.nodes.filter{graphNodeVisible(it,graph,showUsers,showGroups)}}
    val visibleIds=remember(visibleNodes){visibleNodes.map{it.id}.toSet()}
    val shortest=remember(graph){shortestDisplayedEdges(graph)}
    val baseLayout=remember(graph){layoutGraph(graph)}
    val edgeGroups=remember(graph,visibleIds){graph.edges.filter{it.source in visibleIds && it.target in visibleIds}.groupBy{it.source to it.target}.values.toList()}
    val nodeNames=remember(graph){graph.nodes.associateBy{it.id}}
    var zoom by remember(graph){mutableFloatStateOf(1f)};var pan by remember(graph){mutableStateOf(Offset.Zero)}
    var viewport by remember{mutableStateOf(IntSize(1,1))};var selected by remember(graph){mutableStateOf<GraphNode?>(null)}
    var showList by remember(graph){mutableStateOf(false)}
    val layout=remember(baseLayout,viewport.height>viewport.width){orientGraph(baseLayout,viewport.height>viewport.width)}
    fun scale():Float=min((viewport.width-32).coerceAtLeast(1)/layout.width,(viewport.height-32).coerceAtLeast(1)/layout.height)*zoom
    fun origin():Offset=Offset((viewport.width-layout.width*scale())/2,(viewport.height-layout.height*scale())/2)+pan
    fun zoomAt(centroid:Offset,factor:Float,change:Offset=Offset.Zero){
        val world=(centroid-origin())/scale()
        zoom=(zoom*factor).coerceIn(.1f,100f)
        val centered=Offset((viewport.width-layout.width*scale())/2,(viewport.height-layout.height*scale())/2)
        pan=centroid-world*scale()-centered+change
    }
    val description=tr("Grafo de ${graph.nodes.size} nodos y ${graph.edges.size} relaciones. Pellizca para ampliar y arrastra para mover. También puedes usar la lista de nodos.",
        "Graph with ${graph.nodes.size} nodes and ${graph.edges.size} relationships. Pinch to zoom and drag to pan. The node list is also available.")
    Column(modifier){
        GraphStatistics(graph)
        Row(horizontalArrangement=Arrangement.spacedBy(2.dp)){
            TextButton(onClick={zoom=(zoom*1.4f).coerceAtMost(100f)},modifier=Modifier.testTag("graph-zoom-in")){Text("+",color=palette.accent)}
            TextButton(onClick={zoom=(zoom/1.4f).coerceAtLeast(.1f)},modifier=Modifier.testTag("graph-zoom-out")){Text("−",color=palette.accent)}
            TextButton(onClick={zoom=1f;pan=Offset.Zero},modifier=Modifier.testTag("graph-center")){Text(tr("Centrar","Fit"),color=palette.accent)}
            Text("${(zoom*100).roundToInt()} %",color=palette.mainText,modifier=Modifier.width(80.dp).padding(top=14.dp).testTag("graph-zoom-percent"))
            TextButton(onClick={showList=true},modifier=Modifier.testTag("graph-node-list")){Text(tr("Lista","List"),color=palette.accent)}
        }
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedButton(enabled=!exporting && viewport.width>1 && viewport.height>1,onClick={
                exporting=true;exportMessage=null
                scope.launch {
                    try {
                        pendingExport=capture.toImageBitmap().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888,false)
                        exportPicker.launch("GrexID-grafo-${System.currentTimeMillis()}.jpg")
                    } catch(cancelled:CancellationException) {exporting=false;throw cancelled}
                    catch(failure:Exception) {exporting=false;exportMessage=if(language=="en") "Could not capture graph." else "No se pudo capturar el grafo."}
                }
            },modifier=Modifier.testTag("graph-export-jpeg")) {Text(tr("Exportar JPEG","Export JPEG"))}
            Text("${visibleNodes.size}/${graph.nodes.size} "+tr("nodos visibles","visible nodes"),color=palette.muted,modifier=Modifier.padding(top=14.dp))
        }
        exportMessage?.let{Text(it,color=palette.muted)}
        val paint=remember{Paint(Paint.ANTI_ALIAS_FLAG).apply{textAlign=Paint.Align.CENTER}}
        val canvasModifier=if(canvasHeight==null) Modifier.weight(1f) else Modifier.height(canvasHeight)
        Canvas(canvasModifier.fillMaxWidth().clipToBounds().drawWithContent {
                capture.record { this@drawWithContent.drawContent() }
                drawLayer(capture)
            }.background(palette.panel).testTag("graph-canvas")
            .semantics{contentDescription=description}.onSizeChanged{viewport=it}
            .pointerInput(graph,viewport){detectTransformGestures{centroid,change,factor,_->
                zoomAt(centroid,factor,change)
            }}
            .pointerInput(graph,viewport){
                awaitPointerEventScope {
                    while(true){
                        val event=awaitPointerEvent(PointerEventPass.Initial)
                        if(event.type==PointerEventType.Scroll){
                            val change=event.changes.firstOrNull() ?: continue
                            val delta=change.scrollDelta.y
                            if(delta!=0f){
                                zoomAt(change.position,exp(-delta*.18f))
                                event.changes.forEach{it.consume()}
                            }
                        }
                    }
                }
            }
            .pointerInput(graph,viewport,visibleNodes){detectTapGestures{tap->
                val world=(tap-origin())/scale()
                val candidate=visibleNodes.minByOrNull{node->val p=layout.points.getValue(node.id);(Offset(p.x,p.y)-world).getDistance()}
                candidate?.let{node->val p=layout.points.getValue(node.id);if((Offset(p.x,p.y)-world).getDistance()<=max(34f,60f/scale()))selected=node}
            }}){
            clipRect {
            val factor=scale();val shift=origin()
            fun point(id:String):Offset {val p=layout.points.getValue(id);return Offset(p.x,p.y)*factor+shift}
            edgeGroups.forEach {edges->
                val edge=edges.first()
                val a=point(edge.source);val b=point(edge.target);val delta=b-a;val length=delta.getDistance()
                if(length>1f){val direction=delta/length;val start=a+direction*(28*factor);val end=b-direction*(28*factor)
                    val isShortest=edges.any{it.id in shortest}
                    val fullControl=edges.any{it.label.equals("GenericAll",true)}
                    val edgeColor=if(isShortest) {
                        if(fullControl) Color(0xFFC65F10) else Color(0xFFCA8A04)
                    } else palette.muted
                    drawLine(edgeColor,start,end,max(1f,2f*factor),pathEffect=if(isShortest) PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(),5.dp.toPx())) else null);val normal=Offset(-direction.y,direction.x)
                    drawLine(edgeColor,end,end-direction*12f*factor+normal*6f*factor,max(1f,2f*factor))
                    drawLine(edgeColor,end,end-direction*12f*factor-normal*6f*factor,max(1f,2f*factor))
                    if(factor>.5f){
                        // Parallel relationships share a readable stack instead of overlapping text.
                        val labelPaint=TextPaint(Paint.ANTI_ALIAS_FLAG).apply{
                            color=palette.mainText.toArgb();textAlign=Paint.Align.CENTER
                            textSize=(12f*factor).coerceIn(8.sp.toPx(),12.sp.toPx())
                        }
                        val padding=6.dp.toPx();val lineHeight=labelPaint.fontSpacing
                        val maxWidth=min(size.width*.7f,max(48.dp.toPx(),length-16.dp.toPx()))
                        val labels=edges.map{graphRelationLabel(it.label,language)}.distinct().map{
                            TextUtils.ellipsize(it,labelPaint,maxWidth,TextUtils.TruncateAt.END).toString()
                        }
                        val width=labels.maxOf{labelPaint.measureText(it)}+padding*2
                        val height=lineHeight*labels.size+padding*2
                        val center=(a+b)/2f
                        val verticalEdge=abs(delta.y)>abs(delta.x)
                        val labelX=if(verticalEdge) center.x+12.dp.toPx() else center.x-width/2
                        val left=labelX.coerceIn(0f,(size.width-width).coerceAtLeast(0f))
                        // Give permissions a separate outer row, beyond the alternating node names.
                        val sourceIndex=graph.nodes.indexOfFirst{it.id==edge.source}
                        val below=sourceIndex%2==1
                        val nameHeight=(13f*factor).coerceIn(8.sp.toPx(),12.sp.toPx())*1.3f
                        val clearance=26f*factor+8.dp.toPx()+nameHeight+12.dp.toPx()
                        val top=if(verticalEdge) center.y-height/2
                            else if(below) max(a.y,b.y)+clearance else min(a.y,b.y)-clearance-height
                        drawRoundRect(palette.background,Offset(left,top),Size(width,height),CornerRadius(5.dp.toPx()))
                        labels.forEachIndexed { index,label ->
                            drawContext.canvas.nativeCanvas.drawText(label,left+width/2,top+padding-labelPaint.ascent()+index*lineHeight,labelPaint)
                        }
                    }
                } else drawCircle(palette.muted,38f*factor,a-Offset(0f,20f*factor),style=androidx.compose.ui.graphics.drawscope.Stroke(max(1f,2f*factor)))
            }
            graph.nodes.forEachIndexed { index,node->
                if(node.id !in visibleIds) return@forEachIndexed
                val p=point(node.id);val color=when{node.objectId==graph.sourceId->sourceColor;node.objectId==graph.targetId->palette.red
                    else->palette.muted}
                drawCircle(palette.panel,26f*factor,p)
                drawCircle(color,26f*factor,p,style=androidx.compose.ui.graphics.drawscope.Stroke(max(1.5f,2.5f*factor)))
                drawGraphNodeIcon(node.type,p,26f*factor,when { node.type.equals("user",true)->sourceColor; node.type.equals("group",true)->palette.green; node.type.equals("domain",true)->Color(0xFFA78BFA); else->palette.mainText })
                if(factor>.3f){paint.color=palette.mainText.toArgb();paint.textSize=(13f*factor).coerceIn(8.sp.toPx(),12.sp.toPx())
                    val padding=4.dp.toPx()
                    val below=index%2==1
                    // Alternate rows and constrain names to the space before the next name in that row.
                    val sameRowDistance=graph.nodes.mapIndexedNotNull { otherIndex,other ->
                        if(otherIndex==index || otherIndex%2!=index%2) null else {
                            val otherPoint=point(other.id)
                            if(abs(otherPoint.y-p.y)<paint.fontSpacing*2) abs(otherPoint.x-p.x) else null
                        }
                    }.minOrNull()
                    val maxWidth=min(240.dp.toPx(),min(size.width-padding*2,
                        sameRowDistance?.times(.78f) ?: (size.width*.8f))).coerceAtLeast(1f)
                    val label=TextUtils.ellipsize(node.label,TextPaint(paint),
                        (maxWidth-padding*2).coerceAtLeast(1f),TextUtils.TruncateAt.END).toString()
                    val width=paint.measureText(label)+padding*2
                    val baseline=if(below) p.y+26f*factor+8.dp.toPx()-paint.ascent()
                        else p.y-26f*factor-8.dp.toPx()-paint.descent()
                    val top=baseline+paint.ascent()-padding
                    val centerX=p.x.coerceIn(width/2,max(width/2,size.width-width/2))
                    drawRoundRect(palette.panel,Offset(centerX-width/2,top),Size(width,paint.descent()-paint.ascent()+padding*2),CornerRadius(4.dp.toPx()))
                    drawContext.canvas.nativeCanvas.drawText(label,centerX,baseline,paint)
                }
            }
            }
        }
        Text(AnnotatedString.Builder().apply{
            pushStyle(SpanStyle(color=sourceColor));append(tr("Azul: origen","Blue: source"));pop()
            pushStyle(SpanStyle(color=palette.muted));append(" · ");pop()
            pushStyle(SpanStyle(color=palette.muted));append(tr("Gris: intermedio","Gray: intermediate"));pop()
            pushStyle(SpanStyle(color=palette.muted));append(" · ");pop()
            pushStyle(SpanStyle(color=palette.red));append(tr("Rojo: destino","Red: target"));pop()
        }.toAnnotatedString(),modifier=Modifier.testTag("graph-color-legend"))
        Row(horizontalArrangement=Arrangement.spacedBy(12.dp),modifier=Modifier.testTag("graph-type-legend")) {
            Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                Canvas(Modifier.size(20.dp)){drawGraphNodeIcon("user",center,size.minDimension/2,sourceColor)}
                Text(tr("Usuario","User"),color=palette.muted)
            }
            Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                Canvas(Modifier.size(20.dp)){drawGraphNodeIcon("group",center,size.minDimension/2,palette.green)}
                Text(tr("Grupo","Group"),color=palette.muted)
            }
        }
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            FilterChip(selected=showUsers,onClick={showUsers=!showUsers},modifier=Modifier.testTag("graph-toggle-users"),leadingIcon={GraphVisibilityEye(showUsers,palette.mainText)},label={Text(tr("Usuarios","Users"))})
            FilterChip(selected=showGroups,onClick={showGroups=!showGroups},modifier=Modifier.testTag("graph-toggle-groups"),leadingIcon={GraphVisibilityEye(showGroups,palette.mainText)},label={Text(tr("Grupos","Groups"))})
        }
        Text(tr("Usuarios también controla la visibilidad del destino.","Users also controls target visibility."),color=palette.muted,fontSize=11.sp)
        Text(tr("Continua: relación · Discontinua: camino más corto en el grafo recibido.","Solid: relationship · Dashed: shortest path in the returned graph."),color=palette.muted,fontSize=11.sp)
        if(visibleNodes.isEmpty()) Text(tr("Todos los nodos están ocultos. Activa Usuarios o Grupos para mostrarlos.","All nodes hidden. Enable Users or Groups to show them."),color=palette.muted)
    }
    if(showList)AlertDialog(onDismissRequest={showList=false},containerColor=palette.panel,title={Text(tr("Nodos y relaciones","Nodes and relationships"),color=palette.mainText)},
        text={Column(Modifier.heightIn(max=500.dp).verticalScroll(rememberScrollState())){
            visibleNodes.forEach{node->TextButton(onClick={selected=node}){Text(node.label,color=palette.mainText)}}
            graph.edges.filter{it.source in visibleIds && it.target in visibleIds}.forEach{edge->Text("${nodeNames[edge.source]?.label} → ${nodeNames[edge.target]?.label} · ${graphRelationLabel(edge.label,language)} (${edge.label})",color=palette.muted)}
        }},confirmButton={TextButton(onClick={showList=false}){Text(tr("Cerrar","Close"),color=palette.accent)}})
    selected?.let{node->AlertDialog(onDismissRequest={selected=null},containerColor=palette.panel,
        title={Text(node.label,color=palette.mainText)},text={Column(Modifier.heightIn(max=500.dp).verticalScroll(rememberScrollState())){
            Text(tr("Tipo: ","Type: ")+graphTypeLabel(node.type,language),color=palette.mainText);Text("ID: "+node.objectId,color=palette.muted)
            if(node.properties.isNotBlank())Text(node.properties,color=palette.muted)
            graph.edges.filter{it.source==node.id || it.target==node.id}.forEach{edge->Text("${nodeNames[edge.source]?.label} → ${nodeNames[edge.target]?.label} · ${graphRelationLabel(edge.label,language)} (${edge.label})",color=palette.accent)}
        }},confirmButton={TextButton(onClick={selected=null}){Text(tr("Cerrar","Close"),color=palette.accent)}})}
}



@Composable private fun GraphVisibilityEye(visible:Boolean,color:Color) {
    Canvas(Modifier.size(18.dp)) {
        val stroke=androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx())
        drawOval(color,topLeft=Offset(0f,size.height*.2f),size=Size(size.width,size.height*.6f),style=stroke)
        drawCircle(color,size.minDimension*.15f,center)
        if(!visible) drawLine(color,Offset(0f,size.height),Offset(size.width,0f),2.dp.toPx())
    }
}

/** Vector silhouettes stay sharp during zoom and in JPEG exports. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGraphNodeIcon(type:String,position:Offset,radius:Float,tint:Color) {
    fun person(x:Float,y:Float,scale:Float) {
        val r=radius*scale
        drawCircle(tint,r*.23f,Offset(x,y-r*.28f))
        val torso=Path().apply {
            moveTo(x-r*.46f,y+r*.42f)
            lineTo(x-r*.46f,y+r*.27f)
            cubicTo(x-r*.46f,y-r*.02f,x+r*.46f,y-r*.02f,x+r*.46f,y+r*.27f)
            lineTo(x+r*.46f,y+r*.42f)
            close()
        }
        drawPath(torso,tint)
    }
    when(type.lowercase()) {
        "user" -> person(position.x,position.y, .85f)
        "group" -> {
            person(position.x+radius*.23f,position.y-radius*.02f,.65f)
            person(position.x-radius*.22f,position.y+radius*.02f,.72f)
        }
        "domain" -> {
            val r=radius*.52f
            val stroke=androidx.compose.ui.graphics.drawscope.Stroke(max(1f,radius*.07f))
            drawCircle(tint,r,position,style=stroke)
            drawOval(tint,position-Offset(r*.45f,r),Size(r*.9f,r*2),style=stroke)
            drawLine(tint,position-Offset(r,0f),position+Offset(r,0f),max(1f,radius*.07f))
            drawArc(tint,0f,180f,false,position-Offset(r*.88f,r*.7f),Size(r*1.76f,r*.65f),style=stroke)
        }
        "computer" -> {
            drawRect(tint,position-Offset(radius*.5f,radius*.38f),Size(radius,radius*.66f),
                style=androidx.compose.ui.graphics.drawscope.Stroke(max(1f,radius*.08f)))
            drawLine(tint,position+Offset(0f,radius*.28f),position+Offset(0f,radius*.48f),max(1f,radius*.08f))
            drawLine(tint,position+Offset(-radius*.28f,radius*.48f),position+Offset(radius*.28f,radius*.48f),max(1f,radius*.08f))
        }
        else -> {
            val diamond=Path().apply{moveTo(position.x,position.y-radius*.45f);lineTo(position.x+radius*.45f,position.y);lineTo(position.x,position.y+radius*.45f);lineTo(position.x-radius*.45f,position.y);close()}
            drawPath(diamond,tint,style=androidx.compose.ui.graphics.drawscope.Stroke(max(1f,radius*.08f)))
        }
    }
}
