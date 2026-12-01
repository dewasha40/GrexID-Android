package com.grexid.securityexplorer.features.graph.ui
import androidx.lifecycle.ViewModel
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.features.graph.model.*
import com.grexid.securityexplorer.features.graph.data.GraphSource
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

internal data class GraphUiState(val query:GraphQuery?=null,val loading:Boolean=false,val result:Fetch<AttackGraph>?=null)
internal class GraphViewModel(private val source:GraphSource,dispatcher:CoroutineDispatcher=Dispatchers.Main.immediate):ViewModel(){
    private val scope=CoroutineScope(SupervisorJob()+dispatcher);private var request:Job?=null
    private val mutable=MutableStateFlow(GraphUiState());val state=mutable.asStateFlow()
    fun load(query:GraphQuery){if(request?.isActive==true)return
        mutable.value=GraphUiState(query,true)
        request=scope.launch{try{mutable.value=GraphUiState(query,false,source.load(query))}
            catch(cancelled:CancellationException){throw cancelled}
            catch(failure:Exception){mutable.value=GraphUiState(query,false,Fetch(error=failure.message?:"No se pudo cargar el grafo."))}}
    }
    fun clear(){request?.cancel();request=null;mutable.value=GraphUiState()}
    override fun onCleared(){scope.cancel()}
}
