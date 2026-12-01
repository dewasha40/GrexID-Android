package com.grexid.securityexplorer.features.alerts.model

internal data class AlertDetail(
    val id: String, val title: String, val company: String, val severity: String, val status: String,
    val ruleType: String, val entity: String, val entityType: String, val assignedTo: String?,
    val createdAt: String?, val acknowledgedAt: String?, val resolvedAt: String?,
    val conditions: String?, val context: String?, val tags: List<String>, val notes: String?
)
