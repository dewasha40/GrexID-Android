package com.grexid.securityexplorer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.grexid.securityexplorer.app.*
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.features.alerts.ui.AlertDetailState
import com.grexid.securityexplorer.features.settings.model.*
import com.grexid.securityexplorer.features.testing.TestScenarios
import com.grexid.securityexplorer.ui.theme.GrexIDSecurityExplorerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AlertSettingsUiTests {
    @get:Rule val compose = createComposeRule()
    @Test fun englishSettingsAndApiSwitchAreVisible() {
        val prefs = AppPreferences(language = "en")
        var changed: AppPreferences? = null
        compose.setContent { GrexIDSecurityExplorerTheme {
            AppScreen(AppUiState(false, TestScenarios.snapshot(prefs), preferences = prefs), {}, onPreferences = { changed = it }) } }
        compose.onNodeWithText("Settings").performClick()
        compose.onNodeWithTag("main-content").performScrollToNode(hasText("Allow API access"))
        compose.onNodeWithTag("api-permission").performClick()
        compose.runOnIdle { assertEquals(false, changed!!.apiAllowed) }
    }
    @Test fun testModeIsClearlyMarkedAndHasNotificationAction() {
        val prefs = AppPreferences(testEnabled = true)
        compose.setContent { GrexIDSecurityExplorerTheme {
            AppScreen(AppUiState(false, TestScenarios.snapshot(prefs), preferences = prefs), {}) } }
        compose.onAllNodesWithText("TEST").onFirst().assertExists()
        compose.onNodeWithText("Ajustes").performClick()
        compose.onNodeWithTag("main-content").performScrollToNode(hasTestTag("test-notification"))
        compose.onNodeWithTag("test-notification").performClick()
        compose.onNodeWithText("TEST · Aviso de prueba").assertIsDisplayed()
    }
    @Test fun alertCardOpensItsOwnIdentifier() {
        val prefs = AppPreferences()
        val snapshot = TestScenarios.snapshot(prefs)
        val alert = snapshot.alerts.value!!.first()
        var opened: String? = null
        compose.setContent { GrexIDSecurityExplorerTheme { AppScreen(AppUiState(false, snapshot), {}, onAlertOpen = { opened = it }) } }
        compose.onNodeWithTag("main-content").performScrollToNode(hasTestTag("alert-card-${alert.id}"))
        compose.onNodeWithTag("alert-card-${alert.id}").performClick()
        compose.runOnIdle { assertEquals(alert.id, opened) }
    }
    @Test fun detailShowsActualModelAndReturnsToList() {
        var detail by mutableStateOf(AlertDetailState("fixture", false, Fetch(value = TestScenarios.detail("fixture"))))
        compose.setContent { GrexIDSecurityExplorerTheme { AppScreen(AppUiState(false, TestScenarios.snapshot(AppPreferences())), {},
            detail = detail, onDetailClose = { detail = AlertDetailState() }) } }
        compose.onNodeWithText("TEST · Synthetic alert detail").assertIsDisplayed()
        compose.onNodeWithText("Volver").performClick()
        compose.onNodeWithTag("alert-detail").assertDoesNotExist()
    }
}
