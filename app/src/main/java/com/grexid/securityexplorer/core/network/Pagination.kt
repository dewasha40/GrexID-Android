package com.grexid.securityexplorer.core.network
import org.json.JSONObject

internal fun JsonApi.paged(route: String, maxPages: Int = 100): List<JSONObject> {
    val records = mutableListOf<JSONObject>()
    var offset = 0
    repeat(maxPages) {
        val root = get("$route${if('?' in route) "&" else "?"}limit=200&offset=$offset")
        val data = root.getJSONArray("data")
        val total = root.getJSONObject("meta").getInt("total")
        require(total >= 0) { "Invalid total" }
        repeat(data.length()) { records.add(data.getJSONObject(it)) }
        offset += data.length()
        if (offset >= total) return records
        if (data.length() == 0) throw IllegalStateException("Respuesta incompleta del directorio. Actualiza de nuevo.")
    }
    throw IllegalStateException("El directorio supera el límite de carga de esta versión.")
}
