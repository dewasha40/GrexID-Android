package com.grexid.securityexplorer

import android.content.ComponentName
import android.content.Intent
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.grexid.securityexplorer.features.settings.data.AndroidPreferencesStore
import com.grexid.securityexplorer.features.settings.data.LauncherIconController
import com.grexid.securityexplorer.features.settings.model.AppTheme
import org.junit.Assert.*
import org.junit.Test

class LauncherLifecycleTests {
    @Test fun changingIconDoesNotFinishActivityOpenedFromEitherLauncher() {
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        val context=instrumentation.targetContext
        check(context.packageName.endsWith(".sandbox"))
        val store=AndroidPreferencesStore(context)
        val previous=store.read()
        val icons=LauncherIconController(context)
        try {
            for(theme in listOf(AppTheme.DARK,AppTheme.LIGHT)) {
                store.write(previous.copy(theme=theme))
                icons.apply(theme)
                val suffix=if(theme==AppTheme.DARK) "Dark" else "Light"
                context.startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                    .setComponent(ComponentName(context.packageName,"com.grexid.securityexplorer.launcher.$suffix"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                var activity:MainActivity?=null
                repeat(50) {
                    instrumentation.runOnMainSync {
                        activity=ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                            .filterIsInstance<MainActivity>().firstOrNull()
                    }
                    if(activity==null) Thread.sleep(100)
                }
                assertNotNull("Launcher did not open MainActivity",activity)
                val opened=activity!!
                assertEquals(MainActivity::class.java.name,opened.intent.component?.className)
                icons.apply(if(theme==AppTheme.DARK) AppTheme.LIGHT else AppTheme.DARK)
                Thread.sleep(1000)
                instrumentation.runOnMainSync {
                    assertFalse("Changing launcher icon finished the app",opened.isFinishing)
                    assertFalse(opened.isDestroyed)
                    assertTrue(ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).contains(opened))
                }
                instrumentation.runOnMainSync { opened.finish() }
                instrumentation.waitForIdleSync()
            }
        } finally { store.write(previous); icons.apply(previous.theme) }
    }
}
