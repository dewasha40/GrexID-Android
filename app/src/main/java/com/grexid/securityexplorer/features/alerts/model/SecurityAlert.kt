package com.grexid.securityexplorer.features.alerts.model
internal data class SecurityAlert(val title: String, val description: String, val severity: String,
    val id: String = "", val companyId: String = "", val status: String = "", val entityId:String="", val entityType:String="")
