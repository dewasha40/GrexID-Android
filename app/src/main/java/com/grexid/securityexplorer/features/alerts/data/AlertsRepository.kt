package com.grexid.securityexplorer.features.alerts.data
import com.grexid.securityexplorer.core.network.*
import com.grexid.securityexplorer.core.model.severity
import com.grexid.securityexplorer.features.alerts.model.SecurityAlert
import org.json.JSONObject

internal class AlertsRepository(private val api: JsonApi) {
    fun load(): List<SecurityAlert> = api.paged("alerts").map(::mapAlert)
}
internal fun mapAlert(item: JSONObject) = SecurityAlert(
    title = item.text("rule_name").ifBlank { "Alerta sin nombre" },
    description = listOf(item.text("company_name"), item.text("matched_entity_name"), item.text("status"))
        .filter { it.isNotBlank() }.joinToString(" · "),
    severity = severity(item.text("criticality")), id = item.text("id"),
    companyId = item.text("company_id"), status = item.text("status"), entityId=item.text("matched_entity_id"), entityType=item.text("matched_entity_type")
)

internal fun interface AlertUpdates { suspend fun load(): com.grexid.securityexplorer.core.model.Fetch<List<SecurityAlert>> }
internal class ApiAlertUpdates(private val repository: AlertsRepository) : AlertUpdates {
    override suspend fun load() = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        com.grexid.securityexplorer.core.model.fetch { repository.load() }
    }
}
