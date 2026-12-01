package com.grexid.securityexplorer.app
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grexid.securityexplorer.core.ui.*
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import com.grexid.securityexplorer.features.overview.ui.overviewContent
import com.grexid.securityexplorer.features.directory.ui.*
import com.grexid.securityexplorer.features.directory.model.DirectoryKey
import com.grexid.securityexplorer.features.solutions.ui.*
import com.grexid.securityexplorer.features.solutions.model.SolutionKey
import com.grexid.securityexplorer.features.settings.ui.settingsContent
import com.grexid.securityexplorer.features.settings.ui.settingsOptions
import com.grexid.securityexplorer.features.settings.ui.ApiKeySettings
import com.grexid.securityexplorer.features.settings.ui.CredentialUiState
import com.grexid.securityexplorer.features.settings.model.AppPreferences
import com.grexid.securityexplorer.features.alerts.ui.*
import com.grexid.securityexplorer.core.network.NetworkDiagnostics
import com.grexid.securityexplorer.features.graph.ui.*
import com.grexid.securityexplorer.features.graph.model.GraphQuery
import com.grexid.securityexplorer.features.directory.model.DirectoryFilter
@Composable
internal fun AppScreen(state: AppUiState, onRefresh: () -> Unit,
    detail: AlertDetailState = AlertDetailState(), onAlertOpen: (String) -> Unit = {},
    onDetailClose: () -> Unit = {}, onDetailRetry: () -> Unit = {},
    onPreferences: (AppPreferences) -> Unit = {}, onTestNotification: () -> Unit = {},
    onConnectionCheck: () -> Unit = {}, credentialState: CredentialUiState = CredentialUiState(),
    onCredentialSave: (String) -> Unit = {}, onCredentialRemove: () -> Unit = {}, graphState: GraphUiState = GraphUiState(), onGraphLoad: (GraphQuery) -> Unit = {},
    solutionDetail:SolutionDetailState=SolutionDetailState(),onSolutionOpen:(SolutionKey)->Unit={},
    onSolutionClose:()->Unit={},onSolutionRetry:()->Unit={},
    directoryDetail:DirectoryDetailState=DirectoryDetailState(),onDirectoryOpen:(DirectoryKey)->Unit={},onDirectoryClose:()->Unit={},onDirectoryRetry:()->Unit={},findingDetail:com.grexid.securityexplorer.features.compliance.ui.FindingDetailState=com.grexid.securityexplorer.features.compliance.ui.FindingDetailState(),
    onFindingOpen:(com.grexid.securityexplorer.features.compliance.model.FindingKey)->Unit={},onFindingClose:()->Unit={},onFindingRetry:()->Unit={},onFindingPage:(com.grexid.securityexplorer.features.compliance.model.FindingQuery)->Unit={}) {
    CompositionLocalProvider(LocalLanguage provides state.preferences.language,
        LocalDataMode provides if (state.preferences.testEnabled) "TEST" else "REAL") {
        AppScreenContent(state, onRefresh, detail, onAlertOpen, onDetailClose, onDetailRetry,
            onPreferences, onTestNotification, onConnectionCheck, credentialState, onCredentialSave, onCredentialRemove, graphState, onGraphLoad, solutionDetail,onSolutionOpen,onSolutionClose,onSolutionRetry,directoryDetail,onDirectoryOpen,onDirectoryClose,onDirectoryRetry,findingDetail,onFindingOpen,onFindingClose,onFindingRetry,onFindingPage)
    }
}
@Composable
private fun AppScreenContent(state: AppUiState, onRefresh: () -> Unit, detail: AlertDetailState,
    onAlertOpen: (String) -> Unit, onDetailClose: () -> Unit, onDetailRetry: () -> Unit,
    onPreferences: (AppPreferences) -> Unit, onTestNotification: () -> Unit, onConnectionCheck: () -> Unit,
    credentialState: CredentialUiState, onCredentialSave: (String) -> Unit, onCredentialRemove: () -> Unit, graphState: GraphUiState, onGraphLoad: (GraphQuery) -> Unit,
    solutionDetail:SolutionDetailState,onSolutionOpen:(SolutionKey)->Unit,onSolutionClose:()->Unit,onSolutionRetry:()->Unit,
    directoryDetail:DirectoryDetailState,onDirectoryOpen:(DirectoryKey)->Unit,onDirectoryClose:()->Unit,onDirectoryRetry:()->Unit,
    findingDetail:com.grexid.securityexplorer.features.compliance.ui.FindingDetailState,onFindingOpen:(com.grexid.securityexplorer.features.compliance.model.FindingKey)->Unit,onFindingClose:()->Unit,onFindingRetry:()->Unit,onFindingPage:(com.grexid.securityexplorer.features.compliance.model.FindingQuery)->Unit) {
    com.grexid.securityexplorer.features.compliance.ui.FindingDetailDialog(findingDetail,onFindingClose,onFindingRetry,onFindingPage){key->onFindingClose();onDirectoryOpen(key)}
    AlertDetailDialog(detail, onDetailClose, onDetailRetry)
    var showTestNotice by remember { mutableStateOf(false) }
    if (showTestNotice) AlertDialog(onDismissRequest = { showTestNotice = false }, containerColor = Panel,
        title = { UiText("TEST · " + tr("Aviso de prueba", "Test notice"), color = MainText) },
        text = { UiText(tr("Evento sintético. No es una alerta de GrexID. Se ha solicitado también una notificación de Android.",
            "Synthetic event. This is not a GrexID alert. An Android notification was also requested."), color = Muted) },
        confirmButton = { TextButton(onClick = { showTestNotice = false }) { UiText("Entendido", color = Accent) } })
    var holdAlertRefresh by remember { mutableStateOf(false) }
    LaunchedEffect(state.updatingAlerts, state.manualOffline, state.preferences.testEnabled) {
        if (state.manualOffline || state.preferences.testEnabled) {
            holdAlertRefresh = false
        } else if (state.updatingAlerts) {
            holdAlertRefresh = true
        } else if (holdAlertRefresh) {
            // Keep the visual feedback readable without delaying data delivery.
            kotlinx.coroutines.delay(1_000)
            holdAlertRefresh = false
        }
    }
    val showAlertRefresh = state.updatingAlerts || holdAlertRefresh
    var selectedTab by rememberSaveable { mutableStateOf("Overview") }
    val listState = rememberLazyListState()
    var solutionFilter by rememberSaveable{mutableStateOf("all")}
    var graphDraft by remember{mutableStateOf<GraphQuery?>(null)}
    DirectoryDetailDialog(directoryDetail,state.snapshot?.alerts,onDirectoryClose,onDirectoryRetry,
        {onDirectoryClose();onAlertOpen(it)}, {onDirectoryClose();onSolutionOpen(it)},onGraph={ key ->
            onDirectoryClose();graphDraft=GraphQuery(key.companyId,key.id,"",ingestionId=key.ingestionId);selectedTab="Graph"
        },groups=state.snapshot?.groups?.value.orEmpty(),namesStale=state.snapshot?.groups?.stale==true,
        halosEnabled=state.preferences.halosEnabled,onFinding={onDirectoryClose();onFindingOpen(it)},onIdentity=onDirectoryOpen,onPath={query->graphDraft=null;onDirectoryClose();onGraphLoad(query);selectedTab="Graph"})
    LaunchedEffect(state.preferences.testEnabled,state.preferences.apiAllowed,state.preferences.scenario,state.preferences.seed,credentialState.configured,credentialState.busy){graphDraft=null}
    SolutionDetailDialog(solutionDetail,onSolutionClose,onSolutionRetry){query ->
        graphDraft=null;onSolutionClose();onGraphLoad(query);selectedTab="Graph"
    }
    LaunchedEffect(selectedTab) { listState.scrollToItem(0) }
    var directoryFilter by rememberSaveable { mutableStateOf(DirectoryFilter.ALL) }
    var directoryTab by rememberSaveable { mutableStateOf("Usuarios") }
    var search by rememberSaveable { mutableStateOf("") }
    var showConnectionDialog by rememberSaveable { mutableStateOf(false) }
    var lastWarnedIssue by rememberSaveable { mutableStateOf<String?>(null) }
    var lastMode by rememberSaveable { mutableStateOf("") }
    val mode = "${state.preferences.testEnabled}:${state.preferences.scenario}:${state.preferences.apiAllowed}"
    val issue = if (state.needsWarning) state.connectionReason else null
    LaunchedEffect(issue, mode) {
        if (mode != lastMode) { lastWarnedIssue = null; lastMode = mode }
        if (issue != null && lastWarnedIssue == null) {
            showConnectionDialog = true
            lastWarnedIssue = issue
        }
        else if (state.connected || state.simulatedConnected || state.manualOffline) {
            showConnectionDialog = false
            lastWarnedIssue = null
        }
    }
    if (showConnectionDialog) {
        AlertDialog(onDismissRequest = { showConnectionDialog = false },
            containerColor = Panel, titleContentColor = MainText, textContentColor = Muted,
            title = { UiText(when {
                state.preferences.testEnabled -> if (state.simulatedConnected)
                    tr("TEST · Conexión simulada correcta", "TEST · Simulated connection successful") else tr("TEST · Fallo simulado", "TEST · Simulated failure")
                state.manualOffline -> tr("API desactivada por el usuario", "API access disabled by user")
                state.connected -> "Conexión API correcta"
                state.loading -> "Comprobando conexión"
                state.errors.size in 1..4 -> "Conexión API incompleta"
                else -> "No hay conexión con la API"
            }) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (state.needsWarning) UiText(if (state.hasStoredData)
                        "Los datos podrían estar desactualizados. Puedes continuar viendo la última copia disponible."
                        else "No hay datos guardados para consultar sin conexión.")
                    state.lastDataAt?.let { at -> UiText("Datos guardados desde: " +
                        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ZoneId.systemDefault()).format(at)) }
                    UiText(state.connectionReason)
                    if (!state.preferences.testEnabled && !state.manualOffline && state.connected) {
                        val latest = NetworkDiagnostics.recent().lastOrNull { it.status == 200 }
                        latest?.let { measurement ->
                            UiText(tr("Petición HTTP app → GrexID: ${measurement.durationMs} ms",
                                "App → GrexID HTTP request: ${measurement.durationMs} ms"))
                            measurement.upstreamDurationMs?.let { ms -> UiText(tr("Backend → GrexID: ${ms.toInt()} ms", "Backend → GrexID: ${ms.toInt()} ms")) }
                            UiText(tr("Incluye red y procesamiento; no es un ping ICMP.", "Includes network and processing; this is not an ICMP ping."))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showConnectionDialog = false }) { UiText("Entendido", color = Accent) } },
            dismissButton = { TextButton(onClick = { showConnectionDialog = false; if (state.connected) onConnectionCheck() else onRefresh() }, enabled = !state.loading) {
                UiText(if (state.connected) tr("Comprobar de nuevo", "Check again") else "Reintentar", color = Accent) } })
    }
    val snapshot = state.snapshot
    val loading = state.loading
    val loadError = state.loadError
    Scaffold(containerColor = Background, bottomBar = {
        Column {
            if (state.preferences.testEnabled) UiText(tr("TEST · DATOS SIMULADOS", "TEST · SIMULATED DATA"),
                color = Orange, modifier = Modifier.fillMaxWidth().background(Panel).padding(8.dp))
            NavigationBar(containerColor = Panel) {
            listOf("Overview", "Explorer", "Graph", "Solutions", "Settings").forEach { tab ->
                NavigationBarItem(selected = selectedTab == tab, onClick = { selectedTab = tab }, modifier = Modifier.testTag("nav-$tab"),
                    icon = { UiText(when (tab) { "Overview" -> "⌂"; "Explorer" -> "◎"; "Graph" -> "◇"; "Solutions" -> "✓"; else -> "⚙" }, fontSize = 20.sp) },
                    label = { UiText(when (tab) { "Overview" -> "Inicio"; "Explorer" -> tr("Directorio", "Directory"); "Graph" -> tr("Grafo", "Graph"); "Solutions" -> "Soluciones"; else -> "Ajustes" }) },
                    colors = NavigationBarItemDefaults.colors(selectedIconColor = LocalGrexPalette.current.navigationAccent, selectedTextColor = LocalGrexPalette.current.navigationAccent,
                        indicatorColor = LocalGrexPalette.current.navigationSelected, unselectedIconColor = Muted, unselectedTextColor = Muted))
            }
        }
        }
    }) { padding ->
        LazyColumn(state = listState, modifier = Modifier.testTag("main-content").fillMaxSize().background(Background).padding(padding),
            contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item { Header(state.connected || state.simulatedConnected, state.loading || showAlertRefresh,
                label = if (state.preferences.testEnabled) tr("CONEXIÓN SIMULADA", "SIMULATED CONNECTION") else if (showAlertRefresh) tr("ACTUALIZANDO ALERTAS…", "UPDATING ALERTS…") else tr("CONEXIÓN API"),
                disabled = state.manualOffline) { showConnectionDialog = true; onConnectionCheck() } }
            item {
                if (state.preferences.testEnabled) InfoPanel("TEST", tr("Todos los datos son simulados. No se consulta GrexID."))
                else if (state.manualOffline) InfoPanel(tr("MODO OFFLINE", "OFFLINE MODE"), tr("API desactivada por el usuario. Solo datos guardados."))
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (loading) CircularProgressIndicator(color = Accent, modifier = Modifier.size(24.dp))
                    if (state.needsWarning) {
                        UiText("Datos no actualizados · toca CONEXIÓN API para ver el motivo", color = Red, fontSize = 12.sp)
                    }
                    state.storageWarning?.let { UiText(it, color = Orange, fontSize = 12.sp) }
                    state.lastDataAt?.let { at ->
                        UiText("Últimos datos disponibles desde: " + DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
                            .withZone(ZoneId.systemDefault()).format(at), color = Muted, fontSize = 11.sp)
                    }
                    snapshot?.alerts?.fetchedAt?.let { at ->
                        UiText(tr(if (snapshot.alerts.stale) "Última copia de alertas: " else "Alertas actualizadas: ",
                            if (snapshot.alerts.stale) "Last saved alerts: " else "Alerts refreshed: ") +
                            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ZoneId.systemDefault()).format(at), color = Muted, fontSize = 11.sp)
                    }
                    snapshot?.let { data ->
                        UiText("Consulta: " + DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
                            .withZone(ZoneId.systemDefault()).format(data.fetchedAt), color = Muted, fontSize = 11.sp)
                    }
                    loadError?.let { UiText(it, color = Red) }
                    Button(onClick = onRefresh, enabled = !loading && !state.updatingAlerts,
                        modifier = Modifier.testTag("refresh-data")) { UiText("Actualizar datos") }
                }
            }
            when (selectedTab) {
                "Overview" -> overviewContent(snapshot, loading, onAlertOpen, halosEnabled = state.preferences.halosEnabled,onSolutionOpen=onSolutionOpen,onAllSolutions={solutionFilter="all";selectedTab="Solutions"},onFindingOpen=onFindingOpen) { action ->
                    directoryTab = if (action == "groups" || action == "tier0") "Grupos" else "Usuarios"
                    directoryFilter = when(action) { "tier0" -> DirectoryFilter.TIER_ZERO; "da" -> DirectoryFilter.DA_PATH; else -> DirectoryFilter.ALL }
                    search = ""; selectedTab = "Explorer"
                }
                "Graph" -> item { key(graphDraft) { GraphPanel(snapshot, state.preferences, if(graphDraft!=null)GraphUiState(query=graphDraft) else graphState, { graphDraft=null;onGraphLoad(it) }) } }
                "Explorer" -> directoryContent(snapshot?.users, snapshot?.groups, loading, directoryTab, search,
                    onDirectoryTab = { directoryTab = it; directoryFilter = DirectoryFilter.ALL }, onSearch = { search = it },
                    filter = directoryFilter, onFilter = { directoryFilter = it },onOpen=onDirectoryOpen)
                "Solutions" -> solutionsContent(snapshot?.solutions, loading,onSolutionOpen,solutionFilter,{solutionFilter=it})
                else -> {
                    item { ApiKeySettings(credentialState, onCredentialSave, onCredentialRemove) }
                    settingsOptions(state.preferences, onPreferences) { showTestNotice = true; onTestNotification() }
                    settingsContent(snapshot, loading, loadError)
                }
            }
        }
    }
}


