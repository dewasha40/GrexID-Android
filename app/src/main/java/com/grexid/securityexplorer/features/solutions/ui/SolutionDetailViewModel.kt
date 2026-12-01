package com.grexid.securityexplorer.features.solutions.ui

import androidx.lifecycle.ViewModel
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.features.solutions.data.SolutionDetailSource
import com.grexid.securityexplorer.features.solutions.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class SolutionDetailState(val key:SolutionKey?=null,val loading:Boolean=false,val result:Fetch<SolutionDetail>?=null)
internal class SolutionDetailViewModel(private val source:SolutionDetailSource,
    dispatcher:CoroutineDispatcher=Dispatchers.Main.immediate):ViewModel(){
    private val scope=CoroutineScope(SupervisorJob()+dispatcher)
    private val mutable=MutableStateFlow(SolutionDetailState())
    val state=mutable.asStateFlow()
    private var request:Job?=null
    fun open(key:SolutionKey){
        request?.cancel();mutable.value=SolutionDetailState(key,true)
        request=scope.launch {
            val result=try { source.load(key) } catch(c:CancellationException){throw c}
                catch(_:Exception){Fetch<SolutionDetail>(error="No se pudo cargar el detalle.")}
            ensureActive();mutable.value=SolutionDetailState(key,false,result)
        }
    }
    fun retry(){mutable.value.key?.let(::open)}
    fun close(){request?.cancel();mutable.value=SolutionDetailState()}
    override fun onCleared(){scope.cancel()}
}
