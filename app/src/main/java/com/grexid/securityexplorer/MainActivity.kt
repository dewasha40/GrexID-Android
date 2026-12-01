package com.grexid.securityexplorer
import android.Manifest
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat
import com.grexid.securityexplorer.features.settings.model.AppTheme
import com.grexid.securityexplorer.features.settings.data.LauncherIconController
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.*
import com.grexid.securityexplorer.features.settings.data.AndroidCredentialStore
import com.grexid.securityexplorer.features.settings.ui.CredentialUiState
import com.grexid.securityexplorer.core.network.NetworkDiagnostics
import com.grexid.securityexplorer.core.network.validateApiKey
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.grexid.securityexplorer.app.*
import com.grexid.securityexplorer.data.FileSnapshotStore
import com.grexid.securityexplorer.features.alerts.data.FileAlertDetailCache
import com.grexid.securityexplorer.features.alerts.ui.AlertDetailViewModel
import com.grexid.securityexplorer.features.settings.data.AndroidPreferencesStore
import com.grexid.securityexplorer.features.testing.TestNotifications
import com.grexid.securityexplorer.features.graph.ui.GraphViewModel
import com.grexid.securityexplorer.features.graph.data.FileGraphCache
import com.grexid.securityexplorer.ui.theme.GrexIDSecurityExplorerTheme
import com.grexid.securityexplorer.features.solutions.ui.SolutionDetailViewModel
import com.grexid.securityexplorer.features.solutions.data.FileSolutionDetailCache
import java.io.File

class MainActivity : ComponentActivity() {
    private lateinit var credentialStore: AndroidCredentialStore
    private lateinit var container: AppContainer
    private var credentialState by mutableStateOf(CredentialUiState())
    private var credentialChange: Job? = null
    private lateinit var model: AppViewModel
    private lateinit var detailModel: AlertDetailViewModel
    private lateinit var directoryModel:com.grexid.securityexplorer.features.directory.ui.DirectoryDetailViewModel
    private lateinit var findingModel:com.grexid.securityexplorer.features.compliance.ui.FindingDetailViewModel
    private lateinit var solutionModel: SolutionDetailViewModel
    private lateinit var graphModel: GraphViewModel
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) postTestNotification() else {
            val english = model.state.value.preferences.language == "en"
            Toast.makeText(this, if (english) "Notification permission denied. In-app notices remain available."
                else "Permiso de notificaciones denegado. Los avisos dentro de la app siguen disponibles.", Toast.LENGTH_LONG).show()
        }
    }
    override fun onStart() { super.onStart(); model.startMonitoring() }
    override fun onStop() { model.stopMonitoring(); super.onStop() }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val options = AndroidPreferencesStore(this)
        val runtime = ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = AppRuntime(applicationContext) as T
        })[AppRuntime::class.java]
        credentialStore = runtime.credentials
        credentialState = CredentialUiState(configured = credentialStore.isConfigured())
        container = runtime.container
        val cache = FileAlertDetailCache(File(noBackupFilesDir, "grex/alert-details"))
        val provider = ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = when (modelClass) {
                AppViewModel::class.java -> AppViewModel(container.snapshots,
                    FileSnapshotStore(File(noBackupFilesDir, "grex/snapshot-v1.json")), alertUpdates = container.alertUpdates,
                    preferencesStore = options, onAccessChanged = container::applyPreferences) as T
                AlertDetailViewModel::class.java -> AlertDetailViewModel(container.alertDetails(cache, options)) as T
                com.grexid.securityexplorer.features.compliance.ui.FindingDetailViewModel::class.java -> com.grexid.securityexplorer.features.compliance.ui.FindingDetailViewModel(container.findingDetails(
                    com.grexid.securityexplorer.features.compliance.data.FileFindingDetailCache(File(noBackupFilesDir,"grex/finding-details")),options)) as T
                GraphViewModel::class.java -> GraphViewModel(container.graph(FileGraphCache(File(noBackupFilesDir, "grex/graphs")), options)) as T
                SolutionDetailViewModel::class.java -> SolutionDetailViewModel(container.solutionDetails(
                    FileSolutionDetailCache(File(noBackupFilesDir,"grex/solution-details")),options)) as T
                com.grexid.securityexplorer.features.directory.ui.DirectoryDetailViewModel::class.java -> com.grexid.securityexplorer.features.directory.ui.DirectoryDetailViewModel(container.directoryDetails(
                    com.grexid.securityexplorer.features.directory.data.FileDirectoryDetailCache(File(noBackupFilesDir,"grex/directory-details")),options,
                    FileSolutionDetailCache(File(noBackupFilesDir,"grex/solution-details")),com.grexid.securityexplorer.features.compliance.data.FileFindingDetailCache(File(noBackupFilesDir,"grex/finding-details"))),
                    routeSource=com.grexid.securityexplorer.features.directory.data.ApiDirectoryRoutesSource(container.graph(FileGraphCache(File(noBackupFilesDir,"grex/graphs")),options))) as T
                else -> error("Unknown ViewModel")
            }
        })
        model = provider[AppViewModel::class.java]
        detailModel = provider[AlertDetailViewModel::class.java]
        graphModel = provider[GraphViewModel::class.java]
        solutionModel = provider[SolutionDetailViewModel::class.java]
        findingModel=provider[com.grexid.securityexplorer.features.compliance.ui.FindingDetailViewModel::class.java]
        directoryModel=provider[com.grexid.securityexplorer.features.directory.ui.DirectoryDetailViewModel::class.java]
        setContent {
            val state by model.state.collectAsState()
            val detail by detailModel.state.collectAsState()
            val graph by graphModel.state.collectAsState()
            val directory by directoryModel.state.collectAsState()
            val solution by solutionModel.state.collectAsState()
            val finding by findingModel.state.collectAsState()
            val dark = state.preferences.theme == AppTheme.DARK
            SideEffect {
                val bars = WindowCompat.getInsetsController(window, window.decorView)
                bars.isAppearanceLightStatusBars = !dark
                bars.isAppearanceLightNavigationBars = !dark
            }
            LaunchedEffect(state.preferences.theme) {
                try { withContext(Dispatchers.IO) { LauncherIconController(applicationContext).apply(state.preferences.theme) } }
                catch (_: Exception) { Toast.makeText(this@MainActivity,
                    if (state.preferences.language == "en") "Could not update the launcher icon." else "No se pudo actualizar el icono del lanzador.", Toast.LENGTH_LONG).show() }
            }
            GrexIDSecurityExplorerTheme(darkTheme = dark, accentColor = state.preferences.accentColor, tabColor = state.preferences.tabColor) {
                AppScreen(state, model::refresh, detail, detailModel::open, detailModel::close, detailModel::retry,
                    onPreferences = { if (!credentialState.busy) {
                        val old = model.state.value.preferences
                        if (old.copy(language = it.language, theme = it.theme, accentColor = it.accentColor, tabColor = it.tabColor, halosEnabled = it.halosEnabled) != it) graphModel.clear()
                        detailModel.close(); solutionModel.close(); directoryModel.close(); findingModel.close(); model.updatePreferences(it)
                    } },
                    onTestNotification = {
                        if (Build.VERSION.SDK_INT >= 33 && !TestNotifications(this).hasPermission())
                            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else postTestNotification()
                    }, onConnectionCheck = model::checkConnection, credentialState = credentialState,
                    onCredentialSave = { changeCredential(it) }, onCredentialRemove = { changeCredential(null) }, graphState = graph, onGraphLoad = { if (!credentialState.busy) {
                        if(graphModel.state.value.loading && graphModel.state.value.query!=it)graphModel.clear()
                        graphModel.load(it)
                    } },
                    solutionDetail=solution,onSolutionOpen={if(!credentialState.busy)solutionModel.open(it)},
                    onSolutionClose=solutionModel::close,onSolutionRetry=solutionModel::retry,
                    directoryDetail=directory,onDirectoryOpen={if(!credentialState.busy)directoryModel.open(it)},onDirectoryClose=directoryModel::close,onDirectoryRetry=directoryModel::retry,
                    findingDetail=finding,onFindingOpen={if(!credentialState.busy)findingModel.open(it)},onFindingClose=findingModel::close,onFindingRetry=findingModel::retry,onFindingPage=findingModel::load)
            }
        }
    }
    private fun changeCredential(value: String?) {
        if (credentialChange?.isActive == true) return
        try { value?.let(::validateApiKey) } catch (_: Exception) {
            credentialState = credentialState.copy(error = "Introduce una clave API de GrexID válida."); return
        }
        container.pauseAccess(); model.pauseConnection(); detailModel.close(); solutionModel.close(); directoryModel.close(); findingModel.close(); graphModel.clear()
        credentialState = credentialState.copy(busy = true, error = null)
        credentialChange = lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val cache = File(noBackupFilesDir, "grex").canonicalFile
                    check(cache.parentFile == noBackupFilesDir.canonicalFile && cache.name == "grex")
                    check(!cache.exists() || cache.deleteRecursively()) { "Cache removal failed" }
                    if (value == null) credentialStore.remove() else credentialStore.save(value)
                }
                NetworkDiagnostics.clear()
                credentialState = CredentialUiState(configured = credentialStore.isConfigured())
                container.applyPreferences(model.state.value.preferences)
                model.resetConnection()
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) {
                // Fail closed: do not combine old data with a changed credential after a storage failure.
                credentialState = CredentialUiState(configured = credentialStore.isConfigured(),
                    error = "No se pudo completar el cambio de clave. Reinicia la app y vuelve a intentarlo.")
            }
        }
    }
    private fun postTestNotification() {
        val preferences = model.state.value.preferences
        if (!preferences.testEnabled) return
        if (!TestNotifications(this).post(preferences.language, preferences.scenario, preferences.seed)) Toast.makeText(this,
            if (preferences.language == "en") "Android notifications are disabled in system settings."
            else "Las notificaciones de Android están desactivadas en los ajustes del sistema.", Toast.LENGTH_LONG).show()
    }
}

