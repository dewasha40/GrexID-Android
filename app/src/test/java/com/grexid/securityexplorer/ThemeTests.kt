package com.grexid.securityexplorer
import androidx.compose.ui.graphics.Color
import com.grexid.securityexplorer.core.model.AppColor
import com.grexid.securityexplorer.core.ui.*
import com.grexid.securityexplorer.features.settings.model.*
import com.grexid.securityexplorer.features.testing.TestScenarios
import com.grexid.securityexplorer.app.AppViewModel
import com.grexid.securityexplorer.data.SnapshotSource
import kotlinx.coroutines.*
import org.junit.Test
import org.junit.Assert.*
import kotlin.math.pow

class ThemeTests {
    private fun luminance(c:Color):Double {
        fun channel(v:Float):Double {val n=v.toDouble();return if(n<=.04045)n/12.92 else ((n+.055)/1.055).pow(2.4)}
        return .2126*channel(c.red)+.7152*channel(c.green)+.0722*channel(c.blue)
    }
    private fun contrast(a:Color,b:Color):Double {val x=luminance(a);val y=luminance(b);return (maxOf(x,y)+.05)/(minOf(x,y)+.05)}
    @Test fun bothThemesHaveReadableTextAndStatusColors(){
        for(p in listOf(DarkGrexPalette,LightGrexPalette)){
            assertTrue(contrast(p.mainText,p.panel)>=7);assertTrue(contrast(p.muted,p.panel)>=4.5)
            for(c in listOf(p.accent,p.green,p.orange,p.red))assertTrue(contrast(c,p.panel)>=4.5)
        }
    }
    @Test fun olderPreferencesKeepDarkTheme(){assertEquals(AppTheme.DARK,AppPreferences().theme)}
    @Test fun changingThemeDoesNotRefreshDataOrClearTheSnapshot()=runBlocking {
        var calls=0;val options=AppPreferences();val snapshot=TestScenarios.snapshot(options)
        val model=AppViewModel(SnapshotSource{calls++;snapshot},dispatcher=Dispatchers.Unconfined,ioDispatcher=Dispatchers.Unconfined)
        val before=model.state.value.snapshot
        model.updatePreferences(options.copy(theme=AppTheme.LIGHT))
        assertEquals(1,calls);assertSame(before,model.state.value.snapshot);assertEquals(AppTheme.LIGHT,model.state.value.preferences.theme)
    }
    @Test fun aRefreshInFlightDoesNotResetTheSelectedTheme()=runBlocking {
        val gate=CompletableDeferred<com.grexid.securityexplorer.data.GrexSnapshot>()
        val model=AppViewModel(SnapshotSource{gate.await()},dispatcher=Dispatchers.Unconfined,ioDispatcher=Dispatchers.Unconfined)
        model.updatePreferences(AppPreferences(theme=AppTheme.LIGHT))
        gate.complete(TestScenarios.snapshot(AppPreferences()));yield()
        assertEquals(AppTheme.LIGHT,model.state.value.preferences.theme)
    }
    @Test fun personalColorsKeepTextAndNavigationReadableInBothThemes(){
        for(dark in listOf(false,true))for(accent in AppColor.entries)for(tab in AppColor.entries){
            val palette=personalizedPalette(dark,accent,tab)
            assertTrue("$accent on $dark panel",contrast(palette.accent,palette.panel)>=4.5)
            assertTrue("$tab on $dark navigation",contrast(palette.navigationAccent,palette.navigationSelected)>=4.5)
            assertEquals(if(dark)DarkGrexPalette.red else LightGrexPalette.red,palette.red)
            assertEquals(if(dark)DarkGrexPalette.green else LightGrexPalette.green,palette.green)
        }
    }
    @Test fun colorChangesKeepTheSnapshotAndDoNotCallTheApi()=runBlocking {
        var calls=0
        val model=AppViewModel(SnapshotSource{calls++;TestScenarios.snapshot(AppPreferences())},
            dispatcher=Dispatchers.Unconfined,ioDispatcher=Dispatchers.Unconfined)
        val snapshot=model.state.value.snapshot
        for(choice in AppColor.entries){
            model.updatePreferences(model.state.value.preferences.copy(accentColor=choice,tabColor=choice,halosEnabled=false))
            assertEquals(1,calls);assertSame(snapshot,model.state.value.snapshot)
            assertEquals(choice,model.state.value.preferences.tabColor)
        }
    }
    @Test fun personalizationDefaultsToBlueInterfaceAndGreenTab(){
        assertEquals(AppColor.BLUE,AppPreferences().accentColor)
        assertEquals(AppColor.GREEN,AppPreferences().tabColor)
        assertTrue(AppPreferences().halosEnabled)
    }
}


