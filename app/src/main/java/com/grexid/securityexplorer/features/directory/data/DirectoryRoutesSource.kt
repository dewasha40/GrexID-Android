package com.grexid.securityexplorer.features.directory.data
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.features.directory.model.*
import com.grexid.securityexplorer.features.graph.data.GraphSource
import com.grexid.securityexplorer.features.graph.model.*
import kotlinx.coroutines.CancellationException
internal fun interface DirectoryRoutesSource { suspend fun load(detail:DirectoryDetail):DirectoryRoutes }
internal class ApiDirectoryRoutesSource(private val graphs:GraphSource):DirectoryRoutesSource {
    override suspend fun load(detail:DirectoryDetail):DirectoryRoutes {
        val queries=directoryRouteQueries(detail)
        if(queries==null) {
            val unsupported=DirectoryRoute(unavailable="No se ha podido identificar el dominio AD de esta identidad con los datos disponibles.")
            return DirectoryRoutes(unsupported,unsupported)
        }
        suspend fun load(query:GraphQuery,type:String):DirectoryRoute {
            val result=try{graphs.load(query)}catch(c:CancellationException){throw c}
                catch(_:Exception){Fetch<AttackGraph>(error="No se pudo consultar esta ruta.")}
            val graph=result.value
            if(graph!=null && (graph.companyId!=query.companyId || graph.ingestionId!=query.ingestionId || graph.sourceId!=query.sourceId || graph.targetId!=query.targetId))
                return DirectoryRoute(query,Fetch(error="La ruta recibida no corresponde a esta identidad y análisis."))
            if(graph?.hasPath==true) {
                val target=graph.nodes.singleOrNull{it.objectId==query.targetId || it.id==query.targetId}
                if(target==null || !target.type.equals(type,true)) return DirectoryRoute(query,Fetch(error="GrexID no ha confirmado el tipo del destino esperado."))
            }
            return DirectoryRoute(query,result)
        }
        // The endpoint permits one graph question in flight per API key.
        val da=load(queries.first,"group")
        val tier=load(queries.second,"domain")
        return DirectoryRoutes(da,tier)
    }
}
