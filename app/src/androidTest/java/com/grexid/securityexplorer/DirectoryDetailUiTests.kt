package com.grexid.securityexplorer
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.grexid.securityexplorer.app.*
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.features.directory.data.*
import com.grexid.securityexplorer.features.directory.model.*
import com.grexid.securityexplorer.features.directory.ui.*
import com.grexid.securityexplorer.features.settings.model.*
import com.grexid.securityexplorer.features.alerts.model.SecurityAlert
import com.grexid.securityexplorer.features.graph.model.GraphQuery
import com.grexid.securityexplorer.features.testing.TestScenarios
import com.grexid.securityexplorer.ui.theme.GrexIDSecurityExplorerTheme
import org.json.JSONObject
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
class DirectoryDetailUiTests {
    @get:Rule val compose=createComposeRule()
    private val key=DirectoryKey(false,"test-user-0","test-company","TEST-ingestion")
    private fun detail()=mapDirectoryDetail(JSONObject("""{"object_id":"test-user-0","company_id":"test-company","ingestion_id":"TEST-ingestion","display_name":"TEST USER","exposure":{"memberships":0,"da_path_via_groups":["TEST GROUP"],"da_path_via_groups_total":40,"da_path_via_groups_truncated":true}}"""),key)
    @Test fun profileDistinguishesUnknownFromZeroAndShowsTruncation(){
        compose.setContent{GrexIDSecurityExplorerTheme{DirectoryDetailDialog(DirectoryDetailState(key,false,Fetch(value=detail(),error="Offline",stale=true)),null,{},{},{},{},{})}}
        compose.onNodeWithText("COPIA GUARDADA · Los datos podrían estar desactualizados.").assertIsDisplayed()
        compose.onNodeWithTag("directory-detail-content").performScrollToNode(hasTestTag("directory-verified-metrics"))
        compose.onAllNodes(hasText("0") and hasAnyAncestor(hasTestTag("directory-verified-metrics")),useUnmergedTree=true).assertCountEquals(1)
        assertTrue(compose.onAllNodesWithText("No evaluado").fetchSemanticsNodes().isNotEmpty())
        compose.onNodeWithTag("directory-detail-content").performScrollToNode(hasText("LISTA LIMITADA · No se han recibido todos los elementos."))
        compose.onNodeWithText("LISTA LIMITADA · No se han recibido todos los elementos.").assertIsDisplayed()
    }
    @Test fun directoryButtonOpensProfileAndGraphOnlyPrefillsSource(){
        val options=AppPreferences(testEnabled=true)
        var selected by mutableStateOf(DirectoryDetailState())
        var submitted:GraphQuery?=null
        compose.setContent{GrexIDSecurityExplorerTheme{AppScreen(AppUiState(false,TestScenarios.snapshot(options),preferences=options),{},
            directoryDetail=selected,onDirectoryOpen={selected=DirectoryDetailState(it,false,Fetch(value=detail()))},onDirectoryClose={selected=DirectoryDetailState()},onGraphLoad={submitted=it})}}
        compose.onNodeWithTag("nav-Explorer").performClick()
        compose.onNodeWithTag("main-content").performScrollToNode(hasTestTag("directory-open-test-user-0"))
        compose.onNodeWithTag("directory-open-test-user-0").performClick()
        compose.onNodeWithTag("directory-detail").assertIsDisplayed()
        compose.onNodeWithTag("directory-detail-content").performScrollToNode(hasTestTag("directory-open-graph"))
        compose.onNodeWithTag("directory-open-graph").performClick()
        compose.onNodeWithTag("directory-detail").assertDoesNotExist()
        compose.onNodeWithTag("nav-Graph").assertIsSelected()
        compose.onNodeWithTag("main-content").performScrollToNode(hasTestTag("graph-source"))
        compose.onNodeWithTag("graph-source").assertTextContains("test-user-0")
        compose.onNodeWithTag("main-content").performScrollToNode(hasTestTag("graph-load"))
        compose.onNodeWithTag("graph-load").assertIsNotEnabled()
        compose.runOnIdle{assertNull(submitted)}
    }
    @Test fun relatedAlertOpensByIdAndExcludesOtherCompanies(){
        val alert=SecurityAlert("TEST related alert","","ALTO","alert-a",key.companyId,"new",key.id,"user")
        var opened=""
        compose.setContent{GrexIDSecurityExplorerTheme{DirectoryDetailDialog(DirectoryDetailState(key,false,Fetch(value=detail())),Fetch(value=listOf(alert,alert.copy(id="other",companyId="other"))),{},{},{opened=it},{},{})}}
        compose.onNodeWithTag("directory-detail-content").performScrollToNode(hasTestTag("alert-card-alert-a"))
        compose.onNodeWithTag("alert-card-other").assertDoesNotExist()
        compose.onNodeWithTag("alert-card-alert-a").performClick()
        compose.runOnIdle{assertEquals("alert-a",opened)}
    }
    @Test fun exposureGroupShowsNameAndNavigatesWithExactScope(){
        val group=com.grexid.securityexplorer.features.directory.model.DirectoryRecord("test-group-0","TEST NAMED GROUP","Company","test.invalid","","20","ALTO",true,false,"2",key.companyId,key.ingestionId)
        val d=detail().copy(exposure=detail().exposure!!.copy(viaGroups=listOf(group.id)))
        var selected:DirectoryKey?=null;var query:GraphQuery?=null
        compose.setContent{GrexIDSecurityExplorerTheme{DirectoryDetailDialog(DirectoryDetailState(key,false,Fetch(value=d)),null,{},{},{},{},{},groups=listOf(group),onIdentity={selected=it},onPath={query=it})}}
        compose.onNodeWithTag("directory-detail-content").performScrollToNode(hasText("TEST NAMED GROUP"))
        compose.onNodeWithText("TEST NAMED GROUP").assertIsDisplayed()
        compose.onNodeWithTag("directory-detail-content").performScrollToNode(hasTestTag("exposure-open-test-group-0"))
        compose.onNodeWithTag("exposure-open-test-group-0").performClick()
        compose.onNodeWithTag("exposure-path-test-group-0").performClick()
        compose.runOnIdle{
            assertEquals(DirectoryKey(true,group.id,key.companyId,key.ingestionId),selected)
            assertEquals(GraphQuery(key.companyId,key.id,group.id,ingestionId=key.ingestionId),query)
        }
    }
    @Test fun otherSnapshotDoesNotSupplyNamesOrNavigation(){
        val group=com.grexid.securityexplorer.features.directory.model.DirectoryRecord("TEST GROUP","WRONG SNAPSHOT NAME","Company","test.invalid","","20","ALTO",true,false,"2",key.companyId,"other-snapshot")
        compose.setContent{GrexIDSecurityExplorerTheme{DirectoryDetailDialog(DirectoryDetailState(key,false,Fetch(value=detail())),null,{},{},{},{},{},groups=listOf(group),onIdentity={error("Wrong identity")},onPath={error("Wrong path")})}}
        compose.onNodeWithTag("directory-detail-content").performScrollToNode(hasText("ID: TEST GROUP\nNombre no disponible en los datos de este análisis."))
        compose.onNodeWithText("WRONG SNAPSHOT NAME").assertDoesNotExist()
        compose.onNodeWithTag("exposure-open-TEST GROUP").assertDoesNotExist()
        compose.onNodeWithTag("exposure-path-TEST GROUP").assertDoesNotExist()
    }
    @Test fun individualRingUsesActualRiskWithoutGlobalPreview() {
        val d=detail().copy(record=detail().record.copy(risk="95.16"))
        compose.setContent{GrexIDSecurityExplorerTheme{DirectorySecurityCard(d,false)}}
        compose.onNodeWithTag("directory-risk-ring").assertExists()
        compose.onNodeWithContentDescription("Riesgo de esta identidad: 95.16 sobre 100").assertExists()
        compose.onNodeWithText("95.16").assertIsDisplayed()
        compose.onNodeWithText("EJEMPLO · SIN API").assertDoesNotExist()
        compose.onNodeWithText("Índice global").assertDoesNotExist()
    }
    @Test fun unavailableRiskDoesNotBecomeZeroOrInventControllers() {
        compose.setContent{GrexIDSecurityExplorerTheme{DirectorySecurityCard(detail(),false)}}
        compose.onNodeWithTag("directory-risk-ring").assertDoesNotExist()
        compose.onNodeWithTag("directory-risk-unavailable").assertExists()
        compose.onNodeWithText("CONTROLADORES").assertDoesNotExist()
        compose.onNodeWithText("SESIONES ACTIVAS").assertDoesNotExist()
    }
    @Test fun routeCardShowsBothDistancesAndOpensExactQueries() {
        val d=detail().copy(record=detail().record.copy(id="S-1-5-21-11-22-33-1000"))
        val (da,tz)=directoryRouteQueries(d)!!
        fun route(q:GraphQuery,hops:Int):DirectoryRoute {
            val g=com.grexid.securityexplorer.features.graph.model.AttackGraph(q.companyId,q.ingestionId,q.sourceId,q.targetId,true,true,1,false,false,true,emptyList(),emptyList(),minPathLength=hops)
            return DirectoryRoute(q,Fetch(value=g))
        }
        var selected:GraphQuery?=null
        compose.setContent{GrexIDSecurityExplorerTheme{DirectoryEscalationCard(d,DirectoryRoutes(route(da,3),route(tz,2)),false,{selected=it})}}
        compose.onNodeWithTag("directory-da-path-hops").assertTextEquals("3 saltos")
        compose.onNodeWithTag("directory-tier0-path-hops").assertTextEquals("2 saltos")
        compose.onNodeWithTag("directory-da-path").performClick()
        compose.runOnIdle{assertEquals(da,selected)}
        compose.onNodeWithTag("directory-tier0-path").performClick()
        compose.runOnIdle{assertEquals(tz,selected)}
    }
    @Test fun observedPermissionsArePartialAndLinkToExactTargetProfile() {
        val d=detail()
        val graph=com.grexid.securityexplorer.features.graph.model.AttackGraph(key.companyId,key.ingestionId,key.id,"g",true,true,1,false,false,true,
            listOf(com.grexid.securityexplorer.features.graph.model.GraphNode("s","Source","user",key.id),com.grexid.securityexplorer.features.graph.model.GraphNode("g","TEST TARGET GROUP","group","g")),
            listOf(com.grexid.securityexplorer.features.graph.model.GraphEdge("e","s","g","GenericWrite","{\"kind\":\"ace\"}")))
        var target:DirectoryKey?=null
        val r=DirectoryRoute(result=Fetch(value=graph))
        compose.setContent{GrexIDSecurityExplorerTheme{DirectoryObservedPermissions(d,DirectoryRoutes(r,r),false,{target=it})}}
        compose.onNodeWithText("TEST TARGET GROUP").assertIsDisplayed()
        compose.onNodeWithText("No informado").assertIsDisplayed()
        compose.onNodeWithText("Observado en: DA / Tier 0").assertIsDisplayed()
        compose.onNodeWithText("Ver ficha del destino").performClick()
        compose.runOnIdle{assertEquals(DirectoryKey(true,"g",key.companyId,key.ingestionId),target)}
    }
}
