package com.grexid.securityexplorer.features.solutions.data
import com.grexid.securityexplorer.core.network.*
import com.grexid.securityexplorer.core.model.severity
import com.grexid.securityexplorer.features.solutions.model.*
import org.json.JSONObject

internal class SolutionsRepository(private val api: JsonApi) {
    fun load(): SolutionsData {
        val root = api.get("solutions?limit=100")
        val data = root.getJSONArray("data")
        val meta = root.getJSONObject("meta")
        return SolutionsData(List(data.length()) { mapSolution(data.getJSONObject(it)) },
            if (meta.has("total_high_impact_objects") && !meta.isNull("total_high_impact_objects"))
                meta.getInt("total_high_impact_objects") else null)
    }
}
internal fun mapSolution(item: JSONObject) = SolutionRecord(
    item.text("name"), item.text("company_name"), severity(item.text("priority")),
    item.text("impact_score").ifBlank { "No disponible" },
    item.text("users_uniquely_blocked").ifBlank { "No disponible" },
    item.text("users_in_path").ifBlank { "No disponible" }, item.flag("targets_tier_zero"),
    item.text("recommendation").ifBlank { "Recomendación no disponible" },
    item.text("object_id"),item.text("object_type"),item.text("company_id"),item.text("ingestion_id"),
    if(item.has("rank") && !item.isNull("rank")) item.getInt("rank") else null
)
