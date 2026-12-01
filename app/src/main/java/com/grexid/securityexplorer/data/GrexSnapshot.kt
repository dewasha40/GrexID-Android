package com.grexid.securityexplorer.data
import com.grexid.securityexplorer.core.model.*
import com.grexid.securityexplorer.features.alerts.model.SecurityAlert
import com.grexid.securityexplorer.features.directory.model.DirectoryRecord
import com.grexid.securityexplorer.features.solutions.model.SolutionsData
import com.grexid.securityexplorer.features.companies.model.CompanyRecord
import java.time.Instant
internal data class GrexSnapshot(
    val alerts: Fetch<List<SecurityAlert>>, val users: Fetch<List<DirectoryRecord>>,
    val groups: Fetch<List<DirectoryRecord>>, val solutions: Fetch<SolutionsData>,
    val companies: Fetch<List<CompanyRecord>>, val fetchedAt: Instant,
    val compliance: Fetch<List<com.grexid.securityexplorer.features.compliance.model.ComplianceFinding>> = Fetch(error="No hay copia local de esta sección.")
)
