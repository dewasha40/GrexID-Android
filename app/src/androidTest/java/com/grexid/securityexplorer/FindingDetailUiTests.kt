package com.grexid.securityexplorer
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.grexid.securityexplorer.features.compliance.model.*
import com.grexid.securityexplorer.features.compliance.ui.*
import com.grexid.securityexplorer.features.directory.model.DirectoryKey
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.ui.theme.GrexIDSecurityExplorerTheme
import org.junit.Test
import org.junit.Rule
import org.junit.Assert.*
class FindingDetailUiTests {
 @get:Rule val compose=createComposeRule()
 private val q=FindingQuery(FindingKey("f","c","i"))
 private fun state()=FindingDetailState(query=q,result=Fetch(value=FindingDetail(
  ComplianceFinding("f","check","Password Never Expires","password","fail","critical",216,219,98.6,"c","TEST","i"),"TEST description","TEST impact","TEST remediation",null,null,emptyList(),
  FindingWindow(listOf(FindingObject("u","TEST User","user",false)),200,0,50,true,200,216,false))))
 @Test fun detailShowsGuidanceAndPartialListAndOpensScopedIdentity() {
  var target:DirectoryKey?=null
  compose.setContent{GrexIDSecurityExplorerTheme{FindingDetailDialog(state(),{},{},{},{target=it})}}
  compose.onNodeWithText("TEST description",substring=true).assertExists()
  compose.onNodeWithTag("finding-detail-content").performScrollToNode(hasTestTag("finding-open-u"))
  compose.onNodeWithTag("finding-open-u").performClick()
  compose.runOnIdle{assertEquals(DirectoryKey(false,"u","c","i"),target)}
 }
 @Test fun filtersResetOffsetAndPagingKeepsScope() {
  var changed:FindingQuery?=null
  compose.setContent{GrexIDSecurityExplorerTheme{FindingDetailDialog(state(),{},{},{changed=it},{})}}
  compose.onNodeWithTag("finding-filter-disabled").performScrollTo().performClick()
  compose.runOnIdle{assertEquals(q.copy(enabled=false),changed)}
  compose.onNodeWithTag("finding-detail-content").performScrollToNode(hasTestTag("finding-next"))
  compose.onNodeWithTag("finding-next").performClick()
  compose.runOnIdle{assertEquals(q.copy(offset=1),changed)}
 }
 @Test fun forbiddenDoesNotShowInventedObjects() {
  compose.setContent{GrexIDSecurityExplorerTheme{FindingDetailDialog(FindingDetailState(query=q,result=Fetch(error="HTTP 403")),{},{},{},{})}}
  compose.onNodeWithText("HTTP 403").assertIsDisplayed()
  compose.onNodeWithTag("finding-next").assertDoesNotExist()
 }
 @Test fun lightThemeKeepsPartialResultsAndUnknownDataReadable() {
  compose.setContent{GrexIDSecurityExplorerTheme(darkTheme=false){FindingDetailDialog(state(),{},{},{},{})}}
  compose.onNodeWithTag("finding-detail-content").performScrollToNode(hasTestTag("finding-filter-all"))
  compose.onNodeWithText("LISTA PARCIAL",substring=true).assertIsDisplayed()
 }
}
