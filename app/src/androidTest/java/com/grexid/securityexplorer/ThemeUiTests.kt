package com.grexid.securityexplorer
import android.content.Intent
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.grexid.securityexplorer.app.*
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.features.settings.model.*
import com.grexid.securityexplorer.features.settings.data.*
import com.grexid.securityexplorer.features.testing.TestScenarios
import com.grexid.securityexplorer.ui.theme.GrexIDSecurityExplorerTheme
import org.junit.Test
import org.junit.Rule
import org.junit.Assert.*

class ThemeUiTests {
    @get:Rule val compose=createComposeRule()
    @Test fun themeButtonsChangeTheEntirePalette(){
        var options by mutableStateOf(AppPreferences(testEnabled=true));var background:Color?=null
        compose.setContent{GrexIDSecurityExplorerTheme(darkTheme=options.theme==AppTheme.DARK){
            val palette=LocalGrexPalette.current;SideEffect{background=palette.background}
            AppScreen(AppUiState(false,TestScenarios.snapshot(options),preferences=options),{},onPreferences={options=it})
        }}
        compose.onNodeWithText("Ajustes").performClick()
        compose.onNodeWithTag("main-content").performScrollToNode(hasTestTag("theme-light"))
        compose.onNodeWithTag("theme-light").performClick();compose.onNodeWithTag("theme-light").assertIsSelected()
        compose.runOnIdle{assertEquals(LightGrexPalette.background,background)}
        compose.onNodeWithTag("theme-dark").performClick();compose.onNodeWithTag("theme-dark").assertIsSelected()
        compose.runOnIdle{assertEquals(DarkGrexPalette.background,background)}
    }
    @Test fun preferencesPersistThemeAndIconHasExactlyOneLauncher(){
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        assertTrue("Device tests must use -PtestSandbox=true",context.packageName.endsWith(".sandbox"))
        val store=AndroidPreferencesStore(context);val previous=store.read();val icons=LauncherIconController(context)
        fun launchers()=context.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(context.packageName),0).map{it.activityInfo.name}
        try{
            store.write(previous.copy(theme=AppTheme.LIGHT));assertEquals(AppTheme.LIGHT,AndroidPreferencesStore(context).read().theme)
            icons.apply(AppTheme.LIGHT);assertEquals(listOf("com.grexid.securityexplorer.launcher.Light"),launchers())
            icons.apply(AppTheme.LIGHT);assertEquals(1,launchers().size)
            icons.apply(AppTheme.DARK);assertEquals(listOf("com.grexid.securityexplorer.launcher.Dark"),launchers())
        }finally{store.write(previous);icons.apply(previous.theme)}
    }
}
