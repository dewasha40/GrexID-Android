package com.grexid.securityexplorer

import androidx.compose.runtime.*
import androidx.core.content.edit
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.grexid.securityexplorer.app.*
import com.grexid.securityexplorer.core.model.AppColor
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.features.settings.model.AppPreferences
import com.grexid.securityexplorer.features.settings.data.AndroidPreferencesStore
import com.grexid.securityexplorer.features.testing.TestScenarios
import com.grexid.securityexplorer.ui.theme.GrexIDSecurityExplorerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*

class PersonalizationUiTests {
    @get:Rule val compose=createComposeRule()
    @Test fun interfaceAndTabColorsAreIndependentAndAllChoicesWork(){
        var options by mutableStateOf(AppPreferences(testEnabled=true))
        var palette:GrexPalette?=null
        compose.setContent { GrexIDSecurityExplorerTheme(accentColor=options.accentColor,tabColor=options.tabColor){
            val colors=LocalGrexPalette.current;SideEffect{palette=colors}
            AppScreen(AppUiState(false,TestScenarios.snapshot(options),preferences=options),{},onPreferences={options=it})
        } }
        compose.onNodeWithTag("nav-Settings").performClick()
        for(choice in AppColor.entries){
            val tag="tab-${choice.name.lowercase()}"
            compose.onNodeWithTag("main-content").performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).performClick().assertIsSelected()
            compose.runOnIdle {
                val current=requireNotNull(palette)
                assertEquals(personalizationColor(choice,true),current.navigationAccent)
                assertEquals(personalizationColor(AppColor.BLUE,true),current.accent)
            }
        }
        compose.onNodeWithTag("main-content").performScrollToNode(hasTestTag("accent-pink"))
        compose.onNodeWithTag("accent-pink").performClick().assertIsSelected()
        compose.runOnIdle {
            assertEquals(AppColor.PINK,options.accentColor)
            assertEquals(AppColor.WHITE,options.tabColor)
        }
        compose.onNodeWithTag("nav-Overview").performClick().assertIsSelected()
    }
    @Test fun colorsSurviveStoreRecreationAndUnknownValuesFallBackSafely(){
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        assertTrue(context.packageName.endsWith(".sandbox"))
        val store=AndroidPreferencesStore(context);val previous=store.read()
        try {
            for(choice in AppColor.entries){
                store.write(previous.copy(accentColor=choice,tabColor=choice,halosEnabled=false))
                val restored=AndroidPreferencesStore(context).read()
                assertEquals(choice,restored.accentColor);assertEquals(choice,restored.tabColor);assertFalse(restored.halosEnabled)
            }
            val prefs=context.getSharedPreferences("grex-options",0)
            prefs.edit(commit=true) { putString("accentColor","invalid"); putString("tabColor","invalid") }
            assertEquals(AppColor.BLUE,store.read().accentColor)
            assertEquals(AppColor.GREEN,store.read().tabColor)
        } finally { store.write(previous) }
    }
    @Test fun halosCanBeDisabledWithoutChangingTheColors(){
        var options by mutableStateOf(AppPreferences(testEnabled=true))
        compose.setContent { GrexIDSecurityExplorerTheme {
            AppScreen(AppUiState(false,TestScenarios.snapshot(options),preferences=options),{},onPreferences={options=it})
        } }
        compose.onNodeWithTag("nav-Settings").performClick()
        compose.onNodeWithTag("main-content").performScrollToNode(hasTestTag("color-halos"))
        compose.onNodeWithTag("color-halos").assertIsOn().performClick().assertIsOff()
        compose.runOnIdle {
            assertFalse(options.halosEnabled)
            assertEquals(AppColor.BLUE,options.accentColor)
            assertEquals(AppColor.GREEN,options.tabColor)
        }
    }

}
