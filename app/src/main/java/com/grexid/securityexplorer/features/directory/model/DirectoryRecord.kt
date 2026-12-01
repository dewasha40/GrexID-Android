package com.grexid.securityexplorer.features.directory.model
internal data class DirectoryRecord(
    val id: String, val name: String, val company: String, val domain: String,
    val detail: String, val risk: String, val priority: String,
    val hasPath: Boolean?, val tierZero: Boolean?, val members: String, val companyId: String = "", val ingestionId:String=""
)
