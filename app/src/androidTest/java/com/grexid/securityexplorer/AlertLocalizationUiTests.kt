package com.grexid.securityexplorer
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.grexid.securityexplorer.core.ui.LocalLanguage
import com.grexid.securityexplorer.features.alerts.model.SecurityAlert
import com.grexid.securityexplorer.features.alerts.ui.AlertCard
import com.grexid.securityexplorer.ui.theme.GrexIDSecurityExplorerTheme
import org.junit.Rule
import org.junit.Test
class AlertLocalizationUiTests {
    @get:Rule val compose=createComposeRule()
    private val alert=SecurityAlert("Risk threshold — login","Redil · SYSTEM · new","ALTO",status="new")
    @Test fun spanishCardTranslatesRuleAndState(){
        compose.setContent{GrexIDSecurityExplorerTheme{CompositionLocalProvider(LocalLanguage provides "es"){AlertCard(alert)}}}
        compose.onNodeWithText("Umbral de riesgo — inicio de sesión").assertIsDisplayed()
        compose.onNodeWithText("Redil · SYSTEM · Nueva").assertIsDisplayed()
        compose.onNodeWithText("Risk threshold — login").assertDoesNotExist()
    }
    @Test fun englishCardKeepsOriginalLabels(){
        compose.setContent{GrexIDSecurityExplorerTheme{CompositionLocalProvider(LocalLanguage provides "en"){AlertCard(alert)}}}
        compose.onNodeWithText("Risk threshold — login").assertIsDisplayed()
        compose.onNodeWithText("Redil · SYSTEM · new").assertIsDisplayed()
    }
}
