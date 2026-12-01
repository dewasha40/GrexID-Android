package com.grexid.securityexplorer

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.grexid.securityexplorer.app.*
import com.grexid.securityexplorer.features.settings.model.*
import com.grexid.securityexplorer.features.solutions.data.*
import com.grexid.securityexplorer.features.solutions.model.*
import com.grexid.securityexplorer.features.solutions.ui.*
import com.grexid.securityexplorer.features.graph.model.GraphQuery
import com.grexid.securityexplorer.features.graph.ui.GraphUiState
import com.grexid.securityexplorer.features.testing.TestScenarios
import com.grexid.securityexplorer.ui.theme.GrexIDSecurityExplorerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*

class SolutionDetailUiTests {
    @get:Rule val compose=createComposeRule()
    private val options=AppPreferences(testEnabled=true)
    private val key=SolutionKey("ace","test-solution","test-company","TEST-ingestion")
    @Test fun detailShowsUnevaluatedAndTruncatedInsteadOfSafeOrComplete(){
        val result=SolutionDetailFixtures.result(key,options)
        compose.setContent{GrexIDSecurityExplorerTheme{SolutionDetailDialog(SolutionDetailState(key,false,result),{},{},{})}}
        compose.onNodeWithTag("solution-detail-content").performScrollToNode(hasText("Impacto operativo no evaluado"))
        compose.onNodeWithText("Impacto operativo no evaluado").assertIsDisplayed()
        compose.onNodeWithTag("solution-detail-content").performScrollToNode(hasTestTag("solution-truncated"))
        compose.onNodeWithTag("solution-truncated").assertIsDisplayed()
        compose.onNodeWithText("Evaluación de GrexID: aplicable").assertDoesNotExist()
    }
    @Test fun listOpensDetailAndGraphKeepsItsCompanyAndSnapshot(){
        var detail by mutableStateOf(SolutionDetailState())
        var graph by mutableStateOf(GraphUiState())
        var submitted:GraphQuery?=null
        compose.setContent{GrexIDSecurityExplorerTheme{
            AppScreen(AppUiState(false,TestScenarios.snapshot(options),preferences=options),{},
                solutionDetail=detail,onSolutionOpen={detail=SolutionDetailState(it,false,SolutionDetailFixtures.result(it,options))},
                onSolutionClose={detail=SolutionDetailState()},graphState=graph,onGraphLoad={submitted=it;graph=GraphUiState(query=it)})
        }}
        compose.onNodeWithTag("nav-Solutions").performClick()
        compose.onNodeWithTag("main-content").performScrollToNode(hasTestTag("solution-open-test-solution"))
        compose.onNodeWithTag("solution-open-test-solution").performClick()
        compose.onNodeWithTag("solution-detail").assertIsDisplayed()
        compose.onNodeWithTag("solution-detail-content").performScrollToNode(hasTestTag("solution-open-graph"))
        compose.onNodeWithTag("solution-open-graph").performClick()
        compose.onNodeWithTag("solution-detail").assertDoesNotExist()
        compose.runOnIdle{
            val actual=requireNotNull(submitted)
            assertEquals("test-company",actual.companyId)
            assertEquals("TEST-ingestion",actual.ingestionId)
            assertEquals("test-user-0",actual.sourceId)
            assertEquals("test-group-0",actual.targetId)
        }
        compose.onNodeWithTag("nav-Graph").assertIsSelected()
    }
    @Test fun savedDetailWarnsAndCloseAndRetryRemainAvailable(){
        var closed=0;var retried=0
        val result=SolutionDetailFixtures.result(key,options).copy(stale=true,error="API desactivada por el usuario. Solo datos guardados.")
        compose.setContent{GrexIDSecurityExplorerTheme{SolutionDetailDialog(SolutionDetailState(key,false,result),{closed++},{retried++},{})}}
        compose.onNodeWithText("COPIA GUARDADA · Los datos podrían estar desactualizados.").assertIsDisplayed()
        compose.onNodeWithTag("solution-retry").performClick()
        compose.onNodeWithTag("solution-close").performClick()
        compose.runOnIdle{assertEquals(1,retried);assertEquals(1,closed)}
    }
    @Test fun spanishMessagesHideOriginalUnlessRequested(){
        val result=SolutionDetailFixtures.result(key,options)
        val original="TEST.USER (a user account) holds the GenericWrite permission over TEST.GROUP (a group)."
        val account=RemediationAccount("care",original,"","","","","",emptyList(),"",original)
        val translated=result.copy(value=result.value!!.copy(account=account,operationalAssessed=true))
        compose.setContent{GrexIDSecurityExplorerTheme{SolutionDetailDialog(SolutionDetailState(key,false,translated),{},{},{})}}
        compose.onNodeWithTag("solution-detail-content").performScrollToNode(hasText("TEST.USER (una cuenta de usuario) tiene el permiso GenericWrite sobre TEST.GROUP (un grupo)."))
        compose.onNodeWithText(original).assertDoesNotExist()
        compose.onNodeWithTag("solution-detail-content").performScrollToNode(hasText("Ver texto original (inglés)"))
        compose.onNodeWithText("Ver texto original (inglés)").performClick()
        compose.onNodeWithText(original).assertExists()
    }

}
