package com.grexid.securityexplorer
import androidx.compose.ui.test.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.grexid.securityexplorer.app.*
import com.grexid.securityexplorer.features.testing.TestScenarios
import com.grexid.securityexplorer.features.settings.model.*
import com.grexid.securityexplorer.features.graph.data.GraphFixtures
import com.grexid.securityexplorer.features.graph.model.GraphQuery
import com.grexid.securityexplorer.features.graph.ui.*
import com.grexid.securityexplorer.ui.theme.GrexIDSecurityExplorerTheme
import com.grexid.securityexplorer.core.ui.*
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*

class GraphUiTests {
    @get:Rule val compose=createComposeRule()
    private fun overview(){val prefs=AppPreferences(testEnabled=true);compose.setContent{GrexIDSecurityExplorerTheme{AppScreen(AppUiState(false,TestScenarios.snapshot(prefs),preferences=prefs),{})}}}
    @Test fun overviewHeadingIsSpanish(){overview();compose.onNodeWithText("RESUMEN DE SEGURIDAD").assertExists();compose.onNodeWithText("SECURITY OVERVIEW").assertDoesNotExist()}
    @Test fun tierZeroMetricOpensFilteredGroupList(){
        overview();compose.onNodeWithTag("main-content").performScrollToNode(hasTestTag("metric-tier0"))
        compose.onNodeWithTag("metric-tier0").assertHasClickAction().performClick()
        compose.onNodeWithText("Solo Tier 0").assertIsSelected();compose.onNodeWithText("1 objetos del filtro seleccionado").assertExists()
        compose.onNodeWithText("TEST Group 0").assertExists();compose.onNodeWithText("TEST Group 1").assertDoesNotExist()
    }
    @Test fun daMetricOpensFilteredUserList(){
        overview();compose.onNodeWithTag("main-content").performScrollToNode(hasTestTag("metric-da"))
        compose.onNodeWithTag("metric-da").performClick();compose.onNodeWithText("Con ruta DA").assertIsSelected()
        compose.onNodeWithText("3 objetos del filtro seleccionado").assertExists()
    }
    @Test fun graphDoesNotQueryWhileSelectingTab(){
        val prefs=AppPreferences(testEnabled=true);var calls=0
        compose.setContent{GrexIDSecurityExplorerTheme{AppScreen(AppUiState(false,TestScenarios.snapshot(prefs),preferences=prefs),{},onGraphLoad={calls++})}}
        compose.onNodeWithText("Grafo").performClick();compose.onNodeWithTag("main-content").performScrollToNode(hasTestTag("graph-load"))
        compose.onNodeWithTag("graph-load").assertIsNotEnabled();compose.runOnIdle{assertEquals(0,calls)}
    }
    @Test fun graphHasZoomFitAndAccessibleNodeSelection(){
        val q=GraphQuery("test-company","source","target");val graph=GraphFixtures.result(q,AppPreferences()).value!!
        compose.setContent{GrexIDSecurityExplorerTheme{GraphViewer(graph,androidx.compose.ui.Modifier.then(androidx.compose.ui.Modifier))}}
        compose.onNodeWithTag("graph-canvas").assertExists();compose.onNodeWithTag("graph-zoom-in").performClick()
        compose.onNodeWithTag("graph-center").performClick();compose.onNodeWithTag("graph-node-list").performClick()
        compose.onNodeWithText("TEST · 1").performClick();compose.onNodeWithText("ID: source").assertExists()
    }
    @Test fun boundedGraphWarningIsVisible(){
        val q=GraphQuery("test-company","source","target");val prefs=AppPreferences(testEnabled=true)
        val result=GraphFixtures.result(q,prefs);val state=GraphUiState(q,false,result.copy(value=result.value!!.copy(bounded=true)))
        compose.setContent{GrexIDSecurityExplorerTheme{androidx.compose.runtime.CompositionLocalProvider(LocalLanguage provides "es"){
            androidx.compose.foundation.lazy.LazyColumn(modifier=androidx.compose.ui.Modifier.testTag("graph-test-content")) {item {GraphPanel(TestScenarios.snapshot(prefs),prefs,state,{})}}
        }}}
        compose.onNodeWithTag("graph-test-content").performScrollToNode(hasTestTag("graph-bounded"))
        compose.onNodeWithTag("graph-bounded").assertExists()
    }
}

