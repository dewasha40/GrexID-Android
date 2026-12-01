package com.grexid.securityexplorer.features.settings.data
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.grexid.securityexplorer.features.settings.model.AppTheme

internal class LauncherIconController(context:Context){
    private val pm=context.packageManager
    private val dark=ComponentName(context.packageName,"com.grexid.securityexplorer.launcher.Dark")
    private val light=ComponentName(context.packageName,"com.grexid.securityexplorer.launcher.Light")
    private fun enabled(component:ComponentName,default:Boolean):Boolean = when(pm.getComponentEnabledSetting(component)){
        PackageManager.COMPONENT_ENABLED_STATE_DEFAULT->default
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED->true
        else->false
    }
    fun apply(theme:AppTheme){
        val useDark=theme==AppTheme.DARK
        if(enabled(dark,true)==useDark && enabled(light,false)!=useDark)return
        val wanted=if(useDark)dark else light;val previous=if(useDark)light else dark
        if(Build.VERSION.SDK_INT>=33){
            pm.setComponentEnabledSettings(listOf(
                PackageManager.ComponentEnabledSetting(wanted,PackageManager.COMPONENT_ENABLED_STATE_ENABLED,PackageManager.DONT_KILL_APP),
                PackageManager.ComponentEnabledSetting(previous,PackageManager.COMPONENT_ENABLED_STATE_DISABLED,PackageManager.DONT_KILL_APP)))
        }else{
            pm.setComponentEnabledSetting(wanted,PackageManager.COMPONENT_ENABLED_STATE_ENABLED,PackageManager.DONT_KILL_APP)
            pm.setComponentEnabledSetting(previous,PackageManager.COMPONENT_ENABLED_STATE_DISABLED,PackageManager.DONT_KILL_APP)
        }
    }
}
