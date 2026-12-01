package com.grexid.securityexplorer.features.directory.ui

import androidx.lifecycle.ViewModel
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.features.directory.data.DirectoryDetailSource
import com.grexid.securityexplorer.features.directory.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class DirectoryDetailState(val key:DirectoryKey?=null,val loading:Boolean=false,val result:Fetch<DirectoryDetail>?=null,val routes:DirectoryRoutes?=null,val routesLoading:Boolean=false)
internal class DirectoryDetailViewModel(private val source:DirectoryDetailSource,
    dispatcher:CoroutineDispatcher=Dispatchers.Main.immediate,private val routeSource:com.grexid.securityexplorer.features.directory.data.DirectoryRoutesSource?=null):ViewModel(){
    private val scope=CoroutineScope(SupervisorJob()+dispatcher)
    private val mutable=MutableStateFlow(DirectoryDetailState())
    val state=mutable.asStateFlow()
    private var request:Job?=null
    fun open(key:DirectoryKey){
        request?.cancel();mutable.value=DirectoryDetailState(key,true)
        request=scope.launch {
            val result=try { source.load(key) } catch(c:CancellationException){throw c}
                catch(_:Exception){Fetch<DirectoryDetail>(error="No se pudo cargar el detalle.")}
            ensureActive();mutable.value=DirectoryDetailState(key,false,result,routesLoading=result.value!=null && routeSource!=null)
            if(result.value!=null && routeSource!=null) {
                val routes=try{routeSource.load(result.value)}catch(c:CancellationException){throw c}
                    catch(_:Exception){val missing=DirectoryRoute(unavailable="No se pudieron consultar las rutas.");DirectoryRoutes(missing,missing)}
                ensureActive();mutable.value=mutable.value.copy(routes=routes,routesLoading=false)
            }
        }
    }
    fun retry(){mutable.value.key?.let(::open)}
    fun close(){request?.cancel();mutable.value=DirectoryDetailState()}
    override fun onCleared(){scope.cancel()}
}
