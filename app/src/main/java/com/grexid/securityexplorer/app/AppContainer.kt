package com.grexid.securityexplorer.app
import com.grexid.securityexplorer.core.network.*
import com.grexid.securityexplorer.data.SnapshotRepository
import com.grexid.securityexplorer.features.alerts.data.*
import com.grexid.securityexplorer.features.settings.model.*
import com.grexid.securityexplorer.features.directory.data.DirectoryRepository
import com.grexid.securityexplorer.features.solutions.data.*
import com.grexid.securityexplorer.features.companies.data.CompaniesRepository

internal class AppContainer(credential: ApiCredential) {
    private val api = DirectGrexApi(credential)
    fun pauseAccess() { api.setEnabled(false) }
    fun applyPreferences(options: AppPreferences) { api.setEnabled(options.apiAllowed && !options.testEnabled) }
    fun alertDetails(cache: AlertDetailCache, preferences: PreferencesStore): AlertDetailSource =
        GatedAlertDetailSource(AlertDetailRepository(api, cache), cache, preferences)
    fun graph(cache:com.grexid.securityexplorer.features.graph.data.GraphCache, preferences:PreferencesStore) =
        com.grexid.securityexplorer.features.graph.data.GraphRepository(api,cache,preferences)
    fun solutionDetails(cache:SolutionDetailCache,preferences:PreferencesStore):SolutionDetailSource =
        SolutionDetailRepository(api,cache,preferences)
    fun directoryDetails(cache:com.grexid.securityexplorer.features.directory.data.DirectoryDetailCache,preferences:PreferencesStore,
        solutions:FileSolutionDetailCache,findings:com.grexid.securityexplorer.features.compliance.data.FileFindingDetailCache)=com.grexid.securityexplorer.features.directory.data.DirectoryDetailRepository(api,cache,preferences,solutions::related,findings::related)
    fun findingDetails(cache:com.grexid.securityexplorer.features.compliance.data.FindingDetailCache,preferences:PreferencesStore)=
        com.grexid.securityexplorer.features.compliance.data.FindingDetailRepository(api,cache,preferences)
    val alertUpdates = ApiAlertUpdates(AlertsRepository(api))
    val connectionProbe = DirectConnectionProbe(api)
    val snapshots = SnapshotRepository(AlertsRepository(api), DirectoryRepository(api),
        SolutionsRepository(api), CompaniesRepository(api),compliance=com.grexid.securityexplorer.features.compliance.data.ComplianceRepository(api))
}
