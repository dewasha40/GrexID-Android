package com.grexid.securityexplorer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.grexid.securityexplorer.core.ui.LocalGrexPalette
import com.grexid.securityexplorer.features.graph.data.GraphFixtures
import com.grexid.securityexplorer.features.graph.model.GraphQuery
import com.grexid.securityexplorer.features.graph.ui.GraphViewer
import com.grexid.securityexplorer.features.settings.model.AppPreferences
import com.grexid.securityexplorer.features.solutions.data.SolutionDetailFixtures
import com.grexid.securityexplorer.features.solutions.model.*
import com.grexid.securityexplorer.features.solutions.ui.*
import com.grexid.securityexplorer.ui.theme.GrexIDSecurityExplorerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
class GraphAndAffectedClarityUiTests {
    @get:Rule val compose=createComposeRule()
    @Test fun legendUsesTheSameColorsAsTheNodes(){
        val graph=GraphFixtures.result(GraphQuery("fixture","source","target"),AppPreferences()).value!!
        var neutral=Color.Unspecified;var red=Color.Unspecified
        compose.setContent{GrexIDSecurityExplorerTheme{
            val p=LocalGrexPalette.current;SideEffect{neutral=p.muted;red=p.red}
            GraphViewer(graph,Modifier.fillMaxSize())
        }}
        val text=compose.onNodeWithTag("graph-color-legend").fetchSemanticsNode().config[SemanticsProperties.Text].single()
        for((label,color) in listOf("Azul: origen" to Color(0xFF38BDF8),"Gris: intermedio" to neutral,"Rojo: destino" to red)){
            val start=text.text.indexOf(label)
            assertTrue(start>=0);assertTrue(text.spanStyles.any{it.start<=start && it.end>=start+label.length && it.item.color==color})
        }
    }
    @Test fun graphFiltersAndZoomReflectVisibleState(){
        val graph=GraphFixtures.result(GraphQuery("fixture","source","target"),AppPreferences()).value!!
        compose.setContent{GrexIDSecurityExplorerTheme{GraphViewer(graph,Modifier.fillMaxSize())}}
        compose.onNodeWithTag("graph-zoom-percent").assertTextEquals("100 %")
        compose.onNodeWithTag("graph-zoom-in").performClick()
        compose.onNodeWithTag("graph-zoom-percent").assertTextEquals("140 %")
        compose.onNodeWithTag("graph-center").performClick()
        compose.onNodeWithTag("graph-zoom-percent").assertTextEquals("100 %")
        compose.onNodeWithTag("graph-toggle-users").performClick()
        compose.onNodeWithText("2/4 nodos visibles").assertExists()
        compose.onNodeWithTag("graph-toggle-groups").performClick()
        compose.onNodeWithText("0/4 nodos visibles").assertExists()
        compose.onNodeWithTag("graph-toggle-users").performClick()
        compose.onNodeWithText("2/4 nodos visibles").assertExists()
        compose.onNodeWithTag("graph-export-jpeg").assertIsEnabled()
    }
    @Test fun affectedCountsExplainObjectsAndWhereTheListComesFrom(){
        val key=SolutionKey("ace","test-solution","test-company","TEST-ingestion")
        val base=SolutionDetailFixtures.result(key,AppPreferences(testEnabled=true))
        val result=base.copy(value=base.value!!.copy(blocked=List(22){AffectedIdentity("$it","TEST User $it","user","")},blockedTotal=22))
        compose.setContent{GrexIDSecurityExplorerTheme{SolutionDetailDialog(SolutionDetailState(key,false,result),{},{},{})}}
        compose.onNodeWithTag("solution-detail-content").performScrollToNode(hasText("Identidades cuya única ruta DA se interrumpe: 22"))
        compose.onNodeWithText("Identidades cuya única ruta DA se interrumpe: 22").assertIsDisplayed()
        compose.onNodeWithTag("solution-detail-content").performScrollToNode(hasText("Identidades incluidas en la lista enviada por GrexID: 22.\nDesglose: 22 cuentas de usuario."))
        compose.onNodeWithText("Identidades incluidas en la lista enviada por GrexID: 22.\nDesglose: 22 cuentas de usuario.").assertIsDisplayed()
    }
}
