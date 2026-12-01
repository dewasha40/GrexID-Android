package com.grexid.securityexplorer.data
import com.grexid.securityexplorer.core.model.fetch
import com.grexid.securityexplorer.features.alerts.data.AlertsRepository
import com.grexid.securityexplorer.features.directory.data.DirectoryRepository
import com.grexid.securityexplorer.features.solutions.data.SolutionsRepository
import com.grexid.securityexplorer.features.companies.data.CompaniesRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant

internal fun interface SnapshotSource { suspend fun load(): GrexSnapshot }
internal class SnapshotRepository(
    private val alerts: AlertsRepository, private val directory: DirectoryRepository,
    private val solutions: SolutionsRepository, private val companies: CompaniesRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val compliance: com.grexid.securityexplorer.features.compliance.data.ComplianceRepository? = null
) : SnapshotSource {
    override suspend fun load(): GrexSnapshot = withContext(dispatcher) {
        // Independent results: one missing permission must not hide other features.
        val companyResult = fetch { companies.load() }
        val alertResult = fetch { alerts.load() }
        val userResult = fetch { directory.users() }
        val groupResult = fetch { directory.groups() }
        val solutionResult = fetch { solutions.load() }
        val complianceResult = compliance?.let{repository->fetch{repository.load()}}
        GrexSnapshot(alertResult, userResult, groupResult, solutionResult, companyResult, Instant.now(),compliance=complianceResult ?: com.grexid.securityexplorer.core.model.Fetch(error="No hay copia local de esta sección."))
    }
}
