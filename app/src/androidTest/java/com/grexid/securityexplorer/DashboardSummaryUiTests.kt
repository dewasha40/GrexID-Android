package com.grexid.securityexplorer
import androidx.compose.runtime.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.features.overview.ui.TopSolutionsSummary
import com.grexid.securityexplorer.features.compliance.model.*
import com.grexid.securityexplorer.features.compliance.ui.ComplianceSummary
import com.grexid.securityexplorer.features.solutions.model.*
import com.grexid.securityexplorer.ui.theme.GrexIDSecurityExplorerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
class DashboardSummaryUiTests {
    @get:Rule val compose=createComposeRule()
    private fun solution(rank:Int)=SolutionRecord("TEST Solution $rank","TEST","ALTO","20","2","3",false,"TEST","$rank","ace","c","i",rank)
    private fun finding(id:String,status:String)=ComplianceFinding(id,"check","Password Never Expires","password",status,"critical",1,10,10.0,"c","TEST","i")
    @Test fun topThreePreservesServerOrderAndOpensDetailAndAll() {
        var opened:SolutionKey?=null;var all=false
        val rows=listOf(solution(9),solution(1),solution(7),solution(2))
        compose.setContent{GrexIDSecurityExplorerTheme{LazyColumn{item{TopSolutionsSummary(Fetch(value=SolutionsData(rows,4)),false,{opened=it},{all=true})}}}}
        compose.onNodeWithTag("top-solution-1").performClick()
        compose.runOnIdle{assertEquals(rows.first().detailKey(),opened)}
        compose.onNodeWithText("TEST Solution 2").assertDoesNotExist()
        compose.onNodeWithTag("top-solutions-view-all").performScrollTo().performClick()
        compose.runOnIdle{assertTrue(all)}
    }
    @Test fun missingSolutionsCannotOpenInventedDetail() {
        compose.setContent{GrexIDSecurityExplorerTheme{TopSolutionsSummary(Fetch(error="Offline"),false,{error("No invented detail")},{})}}
        compose.onNodeWithTag("top-solution-1").assertDoesNotExist()
        compose.onNodeWithText("No hay datos de soluciones disponibles.").assertExists()
    }
    @Test fun complianceShowsSimpleCountsAndFilterWithoutWeightedScore() {
        compose.setContent{GrexIDSecurityExplorerTheme{ComplianceSummary(Fetch(value=listOf(finding("1","pass"),finding("2","fail"))),false)}}
        compose.onNodeWithTag("compliance-passed-count").assertTextEquals("1 de 2 controles superados")
        compose.onNodeWithTag("compliance-view-checks").performClick()
        compose.onNodeWithTag("compliance-checks-dialog").assertExists()
        compose.onNodeWithTag("compliance-filter-failed").performClick()
        compose.onNodeWithText("1 controles").assertExists()
        compose.onNodeWithText("Contraseñas sin caducidad").assertIsDisplayed()
        compose.onNodeWithText("69 %").assertDoesNotExist()
    }
    @Test fun unavailableComplianceIsNotReportedAsZeroFailures() {
        compose.setContent{GrexIDSecurityExplorerTheme{ComplianceSummary(Fetch(error="HTTP 403"),false)}}
        compose.onNodeWithTag("compliance-passed-count").assertDoesNotExist()
        compose.onNodeWithTag("compliance-view-checks").assertIsNotEnabled()
        compose.onNodeWithText("HTTP 403").assertIsDisplayed()
    }
}
