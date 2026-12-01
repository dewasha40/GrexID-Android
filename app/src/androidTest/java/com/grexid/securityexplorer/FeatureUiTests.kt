package com.grexid.securityexplorer

import androidx.compose.ui.test.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.grexid.securityexplorer.app.*
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.data.GrexSnapshot
import com.grexid.securityexplorer.data.mergeSnapshots
import com.grexid.securityexplorer.features.alerts.model.SecurityAlert
import com.grexid.securityexplorer.features.solutions.model.SolutionsData
import com.grexid.securityexplorer.ui.theme.GrexIDSecurityExplorerTheme
import java.time.Instant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Isolated UI tests use synthetic fixtures, never the real backend or API key. */
@RunWith(AndroidJUnit4::class)
class FeatureUiTests {
    @get:Rule val compose = createComposeRule()
    private fun snapshot(alertError: String? = null) = GrexSnapshot(
        alerts = if (alertError != null) Fetch(error = alertError) else Fetch(value = emptyList<SecurityAlert>()),
        users = Fetch(value = emptyList()), groups = Fetch(value = emptyList()),
        solutions = Fetch(value = SolutionsData(emptyList(), 0)), companies = Fetch(value = emptyList()),
        fetchedAt = Instant.parse("2026-01-01T00:00:00Z"))

    @Test fun loadingDisablesRefresh() {
        compose.setContent { GrexIDSecurityExplorerTheme { AppScreen(AppUiState(), {}) } }
        compose.onNodeWithText("CONEXIÓN API").assertIsDisplayed()
        compose.onNodeWithText("Actualizar datos").assertIsNotEnabled()
    }
    @Test fun emptySolutionsAreNotAnError() {
        compose.setContent { GrexIDSecurityExplorerTheme { AppScreen(AppUiState(false, snapshot()), {}) } }
        compose.onNodeWithText("Soluciones").performClick()
        compose.onNodeWithText("No hay soluciones accesibles.").assertIsDisplayed()
    }
    @Test fun permissionFailureKeepsOtherSectionsAvailable() {
        compose.setContent { GrexIDSecurityExplorerTheme {
            AppScreen(AppUiState(false, snapshot("Permiso denegado en fixture")), {}) } }
        compose.onNodeWithText("Conexión API incompleta").assertIsDisplayed()
        compose.onNodeWithText("Entendido").performClick()
        compose.onNodeWithText("Ajustes").performClick()
        compose.onNodeWithTag("main-content").performScrollToNode(hasText("Alertas: Permiso denegado en fixture"))
        compose.onNodeWithText("Alertas: Permiso denegado en fixture").assertIsDisplayed()
        compose.onNodeWithTag("main-content").performScrollToNode(hasText("Soluciones: consulta completada"))
        compose.onNodeWithText("Soluciones: consulta completada").assertIsDisplayed()
    }
    @Test fun refreshCallsTheController() {
        var calls = 0
        compose.setContent { GrexIDSecurityExplorerTheme { AppScreen(AppUiState(false, snapshot()), { calls++ }) } }
        compose.onNodeWithText("Actualizar datos").performClick()
        compose.runOnIdle { org.junit.Assert.assertEquals(1, calls) }
    }

    @Test fun repeatedFailureDoesNotReopenDismissedDialogButReasonStaysAccessible() {
        var state by androidx.compose.runtime.mutableStateOf(AppUiState(false, snapshot("Fallo fixture")))
        compose.setContent { GrexIDSecurityExplorerTheme { AppScreen(state, {}) } }
        compose.onNodeWithText("Entendido").performClick()
        compose.runOnIdle { state = state.copy(loading = true) }
        compose.waitForIdle()
        compose.runOnIdle { state = state.copy(loading = false, loadError = "Motivo actualizado fixture") }
        compose.onNodeWithText("Entendido").assertDoesNotExist()
        compose.onNodeWithText("CONEXIÓN API").performClick()
        compose.onNode(hasText("Motivo actualizado fixture") and hasAnyAncestor(isDialog())).assertIsDisplayed()
    }

    @Test fun offlineDialogWarnsAndCachedDataRemainsReadable() {
        val previous = snapshot().copy(alerts = Fetch(value = listOf(SecurityAlert("Alerta guardada fixture", "synthetic", "ALTO")),
            fetchedAt = Instant.parse("2026-01-01T00:00:00Z")))
        val failed = previous.copy(alerts = Fetch(error = "sin red"), users = Fetch(error = "sin red"),
            groups = Fetch(error = "sin red"), solutions = Fetch(error = "sin red"), companies = Fetch(error = "sin red"))
        compose.setContent { GrexIDSecurityExplorerTheme { AppScreen(AppUiState(false, mergeSnapshots(failed, previous)), {}) } }
        compose.onNodeWithText("No hay conexión con la API").assertIsDisplayed()
        compose.onNodeWithText("Los datos podrían estar desactualizados. Puedes continuar viendo la última copia disponible.").assertIsDisplayed()
        compose.onNodeWithText("Entendido").performClick()
        compose.onNodeWithTag("main-content").performScrollToNode(hasText("Alerta guardada fixture"))
        compose.onNodeWithText("Alerta guardada fixture").assertIsDisplayed()
    }
}



