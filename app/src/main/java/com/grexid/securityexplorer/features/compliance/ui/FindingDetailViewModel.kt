package com.grexid.securityexplorer.features.compliance.ui
import androidx.lifecycle.ViewModel
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.features.compliance.model.*
import com.grexid.securityexplorer.features.compliance.data.FindingDetailSource
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
internal data class FindingDetailState(val query:FindingQuery?=null,val loading:Boolean=false,val result:Fetch<FindingDetail>?=null)
internal class FindingDetailViewModel(private val source:FindingDetailSource,dispatcher:CoroutineDispatcher=Dispatchers.Main.immediate):ViewModel() {
    private val scope=CoroutineScope(SupervisorJob()+dispatcher);private var request:Job?=null
    private val mutable=MutableStateFlow(FindingDetailState());val state=mutable.asStateFlow()
    fun open(key:FindingKey)=load(FindingQuery(key))
    fun load(query:FindingQuery) {
        request?.cancel();mutable.value=FindingDetailState(query,true)
        request=scope.launch {
            val result=try{source.load(query)}catch(c:CancellationException){throw c}catch(_:Exception){Fetch<FindingDetail>(error="No se pudo cargar el control de cumplimiento.")}
            ensureActive();mutable.value=FindingDetailState(query,false,result)
        }
    }
    fun retry(){mutable.value.query?.let(::load)}
    fun close(){request?.cancel();mutable.value=FindingDetailState()}
    override fun onCleared(){scope.cancel()}
}
