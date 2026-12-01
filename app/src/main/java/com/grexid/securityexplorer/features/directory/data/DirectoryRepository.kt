package com.grexid.securityexplorer.features.directory.data
import com.grexid.securityexplorer.core.network.*
import com.grexid.securityexplorer.core.model.severity
import com.grexid.securityexplorer.features.directory.model.DirectoryRecord
import org.json.JSONObject

internal class DirectoryRepository(private val api: JsonApi) {
    fun users(): List<DirectoryRecord> = api.paged("users").map { mapDirectory(it, false) }
    fun groups(): List<DirectoryRecord> = api.paged("groups").map { mapDirectory(it, true) }
}
internal fun mapDirectory(item: JSONObject, group: Boolean) = DirectoryRecord(
    id = item.text("object_id"),
    name = item.text("display_name").ifBlank { item.text("name").ifBlank { item.text("object_id") } },
    company = item.text("company_name"), domain = item.text("domain"),
    detail = item.text(if (group) "description" else "email"),
    risk = item.text("overall_risk").ifBlank { "No disponible" },
    priority = severity(item.text("mitigation_priority")), hasPath = item.flag("has_da_path"),
    tierZero = if (group) item.flag("admin_tier_0") else null,
    members = if (group) item.text("members") else "", companyId = item.text("company_id"), ingestionId=item.text("ingestion_id")
)
