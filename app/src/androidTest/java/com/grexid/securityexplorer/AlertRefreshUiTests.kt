package com.grexid.securityexplorer

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.grexid.securityexplorer.app.*
import com.grexid.securityexplorer.features.settings.model.AppPreferences
import com.grexid.securityexplorer.features.testing.TestScenarios
import com.grexid.securityexplorer.ui.theme.GrexIDSecurityExplorerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals

class AlertRefreshUiTests {
    @get:Rule val compose=createComposeRule()
    @Test fun indicatorTracksAlertRefreshAndRefreshButtonInvokesItsAction() {
        var state by mutableStateOf(AppUiState(false,TestScenarios.snapshot(AppPreferences(testEnabled=true))))
        var refreshes=0
        compose.setContent { GrexIDSecurityExplorerTheme { AppScreen(state,{refreshes++}) } }
        compose.onNodeWithTag("header-logo").assertIsDisplayed()
        compose.onNodeWithTag("refresh-data").assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(1,refreshes);state=state.copy(updatingAlerts=true) }
        compose.onNodeWithText("ACTUALIZANDO ALERTAS…").assertIsDisplayed()
        compose.onNodeWithTag("refresh-data").assertIsNotEnabled()
        compose.runOnIdle { state=state.copy(preferences=state.preferences.copy(language="en")) }
        compose.onNodeWithText("UPDATING ALERTS…").assertIsDisplayed()
        compose.runOnIdle { state=state.copy(updatingAlerts=false) }
        compose.onNodeWithText("UPDATING ALERTS…").assertIsDisplayed()
        // The network state has ended, but readable feedback remains for a second.
        compose.waitUntil(timeoutMillis=3_000) {
            compose.onAllNodesWithText("UPDATING ALERTS…").fetchSemanticsNodes().isEmpty()
        }
        compose.onNodeWithText("UPDATING ALERTS…").assertDoesNotExist()
        compose.onNodeWithTag("refresh-data").assertIsEnabled()
    }
}
