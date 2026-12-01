package com.grexid.securityexplorer.features.compliance.data
import com.grexid.securityexplorer.core.network.*
import com.grexid.securityexplorer.features.compliance.model.ComplianceFinding
import org.json.JSONObject
internal class ComplianceRepository(private val api:JsonApi) {
    fun load():List<ComplianceFinding> {
        val rows=api.paged("findings?source=ad").map(::mapComplianceFinding)
        require(rows.all{it.source=="ad"}){"La respuesta mezcla fuentes de cumplimiento inesperadas."}
        require(rows.map{listOf(it.companyId,it.ingestionId,it.id)}.distinct().size==rows.size){"La respuesta contiene controles duplicados. Actualiza de nuevo."}
        return rows
    }
}
internal fun mapComplianceFinding(j:JSONObject):ComplianceFinding {
    val affected=j.getInt("affected_count");val checked=j.getInt("total_checked");val percent=j.getDouble("percentage")
    require(affected>=0 && checked>=0 && percent.isFinite() && percent in 0.0..100.0)
    require(j.getString("id").isNotBlank() && j.getString("ingestion_id").isNotBlank())
    return ComplianceFinding(j.getString("id"),j.getString("check_id"),j.getString("check_name"),j.getString("category"),
        j.getString("status").lowercase(),j.getString("severity").lowercase(),affected,checked,percent,j.text("company_id"),j.text("company_name"),j.getString("ingestion_id"),j.getString("source"),
        j.optJSONObject("override")?.text("override_type")?.takeIf{it.isNotBlank()})
}
