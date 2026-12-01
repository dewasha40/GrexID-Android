package com.grexid.securityexplorer

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.grexid.securityexplorer.core.ui.LocalLanguage
import com.grexid.securityexplorer.features.overview.ui.GlobalRiskIndicator
import com.grexid.securityexplorer.features.overview.ui.AlertSummary
import com.grexid.securityexplorer.core.model.Fetch
import com.grexid.securityexplorer.ui.theme.GrexIDSecurityExplorerTheme
import androidx.compose.ui.graphics.toPixelMap
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class GlobalRiskIndicatorUiTests {
    @get:Rule val compose = createComposeRule()
    @Test fun scoreIsExplicitlyMarkedAsPreviewInSpanish() {
        compose.setContent { GrexIDSecurityExplorerTheme { GlobalRiskIndicator(96.4, preview = true) } }
        compose.onNodeWithText("96.4").assertIsDisplayed()
        compose.onNodeWithText("EJEMPLO · SIN API").assertIsDisplayed()
        compose.onNodeWithText("RIESGO").assertIsDisplayed()
    }
    @Test fun previewHasEnglishLabels() {
        compose.setContent { GrexIDSecurityExplorerTheme(darkTheme = false) {
            CompositionLocalProvider(LocalLanguage provides "en") { GlobalRiskIndicator(96.4, preview = true) }
        } }
        compose.onNodeWithText("RISK").assertIsDisplayed()
        compose.onNodeWithText("Global index").assertIsDisplayed()
        compose.onNodeWithText("PREVIEW · NO API").assertIsDisplayed()
    }
    @Test fun animationKeepsTheCentreFixedAndRespectsTheRingHaloBounds() {
        compose.mainClock.autoAdvance = false
        compose.setContent { GrexIDSecurityExplorerTheme { GlobalRiskIndicator(96.4, preview = true) } }
        compose.mainClock.advanceTimeBy(32)
        val before = compose.onNodeWithTag("global-risk-indicator").captureToImage().toPixelMap()
        compose.mainClock.advanceTimeBy(480)
        val after = compose.onNodeWithTag("global-risk-indicator").captureToImage().toPixelMap()
        val radius = before.width / 2f
        var changed = 0
        var escaped = 0
        var haloChanged = 0
        for (y in 0 until before.width step 2) for (x in 0 until before.width step 2) {
            if (before[x,y] != after[x,y]) {
                changed++
                val distance = kotlin.math.sqrt((x-radius)*(x-radius)+(y-radius)*(y-radius))
                if (distance < radius*.53f || distance > radius*1.03f) escaped++
                if (distance > radius*.77f && distance < radius*.96f) haloChanged++
            }
        }
        assertTrue("The stripes and red pulse must visibly animate", changed > 30)
        assertTrue("The outer halo must visibly pulse beyond the red ring", haloChanged > 15)
        assertEquals("Animation must stay within the ring and its soft halo", 0, escaped)
        compose.onNodeWithText("96.4").assertIsDisplayed()
    }

    @Test fun emptyAlertsGiveTheIndicatorAStaticGreenHalo() {
        compose.mainClock.autoAdvance = false
        compose.setContent { GrexIDSecurityExplorerTheme { AlertSummary(Fetch(value = emptyList())) } }
        compose.mainClock.advanceTimeBy(32)
        val before = compose.onNodeWithTag("global-risk-indicator").captureToImage().toPixelMap()
        compose.mainClock.advanceTimeBy(480)
        val after = compose.onNodeWithTag("global-risk-indicator").captureToImage().toPixelMap()
        val radius = before.width / 2f
        var greenPixels = 0
        var changed = 0
        for (y in 0 until before.width step 2) for (x in 0 until before.width step 2) {
            val distance = kotlin.math.sqrt((x-radius)*(x-radius)+(y-radius)*(y-radius))
            if (distance > radius*.77f && distance < radius*.94f) {
                if (before[x,y] != after[x,y]) changed++
                if (before[x,y].green > before[x,y].red + .03f) greenPixels++
            }
        }
        assertTrue("Zero alerts must have a visible green halo", greenPixels > 15)
        assertEquals("The green halo must not pulse", 0, changed)
        compose.onNodeWithText("0").assertIsDisplayed()
    }

    @Test fun disablingHalosRemovesTheOuterGlowButKeepsTheScore(){
        compose.mainClock.autoAdvance=false
        compose.setContent { GrexIDSecurityExplorerTheme { GlobalRiskIndicator(96.4,true,halosEnabled=false) } }
        compose.mainClock.advanceTimeBy(480)
        val pixels=compose.onNodeWithTag("global-risk-indicator").captureToImage().toPixelMap()
        val radius=pixels.width/2f
        var haloPixels=0
        for(y in 0 until pixels.width step 2)for(x in 0 until pixels.width step 2){
            val distance=kotlin.math.sqrt((x-radius)*(x-radius)+(y-radius)*(y-radius))
            if(distance>radius*.77f && distance<radius*.94f && pixels[x,y].red>pixels[x,y].green+.03f)haloPixels++
        }
        assertEquals("Disabled halos must leave no outer red glow",0,haloPixels)
        compose.onNodeWithText("96.4").assertIsDisplayed()
    }

}
