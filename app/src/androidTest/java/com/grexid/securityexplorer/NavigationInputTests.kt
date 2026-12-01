package com.grexid.securityexplorer

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.grexid.securityexplorer.app.*
import com.grexid.securityexplorer.features.testing.TestScenarios
import com.grexid.securityexplorer.features.settings.model.AppPreferences
import com.grexid.securityexplorer.ui.theme.GrexIDSecurityExplorerTheme
import org.junit.Rule
import org.junit.Test

class NavigationInputTests {
    @get:Rule val compose = createComposeRule()
    private fun open() {
        val prefs = AppPreferences(testEnabled = true)
        compose.setContent { GrexIDSecurityExplorerTheme {
            AppScreen(AppUiState(false, TestScenarios.snapshot(prefs), preferences = prefs), {})
        } }
    }
    private fun go(label: String, mouse: Boolean) {
        val item = compose.onNodeWithText(label)
        if (mouse) item.performMouseInput { click() }
        else item.performTouchInput { click() }
        item.assertIsSelected()
    }
    private fun roundTrip(mouse: Boolean) {
        open()
        repeat(2) {
            go("Ajustes", mouse)
            compose.onNodeWithTag("main-content").performScrollToNode(hasText("Modo de pruebas"))
            go("Grafo", mouse)
            compose.onNodeWithTag("main-content").performScrollToNode(hasTestTag("graph-load"))
            go("Inicio", mouse)
            compose.onNodeWithTag("main-content").performTouchInput { swipeUp() }
            go("Directorio", mouse)
            go("Soluciones", mouse)
        }
        go("Inicio", mouse)
    }
    @Test fun navigationRespondsToTouchAfterScrollingEachSection() = roundTrip(false)
    @Test fun navigationRespondsToMouseAfterScrollingEachSection() = roundTrip(true)
}
